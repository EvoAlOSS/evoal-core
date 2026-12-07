/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.expressions;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Attribute Reference</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Reads an attribute of the object that a constraint checks, e.g. self.'lower', or of an object in one of its attributes, e.g. self.'range'.'lower'.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.AttributeReference#getTarget <em>Target</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.AttributeReference#getAttribute <em>Attribute</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getAttributeReference()
 * @model
 * @generated
 */
public interface AttributeReference extends ReadExpression
{
	/**
	 * Returns the value of the '<em><b>Target</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The reference to the object whose attribute is read, e.g. self.'range' in self.'range'.'lower', or null for the checked object itself.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Target</em>' containment reference.
	 * @see #setTarget(AttributeReference)
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getAttributeReference_Target()
	 * @model containment="true"
	 * @generated
	 */
	AttributeReference getTarget();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.expressions.AttributeReference#getTarget <em>Target</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Target</em>' containment reference.
	 * @see #getTarget()
	 * @generated
	 */
	void setTarget(AttributeReference value);

	/**
	 * Returns the value of the '<em><b>Attribute</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The attribute that is read.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Attribute</em>' reference.
	 * @see #setAttribute(AttributeDefinition)
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getAttributeReference_Attribute()
	 * @model required="true"
	 * @generated
	 */
	AttributeDefinition getAttribute();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.expressions.AttributeReference#getAttribute <em>Attribute</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Attribute</em>' reference.
	 * @see #getAttribute()
	 * @generated
	 */
	void setAttribute(AttributeDefinition value);

} // AttributeReference
