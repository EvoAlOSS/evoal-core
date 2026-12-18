package de.evoal.core.language.api;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import lombok.NonNull;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;

/**
 * What the export of {@code evoal-lang} says about the models that {@link ExportedModels} reads: the line
 *   of each element in its file, the text of each expression, and the files that the imports of each file
 *   name. They are attached to the objects and resources as adapters.
 */
public final class ExportedSources {
    private ExportedSources() {
    }

    /**
     * Attaches the line and the text of an element. {@link ExportedModels} attaches them while it reads an
     *   export. A test may attach them to an element of another origin, e.g. a file that Xtext parsed.
     *
     * <p>The method is public only for {@code ExpressionTextTest} of core.main, which attaches an exported
     *   text to an expression that Xtext parsed. It becomes package-private again when the fallback of
     *   {@code ExpressionText} to the node model of Xtext goes (a later step of #428).
     *
     * @param line The line, from 1 on.
     * @param text The text of an expression, {@code null} for another element.
     */
    public static void attach(final @NonNull EObject element, final int line, final String text) {
        element.eAdapters().add(new ElementSource(line, text));
    }

    /**
     * Attaches the resources of the files that the imports of a resource name.
     */
    static void attachImports(final @NonNull Resource resource, final @NonNull List<Resource> imports) {
        resource.eAdapters().add(new ImportedResources(imports));
    }

    /**
     * @param resource A resource of an export.
     * @return The resources of the files that its imports name, in the order of the imports, or nothing if
     *   the resource does not come from an export, e.g. a file that Xtext parsed in a test.
     */
    public static Optional<List<Resource>> importsOf(final @NonNull Resource resource) {
        final Adapter adapter = EcoreUtil.getAdapter(resource.eAdapters(), ImportedResources.class);

        return adapter instanceof final ImportedResources imported ? Optional.of(imported.imports) : Optional.empty();
    }

    /**
     * @param element An element of a model.
     * @return Its line in its file, from 1 on, or nothing if the export has none, e.g. for an element that is
     *   not in the file or that does not come from an export.
     */
    public static OptionalInt lineOf(final @NonNull EObject element) {
        final ElementSource source = sourceOf(element);

        return source == null ? OptionalInt.empty() : OptionalInt.of(source.line);
    }

    private static ElementSource sourceOf(final EObject element) {
        final Adapter adapter = EcoreUtil.getAdapter(element.eAdapters(), ElementSource.class);

        return adapter instanceof final ElementSource source ? source : null;
    }

    /**
     * @param element An element of a model, e.g. an expression.
     * @return The text of the expression as written in its file, without comments, or nothing if the export
     *   has none, e.g. for an element that is no expression or that does not come from an export.
     */
    public static Optional<String> textOf(final @NonNull EObject element) {
        final ElementSource source = sourceOf(element);

        return source == null ? Optional.empty() : Optional.ofNullable(source.text);
    }

    /**
     * The line of an element in its file and, for an expression, its text.
     */
    static final class ElementSource extends AdapterImpl {
        private final int line;

        private final String text;

        ElementSource(final int line, final String text) {
            this.line = line;
            this.text = text;
        }

        @Override
        public boolean isAdapterForType(final Object type) {
            return type == ElementSource.class;
        }
    }

    /**
     * The resources of the files that the imports of a file name, in the order of the imports.
     */
    static final class ImportedResources extends AdapterImpl {
        private final List<Resource> imports;

        ImportedResources(final List<Resource> imports) {
            this.imports = List.copyOf(imports);
        }

        @Override
        public boolean isAdapterForType(final Object type) {
            return type == ImportedResources.class;
        }
    }
}
