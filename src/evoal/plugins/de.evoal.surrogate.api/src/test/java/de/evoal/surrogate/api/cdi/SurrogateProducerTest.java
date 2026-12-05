package de.evoal.surrogate.api.cdi;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import lombok.NonNull;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.ModelFunctionFactory;
import de.evoal.surrogate.api.io.ModelStorageFactory;

/**
 * A model is loaded once per model file and pair of spaces, so that two surrogates of one file
 *   with different features get a model each.
 */
public class SurrogateProducerTest {
    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();

    @TempDir
    Path folder;

    private Space space;
    private ModelFunctionFactory factory;
    private SurrogateProducer testee;

    @BeforeEach
    void setUp() {
        final EClass data = EcoreFactory.eINSTANCE.createEClass();
        data.setName("data" + PACKAGE.getEClassifiers().size());
        PACKAGE.getEClassifiers().add(data);
        for(final String name : List.of("x:0", "y:0", "y:1")) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            data.getEStructuralFeatures().add(attribute);
        }
        space = new Space(data);

        factory = Mockito.mock(ModelFunctionFactory.class);
        Mockito.when(factory.load(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
               .thenAnswer(call -> new ModelFunctionData(model(call.getArgument(1), call.getArgument(2)),
                                                         Optional.empty(), Optional.empty()));
        testee = new SurrogateProducer(factory, Mockito.mock(ModelStorageFactory.class));
    }

    private static ModelFunction model(final Space input, final Space output) {
        return new ModelFunction("de.evoal.test.ml.model", input, output) {
            @Override
            public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
            }
        };
    }

    private Space features(final String... names) {
        return space.subSpace(List.of(names).stream().map(name -> space.find(name).orElseThrow()).toList());
    }

    @Nested
    @DisplayName("given a model file")
    class ModelFile {
        private File file;

        @BeforeEach
        void setUp() throws IOException {
            file = Files.writeString(folder.resolve("model.pson"), "{}").toFile();
        }

        @Test
        public void theSameFeaturesShareOneModel() {
            // when
            final ModelFunctionData first = testee.load(file, features("x:0"), features("y:0"));
            final ModelFunctionData second = testee.load(new File(file.getPath()), features("x:0"), features("y:0"));

            // then
            Assertions.assertSame(first, second);
            Mockito.verify(factory, Mockito.times(1))
                   .load(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        }

        @Test
        public void otherFeaturesGetAModelOfTheirOwn() {
            // when
            final ModelFunctionData first = testee.load(file, features("x:0"), features("y:0"));
            final ModelFunctionData second = testee.load(file, features("x:0"), features("y:1"));

            // then
            Assertions.assertNotSame(first, second);
            Assertions.assertEquals("y:1", second.function().getOutput().iterator().next().getName());
        }
    }

    @Nested
    @DisplayName("given a missing model file")
    class MissingFile {
        @Test
        public void loadingNamesTheFile() {
            // given
            final File file = folder.resolve("missing.pson").toFile();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> testee.load(file, features("x:0"), features("y:0")));

            // then
            Assertions.assertTrue(e.getMessage().contains(file.getAbsolutePath()), e.getMessage());
        }

        @Test
        public void readingTheFeaturesNamesTheFile() {
            // given
            final File file = folder.resolve("missing.pson").toFile();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> testee.featureNames(file));

            // then
            Assertions.assertTrue(e.getMessage().contains(file.getAbsolutePath()), e.getMessage());
        }
    }
}
