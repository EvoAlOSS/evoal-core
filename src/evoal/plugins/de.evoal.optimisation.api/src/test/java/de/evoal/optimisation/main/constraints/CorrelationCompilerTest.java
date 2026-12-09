package de.evoal.optimisation.main.constraints;

import java.util.Arrays;
import java.util.List;

import org.apache.commons.math3.util.Pair;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.definitions.UntypedBaseDataDescription;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.RealLiteral;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ddl.DdlFactory;
import de.evoal.languages.v202704.ol.MinimiseGoal;
import de.evoal.languages.v202704.ol.OLFactory;
import de.evoal.languages.v202704.ol.ProblemInstance;

import de.evoal.optimisation.api.correlations.BuildingBlock;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.CorrelationRange;
import de.evoal.optimisation.api.correlations.Correlations;
import de.evoal.optimisation.api.correlations.LinkageGroup;

/**
 * The {@link CorrelationCompiler} on DDL correlations and building blocks built as syntax
 *   trees: a problem searches for the quotient features {@code x0}, {@code x1}, the ordinal feature {@code o} and the
 *   nominal feature {@code n}, and minimises {@code y}.
 */
public class CorrelationCompilerTest {
    private static final ExpressionsFactory EXPRESSIONS = ExpressionsFactory.eINSTANCE;

    private final CorrelationCompiler compiler = new CorrelationCompiler(new EAnnotationHelper());

    private final DataDescriptionModule module = DdlFactory.eINSTANCE.createDataDescriptionModule();

    private final DataDescription n = description("n", ScaleType.NOMINAL);

    private final DataDescription o = description("o", ScaleType.ORDINAL);

    private EClass objectiveClass;

    private EClass searchClass;

    private final DataDescription x0 = description("x0", ScaleType.QUOTIENT);

    private final DataDescription x1 = description("x1", ScaleType.QUOTIENT);

    private final DataDescription y = description("y", ScaleType.QUOTIENT);

    /**
     * @return An array of references to the data.
     */
    private static ArrayExpression array(final DataDescription... values) {
        final List<TypeDefinitionReference> references = Arrays.stream(values)
                                                               .map(CorrelationCompilerTest::data)
                                                               .toList();
        final ArrayExpression array = EXPRESSIONS.createArrayExpression();
        array.getValues().addAll(references);

        return array;
    }

    private static Call call(final String function, final Expression... parameters) {
        final FunctionDefinition definition = DefinitionsFactory.eINSTANCE.createFunctionDefinition();
        definition.setName(function);

        final List<Expression> parameterList = List.of(parameters);
        final Call call = EXPRESSIONS.createCall();
        call.setFunction(definition);
        call.getParameters().addAll(parameterList);

        return call;
    }

    private Correlations compile() {
        final List<EStructuralFeature> searchFeatures = searchClass.getEAllStructuralFeatures();
        final List<EStructuralFeature> objectiveFeatures = objectiveClass.getEAllStructuralFeatures();

        return compiler.compile(searchFeatures, objectiveFeatures);
    }

    /**
     * @return The call {@code correlation(first, second, coefficient)}.
     */
    private static Call correlation(final DataDescription first,
                                    final DataDescription second,
                                    final double coefficient) {
        final TypeDefinitionReference firstReference = data(first);
        final TypeDefinitionReference secondReference = data(second);
        final RealLiteral coefficientLiteral = number(coefficient);

        return call("correlation", firstReference, secondReference, coefficientLiteral);
    }

    @BeforeEach
    public void createProblem() {
        final ProblemInstance problem = OLFactory.eINSTANCE.createProblemInstance();
        for(final DataDescription searched : List.of(x0, x1, o, n)) {
            final TypeDefinitionReference reference = data(searched);
            problem.getSearchSpace().add(reference);
        }

        final TypeDefinitionReference yReference = data(y);
        final MinimiseGoal goal = OLFactory.eINSTANCE.createMinimiseGoal();
        goal.setData(yReference);
        problem.getOptimisationSpace().add(goal);

        final Pair<EClass, EClass> spaces = new EClassProvider().eClassFor(problem);
        searchClass = spaces.getFirst();
        objectiveClass = spaces.getSecond();
    }

