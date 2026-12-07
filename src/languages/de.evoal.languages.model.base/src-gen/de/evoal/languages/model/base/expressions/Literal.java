/**
 * (c) EvoAl Project
 */
package de.evoal.languages.model.base.expressions;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Literal</b></em>'.
 * <!-- end-user-doc -->
 *
 *
 * @see de.evoal.languages.model.base.expressions.ExpressionsPackage#getLiteral()
 * @model abstract="true"
 * @generated
 */
public interface Literal extends ConstantExpression
{
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model kind="operation" required="true"
	 * @generated
	 */
	Object getValue();

} // Literal
