package de.evoal.optimisation.main.initial;

import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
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
import de.evoal.optimisation.api.models.AttributeNameMarks;
import de.evoal.optimisation.api.models.AttributeNames;

/**
 * The order of given candidates ({@link GivenInitialCandidates#order}) and the checks of their values.
 */
public class GivenInitialCandidatesTest {
    /**
     * The names of a run without problem.
     */
    private static final AttributeNames NO_NAMES = new AttributeNames(null, new AttributeNameMarks());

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
                    () -> GivenInitialCandidates.candidatesOf(supplier, enums.space, NO_NAMES, "test"));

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
            final List<TypedEObject> accepted = GivenInitialCandidates.candidatesOf(supplier, enums.space, NO_NAMES,
                                                                                    "test");

            // then
            Assertions.assertEquals(candidates, accepted);
        }
    }

    @Nested
    @DisplayName("given candidates with models whose marked attributes name the inputs x0 and x1")
    class MarkedCandidates {
        private final MarkedTypes types = new MarkedTypes();

        private final EReference model = MarkedTypes.structuredData("model", types.classOf("test-term"));

        private final Space space;

        MarkedCandidates() {
            final EClass spaceClass = EcoreFactory.eINSTANCE.createEClass();
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(spaceClass);
            spaceClass.getEStructuralFeatures().add(model);
            space = new Space(spaceClass);
        }

        private TypedEObject candidate(final String input) {
            final TypedEObject candidate = space.newEObject();
            final EObject variable = types.object("test-variable", "input", input);
            final EObject constant = types.object("test-constant", "value", 0.5);
            final EObject plus = types.object("test-plus", "left", variable, "right", constant);
            candidate.eSet(model, plus);

            return candidate;
        }

        private List<TypedEObject> candidatesOf(final TypedEObject... candidates) {
            final EObjectStreamSupplier supplier = new ListBasedEObjectStreamSupplier(List.of(candidates));
            final AttributeNames names = types.namesOfInputs(MarkedTypes.inputsNamed("x0", "x1"));

            return GivenInitialCandidates.candidatesOf(supplier, space, names, "test");
        }

        @Test
        public void candidatesThatNameInputsAreAccepted() {
            // given
            final TypedEObject first = candidate("x1");
            final TypedEObject second = candidate("x0");

            // when
            final List<TypedEObject> accepted = candidatesOf(first, second);

            // then
            Assertions.assertEquals(List.of(first, second), accepted);
        }

        @Test
        public void aValueThatNamesNoInputStopsTheRun() {
            // given
            final TypedEObject first = candidate("x1");
            final TypedEObject second = candidate("y");

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> candidatesOf(first, second));

            // then
            Assertions.assertEquals("The initial population test has candidates whose values of attributes marked "
                                    + "with @AttributeName name no attribute of the problem data. Candidate 2: "
                                    + "'test-variable.input' has the value \"y\", which names no attribute of 'inputs' "
                                    + "of the data of problem 'regression' (x0, x1).", e.getMessage());
        }

        @Test
        public void aVariableWithoutAValueStopsTheRun() {
            // given: the fitness would only fail when it evaluates the candidate
            final TypedEObject first = candidate("x1");
            final TypedEObject second = candidate(null);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> candidatesOf(first, second));

            // then
            Assertions.assertEquals("The initial population test has candidates whose values of attributes marked "
                                    + "with @AttributeName name no attribute of the problem data. Candidate 2: "
                                    + "'test-variable.input' has no value, so it names no attribute of 'inputs' of "
                                    + "the data of problem 'regression' (x0, x1).", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a candidate whose model leaves an optional marked attribute without value")
    class OptionalMarkedCandidate {
        private final MarkedTypes types = new MarkedTypes();

        private final EClass optionalName = types.classOf("test-optional-name");

        private final EReference model = MarkedTypes.structuredData("model", optionalName);

        private final Space space;

        OptionalMarkedCandidate() {
            final EClass spaceClass = EcoreFactory.eINSTANCE.createEClass();
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(spaceClass);
            spaceClass.getEStructuralFeatures().add(model);
            space = new Space(spaceClass);
        }

        @Test
        public void theCandidateIsAccepted() {
            // given: 'random-population' leaves an optional attribute unset with a probability
            final TypedEObject candidate = space.newEObject();
            final EObject unnamed = types.object("test-optional-name");
            candidate.eSet(model, unnamed);
            final EObjectStreamSupplier supplier = new ListBasedEObjectStreamSupplier(List.of(candidate));
            final EClass inputs = MarkedTypes.inputsNamed("x0", "x1");
            final AttributeNames names = types.namesOfInputs(inputs);

            // when
            final List<TypedEObject> accepted = GivenInitialCandidates.candidatesOf(supplier, space, names, "test");

            // then
            Assertions.assertEquals(List.of(candidate), accepted);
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
