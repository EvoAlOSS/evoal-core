/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.mll;

import de.evoal.languages.v202704.base.definitions.DataDescription;

import de.evoal.languages.v202704.base.expressions.Instance;

import de.evoal.languages.v202704.execution.NamedVariable;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Task Description</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * 
 * Definition of a learning task.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.mll.TaskDescription#getInputs <em>Inputs</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.TaskDescription#getOutputs <em>Outputs</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.TaskDescription#getLearningData <em>Learning Data</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.TaskDescription#getTestingData <em>Testing Data</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.TaskDescription#getResampling <em>Resampling</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.TaskDescription#getModelFile <em>Model File</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.TaskDescription#getGofFile <em>Gof File</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription()
 * @model
 * @generated
 */
public interface TaskDescription extends NamedVariable
{
	/**
	 * Returns the value of the '<em><b>Inputs</b></em>' reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.DataDescription}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The inputs of the learning task.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Inputs</em>' reference list.
	 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription_Inputs()
	 * @model required="true" ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<DataDescription> getInputs();

	/**
	 * Returns the value of the '<em><b>Outputs</b></em>' reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.DataDescription}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The outputs of the learning task.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Outputs</em>' reference list.
	 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription_Outputs()
	 * @model required="true" ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<DataDescription> getOutputs();

	/**
	 * Returns the value of the '<em><b>Learning Data</b></em>' attribute list.
	 * The list contents are of type {@link java.lang.String}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * A set of files (or directories) containing learning data.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Learning Data</em>' attribute list.
	 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription_LearningData()
	 * @model required="true" ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<String> getLearningData();

	/**
	 * Returns the value of the '<em><b>Testing Data</b></em>' attribute list.
	 * The list contents are of type {@link java.lang.String}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * A set of files (or directories) containing test data.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Testing Data</em>' attribute list.
	 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription_TestingData()
	 * @model ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<String> getTestingData();

	/**
	 * Returns the value of the '<em><b>Resampling</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.expressions.Instance}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The resampling schemes that assess the learned model on the training data
	 *   (assessing with [...]), instances of 'resampling-scheme'.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Resampling</em>' containment reference list.
	 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription_Resampling()
	 * @model containment="true"
	 * @generated
	 */
	EList<Instance> getResampling();

	/**
	 * Returns the value of the '<em><b>Model File</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The filename of the learned model.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Model File</em>' attribute.
	 * @see #setModelFile(String)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription_ModelFile()
	 * @model required="true"
	 * @generated
	 */
	String getModelFile();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.TaskDescription#getModelFile <em>Model File</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Model File</em>' attribute.
	 * @see #getModelFile()
	 * @generated
	 */
	void setModelFile(String value);

	/**
	 * Returns the value of the '<em><b>Gof File</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The filename of the GoF file.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Gof File</em>' attribute.
	 * @see #setGofFile(String)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getTaskDescription_GofFile()
	 * @model
	 * @generated
	 */
	String getGofFile();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.TaskDescription#getGofFile <em>Gof File</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Gof File</em>' attribute.
	 * @see #getGofFile()
	 * @generated
	 */
	void setGofFile(String value);

} // TaskDescription
