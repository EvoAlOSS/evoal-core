package de.evoal.optimisation.api.run;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.LongSupplier;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * The clock of a run ({@link RunClock}): the wall time at the start, the elapsed time of the monotonic source
 *   after it, rounded down to whole milliseconds, and the reads before and after the start that fail.
 */
public class RunClockTest {
    /**
     * 2026-12-28T10:00:00Z in milliseconds since 1970-01-01T00:00:00Z.
     */
    private static final long START = 1_798_452_000_000L;

    /**
     * The wall clock at 2026-12-28T10:00:00Z.
     */
    private static final Clock WALL = Clock.fixed(Instant.ofEpochMilli(START), ZoneOffset.UTC);

    /**
     * @return A source that returns the nanoseconds in their order.
     */
    private static LongSupplier nanoseconds(final long... values) {
        final Deque<Long> remaining = new ArrayDeque<>();
        for(final long value : values) {
            remaining.add(value);
        }

        return remaining::removeFirst;
    }

    @Nested
    @DisplayName("given a fixed wall clock and stepping nanoseconds")
    class SteppingNanoseconds {
        @Test
        public void theTimesAreTheStartPlusTheElapsedMilliseconds() {
            // given
            final LongSupplier source = nanoseconds(5L, 1_250_000_005L, 2_500_000_005L);
            final RunClock clock = new RunClock(WALL, source);

            // when
            final long start = clock.start();
            final long first = clock.millis();
            final long second = clock.millis();

            // then
            final List<Long> times = List.of(start, first, second);
            final List<Long> expected = List.of(START, START + 1250, START + 2500);
            Assertions.assertEquals(expected, times);
        }

        @Test
        public void theElapsedTimeIsRoundedDown() {
            // given
            final LongSupplier source = nanoseconds(0L, 1_999_999L);
            final RunClock clock = new RunClock(WALL, source);
            clock.start();

            // when
            final long time = clock.millis();

            // then
            Assertions.assertEquals(START + 1, time);
        }
    }

    @Nested
    @DisplayName("given a wall clock that jumps back after the start")
    class WallClockJumpsBack {
        @Test
        public void theTimesDoNotDecrease() {
            // given: the wall clock is an hour earlier at every read after the first
            final Clock jumping = new Clock() {
                private long reads;

                @Override
                public ZoneId getZone() {
                    return ZoneOffset.UTC;
                }

                @Override
                public Instant instant() {
                    final long hoursBack = reads++;
                    final long millis = START - hoursBack * 3_600_000L;

                    return Instant.ofEpochMilli(millis);
                }

                @Override
                public Clock withZone(final ZoneId zone) {
                    return this;
                }
            };
            final LongSupplier source = nanoseconds(0L, 1_000_000L, 2_000_000L);
            final RunClock clock = new RunClock(jumping, source);

            // when
            final long start = clock.start();
            final long first = clock.millis();
            final long second = clock.millis();

            // then
            final List<Long> times = List.of(start, first, second);
            final List<Long> expected = List.of(START, START + 1, START + 2);
            Assertions.assertEquals(expected, times);
        }
    }

    @Nested
    @DisplayName("given a clock that has not started")
    class NotStarted {
        @Test
        public void readingTheTimeFails() {
            // given
            final RunClock clock = new RunClock(WALL, () -> 0L);

            // when
            final Executable reading = clock::millis;

            // then
            Assertions.assertThrows(IllegalStateException.class, reading);
        }
    }

    @Nested
    @DisplayName("given a clock that has started")
    class Started {
        @Test
        public void startingAgainFails() {
            // given
            final RunClock clock = new RunClock(WALL, () -> 0L);
            clock.start();

            // when
            final Executable startingAgain = clock::start;

            // then
            Assertions.assertThrows(IllegalStateException.class, startingAgain);
        }
    }
}
