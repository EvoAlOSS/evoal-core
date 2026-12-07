package de.evoal.languages.model.ddl.dsl.scoping;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.xtext.scoping.IScope;

import com.google.inject.Inject;

import de.evoal.languages.model.base.dsl.scoping.BaseLanguageLocalScopeProvider;
import de.evoal.languages.model.utils.scoping.WildcardEnabledLocalScopeProvider;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;

public class DataDescriptionLanguageLocalScopeProvider extends WildcardEnabledLocalScopeProvider {
	private static EReference attributeDefinition = ExpressionsPackage.eINSTANCE.getAttribute_Definition();
	private static EReference attributes = DefinitionsPackage.eINSTANCE.getClassDefinition_Attributes();
	private static EClass instance = ExpressionsPackage.eINSTANCE.getInstance();
	private static EClass typeDefinition = DefinitionsPackage.eINSTANCE.getClassDefinition();

	@Inject
	private BaseLanguageLocalScopeProvider baseScopes;

	@Override
	public IScope getScope(final EObject context, final EReference reference) {
		if(typeDefinition.equals(context.eClass()) && (attributes.equals(reference))) {
			// inject fields of types
			final ClassDefinition definition = (ClassDefinition)context;
			IScope typeScope = IScope.NULLSCOPE;
			if(definition.getSuperType() != null) {
				typeScope = super.getScope(definition.getSuperType(), reference);
			}
			
			return getLocalElementsScope(typeScope, context, reference);
		} else 	if(instance.isSuperTypeOf(context.eClass()) && (attributeDefinition.equals(reference))) {
			// inject fields of types
			IScope typeScope = IScope.NULLSCOPE;
				try {
					typeScope = baseScopes.getScope(context, reference);
				} catch(final NullPointerException e) {
					System.err.println(e);
				}

			return getLocalElementsScope(typeScope, context, reference);
		}

		return super.getScope(context, reference);
	}	
}
