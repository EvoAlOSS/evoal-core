/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.execution;

import de.evoal.languages.v202704.base.expressions.Call;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Call Statement</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * 
 * A call of a built-in function (specified in a dl file) as a statement.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.execution.CallStatement#getCall <em>Call</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.execution.ExecutionPackage#getCallStatement()
 * @model
 * @generated
 */
public interface CallStatement extends Statement
{
	/**
	 * Returns the value of the '<em><b>Call</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The call.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Call</em>' containment reference.
	 * @see #setCall(Call)
	 * @see de.evoal.languages.v202704.execution.ExecutionPackage#getCallStatement_Call()
	 * @model containment="true" required="true"
	 * @generated
	 */
	Call getCall();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.execution.CallStatement#getCall <em>Call</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Call</em>' containment reference.
	 * @see #getCall()
	 * @generated
	 */
	void setCall(Call value);

} // CallStatement
