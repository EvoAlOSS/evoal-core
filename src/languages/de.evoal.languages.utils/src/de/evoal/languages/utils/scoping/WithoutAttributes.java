package de.evoal.languages.utils.scoping;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.ISelectable;

import com.google.common.collect.Iterables;

import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;

/**
 * The elements of another selectable without the attributes of types. An attribute is no value of
 *   its module (see {@link AttributeReferenceScopes}), and it must not hide one.
 */
final class WithoutAttributes implements ISelectable {
    private final ISelectable elements;

    WithoutAttributes(final ISelectable elements) {
        this.elements = elements;
    }

    private static Iterable<IEObjectDescription> filter(final Iterable<IEObjectDescription> descriptions) {
        return Iterables.filter(descriptions, WithoutAttributes::isNoAttribute);
    }

    @Override
    public Iterable<IEObjectDescription> getExportedObjects() {
        final Iterable<IEObjectDescription> descriptions = elements.getExportedObjects();

        return filter(descriptions);
    }

    @Override
    public Iterable<IEObjectDescription> getExportedObjects(final EClass type,
                                                            final QualifiedName name,
                                                            final boolean ignoreCase) {
        final Iterable<IEObjectDescription> descriptions = elements.getExportedObjects(type, name, ignoreCase);

        return filter(descriptions);
    }

    @Override
    public Iterable<IEObjectDescription> getExportedObjectsByObject(final EObject object) {
        final Iterable<IEObjectDescription> descriptions = elements.getExportedObjectsByObject(object);

        return filter(descriptions);
    }

    @Override
    public Iterable<IEObjectDescription> getExportedObjectsByType(final EClass type) {
        final Iterable<IEObjectDescription> descriptions = elements.getExportedObjectsByType(type);

        return filter(descriptions);
    }

    @Override
    public boolean isEmpty() {
        final Iterable<IEObjectDescription> descriptions = getExportedObjects();

        return Iterables.isEmpty(descriptions);
    }

    /**
     * @return Whether the description describes something else than an attribute of a type.
     */
    static boolean isNoAttribute(final IEObjectDescription description) {
        final EClass type = description.getEClass();

        return !DefinitionsPackage.Literals.ATTRIBUTE_DEFINITION.isSuperTypeOf(type);
    }
}
