/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.definitions;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EAnnotation;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Definition</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Base class for all definitions.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.Definition#getName <em>Name</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.Definition#getEAnnotations <em>EAnnotations</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getDefinition()
 * @model abstract="true"
 * @generated
 */
public interface Definition extends Constrained
{
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The name of the type.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getDefinition_Name()
	 * @model
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.definitions.Definition#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>EAnnotations</b></em>' reference list.
	 * The list contents are of type {@link org.eclipse.emf.ecore.EAnnotation}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Links to the elements of the runtime model. They are not saved.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>EAnnotations</em>' reference list.
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getDefinition_EAnnotations()
	 * @model transient="true" ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<EAnnotation> getEAnnotations();

} // Definition
