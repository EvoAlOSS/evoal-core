package de.evoal.languages.utils.scoping;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.impl.ImportNormalizer;
import org.eclipse.xtext.scoping.impl.ImportedNamespaceAwareLocalScopeProvider;
import org.eclipse.xtext.util.Strings;

import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;

/**
 * The local scopes of all languages: an import makes every element of the imported module known,
 *   and a reference with {@code self} finds the attributes of {@link AttributeReferenceScopes}.
 */
public class WildcardEnabledLocalScopeProvider extends ImportedNamespaceAwareLocalScopeProvider {
    @Override
    public IScope getScope(final EObject context, final EReference reference) {
        if(context instanceof AttributeReference attribute
                && reference == ExpressionsPackage.Literals.ATTRIBUTE_REFERENCE__ATTRIBUTE) {
            return AttributeReferenceScopes.of(attribute);
        }

        return super.getScope(context, reference);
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
}
