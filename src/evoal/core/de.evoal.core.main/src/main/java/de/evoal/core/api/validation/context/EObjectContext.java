package de.evoal.core.api.validation.context;

import java.util.OptionalInt;

import lombok.Getter;
import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;

import de.evoal.core.api.languages.ExportedSources;

/**
 * The context of a diagnostic about an object of a configuration: the context of the file, the object and its
 *   path from the object that was checked, e.g. {@code algorithm.mutation.probability}.
 */
public class EObjectContext extends DiagnosticsContext {
    /**
     * The context of the file.
     */
    @Getter
    private final DiagnosticsContext context;

    @Getter
    private final EObject object;

    /**
     * The path of the object, the names separated by dots, empty for the checked object itself.
     */
    private final String path;

    /**
     * @param context The context of the file.
     * @param path The path of the object.
     * @param object The object.
     */
    public EObjectContext(final @NonNull DiagnosticsContext context, final String path, final @NonNull EObject object) {
        this.context = context;
        this.path = path;
        this.object = object;
    }

    /**
     * @param context The context of an object.
     * @param subpath The path below the object, e.g. {@code mutation.probability}.
     */
    public EObjectContext(final @NonNull EObjectContext context, final String subpath) {
        this.context = context.context;
        this.path = context.path.isEmpty() ? subpath : (context.path + "." + subpath);
        this.object = context.object;
    }

    /**
     * @param name The name of the part.
     * @param object The object of the part.
     * @return The context of the object at the path of this context and the name.
     */
    public EObjectContext child(final String name, final EObject object) {
        final String childPath = path.isEmpty() ? name : (path + "." + name);

        return new EObjectContext(context, childPath, object);
    }

    /**
     * @return The line of the object, if it has one.
     */
    private static OptionalInt lineOf(final EObject object) {
        final OptionalInt exported = ExportedSources.lineOf(object);
        if(exported.isPresent()) {
            return exported;
        }

        final INode node = NodeModelUtils.findActualNodeFor(object);

        return node == null ? OptionalInt.empty() : OptionalInt.of(node.getStartLine());
    }

    /**
     * @return The context of the container of the object, with the path without its last name.
     */
    public EObjectContext parent() {
        final EObject parent = object.eContainer();
        final String parentPath = path.contains(".") ? path.substring(0, path.lastIndexOf('.')) : "";

        return new EObjectContext(context, parentPath, parent);
    }

    /**
     * @return The file, the line of the object (if it was parsed) and the path, e.g.
     *   {@code File: "search.ol" Line: 12 Path: "algorithm.mutation.probability"}. The line comes from
     *   the export of {@code evoal-lang} ({@link ExportedSources#lineOf}), otherwise from Xtext's node
     *   model, e.g. for a model that Xtext parsed in a test.
     */
    @Override
    public String toString() {
        final OptionalInt lineOfObject = lineOf(object);
        final String line = lineOfObject.isPresent() ? " Line: " + lineOfObject.getAsInt() : "";

        return context.toString() + line + " Path: \"" + path + "\"";
    }
}
