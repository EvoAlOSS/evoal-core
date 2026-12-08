package de.evoal.languages.utils.scoping;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.Scopes;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.types.ClassDefinitionReference;

/**
 * The attributes that an expression can name. After {@code self}, these are the attributes of the
 *   annotated type, and after another attribute, those of its type
 *   ({@code self.'range'.'lower'}), inherited attributes included. A bare name ({@code 'lower'})
 *   finds the same attributes as {@code self} and hides other values of that name. Attributes are
 *   only known in annotations on a type, since a constraint on anything else does not check an
 *   object of the enclosing type.
 */
final class AttributeReferenceScopes {
    private AttributeReferenceScopes() {
    }

    /**
     * @param context An element that contains the reference with a bare name, or the reference.
     * @param outer The values that are known around the element.
     * @return The values that are known in the element: if it is an annotation on a type, also
     *   the attributes of the type.
     */
    static IScope in(final EObject context, final IScope outer) {
        if(!isAnnotation(context) || !(context.eContainer() instanceof ClassDefinition type)) {
            return outer;
        }

        final List<AttributeDefinition> attributes = type.getAllAttributes();

        return Scopes.scopeFor(attributes, outer);
    }

    /**
     * @param reference A reference with {@code self}.
     * @return The attributes that it can name.
     */
    static IScope of(final AttributeReference reference) {
        final AttributeReference target = reference.getTarget();
        final ClassDefinition type = target == null ? annotatedTypeOf(reference) : typeOfObjectsIn(target);
        if(type == null) {
            return IScope.NULLSCOPE;
        }

        final List<AttributeDefinition> attributes = type.getAllAttributes();

        return Scopes.scopeFor(attributes);
    }

    /**
     * @return The type whose annotation contains the reference, {@code null} if it is not in an
     *   annotation or in one on something else, e.g. on an attribute.
     */
    private static ClassDefinition annotatedTypeOf(final AttributeReference reference) {
        EObject current = reference;
        while(current != null && !isAnnotation(current)) {
            current = current.eContainer();
        }

        return current != null && current.eContainer() instanceof ClassDefinition type ? type : null;
    }

    private static boolean isAnnotation(final EObject element) {
        return element.eContainmentFeature() == DefinitionsPackage.Literals.CONSTRAINED__CONSTRAINTS;
    }

    /**
     * @return The type of the object in the attribute that the reference names, {@code null} if
     *   the attribute contains no object.
     */
    private static ClassDefinition typeOfObjectsIn(final AttributeReference reference) {
        final AttributeDefinition attribute = reference.getAttribute();
        if(attribute == null || !(attribute.getType() instanceof ClassDefinitionReference type)) {
            return null;
        }

        return type.getDefinition();
    }
}
