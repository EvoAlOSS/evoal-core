/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.definitions;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Structured Data Description</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Representation for structured data descriptions.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.StructuredDataDescription#getType <em>Type</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getStructuredDataDescription()
 * @model
 * @generated
 */
public interface StructuredDataDescription extends DataDescription
{
	/**
	 * Returns the value of the '<em><b>Type</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Type</em>' reference.
	 * @see #setType(ClassDefinition)
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getStructuredDataDescription_Type()
	 * @model required="true"
	 * @generated
	 */
	ClassDefinition getType();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.definitions.StructuredDataDescription#getType <em>Type</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Type</em>' reference.
	 * @see #getType()
	 * @generated
	 */
	void setType(ClassDefinition value);

} // StructuredDataDescription
