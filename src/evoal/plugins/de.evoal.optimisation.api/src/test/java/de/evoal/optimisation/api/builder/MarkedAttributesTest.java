package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;

import de.evoal.optimisation.MarkedTypes;
import de.evoal.optimisation.api.models.AttributeNames;

/**
 * The random builder on string attributes marked with {@code @AttributeName}: the values the
 *   {@link ValueDrawer} draws, the problems the {@link ModelTypes} report and the default weights
 *   of the classes, on the terms of {@code de/evoal/optimisation/test/imported/types.dl}
 *   ({@code 'test-variable'} with the marked {@code 'input'}, {@code 'test-constant'},
 *   {@code 'test-atom'} with the marked {@code signal} and a threshold, and {@code 'test-plus'}).
 */
public class MarkedAttributesTest {
    private static final int DRAWS = 300;

    /**
     * The number of models of the statistical tests.
     */
    private static final int MODELS = 400;

    private static final String PLUS = MarkedTypes.TYPES + "test-plus";

    private static final String VARIABLE = MarkedTypes.TYPES + "test-variable";

    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    private final MarkedTypes types = new MarkedTypes();

    private final EAttribute input = types.attributeOf("test-variable", "input");

    private final ModelTypeSource source = new ModelTypeSource() {
        @Override
        public List<EClass> concreteSubtypesOf(final EClass type) {
            return types.concreteSubtypesOf(type);
        }

        @Override
        public boolean isOptional(final EStructuralFeature feature) {
            return DynamicEClassProvider.isOptional(feature);
        }
    };

    private final EClass term = types.classOf("test-term");

    /**
     * Within +-4 standard deviations of the binomial expectation, as in {@link ModelBuilderTest}.
     */
    private static void assertBinomial(final long observed, final long trials, final double p, final String what) {
        final double expected = trials * p;
        final double sigma = Math.sqrt(trials * p * (1.0 - p));
        final double deviation = Math.abs(observed - expected);

        Assertions.assertTrue(deviation <= 4.0 * sigma,
                              what + ": observed " + observed + " of " + trials + ", expected " + expected + " +- "
                              + 4.0 * sigma);
    }

    /**
     * @return The drawer with the names of the problem whose inputs have the given names.
     */
    private ValueDrawer drawerWith(final String... names) {
        final EClass inputs = MarkedTypes.inputsNamed(names);
        final AttributeNames attributeNames = types.namesOfInputs(inputs);

        return new ValueDrawer(boundaries, attributeNames);
    }

    /**
     * @return The roots of models of terms built with grow and the depth limit 0, i.e. one leaf
     *   each.
     */
    private List<EObject> leaves(final ValueDrawer values, final SubtypeWeights weights, final long seed) {
        final ModelTypes tables = new ModelTypes(source, values, List.of(term));
        final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(0), BuildSettings.NO_SIZE_LIMIT, null,
                                                         weights);
        final ModelBuilder builder = new ModelBuilder(tables, values, settings, random(seed));
        final List<EObject> models = new ArrayList<>();
        for(int i = 0; i < MODELS; i++) {
            models.add(builder.build(term, i));
        }

