package de.evoal.languages.mll.dsl.scoping;

import com.google.inject.Singleton;

import de.evoal.languages.utils.scoping.FilteringResourceDescriptionsStrategy;
import de.evoal.languages.v202704.mll.MllPackage;

@Singleton
public class MachineLearningLanguageResourceDescriptionStrategy extends FilteringResourceDescriptionsStrategy {
	public MachineLearningLanguageResourceDescriptionStrategy() {
		super(
				MllPackage.eINSTANCE.getMachineLearningModule()
			 );
	}
}