    private static TypeDefinitionReference data(final DataDescription description) {
        final TypeDefinitionReference reference = EXPRESSIONS.createTypeDefinitionReference();
        reference.setDefinition(description);

        return reference;
    }

    private void declare(final Call call) {
        module.getConstraints().add(call);
    }

    /**
     * Declares the call of the function with references to the data as parameters.
     */
    private void declare(final String function, final DataDescription... parameters) {
        final TypeDefinitionReference[] references = Arrays.stream(parameters)
                                                           .map(CorrelationCompilerTest::data)
                                                           .toArray(TypeDefinitionReference[]::new);
        final Call call = call(function, references);
        declare(call);
    }

    /**
     * Declares a building block of the features.
     */
    private void declareBuildingBlock(final DataDescription... features) {
        final ArrayExpression array = array(features);
        final Call call = call("building-block", array);
        declare(call);
    }

    /**
     * Declares a correlation of the features with the coefficient.
     */
    private void declareCorrelation(final DataDescription first,
                                    final DataDescription second,
                                    final double coefficient) {
        final Call call = correlation(first, second, coefficient);
        declare(call);
    }

    /**
     * Declares a ranged correlation of the features in their ranges with the coefficient.
     */
    private void declareRangedCorrelation(final DataDescription first,
                                          final double firstLower,
                                          final double firstUpper,
                                          final DataDescription second,
                                          final double secondLower,
                                          final double secondUpper,
                                          final double coefficient) {
        final TypeDefinitionReference firstReference = data(first);
        final Call firstRange = range(firstLower, firstUpper);
        final TypeDefinitionReference secondReference = data(second);
        final Call secondRange = range(secondLower, secondUpper);
        final RealLiteral coefficientLiteral = number(coefficient);
        final Call call = call("ranged-correlation", firstReference, firstRange, secondReference, secondRange,
                               coefficientLiteral);
        declare(call);
    }

    private DataDescription description(final String name, final ScaleType scale) {
        final UntypedBaseDataDescription description = DefinitionsFactory.eINSTANCE.createUntypedBaseDataDescription();
        description.setName(name);
        description.setScale(scale);
        description.setRepresentation(RepresentationType.REAL);
        module.getDescriptions().add(description);

        return description;
    }

    private static RealLiteral number(final double value) {
        final RealLiteral literal = EXPRESSIONS.createRealLiteral();
        literal.setLiteral(value);

        return literal;
    }

    /**
     * @return The call {@code range(lower, upper)}.
     */
    private static Call range(final double lower, final double upper) {
        final RealLiteral lowerLiteral = number(lower);
        final RealLiteral upperLiteral = number(upper);

        return call("range", lowerLiteral, upperLiteral);
    }

    @Nested
    @DisplayName("given correlations of the DDL")
    class DeclaredCorrelations {
        @Test
        public void anImportedModuleContributesItsCorrelationsAfterTheDeclaringModules() {
            // given a module that only holds correlations, e.g. estimated by a pipeline
            declareCorrelation(x0, x1, 0.9);
            final DataDescriptionModule estimated = DdlFactory.eINSTANCE.createDataDescriptionModule();
            final Call estimatedCorrelation = correlation(x0, o, -0.4);
            estimated.getConstraints().add(estimatedCorrelation);
            final List<DataDescriptionModule> modules = List.of(estimated, module);
            final CorrelationCompiler withImports = new CorrelationCompiler(new EAnnotationHelper(), modules);
            final List<EStructuralFeature> searchFeatures = searchClass.getEAllStructuralFeatures();
            final List<EStructuralFeature> objectiveFeatures = objectiveClass.getEAllStructuralFeatures();

            // when
            final List<Correlation> correlations = withImports.compile(searchFeatures, objectiveFeatures)
                                                              .all();

            // then the declaring module is read once, the imported one after it
            final List<Double> coefficients = correlations.stream()
                                                          .map(Correlation::coefficient)
                                                          .toList();
            final List<Double> expectedCoefficients = List.of(0.9, -0.4);
            final int secondNumber = correlations.get(1).number();
            Assertions.assertEquals(expectedCoefficients, coefficients);
            Assertions.assertEquals(2, secondNumber);
        }

