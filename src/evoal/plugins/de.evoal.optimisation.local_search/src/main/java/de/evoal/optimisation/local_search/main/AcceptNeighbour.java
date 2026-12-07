package de.evoal.optimisation.local_search.main;

import java.util.List;
import java.util.Optional;

import lombok.extern.slf4j.Slf4j;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.steps.Acceptance;
import de.evoal.optimisation.api.steps.SearchState;

import de.evoal.optimisation.local_search.api.accepting.AcceptingStrategy;

/**
 * Moves to the accepted neighbour: it replaces the current candidate. If no neighbour was
 *   accepted, the search ends when the rejection is final or there were no neighbours, with
 *   every evaluation strategy. Otherwise, the candidate stays and the next iteration tries
 *   again.
 * <p>
 * The test whether a neighbour is acceptable ({@link #isAcceptable}) is used by the fitness
 *   calculation, which evaluates the neighbours until one is acceptable.
 */
@Slf4j
final class AcceptNeighbour implements Acceptance {
    /**
     * Decides about the neighbours.
     */
    private final AcceptingStrategy acceptingStrategy;

    AcceptNeighbour(final AcceptingStrategy acceptingStrategy) {
        this.acceptingStrategy = acceptingStrategy;
    }

    @Override
    public String description() {
        return "move to the accepted neighbour";
    }

    @Override
    public void execute(final SearchState state) {
        final Optional<Candidate> accepted = state.getAccepted();

        if(accepted.isPresent()) {
            final Candidate neighbour = accepted.get();
            log.atDebug()
               .setMessage("Iteration {} moves to {} with the value {}.")
               .addArgument(state::getIteration)
               .addArgument(neighbour::input)
               .addArgument(neighbour::value)
               .log();

            state.setPopulation(List.of(neighbour));
            return;
        }

        final int iteration = state.getIteration();
        final boolean noNeighbours = state.getCandidates().isEmpty();
        if(acceptingStrategy.rejectionIsFinal() || noNeighbours) {
            log.info("No acceptable neighbour in iteration {}. Terminating optimisation.", iteration);
            state.stop();
            return;
        }

        log.debug("No acceptable neighbour in iteration {}. Keeping the candidate.", iteration);
    }

    /**
     * @return Whether the evaluated neighbour is acceptable compared to the current candidate.
     */
    boolean isAcceptable(final SearchState state, final Candidate neighbour) {
        final Candidate current = state.getPopulation().getFirst();

        return acceptingStrategy.acceptCandidate(neighbour.value(), current.value());
    }
}
