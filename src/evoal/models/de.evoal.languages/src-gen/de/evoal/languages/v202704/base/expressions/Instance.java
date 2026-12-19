/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.expressions;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Instance</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.Instance#getDefinition <em>Definition</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.expressions.Instance#getAttributes <em>Attributes</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getInstance()
 * @model
 * @generated
 */
public interface Instance extends Literal
{
	/**
	 * Returns the value of the '<em><b>Definition</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Definition</em>' reference.
	 * @see #setDefinition(ClassDefinition)
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getInstance_Definition()
	 * @model required="true"
	 * @generated
	 */
	ClassDefinition getDefinition();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.expressions.Instance#getDefinition <em>Definition</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Definition</em>' reference.
	 * @see #getDefinition()
	 * @generated
	 */
	void setDefinition(ClassDefinition value);

	/**
	 * Returns the value of the '<em><b>Attributes</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.expressions.Attribute}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Attributes</em>' containment reference list.
	 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage#getInstance_Attributes()
	 * @model containment="true"
	 * @generated
	 */
	EList<Attribute> getAttributes();

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model nameRequired="true"
	 *        annotation="https://typemf.dev/generator body='return this.getAttributes().find(attribute =&gt; attribute.getDefinition()?.getName() === name);'"
	 * @generated
	 */
	Attribute findAttribute(String name);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model definitionRequired="true"
	 *        annotation="https://typemf.dev/generator body='return this.getAttributes().find(attribute =&gt; attribute.getDefinition() === definition);' dispatch='typeof nameOrDefinition !== \'string\''"
	 * @generated
	 */
	Attribute findAttribute(AttributeDefinition definition);

} // Instance
