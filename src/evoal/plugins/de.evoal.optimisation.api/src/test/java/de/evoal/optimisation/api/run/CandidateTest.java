package de.evoal.optimisation.api.run;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.constraints.PartialViolationRecord;
import de.evoal.optimisation.api.fitness.Evaluation;

/**
 * The age, the lineage and the copies of a candidate ({@link Candidate}) and the lineage on its own
 *   ({@link Lineage}).
 */
public class CandidateTest {
    private Candidate candidate;

    @BeforeEach
    public void setUp() {
        final TypedEObject input = Mockito.mock(TypedEObject.class);
        candidate = new Candidate(input, Lineage.NONE);
    }

    @Nested
    @DisplayName("given a new candidate without predecessors")
    class NewCandidate {
        @Test
        public void aCopyKeepsTheAgeButNotTheProperties() {
            // given
            final Candidate survivor = candidate.survivor();
            survivor.setProperty("reason", "test");

            // when
            final Candidate copy = survivor.copy();

            // then
            final int age = copy.age();
            final Map<String, Object> properties = copy.properties();
            final Map<String, Object> noProperties = Map.of();

            Assertions.assertEquals(1, age);
            Assertions.assertEquals(noProperties, properties);
        }

        @Test
        public void aDetailOfACandidateWithoutPredecessorIsItsOwnProperty() {
            // given
            candidate.setProperty("reason", "test");

            // when
            final Candidate detailed = candidate.withProperty("attempts", 2L);

            // then
            final Lineage lineage = detailed.lineage();
            final Map<String, Object> properties = detailed.properties();
            final Map<String, Object> expected = Map.of("reason", "test", "attempts", 2L);
            final Map<String, Object> propertiesOfOriginal = candidate.properties();
            final Map<String, Object> expectedOfOriginal = Map.of("reason", "test");

            Assertions.assertEquals(Lineage.NONE, lineage);
            Assertions.assertEquals(expected, properties);
            Assertions.assertEquals(expectedOfOriginal, propertiesOfOriginal);
        }

        @Test
        public void aDetailOfACandidateWithPredecessorsIsAPropertyOfItsRelationships() {
            // given
            final TypedEObject input = candidate.input();
            final Lineage mutation = Lineage.mutation(candidate);
            final Candidate recombined = new Candidate(input, mutation);
            final Lineage step = Lineage.mutation(recombined);
            final Candidate child = new Candidate(input, mutation, step);
            child.setProperty("reason", "test");
            final Map<Integer, Double> degrees = Map.of(1, 0.5);
            final PartialViolationRecord measured = PartialViolationRecord.of(degrees);
            child.addMeasuredViolations(measured);

            // when
            final Candidate detailed = child.withProperty("attempts", 2L);

            // then
            final Lineage lineage = detailed.lineage();
            final Lineage stepLineage = detailed.stepLineage();
            final Map<String, Object> properties = detailed.properties();
            final TypedEObject inputOfCopy = detailed.input();
            final Lineage expectedLineage = mutation.withProperty("attempts", 2L);
            final Lineage expectedStepLineage = step.withProperty("attempts", 2L);
            final Map<String, Object> expectedProperties = Map.of("reason", "test");
            final PartialViolationRecord expectedViolations = child.measuredViolations();
            final PartialViolationRecord violations = detailed.measuredViolations();

            Assertions.assertEquals(expectedLineage, lineage);
            Assertions.assertEquals(expectedStepLineage, stepLineage);
            Assertions.assertEquals(expectedProperties, properties);
            Assertions.assertSame(input, inputOfCopy);
            Assertions.assertSame(expectedViolations, violations);
        }

        @Test
        public void aDetailOfAnEvaluatedCandidateKeepsItsEvaluationAndAge() {
            // given
            final Evaluation evaluation = Mockito.mock(Evaluation.class);
            candidate.evaluate(evaluation);
            final Candidate survivor = candidate.survivor();

            // when
            final Candidate detailed = survivor.withProperty("attempts", 2L);

            // then
            final Evaluation evaluationOfCopy = detailed.evaluation();
            final int age = detailed.age();

            Assertions.assertSame(evaluation, evaluationOfCopy);
            Assertions.assertEquals(1, age);
        }

