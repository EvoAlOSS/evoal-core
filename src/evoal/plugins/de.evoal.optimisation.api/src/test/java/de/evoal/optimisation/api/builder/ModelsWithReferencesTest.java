package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.ReferenceTypes;
import de.evoal.optimisation.ReferenceTypes.Route;
import de.evoal.optimisation.api.builder.AttributeSlots.Slot;

/**
 * The builder, the slots, the default weights and the hash of models that refer to data of the problem
 *   ({@code @OneOf}), for DL types and for the classes of an Ecore metamodel.
 */
public class ModelsWithReferencesTest {
    private static final int MODELS = 400;

    private final EAttribute load = ReferenceTypes.realData("load", 100.0, 200.0);

    private final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);

    private static List<EObject> build(final ReferenceTypes types, final ValueDrawer values, final String root,
                                       final TreeMethod method, final Double optionalProbability, final long seed) {
        final ModelTypes tables = types.tables(values, root);
        Assertions.assertEquals(List.of(), tables.problems());
        final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, optionalProbability);
        final RandomGenerator random = ReferenceTypes.random(seed);
        final ModelBuilder builder = new ModelBuilder(tables, values, settings, random);
        final EClass rootClass = types.classOf(root);
        final List<EObject> models = new ArrayList<>();
        for(int i = 0; i < MODELS; i++) {
            models.add(builder.build(rootClass, i));
        }

        return models;
    }

    private static double[] boundsOf(final Object data) {
        final String name = ((EStructuralFeature) data).getName();

        return "speed".equals(name) ? new double[] {0.0, 30.0} : new double[] {100.0, 200.0};
    }

    private Problem problem(final ReferenceTypes types) {
        return types.problem(List.of(speed, load), null);
    }

    @Nested
    @DisplayName("given formulas about two signals")
    class Formulas {
        @ParameterizedTest
        @EnumSource
        public void everyThresholdKeepsTheBoundariesOfItsSignal(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = types.values(problem(types));

            // when
            final List<EObject> models = build(types, values, "Formula", new TreeMethod.Grow(5), null, 1);

            // then
            final Set<Object> signals = new HashSet<>();
            int thresholds = 0;
            for(final EObject model : models) {
                for(final EObject object : ModelTrees.objects(model)) {
                    if(object.eClass().getEStructuralFeature("signal") == null) {
                        continue;
                    }
                    final Object signal = ReferenceTypes.get(object, "signal");
                    signals.add(signal);
                    if(object.eClass().getEStructuralFeature("threshold") != null) {
                        final double threshold = (Double) ReferenceTypes.get(object, "threshold");
                        final double[] bounds = boundsOf(signal);
                        Assertions.assertTrue(bounds[0] <= threshold && threshold <= bounds[1],
                                              signal + ": " + threshold);
                        ++thresholds;
                    }
                }
            }
            Assertions.assertEquals(Set.of(speed, load), signals);
            Assertions.assertTrue(thresholds > 0);
        }

        @ParameterizedTest
        @EnumSource
        public void everyElementOfAnArrayKeepsThem(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = types.values(problem(types));

            // when
            final List<EObject> models = build(types, values, "Levels", new TreeMethod.Grow(1), null, 2);

            // then
            for(final EObject model : models) {
                final double[] bounds = boundsOf(ReferenceTypes.get(model, "signal"));
                final List<?> levels = (List<?>) ReferenceTypes.get(model, "levels");
                Assertions.assertFalse(levels.isEmpty());
                for(final Object level : levels) {
                    final int number = (Integer) level;
                    Assertions.assertTrue(bounds[0] <= number && number <= bounds[1], "level " + number);
                }
            }
        }

        @ParameterizedTest
        @EnumSource
        public void theDataIsDrawnBeforeTheNumber(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = types.values(problem(types));
            final List<EAttribute> data = List.of(speed, load);

            // when
            final List<EObject> models = build(types, values, "Comparison", new TreeMethod.Grow(1), null, 3);

            // then: Weighted is a subtype, so a model also draws its class
            final RandomGenerator expected = ReferenceTypes.random(3);
            final List<EClass> classes = types.tables(values, "Comparison")
                                              .concreteSubtypesOf(types.classOf("Comparison"));
            for(final EObject model : models) {
                final int index = expected.nextInt(classes.size());
                final EClass eClass = classes.get(index);
                Assertions.assertSame(eClass, model.eClass());
                final EAttribute signal = data.get(expected.nextInt(2));
                final double ratio = expected.nextDouble();
                final double[] bounds = boundsOf(signal);
                Assertions.assertSame(signal, ReferenceTypes.get(model, "signal"));
                Assertions.assertEquals(ratio * bounds[1] + (1.0 - ratio) * bounds[0],
                                        ReferenceTypes.get(model, "threshold"));
                if("Weighted".equals(eClass.getName())) {
                    expected.nextDouble();
                }
            }
        }

        @ParameterizedTest
        @EnumSource
        public void theSlotsHaveTheReferenceFirst(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = types.values(problem(types));
            final EObject comparison = types.create("Comparison", "signal", speed, "threshold", 2.5);
            final EObject not = types.create("Not", "inner", comparison);

            // when
            final List<Slot> slots = AttributeSlots.of(not, types.tables(values, "Formula")::isOptional);

            // then
            final List<String> names = slots.stream()
                                            .map(Slot::attribute)
                                            .map(EStructuralFeature::getName)
                                            .toList();
            Assertions.assertEquals(List.of("signal", "threshold"), names);
            Assertions.assertSame(speed, slots.getFirst().get());
            slots.getFirst()
                 .set(load);
            Assertions.assertSame(load, ReferenceTypes.get(comparison, "signal"));
        }

        @ParameterizedTest
        @EnumSource
        public void aClassWhoseOnlyValueIsAReferenceCountsOncePerData(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = types.values(problem(types));

            // when
            final ModelTypes tables = types.tables(values, "Formula");

            // then
            final EClass variable = types.classOf("Variable");
            final EClass comparison = types.classOf("Comparison");
            final EClass not = types.classOf("Not");
            Assertions.assertEquals(2.0, tables.defaultWeightOf(variable));
            Assertions.assertEquals(1.0, tables.defaultWeightOf(comparison));
            Assertions.assertEquals(1.0, tables.defaultWeightOf(not));
        }
    }

    @Nested
    @DisplayName("given two comparisons of the same threshold")
    class Comparisons {
        @ParameterizedTest
        @EnumSource
        public void onlyTheSameSignalMakesThemDuplicates(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EObject first = types.create("Comparison", "signal", speed, "threshold", 2.5);
            final EObject same = types.create("Comparison", "signal", speed, "threshold", 2.5);
            final EObject other = types.create("Comparison", "signal", load, "threshold", 2.5);

            // then
            final int hashOfFirst = ModelTrees.hash(first);
            final int hashOfSame = ModelTrees.hash(same);
            final int hashOfOther = ModelTrees.hash(other);
            Assertions.assertTrue(EcoreUtil.equals(first, same));
            Assertions.assertEquals(hashOfFirst, hashOfSame);
            Assertions.assertFalse(EcoreUtil.equals(first, other));
            Assertions.assertNotEquals(hashOfFirst, hashOfOther);
        }

        @ParameterizedTest
        @EnumSource
        public void aCopyRefersToTheSameData(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EObject comparison = types.create("Comparison", "signal", speed, "threshold", 2.5);

            // when
            final EObject copy = EcoreUtil.copy(comparison);

            // then
            Assertions.assertSame(speed, ReferenceTypes.get(copy, "signal"));
            Assertions.assertEquals(1, ModelTrees.size(copy));
        }
    }

    @Nested
    @DisplayName("given an optional reference")
    class OptionalReference {
        @ParameterizedTest
        @EnumSource
        public void itStaysWithoutValueOrGetsData(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ValueDrawer values = types.values(problem(types));

            // when
            final List<EObject> models = build(types, values, "Choice", new TreeMethod.Grow(1), 0.5, 4);

            // then
            final Set<Object> signals = new HashSet<>();
            for(final EObject model : models) {
                final EStructuralFeature feature = model.eClass()
                                                        .getEStructuralFeature("signal");
                final int slots = AttributeSlots.of(model, types.tables(values, "Choice")::isOptional)
                                                .size();
                Assertions.assertEquals(model.eIsSet(feature) ? 1 : 0, slots);
                signals.add(model.eIsSet(feature) ? model.eGet(feature) : "none");
            }
            Assertions.assertEquals(Set.of("none", speed, load), signals);
        }
    }
}
