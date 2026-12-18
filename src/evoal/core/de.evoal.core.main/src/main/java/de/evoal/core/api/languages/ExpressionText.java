package de.evoal.core.api.languages;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.language.api.ExportedSources;

/**
 * The source text of language elements, e.g., of an expression in a configuration.
 */
public final class ExpressionText {
    private ExpressionText() {
    }

    /**
     * @param element An element of a model, e.g., an expression.
     * @return The element as written in its file, without comments and with the parentheses
     *   around it: the text of the export of {@code evoal-lang} ({@link ExportedSources#textOf}), or
     *   its {@code toString()} if the export has none.
     */
    public static String of(final @NonNull EObject element) {
        return ExportedSources.textOf(element)
                              .orElseGet(element::toString);
    }
}
