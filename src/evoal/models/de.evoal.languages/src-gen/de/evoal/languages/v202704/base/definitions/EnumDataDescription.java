/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.definitions;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Enum Data Description</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A data description whose values are the literals of an enum.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.EnumDataDescription#getType <em>Type</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getEnumDataDescription()
 * @model
 * @generated
 */
public interface EnumDataDescription extends BaseDataDescription
{
	/**
	 * Returns the value of the '<em><b>Type</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The enum whose literals are the values of the data.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Type</em>' reference.
	 * @see #setType(EnumDefinition)
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getEnumDataDescription_Type()
	 * @model required="true"
	 * @generated
	 */
	EnumDefinition getType();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.definitions.EnumDataDescription#getType <em>Type</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Type</em>' reference.
	 * @see #getType()
	 * @generated
	 */
	void setType(EnumDefinition value);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Returns the scale of the enum, or null if there is no enum.
	 * <!-- end-model-doc -->
	 * @model kind="operation" required="true"
	 *        annotation="https://typemf.dev/generator body='// undefined without an enum, as null in Java, although the lower bound is 1\nreturn this.getType()?.getScale() as ScaleType;'"
	 * @generated
	 */
	ScaleType getScale();

} // EnumDataDescription