        @Test
        public void aNewCandidateHasAgeZero() {
            // given
            final TypedEObject input = candidate.input();
            final Candidate survivor = candidate.survivor();
            final Lineage mutation = Lineage.mutation(survivor);

            // when
            final int age = candidate.age();
            final Candidate child = new Candidate(input, mutation);
            final int ageOfChild = child.age();

            // then
            Assertions.assertEquals(0, age);
            Assertions.assertEquals(0, ageOfChild);
        }

        @Test
        public void aRecordedCandidateForgetsItsPredecessorsButItsSurvivorStillRefersToIt() {
            // given
            final TypedEObject input = candidate.input();
            final Lineage mutation = Lineage.mutation(candidate);
            final Lineage identity = Lineage.identity(candidate);
            final Candidate child = new Candidate(input, mutation, identity);

            // when
            child.forgetPredecessors();
            final Candidate survivor = child.survivor();

            // then
            final Lineage lineage = child.lineage();
            final Lineage stepLineage = child.stepLineage();
            final Lineage.Kind kind = lineage.kind();
            final Executable predecessors = () -> lineage.predecessors();
            final Executable predecessor = () -> lineage.predecessor();
            final Lineage lineageOfSurvivor = survivor.lineage();
            final Candidate predecessorOfSurvivor = lineageOfSurvivor.predecessor();

            Assertions.assertEquals(Lineage.Kind.RECORDED, kind);
            Assertions.assertSame(lineage, stepLineage);
            Assertions.assertThrows(IllegalStateException.class, predecessors);
            Assertions.assertThrows(IllegalStateException.class, predecessor);
            Assertions.assertSame(child, predecessorOfSurvivor);
        }

        @Test
        public void aReEvaluatedCandidateKeepsItsInfluences() {
            // given
            final List<Candidate> targets = List.of(candidate);
            final Lineage mutation = Lineage.mutation(candidate);
            final Lineage influenced = mutation.withInfluence("personal-best", targets);
            final TypedEObject input = Mockito.mock(TypedEObject.class);
            final Candidate member = new Candidate(input, influenced);
            final Evaluation evaluation = Mockito.mock(Evaluation.class);

            // when
            final Candidate reEvaluated = member.reEvaluated(evaluation, "re-evaluated");

            // then
            final Lineage lineage = reEvaluated.lineage();
            final List<Lineage.Influence> expected = influenced.influences();
            final List<Lineage.Influence> actual = lineage.influences();

            Assertions.assertEquals(expected, actual);
        }

        @Test
        public void aSurvivorIsOneIterationOlderAndAnIdentity() {
            // when
            final Candidate firstSurvivor = candidate.survivor();
            final Candidate survivor = firstSurvivor.survivor();

            // then
            final int age = survivor.age();
            final Lineage lineage = survivor.lineage();
            final Lineage.Kind kind = lineage.kind();
            final TypedEObject expectedInput = candidate.input();
            final TypedEObject input = survivor.input();

            Assertions.assertEquals(2, age);
            Assertions.assertEquals(Lineage.Kind.IDENTITY, kind);
            Assertions.assertSame(expectedInput, input);
        }
    }

    @Nested
    @DisplayName("given the lineage of a candidate")
    class LineageOfACandidate {
        @Test
        public void aRecordedLineageHasNoPredecessorsAndNoProperties() {
            // given
            final List<Candidate> predecessors = List.of(candidate);

            // when
            final Executable creation = () -> new Lineage(Lineage.Kind.RECORDED, predecessors);
            final Executable addition = () -> Lineage.RECORDED.withProperty("reason", "test");

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
            Assertions.assertThrows(IllegalArgumentException.class, addition);
        }

        @Test
        public void lineagePropertiesKeepTheirOrder() {
            // when
            final Lineage lineage = Lineage.replacement(candidate)
                                           .withProperty("b", 1L)
                                           .withProperty("a", "x");

            // then
            final Map<String, Object> properties = lineage.properties();
            final Set<String> keys = properties.keySet();
            final List<String> names = List.copyOf(keys);
            final List<String> expectedNames = List.of("b", "a");
            final Candidate predecessor = lineage.predecessor();

            Assertions.assertEquals(expectedNames, names);
            Assertions.assertEquals(candidate, predecessor);
        }
    }
}
