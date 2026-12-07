/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.dl;

import org.eclipse.emf.ecore.EFactory;

/**
 * <!-- begin-user-doc -->
 * The <b>Factory</b> for the model.
 * It provides a create method for each non-abstract class of the model.
 * <!-- end-user-doc -->
 * @see de.evoal.languages.v202704.dl.DlPackage
 * @generated
 */
public interface DlFactory extends EFactory
{
	/**
	 * The singleton instance of the factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	DlFactory eINSTANCE = de.evoal.languages.v202704.dl.impl.DlFactoryImpl.init();

	/**
	 * Returns a new object of class '<em>Definition Module</em>'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return a new object of class '<em>Definition Module</em>'.
	 * @generated
	 */
	DefinitionModule createDefinitionModule();

	/**
	 * Returns the package supported by this factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the package supported by this factory.
	 * @generated
	 */
	DlPackage getDlPackage();

} //DlFactory
