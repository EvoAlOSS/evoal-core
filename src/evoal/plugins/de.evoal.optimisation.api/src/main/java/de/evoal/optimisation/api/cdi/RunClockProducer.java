package de.evoal.optimisation.api.cdi;

import java.time.Clock;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;

import de.evoal.optimisation.api.run.RunClock;
import de.evoal.optimisation.api.run.RunTimes;

/**
 * Produces the clock of a run: the system clock in UTC, read once when the run starts, and
 *   {@link System#nanoTime()} as the monotonic source of the later times. The clock is
 *   {@link Dependent}, so the run-scoped {@link RunTimes} of every run gets its own clock and start.
 */
@ApplicationScoped
public class RunClockProducer {
    /**
     * @return A new clock that has not started yet.
     */
    @Produces @Dependent
    public RunClock runClock() {
        final Clock wall = Clock.systemUTC();

        return new RunClock(wall, System::nanoTime);
    }
}
