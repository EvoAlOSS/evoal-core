/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.expressions;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Integer Literal</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.IntegerLiteral#getLiteral <em>Literal</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getIntegerLiteral()
 * @model
 * @generated
 */
public interface IntegerLiteral extends NumberLiteral
{
	/**
	 * Returns the value of the '<em><b>Literal</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Literal</em>' attribute.
	 * @see #setLiteral(int)
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getIntegerLiteral_Literal()
	 * @model required="true"
	 * @generated
	 */
	int getLiteral();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.expressions.IntegerLiteral#getLiteral <em>Literal</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Literal</em>' attribute.
	 * @see #getLiteral()
	 * @generated
	 */
	void setLiteral(int value);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The value of the literal scaled by its SI prefix: an integer if the scaled value is a whole number in the range of a Java int (e.g. 5k, 3000m), a real number otherwise (e.g. 100µ, 1500m, 5G).
	 * <!-- end-model-doc -->
	 * @model kind="operation" dataType="de.evoal.languages.v202704.base.expressions.Number" required="true"
	 *        annotation="https://typemf.dev/generator documentation='The value of the literal scaled exactly by its SI prefix, e.g. 5k is 5000, 3000m is 3, 100\265 is 1.0E-4 and 1500m is 1.5. Java returns a whole number in the range of a Java int as an Integer, TypeScript has only number. An unknown SI prefix or a value that is not finite throws an Error that names the literal.' body='// scale exactly as Java\'s BigDecimal: the prefix shifts the exponent of the decimal text and Number() rounds once, e.g. 100\265 is 1.0E-4 and 3000m is 3\nconst prefix = getExpressionsPackageRef().getSiPrefix().getEEnumLiteralByLiteral(this.getPrefix());\nif(prefix === undefined) {\n  throw new Error(`Unknown SI prefix ${this.getPrefix()} of the integer literal ${this.getLiteral()}`);\n}\nconst value = Number(`${this.getLiteral()}e${prefix.getValue()}`);\nif(!Number.isFinite(value)) {\n  throw new Error(`The value of the integer literal ${this.getLiteral()} with the SI prefix ${this.getPrefix()} is not finite`);\n}\nreturn value;'"
	 * @generated
	 */
	Number getValue();

} // IntegerLiteral
