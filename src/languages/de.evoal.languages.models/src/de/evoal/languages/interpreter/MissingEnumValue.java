package de.evoal.languages.interpreter;

/**
 * The value of enum data that has no value. Only {@code =} and {@code !=} can compare it, see
 *   {@link ComparisonOperations}.
 *
 * @param data The name of the data.
 */
public record MissingEnumValue(String data) {
}
