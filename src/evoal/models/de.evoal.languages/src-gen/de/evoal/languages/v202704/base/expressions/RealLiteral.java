/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.expressions;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Real Literal</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.RealLiteral#getLiteral <em>Literal</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getRealLiteral()
 * @model
 * @generated
 */
public interface RealLiteral extends NumberLiteral
{
	/**
	 * Returns the value of the '<em><b>Literal</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Literal</em>' attribute.
	 * @see #setLiteral(double)
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getRealLiteral_Literal()
	 * @model required="true"
	 * @generated
	 */
	double getLiteral();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.expressions.RealLiteral#getLiteral <em>Literal</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Literal</em>' attribute.
	 * @see #getLiteral()
	 * @generated
	 */
	void setLiteral(double value);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The value of the literal scaled exactly by its SI prefix.
	 * <!-- end-model-doc -->
	 * @model kind="operation" required="true"
	 *        annotation="https://typemf.dev/generator documentation='The value of the literal scaled exactly by its SI prefix, e.g. 100.0\265 is 1.0E-4. An unknown SI prefix or a value beyond the range of double, of the literal itself or after scaling, throws an Error that names the literal. A value too close to zero for double is 0.' body='// scale exactly as Java\'s BigDecimal: the prefix shifts the exponent of the shortest decimal text of the literal (as Double.toString) and Number() rounds once, e.g. 100.0\265 is 1.0E-4 and not 9.999999999999999E-5\nconst prefix = getExpressionsPackageRef().getSiPrefix().getEEnumLiteralByLiteral(this.getPrefix());\nif(prefix === undefined) {\n  throw new Error(`Unknown SI prefix ${this.getPrefix()} of the real literal ${this.getLiteral()}`);\n}\nconst [mantissa, exponent = \'0\'] = String(this.getLiteral()).split(\'e\');\nconst value = Number(`${mantissa}e${Number(exponent) + prefix.getValue()}`);\nif(!Number.isFinite(value)) {\n  throw new Error(`The value of the real literal ${this.getLiteral()} with the SI prefix ${this.getPrefix()} is not finite`);\n}\nreturn value;'"
	 * @generated
	 */
	Double getValue();

} // RealLiteral
