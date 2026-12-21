package de.evoal.surrogate.simple.regression;

/**
 * The two numbers of a training row that a regression with one input learns from.
 *
 * @param input The value of the input.
 * @param output The value of the output.
 */
public record Observation(double input, double output) {
}
