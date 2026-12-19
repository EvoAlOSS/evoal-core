/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.expressions;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Number Literal</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.NumberLiteral#getPrefix <em>Prefix</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getNumberLiteral()
 * @model abstract="true"
 * @generated
 */
public interface NumberLiteral extends Literal
{
	/**
	 * Returns the value of the '<em><b>Prefix</b></em>' attribute.
	 * The default value is <code>"None"</code>.
	 * The literals are from the enumeration {@link de.evoal.languages.v202704.base.expressions.SiPrefix}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Prefix</em>' attribute.
	 * @see de.evoal.languages.v202704.base.expressions.SiPrefix
	 * @see #setPrefix(SiPrefix)
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getNumberLiteral_Prefix()
	 * @model default="None" required="true"
	 * @generated
	 */
	SiPrefix getPrefix();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.expressions.NumberLiteral#getPrefix <em>Prefix</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Prefix</em>' attribute.
	 * @see de.evoal.languages.v202704.base.expressions.SiPrefix
	 * @see #getPrefix()
	 * @generated
	 */
	void setPrefix(SiPrefix value);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model kind="operation" dataType="de.evoal.languages.v202704.base.expressions.Number" required="true"
	 * @generated
	 */
	Number getValue();

} // NumberLiteral