        @Test
        public void aRangedCorrelationHasARangePerFeature() {
            // given
            declareRangedCorrelation(x0, 1.0, 4.0, x1, -5.12, -3.0, 0.9);

            // when
            final Correlation correlation = compile().all().getFirst();

            // then
            final CorrelationRange expectedFirstRange = new CorrelationRange(1.0, 4.0);
            final CorrelationRange expectedSecondRange = new CorrelationRange(-5.12, -3.0);
            final CorrelationRange firstRange = correlation.firstRange();
            final CorrelationRange secondRange = correlation.secondRange();
            final boolean appliesWithinBothRanges = correlation.appliesTo(2.0, -4.0);
            final boolean appliesOutsideTheFirstRange = correlation.appliesTo(0.5, -4.0);
            final boolean appliesOutsideTheSecondRange = correlation.appliesTo(2.0, 0.0);

            Assertions.assertEquals(expectedFirstRange, firstRange);
            Assertions.assertEquals(expectedSecondRange, secondRange);
            Assertions.assertTrue(appliesWithinBothRanges);
            Assertions.assertFalse(appliesOutsideTheFirstRange);
            Assertions.assertFalse(appliesOutsideTheSecondRange);
        }

        @Test
        public void correlationsAreNumberedInTheOrderOfTheDdlWithTheirKind() {
            // given
            declareCorrelation(x0, x1, 0.9);
            declare("constraint", x0, x1);
            declareCorrelation(x0, o, -0.5);
            declareCorrelation(o, n, 0.2);

            // when
            final List<Correlation> correlations = compile().all();

            // then
            final int size = correlations.size();
            final Correlation first = correlations.getFirst();
            final int firstNumber = first.number();
            final EStructuralFeature firstFeature = first.first();
            final EStructuralFeature secondFeature = first.second();
            final double coefficient = first.coefficient();
            final boolean isRanged = first.isRanged();
            final EStructuralFeature x0Feature = searchClass.getEStructuralFeature("x0");
            final EStructuralFeature x1Feature = searchClass.getEStructuralFeature("x1");
            final List<CorrelationKind> kinds = correlations.stream()
                                                            .map(Correlation::kind)
                                                            .toList();
            final List<CorrelationKind> expectedKinds = List.of(CorrelationKind.LINEAR, CorrelationKind.RANK,
                                                                CorrelationKind.NOMINAL);

            Assertions.assertEquals(3, size);
            Assertions.assertEquals(1, firstNumber);
            Assertions.assertEquals(x0Feature, firstFeature);
            Assertions.assertEquals(x1Feature, secondFeature);
            Assertions.assertEquals(0.9, coefficient);
            Assertions.assertFalse(isRanged);
            Assertions.assertEquals(expectedKinds, kinds);
        }

        @Test
        public void withoutImportsOnlyTheDeclaringModulesCount() {
            // given
            final DataDescriptionModule estimated = DdlFactory.eINSTANCE.createDataDescriptionModule();
            final Call estimatedCorrelation = correlation(x0, o, -0.4);
            estimated.getConstraints().add(estimatedCorrelation);

            // when
            final List<Correlation> correlations = compile().all();

            // then
            final boolean isEmpty = correlations.isEmpty();
            Assertions.assertTrue(isEmpty);
        }
    }

