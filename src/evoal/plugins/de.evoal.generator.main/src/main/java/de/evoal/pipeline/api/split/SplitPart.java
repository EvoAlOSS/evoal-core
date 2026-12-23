package de.evoal.pipeline.api.split;

import lombok.NonNull;

/**
 * A part of a split, e.g. a file of {@code write ... split with ... into ...}, and its share of the units.
 *
 * @param description What the part is, for messages, e.g. {@code the file 'output/test.csv'}.
 * @param share The share of the units, a number in (0, 1]. The shares of a split add up to 1.
 */
public record SplitPart(@NonNull String description, double share) {
}
