package de.evoal.languages.model.dl.dsl.scoping;

import com.google.inject.Singleton;

import de.evoal.languages.model.utils.scoping.FilteringResourceDescriptionsStrategy;
import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;
import de.evoal.languages.v202704.dl.DlPackage;

@Singleton
public class DefinitionLanguageResourceDescriptionStrategy extends FilteringResourceDescriptionsStrategy {
	public DefinitionLanguageResourceDescriptionStrategy() {
		super(
				DlPackage.eINSTANCE.getDefinitionModule(),
				DefinitionsPackage.eINSTANCE.getAttributeDefinition(),
				DefinitionsPackage.eINSTANCE.getConstantDefinition(),
				DefinitionsPackage.eINSTANCE.getClassDefinition(),
				DefinitionsPackage.eINSTANCE.getEnumDefinition(),
				DefinitionsPackage.eINSTANCE.getEnumLiteralDefinition(),
				DefinitionsPackage.eINSTANCE.getFunctionDefinition()
			 );
	}
}