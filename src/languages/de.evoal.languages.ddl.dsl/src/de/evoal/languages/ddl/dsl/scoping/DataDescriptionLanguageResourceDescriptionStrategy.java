package de.evoal.languages.ddl.dsl.scoping;

import com.google.inject.Singleton;

import de.evoal.languages.utils.scoping.FilteringResourceDescriptionsStrategy;
import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;
import de.evoal.languages.v202704.ddl.DdlPackage;

@Singleton
public class DataDescriptionLanguageResourceDescriptionStrategy extends FilteringResourceDescriptionsStrategy {
	public DataDescriptionLanguageResourceDescriptionStrategy() {
		super(
				DdlPackage.eINSTANCE.getDataDescriptionModule(),
				DefinitionsPackage.eINSTANCE.getDataTypeDefinition(),
				DefinitionsPackage.eINSTANCE.getDataTypeTypeDefinition(),
				DefinitionsPackage.eINSTANCE.getDataDescription(),
				DefinitionsPackage.eINSTANCE.getTypedBaseDataDescription(),
				DefinitionsPackage.eINSTANCE.getUntypedBaseDataDescription(),
				DefinitionsPackage.eINSTANCE.getEnumDataDescription(),
				DefinitionsPackage.eINSTANCE.getStructuredDataDescription(),
				DefinitionsPackage.eINSTANCE.getEnumDefinition(),
				DefinitionsPackage.eINSTANCE.getEnumLiteralDefinition()
			 );
	}
}