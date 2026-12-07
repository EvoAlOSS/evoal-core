package de.evoal.optimisation.main.checks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.checks.Repair;
import de.evoal.optimisation.api.models.ModelCandidates;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

/**
 * {@code 'maximum-size'} and {@code 'maximum-depth'} on candidates with a policy of the 2048
 *   example.
 */
public class ModelLimitChecksTest {
    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    private ModelCandidates models;

    private EReference policy;

    private Space space;

    private final EClass spaceClass = EcoreFactory.eINSTANCE.createEClass();

    /**
     * @return 50 candidates with a policy of depth 5, built with the full method from the seed.
     */
    private List<Candidate> candidates(final long seed) {
        final TreeMethod method = new TreeMethod.Full(5);
        final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, null);
        final RandomService randomService = RandomService.withSeed(seed);
        final RandomGenerator random = randomService.random("test");
        final ModelBuilder builder = new ModelBuilder(models.types(), models.values(), settings, random);
        final EClass policyType = policy.getEReferenceType();

        final List<Candidate> candidates = new ArrayList<>();
        for(int i = 0; i < 50; ++i) {
            final TypedEObject input = space.newEObject();
            final EObject model = builder.build(policyType, i);
            input.eSet(policy, model);
            candidates.add(new Candidate(input, Lineage.NONE));
        }

        return candidates;
    }

    @BeforeEach
    public void createSearchSpace() {
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(spaceClass);
        final DefinitionModule module = LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/policy.dl");
        final ClassDefinition policyType = module.getTypes()
                                                 .stream()
                                                 .filter(type -> "policy".equals(type.getName()))
                                                 .findFirst()
                                                 .orElseThrow();
        final EClass policyClass = dynamicClasses.toEClass(policyType);

        policy = EcoreFactory.eINSTANCE.createEReference();
        policy.setName("policy");
        policy.setContainment(true);
        policy.setEType(policyClass);
        spaceClass.getEStructuralFeatures().add(policy);

        space = new Space(spaceClass);
        models = new ModelCandidates(space, new FeatureBoundaries(), dynamicClasses);
    }

    private EObject policyOf(final TypedEObject input) {
        return (EObject) input.eGet(policy);
    }

    /**
     * @return The number of objects of the policy of the candidate.
     */
    private int sizeOf(final Candidate candidate) {
        final TypedEObject input = candidate.input();
        final EObject model = policyOf(input);

        return ModelTrees.size(model);
    }

    @Nested
    @DisplayName("given policies of depth 5 built with the full method")
    class FullPolicies {
        @Test
        public void theDepthIsCountedFromTheRoot() throws InitializationException {
            // given
            final RandomService tightRandom = RandomService.withSeed(1);
            final RandomService looseRandom = RandomService.withSeed(1);
            final MaximumDepthCheck tight = new MaximumDepthCheck(CheckReaction.WARN, 1, 4, CheckReaction.WARN, models,
                                                                  tightRandom);
            final MaximumDepthCheck loose = new MaximumDepthCheck(CheckReaction.WARN, 1, 5, CheckReaction.WARN, models,
                                                                  looseRandom);
            final Candidate candidate = candidates(3).getFirst();

            // when
            final Optional<String> tightFailure = tight.test(candidate);
            final Optional<String> looseFailure = loose.test(candidate);
            final Optional<Repair> tightRepair = tight.repair();

            // then
            final String tightMessage = tightFailure.orElseThrow();
            final boolean loosePasses = looseFailure.isEmpty();
            final boolean tightHasNoRepair = tightRepair.isEmpty();

            Assertions.assertEquals("the model 'policy' has depth 5, the limit is 4", tightMessage);
            Assertions.assertTrue(loosePasses);
            Assertions.assertTrue(tightHasNoRepair);
        }

        @Test
        public void tooLargeModelsFailAndAreRepaired() throws InitializationException {
            // given
            final RandomService random = RandomService.withSeed(1);
            final MaximumSizeCheck check = new MaximumSizeCheck(CheckReaction.REPAIR, 3, 10, CheckReaction.WARN, models,
                                                                random);
            final Repair repair = check.repair().orElseThrow();
            final List<Candidate> candidates = candidates(2);
            final List<Integer> sizes = candidates.stream()
                                                  .map(ModelLimitChecksTest.this::sizeOf)
                                                  .toList();

            // when
            final List<Optional<String>> failures = new ArrayList<>();
            final Map<Integer, TypedEObject> repairedInputs = new HashMap<>();
            for(int i = 0; i < candidates.size(); ++i) {
                final Candidate candidate = candidates.get(i);
                final Optional<String> failure = check.test(candidate);
                failures.add(failure);

                if(sizes.get(i) > 10) {
                    final TypedEObject input = candidate.input();
                    final TypedEObject repaired = repair.attempt()
                                                        .apply(input);
                    repairedInputs.put(i, repaired);
                }
            }

            // then
            int failed = 0;
            for(int i = 0; i < candidates.size(); ++i) {
                final int size = sizes.get(i);
                final Optional<String> failure = failures.get(i);
                if(size <= 10) {
                    final boolean passes = failure.isEmpty();
                    Assertions.assertTrue(passes);
                    continue;
                }

                ++failed;
                final String message = failure.orElseThrow();
                Assertions.assertEquals("the model 'policy' has " + size + " objects, the limit is 10", message);

                final TypedEObject repaired = repairedInputs.get(i);
                final Candidate repairedCandidate = new Candidate(repaired, Lineage.NONE);
                final int repairedSize = sizeOf(repairedCandidate);
                final Candidate candidate = candidates.get(i);
                final int sizeAfterTheRepair = sizeOf(candidate);
                final Optional<String> repairedFailure = check.test(repairedCandidate);
                final boolean repairedPasses = repairedFailure.isEmpty();

                Assertions.assertTrue(repairedSize <= 10);
                Assertions.assertEquals(size, sizeAfterTheRepair, "the candidate itself stays unchanged");
                Assertions.assertTrue(repairedPasses);
            }

            final String repairName = repair.name();
            Assertions.assertTrue(failed > 0);
            Assertions.assertEquals("minimal-subtree-repair", repairName);
        }
    }

    @Nested
    @DisplayName("given a configuration that the size check cannot handle")
    class InvalidConfiguration {
        private ModelCandidates none;

        @Test
        public void aSearchSpaceWithoutModelsIsRejected() {
            // when
            final Executable withoutModels = () -> new MaximumSizeCheck(CheckReaction.WARN, 1, 10, CheckReaction.WARN,
                                                                        none, RandomService.withSeed(1));
            final Executable repairAsFallback = () -> new MaximumSizeCheck(CheckReaction.REPAIR, 1, 10,
                                                                           CheckReaction.REPAIR, models,
                                                                           RandomService.withSeed(1));

            // then
            Assertions.assertThrows(InitializationException.class, withoutModels);
            Assertions.assertThrows(InitializationException.class, repairAsFallback);
        }

        @BeforeEach
        public void setUp() {
            final EClass tabular = EcoreFactory.eINSTANCE.createEClass();
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(tabular);

            none = new ModelCandidates(new Space(tabular), new FeatureBoundaries(), dynamicClasses);
        }
    }
}
