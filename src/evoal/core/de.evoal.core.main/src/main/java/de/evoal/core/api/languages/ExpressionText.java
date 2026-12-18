package de.evoal.core.api.languages;

import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;

import de.evoal.core.language.api.ExportedSources;

/**
 * The source text of parsed language elements, e.g., of an expression in a configuration.
 */
public final class ExpressionText {
    private ExpressionText() {
    }

    /**
     * @param element A parsed element, e.g., an expression.
     * @return The element as written in its file, without comments and with the parentheses
     *   around it: the text of the export of {@code evoal-lang} ({@link ExportedSources#textOf}), or
     *   the text of Xtext's node model for a model that Xtext parsed, e.g. in a test, or its
     *   {@code toString()} if the element has neither.
     */
    public static String of(final @NonNull EObject element) {
        final Optional<String> exported = ExportedSources.textOf(element);
        if(exported.isPresent()) {
            return exported.get();
        }

        final ICompositeNode node = NodeModelUtils.findActualNodeFor(element);
        if(node == null) {
            return element.toString();
        }

        return NodeModelUtils.getTokenText(node);
    }
}
