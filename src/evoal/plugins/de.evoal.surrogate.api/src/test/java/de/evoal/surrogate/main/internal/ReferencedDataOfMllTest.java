package de.evoal.surrogate.main.internal;

import java.util.List;

import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.optimisation.api.statistics.memory.ReferencedData;
import de.evoal.optimisation.main.constraints.ImportedDataModules;

/**
 * The data that the models of a memory model refer to, found among the DDL modules that an MLL file imports,
 *   as {@code SurrogateMain} gives them to {@code 'memory-model-reader'}.
 */
public class ReferencedDataOfMllTest {
    @Nested
    @DisplayName("given an MLL file that imports the data of the models and data of another run")
    class TwoImportedModules {
        private static final String MODULE = """
                import "definitions" from 'de.evoal.pipeline.base';
                import "definitions" from 'de.evoal.surrogate.ml';
                import "definitions" from 'de.evoal.surrogate.pipeline';
                import "definitions" from 'de.evoal.surrogate.main.internal.model';

                import "data" from 'de.evoal.surrogate.main.internal.data';
                import "data" from 'de.evoal.surrogate.main.internal.data-of-another-run';

                module test {
                    specify learning-task {
                        input features 'x:0'
                        output features 'x:0'

                        learning from ["training.json"]
                        testing with ["test.json"]
                        assessing with ['leave-one-out-cross-validation' {}]
                        serialise to "output/model.pson"
                    }

                    specify model 'test-model' {}

                    specify gof begin rmse(); end
                }
                """;

        private final MachineLearningModule module = LanguageHelper.parse("test.mll", MODULE);

        private final List<DataDescriptionModule> imported = ImportedDataModules.of(module);

        private final EClassProvider provider = new EClassProvider();

        @Test
        public void dataOfTheLearningKeepsItsFeature() {
            // given
            final EStructuralFeature input = provider.eClassFor(module)
                                                     .getEStructuralFeature("x:0");
            final ReferencedData referenced = new ReferencedData(imported, provider);

            // then
            Assertions.assertSame(input, referenced.featureOf("x:0"));
        }

        @Test
        public void dataThatNoStepUsesIsTheSameForTwoReaders() {
            // given
            final ReferencedData first = new ReferencedData(imported, provider);
            final ReferencedData second = new ReferencedData(imported, provider);

            // then
            Assertions.assertSame(first.featureOf("speed"), second.featureOf("speed"));
        }

        @Test
        public void unknownAndAmbiguousNamesAreErrors() {
            // given
            final ReferencedData referenced = new ReferencedData(imported, provider);

            // then
            final String ambiguous = failureOf(referenced, "y:0");
            final String unknown = failureOf(referenced, "height");
            Assertions.assertTrue(ambiguous.contains("several imported DDL modules declare"), ambiguous);
            Assertions.assertTrue(unknown.contains("no imported DDL module declares the data 'height'"), unknown);
        }

        private static String failureOf(final ReferencedData referenced, final String name) {
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> referenced.featureOf(name));

            return e.getMessage();
        }
    }
}
