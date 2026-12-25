package de.evoal.pipeline.impl.components.sequences;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.GeneratorProgram;
import de.evoal.pipeline.api.sequence.Sequence;
import de.evoal.pipeline.api.sequence.SequenceFactory;

/**
 * The step {@code 'sequence-generator'}: the order in which its sequences advance and the guard of {@code init} for
 *   the Java API.
 */
public class SequenceGeneratorTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.sequences';
            import "data" from 'de.evoal.pipeline.test.data';

            module test {
                pipeline 'p' [
                    STEPS
                ]

                begin
                    write "FILE" with 3 samples from executing ['p'];
                end
            }
            """;

    @TempDir
    private Path folder;

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    /**
     * @return The step with the sequences that writes the data.
     */
    private static String generator(final String sequences, final String writes) {
        return "step { component 'sequence-generator' { sequences := [" + sequences + "]; } writes [" + writes
               + "]; }";
    }

    /**
     * Runs the module with the steps.
     *
     * @return The lines of the written file.
     */
    private List<String> run(final String steps) throws IOException {
        final Path file = folder.resolve("out.csv");
        GeneratorProgram.run(MODULE.replace("STEPS", steps)
                                   .replace("FILE", file.toString()));

        return Files.readAllLines(file);
    }

    /**
     * @return An {@code 'expression-based-sequence'} of the data.
     */
    private static String sequence(final String data, final double initial, final String expression) {
        return "'expression-based-sequence' { variable := data '" + data + "'; initial := " + initial
               + "; 'expression' := " + expression + "; }";
    }

    /**
     * Sets a private field of the component, as CDI would.
     */
    private static void set(final Object target, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = target.getClass()
                                  .getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Nested
    @DisplayName("given two sequences whose step writes their data the other way round")
    class GivenTwoSequences {
        @Test
        public void theyAdvanceInTheOrderOfTheConfigurationAndTheFirstRowGetsTheInitialValues() throws IOException {
            // given
            final String sequences = sequence("x", 1.0, "data 'x' + 1") + ", "
                                     + sequence("y", 0.0, "data 'x' * 10");

            // when
            final List<String> lines = run(generator(sequences, "data 'y', data 'x'"));

            // then: the columns are y and x, in the order of the writes
            Assertions.assertEquals(List.of("0.0,1.0", "20.0,2.0", "30.0,3.0"), lines);
        }
    }

    @Nested
    @DisplayName("given a step built in Java, whose sequences evoal-lang has not checked")
    class GivenAStepBuiltInJava {
        private final EAttribute x = attribute("x");

        private final EAttribute y = attribute("y");

        private final Space space = space(x, y);

        /**
         * @return The message of the exception of {@code init}.
         */
        private String messageOfInit(final List<EStructuralFeature> writes, final EStructuralFeature... variables)
                throws ReflectiveOperationException {
            final SequenceFactory factory = Mockito.mock(SequenceFactory.class);
            final List<Sequence> sequences = Arrays.stream(variables)
                                                   .map(Variable::new)
                                                   .map(Sequence.class::cast)
                                                   .toList();
            Mockito.when(factory.readSequence(null, "sequences"))
                   .thenReturn(sequences);
            final SequenceGenerator generator = new SequenceGenerator();
            set(generator, "factory", factory);
            generator.setFeatures(space, space.subSpace(List.of()), space.subSpace(writes));

            return Assertions.assertThrows(InitializationException.class, () -> generator.init(null))
                             .getMessage();
        }

        private static Space space(final EAttribute... attributes) {
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.getEStructuralFeatures().addAll(List.of(attributes));
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

            return new Space(eClass);
        }

        @Test
        public void aSequenceOfDataThatTheStepDoesNotWriteIsAnError() throws ReflectiveOperationException {
            // when
            final String message = messageOfInit(List.of(x), y);

            // then
            Assertions.assertEquals("The data 'y' of sequence 1 is not written by the step 'sequence-generator'. Add "
                                    + "it to its writes.", message);
        }

        @Test
        public void twoSequencesOfOneDataAreAnError() throws ReflectiveOperationException {
            // when
            final String message = messageOfInit(List.of(x), x, x);

            // then
            Assertions.assertEquals("Sequence 1 and sequence 2 of 'sequence-generator' name the same data 'x'.",
                                    message);
        }

        @Test
        public void writtenDataWithoutASequenceIsAnError() throws ReflectiveOperationException {
            // when
            final String message = messageOfInit(List.of(x, y), x);

            // then
            Assertions.assertEquals("The written data 'y' has no sequence in 'sequence-generator'. Add a sequence "
                                    + "whose 'variable' is 'y'.", message);
        }

        /**
         * A sequence of the data that the test does not advance.
         */
        private record Variable(EStructuralFeature variable) implements Sequence {
            @Override
            public Object getInitialValue() {
                return 0.0;
            }

            @Override
            public EStructuralFeature getVariable() {
                return variable;
            }

            @Override
            public Object next() {
                return 0.0;
            }

            @Override
            public void setSymbolTable(final Map<EStructuralFeature, Object> symbolTable,
                                       final Map<DataDescription, EStructuralFeature> features) {
            }
        }
    }
}
