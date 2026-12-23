/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator;

import de.evoal.languages.v202704.base.expressions.Expression;

import de.evoal.languages.v202704.execution.Statement;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Write Statement</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * 
 * A write statement: it writes the rows of the pipelines into one file or splits them among several.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.generator.WriteStatement#getCount <em>Count</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.WriteStatement#isAll <em>All</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.WriteStatement#getPipelines <em>Pipelines</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getWriteStatement()
 * @model abstract="true"
 * @generated
 */
public interface WriteStatement extends Statement
{
	/**
	 * Returns the value of the '<em><b>Count</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Count</em>' containment reference.
	 * @see #setCount(Expression)
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getWriteStatement_Count()
	 * @model containment="true"
	 * @generated
	 */
	Expression getCount();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.WriteStatement#getCount <em>Count</em>}' containment reference.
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
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getWriteStatement_All()
	 * @model
	 * @generated
	 */
	boolean isAll();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.generator.WriteStatement#isAll <em>All</em>}' attribute.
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
	 * @see de.evoal.languages.v202704.generator.GeneratorPackage#getWriteStatement_Pipelines()
	 * @model annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<PipelineDefinition> getPipelines();

} // WriteStatement
