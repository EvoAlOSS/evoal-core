/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator;

import de.evoal.languages.v202704.base.expressions.Instance;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Split Write Statement</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * 
 * Divides the rows of the pipelines among several files with a split scheme.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.generator.SplitWriteStatement#getScheme <em>Scheme</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.SplitWriteStatement#getTargets <em>Targets</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getSplitWriteStatement()
 * @model
 * @generated
 */
public interface SplitWriteStatement extends WriteStatement
{
	/**
	 * Returns the value of the '<em><b>Scheme</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The split scheme, an instance of a type that extends 'split-scheme'.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Scheme</em>' containment reference.
	 * @see #setScheme(Instance)
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getSplitWriteStatement_Scheme()
	 * @model containment="true" required="true"
	 * @generated
	 */
	Instance getScheme();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.SplitWriteStatement#getScheme <em>Scheme</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Scheme</em>' containment reference.
	 * @see #getScheme()
	 * @generated
	 */
	void setScheme(Instance value);

	/**
	 * Returns the value of the '<em><b>Targets</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.generator.SplitTarget}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The files and their shares of the rows, in this order.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Targets</em>' containment reference list.
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getSplitWriteStatement_Targets()
	 * @model containment="true" required="true"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<SplitTarget> getTargets();

} // SplitWriteStatement
