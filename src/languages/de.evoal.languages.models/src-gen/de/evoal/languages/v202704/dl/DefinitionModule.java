/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.dl;

import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Definition Module</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Root element of the model allowing to define instances, functions
 * and data.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.dl.DefinitionModule#getTypes <em>Types</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.dl.DefinitionModule#getFunctions <em>Functions</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.dl.DefinitionModule#getConstants <em>Constants</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.dl.DefinitionModule#getEnums <em>Enums</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.dl.DlPackage#getDefinitionModule()
 * @model
 * @generated
 */
public interface DefinitionModule extends de.evoal.languages.v202704.base.Module
{
	/**
	 * Returns the value of the '<em><b>Types</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.ClassDefinition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * List of all available types.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Types</em>' containment reference list.
	 * @see de.evoal.languages.v202704.dl.DlPackage#getDefinitionModule_Types()
	 * @model containment="true" ordered="false"
	 * @generated
	 */
	EList<ClassDefinition> getTypes();

	/**
	 * Returns the value of the '<em><b>Functions</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.FunctionDefinition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * List of all available functions in this definition model.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Functions</em>' containment reference list.
	 * @see de.evoal.languages.v202704.dl.DlPackage#getDefinitionModule_Functions()
	 * @model containment="true" ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<FunctionDefinition> getFunctions();

	/**
	 * Returns the value of the '<em><b>Constants</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.ConstantDefinition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Constants</em>' containment reference list.
	 * @see de.evoal.languages.v202704.dl.DlPackage#getDefinitionModule_Constants()
	 * @model containment="true"
	 * @generated
	 */
	EList<ConstantDefinition> getConstants();

	/**
	 * Returns the value of the '<em><b>Enums</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.EnumDefinition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Enums</em>' containment reference list.
	 * @see de.evoal.languages.v202704.dl.DlPackage#getDefinitionModule_Enums()
	 * @model containment="true" ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<EnumDefinition> getEnums();

} // DefinitionModule
