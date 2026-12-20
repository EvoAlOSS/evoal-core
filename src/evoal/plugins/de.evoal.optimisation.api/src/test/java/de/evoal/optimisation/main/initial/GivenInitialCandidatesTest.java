package de.evoal.optimisation.main.initial;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.stream.EObjectStreamSupplier;
import de.evoal.core.api.ecore.stream.ListBasedEObjectStreamSupplier;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.EnumSpaces;
import de.evoal.optimisation.MarkedTypes;

/**
 * The order of given candidates ({@link GivenInitialCandidates#order}), the checks of their values and the
 *   rejection of models.
 */
public class GivenInitialCandidatesTest {
    @Nested
    @DisplayName("given two candidates and no random generator")
    class TwoCandidatesWithoutRandom {
        private final List<TypedEObject> candidates = Collections.nCopies(2, null);

        @Test
        public void theCandidatesComeOneAfterTheOther() {
            // when
            final Stream<TypedEObject> ordered = GivenInitialCandidates.order(candidates, null, "test");

            // then
            // the stream does not end after the last candidate
            final long count = ordered.limit(5)
                                      .count();
            Assertions.assertEquals(5, count);
        }
    }

    @Nested
    @DisplayName("given candidates with an enum")
    class EnumCandidates {
        private final EnumSpaces enums = new EnumSpaces();

        @Test
        public void aCandidateWithoutAValueIsNamed() {
            // given
            final List<TypedEObject> candidates = List.of(enums.row("red", "small"), enums.row("red", null));
            final EObjectStreamSupplier supplier = new ListBasedEObjectStreamSupplier(candidates);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> GivenInitialCandidates.candidatesOf(supplier, enums.space, "test"));

            // then
            Assertions.assertEquals("Candidate 2 of the initial population test has no value for 's'.",
                                    e.getMessage());
        }

        @Test
        public void candidatesWithTheFirstLiteralsAreAccepted() {
            // given
            final List<TypedEObject> candidates = List.of(enums.row("red", "small"));
            final EObjectStreamSupplier supplier = new ListBasedEObjectStreamSupplier(candidates);

            // when
            final List<TypedEObject> accepted = GivenInitialCandidates.candidatesOf(supplier, enums.space, "test");

            // then
            Assertions.assertEquals(candidates, accepted);
        }
    }

    @Nested
    @DisplayName("given search data with a model")
    class SearchDataWithModel {
        private final EClass classWithModel = EcoreFactory.eINSTANCE.createEClass();

        private final EClass classWithNumber = MarkedTypes.inputsNamed("x");

        private final MarkedTypes types = new MarkedTypes();

        SearchDataWithModel() {
            EcoreFactory.eINSTANCE.createEPackage()
                                  .getEClassifiers()
                                  .add(classWithModel);
        }

        private void addModel(final EClass spaceClass) {
            final EClass term = types.classOf("test-term");
            final EReference model = MarkedTypes.structuredData("formula", term);
            spaceClass.getEStructuralFeatures()
                      .add(model);
        }

        private static void assertRejected(final EClass spaceClass) {
            // when
            final Space space = new Space(spaceClass);
            final RuntimeException e = Assertions.assertThrows(RuntimeException.class,
                    () -> GivenInitialCandidates.requireNoModels(space, "specify-candidates"));

            // then
            Assertions.assertEquals("The initial population 'specify-candidates' cannot give the data 'formula'. "
                                    + "Reading model instances is not yet supported.", e.getMessage());
        }

        @Test
        public void aModelAloneIsRejected() {
            // given
            addModel(classWithModel);

            assertRejected(classWithModel);
        }

        @Test
        public void aModelNextToANumberIsRejected() {
            // given
            addModel(classWithNumber);

            assertRejected(classWithNumber);
        }

        @Test
        public void aNumberAloneIsAccepted() {
            // given
            final Space space = new Space(classWithNumber);

            // then
            Assertions.assertDoesNotThrow(() -> GivenInitialCandidates.requireNoModels(space, "specify-candidates"));
        }

        @Test
        public void theRunStopsBeforeTheCandidatesAreRead() throws ReflectiveOperationException {
            // given: a population that would fail when it reads its candidates
            addModel(classWithModel);
            final GivenInitialCandidates population = new SpecifiedInitialCandidates();
            final Field searchSpace = GivenInitialCandidates.class.getDeclaredField("searchSpace");
            searchSpace.setAccessible(true);
            searchSpace.set(population, new Space(classWithModel));

            // then
            final RuntimeException e = Assertions.assertThrows(UnsupportedOperationException.class,
                                                               () -> population.init(null));
            Assertions.assertTrue(e.getMessage().endsWith("Reading model instances is not yet supported."));
        }
    }

    @Nested
    @DisplayName("given no candidates")
    class NoCandidates {
        @Test
        public void theCandidatesAreRejected() {
            // given
            final List<TypedEObject> candidates = List.of();
            final RandomGeneratorFactory<RandomGenerator> factory = RandomGeneratorFactory.of("L64X128MixRandom");
            final RandomGenerator random = factory.create(1);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> GivenInitialCandidates.order(candidates, random, "test"));

            // then
            final String message = e.getMessage();
            final boolean namesTheProblem = message.contains("has no candidates");
            Assertions.assertTrue(namesTheProblem, message);
        }
    }
}
