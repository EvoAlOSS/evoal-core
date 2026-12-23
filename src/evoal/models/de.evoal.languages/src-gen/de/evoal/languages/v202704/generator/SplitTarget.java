/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator;

import de.evoal.languages.v202704.base.expressions.Expression;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Split Target</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * 
 * A file of a split write statement and its share of the rows.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.generator.SplitTarget#getFile <em>File</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.SplitTarget#getShare <em>Share</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getSplitTarget()
 * @model
 * @generated
 */
public interface SplitTarget extends EObject
{
	/**
	 * Returns the value of the '<em><b>File</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>File</em>' attribute.
	 * @see #setFile(String)
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getSplitTarget_File()
	 * @model
	 * @generated
	 */
	String getFile();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.SplitTarget#getFile <em>File</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>File</em>' attribute.
	 * @see #getFile()
	 * @generated
	 */
	void setFile(String value);

	/**
	 * Returns the value of the '<em><b>Share</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The share of the rows, evaluated when the statement runs.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Share</em>' containment reference.
	 * @see #setShare(Expression)
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getSplitTarget_Share()
	 * @model containment="true" required="true"
	 * @generated
	 */
	Expression getShare();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.SplitTarget#getShare <em>Share</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Share</em>' containment reference.
	 * @see #getShare()
	 * @generated
	 */
	void setShare(Expression value);

} // SplitTarget
