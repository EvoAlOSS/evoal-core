package de.evoal.optimisation.pso.main.mover;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Draws the given numbers in their order and counts the draws.
 */
final class FixedRandom implements RandomGenerator {
    /**
     * The numbers not drawn yet.
     */
    private final Deque<Double> numbers;

    /**
     * @param numbers The numbers in the order of the draws.
     */
    FixedRandom(final double... numbers) {
        this.numbers = new ArrayDeque<>();
        for(final double number : numbers) {
            this.numbers.add(number);
        }
    }

    /**
     * @return The numbers not drawn yet.
     */
    List<Double> left() {
        return List.copyOf(numbers);
    }

    @Override
    public double nextDouble() {
        final Double number = numbers.poll();
        if(number == null) {
            throw new IllegalStateException("The mover drew more numbers than the test gave.");
        }

        return number;
    }

    @Override
    public long nextLong() {
        throw new UnsupportedOperationException("The movers draw only doubles.");
    }
}