    @Nested
    @DisplayName("given an invalid correlation")
    class InvalidCorrelations {
        @Test
        public void aCoefficientOutsideTheUnitIntervalIsRejected() {
            // given
            declareCorrelation(x0, x1, 1.5);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aCorrelationWithAnObjectiveIsRejected() {
            // given
            declareCorrelation(x0, y, 0.5);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aFeatureCannotBeCorrelatedWithItself() {
            // given
            declareCorrelation(x0, x0, 0.5);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aMissingParameterIsRejected() {
            // given
            declare("correlation", x0, x1);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void anEmptyRangeIsRejected() {
            // given
            declareRangedCorrelation(x0, 4.0, 1.0, x1, 0.0, 1.0, 0.9);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }
    }

    @Nested
    @DisplayName("given building blocks of the DDL")
    class DeclaredBuildingBlocks {
        @Test
        public void aBuildingBlockHasItsFeaturesInTheOrderOfTheDdl() {
            // given
            declareBuildingBlock(x1, o, x0);

            // when
            final Correlations declared = compile();

            // then
            final List<Correlation> correlations = declared.all();
            final List<Correlation> expectedCorrelations = List.of();
            final boolean isEmpty = declared.isEmpty();
            final BuildingBlock block = declared.buildingBlocks().getFirst();
            final int number = block.number();
            final EStructuralFeature x1Feature = searchClass.getEStructuralFeature("x1");
            final EStructuralFeature oFeature = searchClass.getEStructuralFeature("o");
            final EStructuralFeature x0Feature = searchClass.getEStructuralFeature("x0");
            final List<EStructuralFeature> expectedFeatures = List.of(x1Feature, oFeature, x0Feature);
            final List<EStructuralFeature> features = block.features();

            Assertions.assertEquals(expectedCorrelations, correlations);
            Assertions.assertFalse(isEmpty);
            Assertions.assertEquals(1, number);
            Assertions.assertEquals(expectedFeatures, features);
        }

        @Test
        public void buildingBlocksMayOverlap() {
            // given
            declareBuildingBlock(x0, x1);
            declareBuildingBlock(x1, o);

            // when
            final List<BuildingBlock> blocks = compile().buildingBlocks();

            // then
            final int size = blocks.size();
            Assertions.assertEquals(2, size);
        }

        @Test
        public void correlationsAndBuildingBlocksKeepTheOrderOfTheDdlAndAreNumberedSeparately() {
            // given
            declareBuildingBlock(x0, x1);
            declareCorrelation(x0, o, 0.5);
            declareBuildingBlock(x1, o, n);

            // when
            final List<LinkageGroup> groups = compile().linkageGroups();

            // then
            final int size = groups.size();
            final int firstNumber = ((BuildingBlock) groups.get(0)).number();
            final int secondNumber = ((Correlation) groups.get(1)).number();
            final int thirdNumber = ((BuildingBlock) groups.get(2)).number();
            Assertions.assertEquals(3, size);
            Assertions.assertEquals(1, firstNumber);
            Assertions.assertEquals(1, secondNumber);
            Assertions.assertEquals(2, thirdNumber);
        }
    }

    @Nested
    @DisplayName("given an invalid building block")
    class InvalidBuildingBlocks {
        @Test
        public void aBuildingBlockWhoseParameterIsNoArrayIsRejected() {
            // given
            declare("building-block", x0, x1);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aBuildingBlockWithAFeatureTwiceIsRejected() {
            // given
            declareBuildingBlock(x0, x1, x0);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aBuildingBlockWithAnObjectiveIsRejected() {
            // given
            declareBuildingBlock(x0, y);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aBuildingBlockWithANumberIsRejected() {
            // given
            final ArrayExpression array = array(x0, x1);
            final RealLiteral one = number(1.0);
            array.getValues().add(one);
            final Call call = call("building-block", array);
            declare(call);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }

        @Test
        public void aBuildingBlockWithOneFeatureIsRejected() {
            // given
            declareBuildingBlock(x0);

            // when
            final Executable compilation = CorrelationCompilerTest.this::compile;

            // then
            Assertions.assertThrows(IllegalArgumentException.class, compilation);
        }
    }
}