        return models;
    }

    private static RandomGenerator random(final long seed) {
        return RandomService.withSeed(seed)
                            .random("de.evoal.optimisation.test.names");
    }

    private static long variablesIn(final List<EObject> models) {
        return models.stream()
                     .map(EObject::eClass)
                     .map(DynamicEClassProvider::dlTypeOf)
                     .filter(VARIABLE::equals)
                     .count();
    }

    @Nested
    @DisplayName("given a problem with the inputs x0, x1 and x2")
    class ThreeNames {
        private final ValueDrawer values = drawerWith("x0", "x1", "x2");

        @Test
        public void aClassWithAFurtherAttributeOrWithoutMarkingHasTheDefaultWeightOne() {
            // given
            final ModelTypes tables = new ModelTypes(source, values, List.of(term));

            // then
            Assertions.assertEquals(3.0, tables.defaultWeightOf(types.classOf("test-variable")));
            Assertions.assertEquals(1.0, tables.defaultWeightOf(types.classOf("test-atom")));
            Assertions.assertEquals(1.0, tables.defaultWeightOf(types.classOf("test-constant")));
            Assertions.assertEquals(1.0, tables.defaultWeightOf(types.classOf("test-plus")));
        }

        @Test
        public void allNamesAreDrawnAndNothingElse() {
            // given
            final RandomGenerator random = random(1);

            // when
            final Set<Object> drawn = new HashSet<>();
            for(int i = 0; i < DRAWS; i++) {
                drawn.add(values.draw(input, random));
            }

            // then
            Assertions.assertEquals(Set.of("x0", "x1", "x2"), drawn);
            Assertions.assertEquals(Optional.empty(), values.problemOf(input));
        }

        @Test
        public void aNamedWeightOverridesTheDefaultWeight() {
            // given
            final SubtypeWeights weights = SubtypeWeights.of(List.of(VARIABLE), List.of(1.0));

            // when
            final List<EObject> models = leaves(values, weights, 3);

            // then: the variable, the constant and the atom have the weight 1
            assertBinomial(variablesIn(models), MODELS, 1.0 / 3.0, "variables");
        }

        @Test
        public void anotherNameIsDrawn() {
            // given
            final RandomGenerator random = random(2);

            // when
            final Set<Object> drawn = new HashSet<>();
            for(int i = 0; i < DRAWS; i++) {
                drawn.add(values.drawOther(input, "x1", random));
            }

            // then
            Assertions.assertEquals(Set.of("x0", "x2"), drawn);
        }

        @Test
        public void anUnmarkedStringStaysUndrawable() {
            // given
            final EAttribute label = types.attributeOf("test-label", "label");

            // when
            final Optional<String> problem = values.problemOf(label);

            // then
            Assertions.assertEquals(Optional.of("'label' has the type EString, for which no random value can be drawn"),
                                    problem);
        }

        @Test
        public void theVariableIsDrawnOncePerName() {
            // when
            final List<EObject> models = leaves(values, SubtypeWeights.NONE, 4);

            // then: the variable has the weight 3, the constant and the atom 1
            assertBinomial(variablesIn(models), MODELS, 3.0 / 5.0, "variables");
        }
    }

    @Nested
    @DisplayName("given a problem with the single input x0")
    class SingleName {
        private final ValueDrawer values = drawerWith("x0");

        @Test
        public void anotherNameKeepsTheSingleName() {
            // given
            final RandomGenerator random = random(5);
            final RandomGenerator untouched = random(5);

            // when
            final Object drawn = values.drawOther(input, "x0", random);

            // then
            Assertions.assertEquals("x0", drawn);
            Assertions.assertEquals(untouched.nextLong(), random.nextLong());
        }

        @Test
        public void theBuilderDrawsTheClassesUniformlyAsWithoutMarking() {
            // given
            final List<EClass> leaves = types.concreteSubtypesOf(term)
                                             .stream()
                                             .filter(eClass -> !PLUS.equals(DynamicEClassProvider.dlTypeOf(eClass)))
                                             .toList();

            // when
            final List<EObject> models = leaves(values, SubtypeWeights.NONE, 6);

            // then: one nextInt per class, one nextDouble per real attribute, none for the name
            final RandomGenerator expected = random(6);
            for(final EObject model : models) {
                final EClass eClass = leaves.get(expected.nextInt(leaves.size()));
                Assertions.assertEquals(eClass, model.eClass());
                for(final EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
                    final Object value = model.eGet(feature);
                    if(value instanceof Double real) {
                        final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
                        final double ratio = expected.nextDouble();
                        final double drawn = ratio * bounds.upper().doubleValue()
                                             + (1.0 - ratio) * bounds.lower().doubleValue();
                        Assertions.assertEquals(drawn, real);
                    } else {
                        Assertions.assertEquals("x0", value);
                    }
                }
            }
        }

        @Test
        public void theDefaultWeightOfTheVariableIsOne() {
            // given
            final ModelTypes tables = new ModelTypes(source, values, List.of(term));

            // then
            Assertions.assertEquals(1.0, tables.defaultWeightOf(types.classOf("test-variable")));
            Assertions.assertTrue(tables.haveUnitDefaultWeights(tables.classes()));
        }

        @Test
        public void theNameIsDrawnWithoutRandomNumber() {
            // given
            final RandomGenerator random = random(7);
            final RandomGenerator untouched = random(7);

            // when
            final Object drawn = values.draw(input, random);

            // then
            Assertions.assertEquals("x0", drawn);
            Assertions.assertEquals(untouched.nextLong(), random.nextLong());
        }
    }

    @Nested
    @DisplayName("given marked attributes without names")
    class WithoutNames {
        @Test
        public void aDrawerWithoutNamesTreatsAMarkedStringAsString() {
            // given
            final ValueDrawer values = new ValueDrawer(boundaries);

            // when
            final Optional<String> problem = values.problemOf(input);

            // then
            Assertions.assertEquals(Optional.of("'input' has the type EString, for which no random value can be drawn"),
                                    problem);
        }

        @Test
        public void aMarkingOnAnIntegerIsReportedWithItsClass() {
            // given
            final ValueDrawer values = drawerWith("x0", "x1");
            final EClass index = types.classOf("test-marked-index");

            // when
            final List<String> problems = new ModelTypes(source, values, List.of(index)).problems();

            // then
            final String expected = "'test-marked-index.index' names attributes of 'inputs' of the problem data, but "
                                    + "has the type EInt instead of string";
            Assertions.assertEquals(List.of(expected), problems);
        }

        @Test
        public void aProblemWithoutDataStopsTheModelsWithAttributeTypeAndProblem() {
            // given
            final AttributeNames names = types.namesOf(MarkedTypes.problem(null));
            final ValueDrawer values = new ValueDrawer(boundaries, names);

            // when
            final List<String> problems = new ModelTypes(source, values, List.of(term)).problems();

            // then
            final String reason = " names attributes of 'inputs' of the problem data, but problem 'regression' gives "
                                  + "no data ('given')";
            Assertions.assertEquals(Set.of("'test-variable.input'" + reason, "'test-atom.signal'" + reason),
                                    Set.copyOf(problems));
            Assertions.assertEquals(2, problems.size());
        }
    }
}
