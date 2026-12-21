package de.evoal.surrogate.main.internal;

import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.generator.GeneratorFactory;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.MllPackage;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.CoreFactory;

/**
 * The messages of {@link MLLModelConverter} name the data or the type that it cannot convert.
 */
public class MLLModelConverterTest {
    /**
     * A module whose validation uses data. The learning task has x:0 and y:0, and the blocks of its resampling
     *   scheme z:0. The placeholders are the blocks, {@code reads} or {@code writes}, and the resampling use case.
     */
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.misc';
            import "definitions" from 'de.evoal.surrogate.ml';
            import "definitions" from 'de.evoal.surrogate.pipeline';
            import "definitions" from 'de.evoal.surrogate.main.internal.model';

            import "data" from 'de.evoal.surrogate.main.internal.constants';
            import "data" from 'de.evoal.surrogate.main.internal.data';

            module test {
                const data 'groups' := data 'z:0';
                const instance 'block-definition' 'blocks' := 'given-blocks' { feature := 'groups'; };
                const instance 'resampling-scheme' 'scheme' := 'block-cross-validation' { blocks := 'blocks'; };

                specify learning-task {
                    input features 'x:0'
                    output features 'y:0'

                    learning from ["training.json"]
                    assessing with ['block-cross-validation' { blocks := %s; }]
                    serialise to "output/model.pson"
                }

                specify validation steps [
                    step {
                        component 'condition-filter' {
                            'condition' := true;
                            'maximum-consecutive-rejections' := 10;
                        }
                        %s [data 'z:0'];
                    }
                ]

                specify model 'test-model' {}

                use cases
                  specify learning
                  begin
                  end;

                  specify predicting
                  begin
                  end;

                  %s
                end
            }
            """;

    /**
     * The blocks of a resampling scheme by the data z:0.
     */
    private static final String BLOCKS = "'given-blocks' { feature := data 'z:0'; }";

    private static MLLModelConverter converter(final Space space) {
        final List<EStructuralFeature> useCases =
                List.of(MllPackage.Literals.MACHINE_LEARNING_MODULE__LEARNING_USE_CASE);
        final ModelTransformer transformer = Mockito.mock(ModelTransformer.class);
        Mockito.when(transformer.createDynamic(ArgumentMatchers.any(Instance.class)))
               .thenAnswer(invocation -> CoreFactory.eINSTANCE.createConfiguration());

        return new MLLModelConverter(new EAnnotationHelper(), space, useCases, transformer);
    }

    @Nested
    @DisplayName("given a step with data that a row does not have")
    class DataOutsideTheTask {
        @ParameterizedTest
        @ValueSource(strings = {"reads", "writes"})
        public void theStepAndTheDataAreNamed(final String use) {
            // given
            final String text = MODULE.formatted(BLOCKS, use, "");
            final MachineLearningModule module = LanguageHelper.parse("test.mll", text);
            // evoal-lang accepts the step, since a row has the feature of the blocks: without the scheme it has not
            module.getTask()
                  .getResampling()
                  .clear();
            final EClass type = new EClassProvider().eClassFor(module);
            final MLLModelConverter converter = converter(new Space(type));

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> converter.convert(module));

            // then
            Assertions.assertEquals("The step 'condition-filter' " + use + " 'z:0', which is no feature of the "
                                    + "learning task.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given blocks whose data only a constant names")
    class DataOfAConstant {
        /**
         * @return The names of the data of a row of the module.
         */
        private static List<String> dataOfRow(final EClass type) {
            return type.getEStructuralFeatures()
                       .stream()
                       .map(ENamedElement::getName)
                       .toList();
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "'given-blocks' { feature := 'groups'; }",
            "'blocks'",
            "'given-blocks' { feature := 'imported-groups'; }",
            "'imported-blocks'"
        })
        public void aRowHasTheDataOfTheSchemeAndAStepCanReadIt(final String blocks) {
            // given
            final String text = MODULE.formatted(blocks, "reads", "");
            final MachineLearningModule module = LanguageHelper.parse("test.mll", text);

            // when
            final EClass type = new EClassProvider().eClassFor(module);
            final MLLModelConverter converter = converter(new Space(type));

            // then
            final List<String> data = dataOfRow(type);
            Assertions.assertEquals(List.of("x:0", "y:0", "z:0"), data);
            Assertions.assertDoesNotThrow(() -> converter.convert(module));
        }

        @ParameterizedTest
        @ValueSource(strings = {"scheme", "imported-scheme"})
        public void aRowHasTheDataOfTheSchemeOfTheUseCase(final String scheme) {
            // given
            final String blocks = "'k-means-blocks' { 'k' := 2; }";
            final String resampling = """
                    specify resampling
                    begin
                        'resample'('%s', [step { component 'model-learner' {} }], []);
                    end;
                    """.formatted(scheme);
            final String text = MODULE.formatted(blocks, "reads", resampling);
            final MachineLearningModule module = LanguageHelper.parse("test.mll", text);

            // when
            final EClass type = new EClassProvider().eClassFor(module);

            // then
            final List<String> data = dataOfRow(type);
            Assertions.assertEquals(List.of("x:0", "y:0", "z:0"), data);
        }
    }

    @Nested
    @DisplayName("given an element that is no pipeline step of an MLL module")
    class UnsupportedElement {
        @Test
        public void itsTypeIsNamed() {
            // given
            final EObject element = GeneratorFactory.eINSTANCE.createGeneratorModule();
            final MLLModelConverter converter = converter(null);

            // when
            final UnsupportedOperationException e = Assertions.assertThrows(UnsupportedOperationException.class,
                                                                            () -> converter.doSwitch(element));

            // then
            Assertions.assertEquals("An MLL module cannot contain a pipeline step of the type 'GeneratorModule'.",
                                    e.getMessage());
        }
    }
}
