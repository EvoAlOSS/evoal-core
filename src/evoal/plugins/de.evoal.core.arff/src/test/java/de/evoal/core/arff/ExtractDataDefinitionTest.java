package de.evoal.core.arff;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import weka.core.Attribute;
import weka.core.Instances;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.arff.io.ArffEObjectReader;
import de.evoal.core.arff.io.ArffFiles;
import de.evoal.core.arff.main.ExtractDataDefinition;

/**
 * The DDL module that is derived from the attributes of an ARFF file (#356, #404).
 */
public class ExtractDataDefinitionTest {
    private static String ddlOf(final Attribute... attributes) {
        final ArrayList<Attribute> list = new ArrayList<>(List.of(attributes));
        final Instances structure = new Instances("demo", list, 0);

        return ExtractDataDefinition.ddlOf(structure);
    }

    private static void inject(final Object target, final String field, final Object value)
            throws ReflectiveOperationException {
        final Field declared = target.getClass().getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(target, value);
    }

    @Nested
    @DisplayName("given numeric, nominal and string attributes")
    class Types {
        @Test
        void theAttributesBecomeAModuleNamedAfterTheRelation() {
            // given
            final Attribute numeric = new Attribute("x:0");
            final Attribute nominal = new Attribute("data", List.of("a", "b"));
            final Attribute string = new Attribute("s", (List<String>) null);

            // when
            final String ddl = ddlOf(numeric, nominal, string);

            // then: quoted names, also the keyword data, four spaces and \n
            Assertions.assertEquals("""
                                    module 'demo' {
                                        data:
                                            cardinal real data 'x:0';
                                            nominal string data 'data';
                                            nominal string data 's';
                                    }
                                    """, ddl);
            Assertions.assertFalse(ddl.contains("\t") || ddl.contains("\r"));
        }

        @Test
        void falseAndTrueBecomeABoolean() {
            // given
            final Attribute lowerCase = new Attribute("b", List.of("false", "true"));
            final Attribute mixedCase = new Attribute("c", List.of("TRUE", "False"));
            final Attribute third = new Attribute("d", List.of("false", "true", "maybe"));
            final Attribute single = new Attribute("e", List.of("true"));
            final Attribute sameInLowerCase = new Attribute("f", List.of("False", "false"));

            // when
            final String ddl = ddlOf(lowerCase, mixedCase, third, single, sameInLowerCase);

            // then
            Assertions.assertTrue(ddl.contains("nominal boolean data 'b';"), ddl);
            Assertions.assertTrue(ddl.contains("nominal boolean data 'c';"), ddl);
            Assertions.assertTrue(ddl.contains("nominal string data 'd';"), ddl);
            Assertions.assertTrue(ddl.contains("nominal string data 'e';"), ddl);
            Assertions.assertTrue(ddl.contains("nominal string data 'f';"), ddl);
        }
    }

    @Nested
    @DisplayName("given an attribute that a DDL file cannot describe")
    class Rejected {
        @Test
        void aNameWithAQuoteIsRejected() {
            // given
            final Attribute quoted = new Attribute("it's");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> ddlOf(quoted));

            // then
            Assertions.assertTrue(e.getMessage().contains("it's"), e.getMessage());
        }

        @Test
        void aDateAttributeIsRejected() {
            // given
            final Attribute date = new Attribute("when", "yyyy-MM-dd");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> ddlOf(date));

            // then
            Assertions.assertTrue(e.getMessage().contains("The date attribute 'when' has no DDL type"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given the DDL module of an ARFF file")
    class RoundTrip {
        @TempDir
        private Path folder;

        private Object valueOf(final TypedEObject row, final Space space, final String name) {
            final EStructuralFeature feature = space.find(name).orElseThrow();

            return row.eGet(feature);
        }

        @Test
        void itLoadsAndReadsTheFileBack() throws Exception {
            // given
            final Path arff = folder.resolve("flags.arff");
            final File arffFile = arff.toFile();
            Files.writeString(arff, """
                    @relation flags
                    @attribute x numeric
                    @attribute b {false,true}
                    @attribute s {lab,field}
                    @data
                    1.5,true,lab
                    -2,false,field
                    """);
            final Instances structure = ArffFiles.readStructure(arffFile);
            final String ddlText = ExtractDataDefinition.ddlOf(structure);
            final Path ddl = folder.resolve("flags.ddl");
            Files.writeString(ddl, ddlText);

            // when: loaded through evoal-lang, as a run loads it
            final DataDescriptionModule model = LanguageHelper.loadFromFile(ddl);
            final EClass eClass = new EClassProvider().eClassFor(model);
            final Space space = new Space(eClass);
            final List<TypedEObject> rows = new ArrayList<>();
            try(final EObjectReader reader = new ArffEObjectReader().init(arffFile, space)) {
                while(reader.hasNext()) {
                    final TypedEObject row = reader.next();
                    rows.add(row);
                }
            }

            // then
            Assertions.assertEquals(2, rows.size());
            Assertions.assertEquals(true, valueOf(rows.get(0), space, "b"));
            Assertions.assertEquals(false, valueOf(rows.get(1), space, "b"));
            Assertions.assertEquals("field", valueOf(rows.get(1), space, "s"));
            Assertions.assertEquals(-2.0, valueOf(rows.get(1), space, "x"));
        }
    }

    @Nested
    @DisplayName("given overrides on the command line")
    class Overrides {
        @TempDir
        private Path folder;

        @Test
        void theApplicationStopsWithExitCode3BeforeItWritesTheDdlFile() throws Exception {
            // given
            final Blackboard board = Mockito.mock(Blackboard.class);
            final List<String> overrides = List.of("/data[1]/name := 'x'");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(overrides);
            final File arff = folder.resolve("data.arff").toFile();
            final File ddl = folder.resolve("data.ddl").toFile();
            final ExtractDataDefinition application = new ExtractDataDefinition();
            inject(application, "arffFile", arff);
            inject(application, "board", board);
            inject(application, "ddlFile", ddl);

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class, application::run);

            // then
            Assertions.assertEquals(3, e.getErrorCode());
            Assertions.assertFalse(ddl.exists());
        }
    }
}
