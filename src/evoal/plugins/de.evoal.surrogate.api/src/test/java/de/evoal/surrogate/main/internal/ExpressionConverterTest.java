package de.evoal.surrogate.main.internal;

import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ModelFunction;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.MllPackage;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.CoreFactory;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * The arguments of the calls in the program of an MLL module.
 */
public class ExpressionConverterTest {
    /**
     * A module that resamples with the given scheme. The other placeholder is the DL module that it imports.
     */
    private static final String MODULE = """
            import "definitions" from 'de.evoal.surrogate.pipeline';
            import "definitions" from 'de.evoal.surrogate.main.internal.model';
            import "definitions" from 'de.evoal.surrogate.main.internal.%s';

            import "data" from 'de.evoal.surrogate.main.internal.data';

            module test {
                specify learning-task {
                    input features 'x:0'
                    output features 'y:0'

                    learning from ["training.json"]
                    serialise to "output/model.pson"
                }

                specify model 'test-model' {}

                use cases
                  specify resampling
                  begin
                      'resample'(%s, [], []);
                  end;
                end
            }
            """;

    /** The DL module with the schemes as its first constants. */
    private static final String SCHEMES = "schemes";

    /** The DL module with an unrelated constant above the same schemes. */
    private static final String SCHEMES_BELOW = "schemes-below-another-constant";

    /**
     * @return The block definition of the scheme.
     */
    private static Instance blocksOf(final Instance scheme) {
        return (Instance) scheme.findAttribute("blocks")
                                .getValue();
    }

    /**
     * @param constants The last part of the name of the DL module that the MLL module imports.
     * @param scheme The scheme as the call gives it.
     * @return The scheme of the call in the program of the module.
     */
    private static Instance schemeOf(final String constants, final String scheme) {
        final String text = MODULE.formatted(constants, scheme);
        final MachineLearningModule module = LanguageHelper.parse("test.mll", text);
        new UseCaseDerivation(ConfigurationModules.loaderOf(module)).derive(module);

        final ModelTransformer transformer = Mockito.mock(ModelTransformer.class);
        Mockito.when(transformer.createDynamic(ArgumentMatchers.any(Instance.class)))
               .thenAnswer(invocation -> CoreFactory.eINSTANCE.createConfiguration());

        final EClass type = new EClassProvider().eClassFor(module);
        final MLLModelConverter converter =
                new MLLModelConverter(new EAnnotationHelper(), new Space(type),
                                      List.of(MllPackage.Literals.MACHINE_LEARNING_MODULE__RESAMPLING_USE_CASE),
                                      transformer);
        final PipelineModule program = converter.convert(module);
        final CallStatement call = program.getProgram()
                                          .getFunctions()
                                          .stream()
                                          .map(ModelFunction.class::cast)
                                          .filter(function -> "resampling".equals(function.getName()))
                                          .flatMap(function -> function.getBody().getStatements().stream())
                                          .map(CallStatement.class::cast)
                                          .findFirst()
                                          .orElseThrow();

        return (Instance) call.getCall()
                              .getParameters()
                              .getFirst();
    }

    /**
     * @return The name of the random stream of the scheme or the block definition.
     */
    private static String streamOf(final Instance instance) {
        return RandomService.streamName("resample", instance);
    }

    @Nested
    @DisplayName("given a call with a constant resampling scheme")
    class ConstantScheme {
        @Test
        public void aConstantInTheSchemeIsPartOfTheCall() {
            // when
            final Instance constant = schemeOf(SCHEMES, "'blocks-of-clusters'");
            final Instance inPlace = schemeOf(SCHEMES_BELOW, "'block-cross-validation' { blocks := 'clusters'; }");

            // then
            final Instance constantBlocks = blocksOf(constant);
            final Instance blocksInPlace = blocksOf(inPlace);
            final String expected = streamOf(blocksInPlace);
            final String stream = streamOf(constantBlocks);
            Assertions.assertEquals(expected, stream);
        }

        @Test
        public void anUnrelatedConstantDoesNotChangeTheStream() {
            // when
            final Instance first = schemeOf(SCHEMES, "'folds'");
            final Instance below = schemeOf(SCHEMES_BELOW, "'folds'");

            // then
            final String expected = streamOf(first);
            final String stream = streamOf(below);
            Assertions.assertEquals(expected, stream);
        }

        @Test
        public void theStreamIsThatOfASchemeThatIsWrittenInPlace() {
            // when
            final Instance constant = schemeOf(SCHEMES, "'folds'");
            final Instance inPlace = schemeOf(SCHEMES, "'k-fold-cross-validation' { 'k' := 5; }");

            // then
            final String expected = streamOf(inPlace);
            final String stream = streamOf(constant);
            final boolean areEqual = EcoreUtil.equals(inPlace, constant);
            Assertions.assertEquals(expected, stream);
            Assertions.assertTrue(areEqual);
        }
    }
}
