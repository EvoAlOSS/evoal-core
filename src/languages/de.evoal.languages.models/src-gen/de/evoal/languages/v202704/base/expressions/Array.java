/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.expressions;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Array</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.Array#getValues <em>Values</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getArray()
 * @model
 * @generated
 */
public interface Array extends Expression
{
	/**
	 * Returns the value of the '<em><b>Values</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.expressions.Expression}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Values</em>' containment reference list.
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getArray_Values()
	 * @model containment="true"
	 * @generated
	 */
	EList<Expression> getValues();

} // Array
