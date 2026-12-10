/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator;

import de.evoal.languages.v202704.base.expressions.Literal;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Step</b></em>'.
 * <!-- end-user-doc -->
 *
 *
 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getStep()
 * @model abstract="true"
 * @generated
 */
public interface Step extends Literal
{
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model kind="operation" required="true"
	 *        annotation="https://typemf.dev/generator body='return this;'"
	 * @generated
	 */
	Step getValue();

} // Step
