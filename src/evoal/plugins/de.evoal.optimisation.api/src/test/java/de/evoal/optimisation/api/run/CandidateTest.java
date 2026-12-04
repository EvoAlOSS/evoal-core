package de.evoal.optimisation.api.run;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.fitness.Evaluation;

public class CandidateTest {
    private final Candidate candidate = new Candidate(Mockito.mock(TypedEObject.class), Lineage.NONE);

    @Test
    public void aNewCandidateHasAgeZero() {
        Assertions.assertEquals(0, candidate.age());
        Assertions.assertEquals(0, new Candidate(candidate.input(), Lineage.mutation(candidate.survivor())).age());
    }

    @Test
    public void aSurvivorIsOneIterationOlderAndAnIdentity() {
        // when
        final Candidate survivor = candidate.survivor().survivor();

        // then
        Assertions.assertEquals(2, survivor.age());
        Assertions.assertEquals(Lineage.Kind.IDENTITY, survivor.lineage().kind());
        Assertions.assertSame(candidate.input(), survivor.input());
    }

    @Test
    public void aCopyKeepsTheAgeButNotTheProperties() {
        // given
        final Candidate survivor = candidate.survivor();
        survivor.setProperty("reason", "test");

        // when
        final Candidate copy = survivor.copy();

        // then
        Assertions.assertEquals(1, copy.age());
        Assertions.assertEquals(Map.of(), copy.properties());
    }

    @Test
    public void aRecordedCandidateForgetsItsPredecessorsButItsSurvivorStillRefersToIt() {
        // given
        final Candidate child = new Candidate(candidate.input(), Lineage.mutation(candidate),
                                              Lineage.identity(candidate));

        // when
        child.forgetPredecessors();
        final Candidate survivor = child.survivor();

        // then
        Assertions.assertEquals(Lineage.Kind.RECORDED, child.lineage().kind());
        Assertions.assertSame(child.lineage(), child.stepLineage());
        Assertions.assertThrows(IllegalStateException.class, () -> child.lineage().predecessors());
        Assertions.assertThrows(IllegalStateException.class, () -> child.lineage().predecessor());
        Assertions.assertSame(child, survivor.lineage().predecessor());
    }

    @Test
    public void aRecordedLineageHasNoPredecessorsAndNoProperties() {
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> new Lineage(Lineage.Kind.RECORDED, List.of(candidate)));
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> Lineage.RECORDED.withProperty("reason", "test"));
    }

    @Test
    public void lineagePropertiesKeepTheirOrder() {
        // when
        final Lineage lineage = Lineage.replacement(candidate)
                                       .withProperty("b", 1L)
                                       .withProperty("a", "x");

        // then
        Assertions.assertEquals(List.of("b", "a"), List.copyOf(lineage.properties().keySet()));
        Assertions.assertEquals(candidate, lineage.predecessor());
    }

    @Test
    public void aReEvaluatedCandidateKeepsItsInfluences() {
        // given
        final Lineage influenced = Lineage.mutation(candidate).withInfluence("personal-best", List.of(candidate));
        final Candidate member = new Candidate(Mockito.mock(TypedEObject.class), influenced);

        // when
        final Candidate reEvaluated = member.reEvaluated(Mockito.mock(Evaluation.class), "re-evaluated");

        // then
        Assertions.assertEquals(influenced.influences(), reEvaluated.lineage().influences());
    }
}
