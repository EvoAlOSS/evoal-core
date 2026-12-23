package de.evoal.pipeline.api.split;

import java.util.List;

import lombok.NonNull;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * Divides rows among parts, a scheme of the DL type {@code 'split-scheme'} of {@code de.evoal.pipeline.split}, e.g.
 *   {@code 'random-split'}. Each row goes to exactly one part, and the sizes of the parts add up to the number of
 *   rows.
 * <p>
 * A scheme is the component of its DL type: its CDI name is the qualified name of the type, e.g.
 *   {@code de.evoal.pipeline.split.random-split}, and {@code BeanFactory.createComponent} creates it from its
 *   configuration. So a plugin adds a scheme with a DL type that extends {@code 'split-scheme'} and a bean of that
 *   name. {@link SplitUnits} and {@link SplitRounding} give the units and their counts.
 */
public interface SplitScheme extends EvoalComponent<SplitScheme> {
    /**
     * Assigns every row to a part.
     *
     * @param rows The rows, in the order of the stream.
     * @param parts The parts, in their order. Their shares add up to 1.
     * @return The index of the part of every row, in the order of the rows.
     * @throws IllegalArgumentException if the rows cannot be divided, e.g. a row has no value of the data of the
     *   groups.
     */
    int[] assign(@NonNull List<TypedEObject> rows, @NonNull List<SplitPart> parts);
}
