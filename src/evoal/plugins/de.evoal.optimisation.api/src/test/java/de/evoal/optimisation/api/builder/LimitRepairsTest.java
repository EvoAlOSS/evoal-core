package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.optimisation.FormulaTypes;

/**
 * The tree measures ({@link ModelTrees}), the attribute slots ({@link AttributeSlots}), the
 *   minimal trees ({@link ModelBuilder#buildMinimal}) and the minimal-subtree repair
 *   ({@link LimitRepairs}) on the policy types of the 2048 example, on recursive expressions and, for
 *   the nesting limits, on formulas with temporal operators.
 */
public class LimitRepairsTest {
    private static final int MODELS = 200;

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    private final ModelTypeSource source = new ModelTypeSource() {
        @Override
        public List<EClass> concreteSubtypesOf(final EClass type) {
            return provider.concreteSubclassesOf(type);
        }

        @Override
        public boolean isOptional(final EStructuralFeature feature) {
            return DynamicEClassProvider.isOptional(feature);
        }
    };

    private final ValueDrawer values = new ValueDrawer(new FeatureBoundaries());

    private static List<String> classNamesDownToDepthOne(final EObject model) {
        return ModelTrees.objects(model)
                         .stream()
                         .filter(object -> ModelTrees.depthOf(object, model) <= 1)
                         .map(object -> object.eClass().getName())
                         .toList();
    }

    private ModelBuilder minimalBuilder(final ModelTypes types, final long seed) {
        final RandomGenerator random = randomness(seed);

        return ModelBuilder.minimal(types, values, random);
    }

    private List<EObject> models(final ModelTypes types, final EClass root, final TreeMethod method,
                                 final Double optionalProbability, final long seed) {
        final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, optionalProbability);
        final RandomGenerator random = randomness(seed);
        final ModelBuilder builder = new ModelBuilder(types, values, settings, random);
        final List<EObject> models = new ArrayList<>();
        for(int i = 0; i < MODELS; i++) {
            final EObject model = builder.build(root, i);
            models.add(model);
        }

