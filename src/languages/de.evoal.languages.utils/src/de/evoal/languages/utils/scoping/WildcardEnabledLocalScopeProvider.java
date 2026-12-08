package de.evoal.languages.utils.scoping;

import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.ISelectable;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.impl.ImportNormalizer;
import org.eclipse.xtext.scoping.impl.ImportScope;
import org.eclipse.xtext.scoping.impl.ImportedNamespaceAwareLocalScopeProvider;
import org.eclipse.xtext.scoping.impl.SelectableBasedScope;
import org.eclipse.xtext.util.Strings;

import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;

/**
 * The local scopes of all languages: an import makes every element of the imported module known,
 *   a reference with {@code self} finds the attributes of {@link AttributeReferenceScopes}, and a
 *   reference to a value finds, from the inside out, the loop variables of
 *   {@link LoopVariableScopes}, the attributes of {@link AttributeReferenceScopes} and the values
 *   of the module and of the imported ones. Any other attribute is no value.
 */
public class WildcardEnabledLocalScopeProvider extends ImportedNamespaceAwareLocalScopeProvider {
    @Override
    public IScope getScope(final EObject context, final EReference reference) {
        if(context instanceof AttributeReference attribute
                && reference == ExpressionsPackage.Literals.ATTRIBUTE_REFERENCE__ATTRIBUTE) {
            return AttributeReferenceScopes.of(attribute);
        }

        final IScope scope = super.getScope(context, reference);
        final EClass type = reference.getEReferenceType();
        if(!isValue(type)) {
            return scope;
        }

        // the scope of the context builds on the one of its container, which this method returned
        final IScope withAttributes = AttributeReferenceScopes.in(context, scope);

        return LoopVariableScopes.in(context, withAttributes);
    }

    @Override
    protected ImportNormalizer createImportedNamespaceResolver(final String namespace, final boolean ignoreCase) {
        if(Strings.isEmpty(namespace)) {
            return null;
        }

        final QualifiedName importedNamespace = getQualifiedNameConverter().toQualifiedName(namespace);
        if(importedNamespace == null || importedNamespace.isEmpty()) {
            return null;
        }

        // enable wildcard imports by default
        return doCreateImportNormalizer(importedNamespace, true, ignoreCase);
    }

    @Override
    protected ImportScope createImportScope(final IScope parent,
                                            final List<ImportNormalizer> namespaceResolvers,
                                            final ISelectable importFrom,
                                            final EClass type,
                                            final boolean ignoreCase) {
        // without elements to import from, the scope imports from its parent, which has no attributes
        final boolean withAttributes = importFrom != null && isValue(type);
        final ISelectable elements = withAttributes ? new WithoutAttributes(importFrom) : importFrom;

        return super.createImportScope(parent, namespaceResolvers, elements, type, ignoreCase);
    }

    @Override
    protected IScope getGlobalScope(final Resource resource, final EReference reference) {
        final EClass type = reference.getEReferenceType();
        if(!isValue(type)) {
            return super.getGlobalScope(resource, reference);
        }

        return getGlobalScope(resource, reference, WithoutAttributes::isNoAttribute);
    }

    @Override
    protected IScope getResourceScope(final IScope parent, final EObject context, final EReference reference) {
        final EClass type = reference.getEReferenceType();
        final Resource resource = context.eResource();
        if(!isValue(type) || resource == null) {
            return super.getResourceScope(parent, context, reference);
        }

        final ISelectable elements = new WithoutAttributes(getAllDescriptions(resource));
        final boolean ignoreCase = isIgnoreCase(reference);

        return SelectableBasedScope.createScope(parent, elements, type, ignoreCase);
    }

    /**
     * @return Whether a reference to the type is a reference to a value in an expression.
     */
    private static boolean isValue(final EClass type) {
        return type == DefinitionsPackage.Literals.VALUE_DEFINITION;
    }
}
