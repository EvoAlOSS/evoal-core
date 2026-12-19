/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator;

import de.evoal.languages.v202704.base.expressions.Expression;

import de.evoal.languages.v202704.execution.Statement;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Apply Statement</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.generator.ApplyStatement#getFile <em>File</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.ApplyStatement#getCount <em>Count</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.ApplyStatement#isAll <em>All</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.ApplyStatement#getPipelines <em>Pipelines</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getApplyStatement()
 * @model
 * @generated
 */
public interface ApplyStatement extends Statement
{
	/**
	 * Returns the value of the '<em><b>File</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>File</em>' attribute.
	 * @see #setFile(String)
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getApplyStatement_File()
	 * @model
	 * @generated
	 */
	String getFile();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.ApplyStatement#getFile <em>File</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>File</em>' attribute.
	 * @see #getFile()
	 * @generated
	 */
	void setFile(String value);

	/**
	 * Returns the value of the '<em><b>Count</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Count</em>' containment reference.
	 * @see #setCount(Expression)
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getApplyStatement_Count()
	 * @model containment="true"
	 * @generated
	 */
	Expression getCount();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.ApplyStatement#getCount <em>Count</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Count</em>' containment reference.
	 * @see #getCount()
	 * @generated
	 */
	void setCount(Expression value);

	/**
	 * Returns the value of the '<em><b>All</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>All</em>' attribute.
	 * @see #setAll(boolean)
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getApplyStatement_All()
	 * @model
	 * @generated
	 */
	boolean isAll();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.ApplyStatement#isAll <em>All</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>All</em>' attribute.
	 * @see #isAll()
	 * @generated
	 */
	void setAll(boolean value);

	/**
	 * Returns the value of the '<em><b>Pipelines</b></em>' reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.generator.PipelineDefinition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The pipelines to execute, in this order. A pipeline may occur more than once.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Pipelines</em>' reference list.
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getApplyStatement_Pipelines()
	 * @model annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<PipelineDefinition> getPipelines();

} // ApplyStatement