        return models;
    }

    private static RandomGenerator randomness(final long seed) {
        final RandomService service = RandomService.withSeed(seed);

        return service.random("de.evoal.optimisation.test.repairs");
    }

    private static ClassDefinition typeOf(final DefinitionModule module, final String name) {
        return module.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow(() -> new AssertionError("The module has no type '" + name + "'."));
    }

    @Nested
    @DisplayName("given the policy types of the 2048 example")
    class PolicyTypes {
        private EClass policy;

        private ModelTypes types;

        @Test
        public void aMinimalTreeHasTheMinimalSize() {
            // given
            final ModelBuilder minimal = minimalBuilder(types, 3);

            // when
            final List<Integer> sizes = new ArrayList<>();
            for(int i = 0; i < 20; ++i) {
                final EObject tree = minimal.buildMinimal(policy, 0, 5);
                final int size = ModelTrees.size(tree);
                sizes.add(size);
            }

            // then
            for(final int size : sizes) {
                Assertions.assertEquals(7, size);
            }
        }

        private EObject firstGrownModel(final long seed) {
            final List<EObject> models = models(types, policy, new TreeMethod.Grow(5), null, seed);

            return models.getFirst();
        }

        @BeforeEach
        public void loadTypes() {
            final DefinitionModule module =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/policy.dl");
            final ClassDefinition definition = typeOf(module, "policy");
            policy = provider.toEClass(definition);
            final List<EClass> roots = List.of(policy);
            types = new ModelTypes(source, values, roots);
        }

        @Test
        public void sizeAndHeightCountTheObjectsAndTheDeepestOne() {
            // given
            final EObject model = firstGrownModel(1);

            // when
            final List<EObject> objects = ModelTrees.objects(model);
            final int size = ModelTrees.size(model);
            final int height = ModelTrees.height(model);
            final int deepest = objects.stream()
                                       .mapToInt(object -> ModelTrees.depthOf(object, model))
                                       .max()
                                       .orElseThrow();
            final EObject secondObject = objects.get(1);
            final EClassifier typeOfPlace = ModelTrees.typeOfPlace(secondObject);

            // then
            final EStructuralFeature entries = policy.getEStructuralFeature("entries");
            final EClassifier entryType = entries.getEType();
            final EObject firstObject = objects.getFirst();
            final int numberOfObjects = objects.size();
            Assertions.assertSame(model, firstObject);
            Assertions.assertEquals(numberOfObjects, size);
            Assertions.assertEquals(5, height);
            Assertions.assertEquals(deepest, height);
            Assertions.assertEquals(entryType, typeOfPlace);
        }

        @Test
        public void theDepthRepairFailsIfTheRootCannotFit() {
            // given
            final EObject model = firstGrownModel(10);
            final ModelBuilder minimal = minimalBuilder(types, 11);

            // when
            final boolean repaired = LimitRepairs.repairDepth(model, 4, types, minimal);

            // then
            Assertions.assertFalse(repaired);
        }

        @Test
        public void theSizeRepairFailsBelowTheMinimalSize() {
            // given
            final EObject model = firstGrownModel(8);
            final ModelBuilder minimal = minimalBuilder(types, 9);

            // when
            final boolean repaired = LimitRepairs.repairSize(model, 6, types, minimal);

            // then
            Assertions.assertFalse(repaired);
        }

        @Test
        public void theSizeRepairKeepsTheLimitAndTheMultiplicities() {
            // given
            final List<EObject> models = models(types, policy, new TreeMethod.Full(5), null, 4);
            final ModelBuilder minimal = minimalBuilder(types, 5);
            final EStructuralFeature entries = policy.getEStructuralFeature("entries");

            boolean repairedOne = false;
            for(final EObject model : models) {
                final boolean wasTooLarge = ModelTrees.size(model) > 12;
                final EObject before = EcoreUtil.copy(model);

                // when
                final boolean repaired = LimitRepairs.repairSize(model, 12, types, minimal);

                // then
                final int size = ModelTrees.size(model);
                final List<?> entriesOfModel = (List<?>) model.eGet(entries);
                final boolean withoutEntries = entriesOfModel.isEmpty();
                Assertions.assertTrue(repaired);
                Assertions.assertTrue(size <= 12, "size " + size);
                Assertions.assertFalse(withoutEntries);
                if(!wasTooLarge) {
                    final boolean unchanged = EcoreUtil.equals(before, model);
                    Assertions.assertTrue(unchanged, "a model within the limit stays unchanged");
                }
                repairedOne |= wasTooLarge;
            }
            Assertions.assertTrue(repairedOne);
        }

        @Test
        public void theSizeRepairSavesNoMoreThanNeededIfOneChangeSuffices() {
            // given
            // a model one object above the limit
            final List<EObject> models = models(types, policy, new TreeMethod.Grow(5), null, 6);
            final EObject model = models.stream()
                                        .filter(candidate -> ModelTrees.size(candidate) > 14)
                                        .findFirst()
                                        .orElseThrow();
            final int limit = ModelTrees.size(model) - 1;
            final ModelBuilder minimal = minimalBuilder(types, 7);

            // when
            final boolean repaired = LimitRepairs.repairSize(model, limit, types, minimal);

            // then
            // one change suffices, and the smallest one is applied. A model of more than 14 objects has a second
            // entry (6 objects or more), so at most 6 objects are removed.
            final int size = ModelTrees.size(model);
            Assertions.assertTrue(repaired);
            Assertions.assertTrue(size >= limit - 5, "size " + size);
        }

        @Test
        public void theSlotsFollowThePreOrderAndTheAttributes() {
            // given
            final EObject model = firstGrownModel(2);

            // when
            final List<AttributeSlots.Slot> slots = AttributeSlots.of(model, types::isOptional);

            // then
            // every attribute of the policy types is single-valued and required
            final int attributes = ModelTrees.objects(model)
                                             .stream()
                                             .mapToInt(object -> object.eClass().getEAllAttributes().size())
                                             .sum();
            final AttributeSlots.Slot firstSlot = slots.getFirst();
            final EObject firstObject = firstSlot.object();
            final String firstAttribute = firstSlot.attribute().getName();
            final int numberOfSlots = slots.size();
            Assertions.assertEquals(attributes, numberOfSlots);
            Assertions.assertSame(model, firstObject);
            Assertions.assertEquals("action", firstAttribute);

            final List<EObject> order = ModelTrees.objects(model);
            for(int i = 1; i < slots.size(); ++i) {
                final EObject previous = slots.get(i - 1).object();
                final EObject current = slots.get(i).object();
                final int previousIndex = order.indexOf(previous);
                final int currentIndex = order.indexOf(current);
                Assertions.assertTrue(previousIndex <= currentIndex);
            }

            firstSlot.set(3);
            final EStructuralFeature action = policy.getEStructuralFeature("action");
            final Object actionValue = model.eGet(action);
            Assertions.assertEquals(3, actionValue);
        }
    }

    @Nested
    @DisplayName("given recursive expressions")
    class Expressions {
        private EClass expression;

        private ModelTypes types;

        @BeforeEach
        public void loadTypes() {
            final DefinitionModule negation =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/negation.dl");
            final ClassDefinition definition = typeOf(negation, "negation");
            final ClassDefinition superType = definition.getSuperType();
            expression = provider.toEClass(superType);
            final List<EClass> roots = List.of(expression);
            types = new ModelTypes(source, values, roots);
        }

        @Test
        public void theDepthRepairKeepsTheLimitAndTheObjectsAboveIt() {
            // given
            final List<EObject> models = models(types, expression, new TreeMethod.Full(7), 0.5, 12);

            for(final EObject model : models) {
                final ModelBuilder minimal = minimalBuilder(types, 13);
                final EObject before = EcoreUtil.copy(model);

                // when
                final boolean repaired = LimitRepairs.repairDepth(model, 3, types, minimal);

                // then
                final int height = ModelTrees.height(model);
                Assertions.assertTrue(repaired);
                Assertions.assertTrue(height <= 3, "height " + height);

                // the root and the objects down to depth 2 keep their classes
                final List<String> kept = classNamesDownToDepthOne(before);
                final List<String> after = classNamesDownToDepthOne(model);
                Assertions.assertEquals(kept, after);
            }
        }

        @Test
        public void theRepairsAreDeterministicForASeed() {
            // given
            final List<EObject> first = models(types, expression, new TreeMethod.Full(6), 0.5, 14);
            final List<EObject> second = models(types, expression, new TreeMethod.Full(6), 0.5, 14);
            final ModelBuilder firstMinimal = minimalBuilder(types, 15);
            final ModelBuilder secondMinimal = minimalBuilder(types, 15);

            for(int i = 0; i < MODELS; ++i) {
                final EObject firstModel = first.get(i);
                final EObject secondModel = second.get(i);

                // when
                LimitRepairs.repairDepth(firstModel, 2, types, firstMinimal);
                LimitRepairs.repairDepth(secondModel, 2, types, secondMinimal);
                LimitRepairs.repairSize(firstModel, 4, types, firstMinimal);
                LimitRepairs.repairSize(secondModel, 4, types, secondMinimal);

                // then
                final boolean equal = EcoreUtil.equals(firstModel, secondModel);
                final int size = ModelTrees.size(firstModel);
                Assertions.assertTrue(equal, "model " + i);
                Assertions.assertTrue(size <= 4);
            }
        }

        @Test
        public void unsetOptionalAttributesAreNoSlots() {
            // given
            final List<EObject> models = models(types, expression, new TreeMethod.Grow(4), 0.5, 16);

            for(final EObject model : models) {
                // when
                final List<AttributeSlots.Slot> slots = AttributeSlots.of(model, types::isOptional);

                // then
                for(final AttributeSlots.Slot slot : slots) {
                    final EStructuralFeature attribute = slot.attribute();
                    final boolean isOptional = types.isOptional(attribute);
                    final boolean isSet = slot.object().eIsSet(attribute);
                    final Object value = slot.get();
                    Assertions.assertTrue(!isOptional || isSet);
                    Assertions.assertNotNull(value);
                }
            }
        }
    }

    @Nested
    @DisplayName("given pieces whose smallest class is too deep for the depth limit")
    class Pieces {
        private EClass holder;

        private ModelTypes types;

        private EClass classOf(final EClass type, final String name) {
            return types.concreteSubtypesOf(type)
                        .stream()
                        .filter(candidate -> name.equals(candidate.getName()))
                        .findFirst()
                        .orElseThrow();
        }

        /**
         * @return A holder of a chain, a model of depth 3.
         */
        private EObject holderOfAChain() {
            final EReference part = partOf(holder);
            final EClass piece = part.getEReferenceType();
            final EClass chain = classOf(piece, "chain");
            final EReference next = (EReference) chain.getEStructuralFeature("next");
            final EClass link = next.getEReferenceType();
            final EReference end = (EReference) link.getEStructuralFeature("end");
            final EClass tip = end.getEReferenceType();

            final EObject tipObject = EcoreUtil.create(tip);
            final EObject linkObject = EcoreUtil.create(link);
            linkObject.eSet(end, tipObject);
            final EObject chainObject = EcoreUtil.create(chain);
            chainObject.eSet(next, linkObject);
            final EObject model = EcoreUtil.create(holder);
            model.eSet(part, chainObject);

            return model;
        }

        @BeforeEach
        public void loadTypes() {
            final DefinitionModule module =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/pieces.dl");
            final ClassDefinition definition = typeOf(module, "holder");
            holder = provider.toEClass(definition);
            final List<EClass> roots = List.of(holder);
            types = new ModelTypes(source, values, roots);
        }

        private static EReference partOf(final EClass holder) {
            return (EReference) holder.getEStructuralFeature("part");
        }

        @Test
        public void theDepthRepairDrawsAmongTheSmallestClassesThatFitTheDepthLimit() {
            // given
            final ModelBuilder minimal = minimalBuilder(types, 21);
            final List<String> replacements = new ArrayList<>();

            for(int i = 0; i < MODELS; ++i) {
                final EObject model = holderOfAChain();

                // when
                final boolean repaired = LimitRepairs.repairDepth(model, 2, types, minimal);

                // then
                final EReference part = partOf(holder);
                final EObject piece = (EObject) model.eGet(part);
                final String name = piece.eClass().getName();
                Assertions.assertTrue(repaired);
                replacements.add(name);
            }

            final Set<String> drawn = Set.copyOf(replacements);
            Assertions.assertEquals(Set.of("fan", "other-fan"), drawn);
        }
    }

    @Nested
    @DisplayName("given formulas with nested temporal operators")
    class NestedOperators {
        private static final Set<String> SMALLEST = Set.of("assumption", "atom", "collection");

        private final FormulaTypes formulas = new FormulaTypes();

        private final ModelTypes types = formulas.types("formula");

        @Test
        public void aRootThatCannotKeepTheLimitStaysUnchanged() {
            // given: the class of the root needs two nested operators
            final EObject always = globallyAtom();
            final EObject stabilisation = formulas.object("stabilisation", always);
            final EObject model = formulas.object("convergence", stabilisation);
            final NestingLimits limits = formulas.limits("temporal", 1);

            // when
            final boolean repaired = repair(model, limits);

            // then
            final String structure = FormulaTypes.structureOf(model);
            Assertions.assertFalse(repaired);
            Assertions.assertEquals("convergence(stabilisation(globally(atom)))", structure);
        }

        @Test
        public void anArrayLosesTheElementsThatNoTreeCanReplace() {
            // given
            final EObject always = globallyAtom();
            final EObject until = until();
            final EObject collection = formulas.object("collection", always, until);
            final EObject model = globally(collection);
            final NestingLimits limits = formulas.limits("temporal", 1);

            // when
            final boolean repaired = repair(model, limits);

            // then
            final String structure = FormulaTypes.structureOf(model);
            Assertions.assertTrue(repaired);
            Assertions.assertEquals("globally(collection)", structure);
        }

        @Test
        public void anElementThatNeedsTooManyObjectsIsReplacedAndTheOthersStay() {
            // given: one more operator is allowed, but the stabilisation needs two
            final EObject until = until();
            final EObject always = globallyAtom();
            final EObject stabilisation = formulas.object("stabilisation", always);
            final EObject collection = formulas.object("collection", until, stabilisation);
            final EObject model = globally(collection);
            final NestingLimits limits = formulas.limits("temporal", 2);

            // when
            final boolean repaired = repair(model, limits);

            // then
            final List<EObject> elements = collection.eContents();
            final int numberOfElements = elements.size();
            final EObject first = elements.getFirst();
            final EObject second = elements.getLast();
            final String nameOfSecond = second.eClass().getName();
            final int size = ModelTrees.size(second);
            Assertions.assertTrue(repaired);
            Assertions.assertEquals(2, numberOfElements);
            Assertions.assertSame(until, first);
            Assertions.assertEquals("globally", nameOfSecond);
            Assertions.assertEquals(2, size);
        }

        @Test
        public void anObjectThatNeedsACountedOneIsReplaced() {
            // given: the invariant does not count itself, but needs an operator, and none is left
            final EObject always = globallyAtom();
            final EObject invariant = formulas.object("invariant", always);
            final EObject atom = formulas.object("atom");
            final EObject kept = formulas.object("negation", atom);
            final EObject conjunction = formulas.object("conjunction", invariant, kept);
            final EObject model = globally(conjunction);
            final NestingLimits limits = formulas.limits("temporal", 1);

            // when
            final boolean repaired = repair(model, limits);

            // then
            final List<EObject> operands = conjunction.eContents();
            final EObject left = operands.getFirst();
            final EObject right = operands.getLast();
            final EObject child = model.eContents().getFirst();
            final String nameOfLeft = left.eClass().getName();
            final boolean isSmallest = SMALLEST.contains(nameOfLeft);
            final int size = ModelTrees.size(left);
            Assertions.assertTrue(repaired);
            Assertions.assertSame(conjunction, child);
            Assertions.assertTrue(isSmallest, nameOfLeft);
            Assertions.assertEquals(1, size);
            Assertions.assertSame(kept, right);
        }

        @Test
        public void anOptionalObjectThatNoTreeCanReplaceIsRemoved() {
            // given
            final EObject always = globallyAtom();
            final EObject assumption = formulas.object("assumption", always);
            final EObject model = globally(assumption);
            final NestingLimits limits = formulas.limits("temporal", 1);

            // when
            final boolean repaired = repair(model, limits);

            // then
            final String structure = FormulaTypes.structureOf(model);
            Assertions.assertTrue(repaired);
            Assertions.assertEquals("globally(assumption)", structure);
        }

        private EObject globally(final EObject operand) {
            return formulas.object("globally", operand);
        }

        private EObject globallyAtom() {
            final EObject atom = formulas.object("atom");

            return globally(atom);
        }

        private boolean repair(final EObject model, final NestingLimits limits) {
            final ValueDrawer formulaValues = formulas.values();
            final RandomGenerator random = randomness(17);
            final ModelBuilder minimal = ModelBuilder.minimal(types, formulaValues, random);

            return LimitRepairs.repairNesting(model, limits, types, minimal);
        }

        @Test
        public void theNestingRepairKeepsTheLimitsAndTheObjectsAbove() {
            // given
            final TreeMethod method = new TreeMethod.Full(6);
            final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, 0.5);
            final List<EObject> models = formulas.build("formula", settings, MODELS, 18);
            final NestingLimits limits = formulas.limits("temporal", 2, "globally", 1);
            final String temporal = formulas.name("temporal");
            final String globally = formulas.name("globally");

            int exceeded = 0;
            for(final EObject model : models) {
                final EObject before = EcoreUtil.copy(model);
                final String rootClass = model.eClass().getName();
                final boolean exceeds = FormulaTypes.nestingOf(model, temporal) > 2
                        || FormulaTypes.nestingOf(model, globally) > 1;

                // when
                final boolean repaired = repair(model, limits);

                // then
                final String rootClassAfter = model.eClass().getName();
                Assertions.assertEquals(rootClass, rootClassAfter);
                if(!exceeds) {
                    final boolean unchanged = EcoreUtil.equals(before, model);
                    Assertions.assertTrue(repaired);
                    Assertions.assertTrue(unchanged, "a model within the limits stays unchanged");
                    continue;
                }

                exceeded++;
                final int operators = FormulaTypes.nestingOf(model, temporal);
                final int always = FormulaTypes.nestingOf(model, globally);
                Assertions.assertTrue(repaired);
                Assertions.assertTrue(operators <= 2, "temporal operators " + operators);
                Assertions.assertTrue(always <= 1, "nested 'globally' " + always);
            }
            Assertions.assertTrue(exceeded > MODELS / 10, "models that exceed a limit " + exceeded);
        }

        @Test
        public void theTopmostObjectThatDoesNotFitIsReplaced() {
            // given
            final EObject innermost = globallyAtom();
            final EObject atom = formulas.object("atom");
            final EObject second = formulas.object("until", innermost, atom);
            final EObject model = globally(second);
            final NestingLimits limits = formulas.limits("temporal", 2);

            // when
            final boolean repaired = repair(model, limits);

            // then
            final EObject child = model.eContents().getFirst();
            final List<EObject> operands = second.eContents();
            final EObject left = operands.getFirst();
            final String nameOfLeft = left.eClass().getName();
            final boolean isSmallest = SMALLEST.contains(nameOfLeft);
            Assertions.assertTrue(repaired);
            Assertions.assertSame(second, child);
            Assertions.assertTrue(isSmallest, nameOfLeft);
        }

        /**
         * @return A temporal operator with two atoms.
         */
        private EObject until() {
            final EObject left = formulas.object("atom");
            final EObject right = formulas.object("atom");

            return formulas.object("until", left, right);
        }
    }
}
