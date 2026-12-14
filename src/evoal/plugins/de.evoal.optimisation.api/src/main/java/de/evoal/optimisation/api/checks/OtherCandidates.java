package de.evoal.optimisation.api.checks;

import java.util.AbstractList;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;

import de.evoal.optimisation.api.run.Candidate;

/**
 * The candidates that a check compares a candidate of a list with
 *   ({@link CandidateCheck#test(Candidate, List)}): the population, then the other candidates of the
 *   list. It is an unmodifiable view that copies neither of them, and it shows later changes of the
 *   list.
 */
final class OtherCandidates extends AbstractList<Candidate> implements RandomAccess {
    /**
     * The list that contains the tested candidate.
     */
    private final List<Candidate> candidates;

    /**
     * The index of the tested candidate in the list.
     */
    private final int index;

    /**
     * The number of other candidates of the list in the view.
     */
    private final int numberOfOthers;

    private final List<Candidate> population;

    private OtherCandidates(final List<Candidate> population,
                            final List<Candidate> candidates,
                            final int index,
                            final int numberOfOthers) {
        this.population = population;
        this.candidates = candidates;
        this.index = index;
        this.numberOfOthers = numberOfOthers;
    }

    /**
     * @param population The current population, empty if the list is the population itself.
     * @param candidates The list that contains the tested candidate.
     * @param index The index of the tested candidate in the list.
     * @return The population and all candidates of the list except for the tested one.
     */
    static List<Candidate> allExcept(final List<Candidate> population,
                                     final List<Candidate> candidates,
                                     final int index) {
        final int numberOfOthers = candidates.size() - 1;

        return new OtherCandidates(population, candidates, index, numberOfOthers);
    }

    /**
     * @param population The current population, empty if the list is the population itself.
     * @param candidates The list that contains the tested candidate.
     * @param index The index of the tested candidate in the list.
     * @return The population and the candidates of the list before the tested one.
     */
    static List<Candidate> before(final List<Candidate> population,
                                  final List<Candidate> candidates,
                                  final int index) {
        return new OtherCandidates(population, candidates, index, index);
    }

    @Override
    public Candidate get(final int position) {
        final int size = size();
        Objects.checkIndex(position, size);

        final int numberOfMembers = population.size();
        if(position < numberOfMembers) {
            return population.get(position);
        }

        final int positionInList = position - numberOfMembers;
        final boolean isBeforeTheTested = positionInList < index;

        return isBeforeTheTested ? candidates.get(positionInList) : candidates.get(positionInList + 1);
    }

    @Override
    public int size() {
        return population.size() + numberOfOthers;
    }
}
