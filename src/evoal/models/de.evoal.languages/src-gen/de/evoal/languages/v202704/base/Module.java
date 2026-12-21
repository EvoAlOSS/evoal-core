/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base;

import de.evoal.languages.v202704.base.definitions.ConstantDefinition;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Module</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * *
 * Base class of all modules (entry points to the different language models).
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.Module#getImports <em>Imports</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.Module#getName <em>Name</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.Module#getConstants <em>Constants</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.BasePackage#getModule()
 * @model abstract="true"
 * @generated
 */
public interface Module extends EObject
{
	/**
	 * Returns the value of the '<em><b>Imports</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.Import}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The imports of the module: each names another module whose elements this module can use.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Imports</em>' containment reference list.
	 * @see de.evoal.languages.v202704.base.BasePackage#getModule_Imports()
	 * @model containment="true"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<Import> getImports();

	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * Module name.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see de.evoal.languages.v202704.base.BasePackage#getModule_Name()
	 * @model required="true"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.Module#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Constants</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.ConstantDefinition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The constants of the module, which this module and the modules that import it can use.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Constants</em>' containment reference list.
	 * @see de.evoal.languages.v202704.base.BasePackage#getModule_Constants()
	 * @model containment="true"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<ConstantDefinition> getConstants();

} // Module
