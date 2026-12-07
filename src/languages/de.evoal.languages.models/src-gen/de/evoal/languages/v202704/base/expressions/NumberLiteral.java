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
 *   <li>{@link de.evoal.languages.v202704.base.expressions.NumberLiteral#getFactor <em>Factor</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getNumberLiteral()
 * @model abstract="true"
 * @generated
 */
public interface NumberLiteral extends Literal
{
	/**
	 * Returns the value of the '<em><b>Factor</b></em>' attribute.
	 * The default value is <code>"None"</code>.
	 * The literals are from the enumeration {@link de.evoal.languages.v202704.base.expressions.Factor}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Factor</em>' attribute.
	 * @see de.evoal.languages.v202704.base.expressions.Factor
	 * @see #setFactor(Factor)
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getNumberLiteral_Factor()
	 * @model default="None" required="true"
	 * @generated
	 */
	Factor getFactor();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.expressions.NumberLiteral#getFactor <em>Factor</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Factor</em>' attribute.
	 * @see de.evoal.languages.v202704.base.expressions.Factor
	 * @see #getFactor()
	 * @generated
	 */
	void setFactor(Factor value);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model kind="operation" dataType="de.evoal.languages.v202704.base.expressions.Number" required="true"
	 * @generated
	 */
	Number getValue();

} // NumberLiteral
