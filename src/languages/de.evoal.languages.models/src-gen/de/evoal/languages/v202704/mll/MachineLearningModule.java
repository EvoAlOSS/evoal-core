/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.mll;

import de.evoal.languages.v202704.base.expressions.Instance;

import de.evoal.languages.v202704.execution.Block;

import de.evoal.languages.v202704.generator.PipelineDefinition;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Machine Learning Module</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Entry point for the model.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getTask <em>Task</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getValidation <em>Validation</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getPreparation <em>Preparation</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getModel <em>Model</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getGof <em>Gof</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getLearningUseCase <em>Learning Use Case</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getPredictionUseCase <em>Prediction Use Case</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getTestingUseCase <em>Testing Use Case</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.mll.MachineLearningModule#getResamplingUseCase <em>Resampling Use Case</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule()
 * @model
 * @generated
 */
public interface MachineLearningModule extends de.evoal.languages.v202704.base.Module
{
	/**
	 * Returns the value of the '<em><b>Task</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * An abstract description of the learning task.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Task</em>' containment reference.
	 * @see #setTask(TaskDescription)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_Task()
	 * @model containment="true" required="true"
	 * @generated
	 */
	TaskDescription getTask();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getTask <em>Task</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Task</em>' containment reference.
	 * @see #getTask()
	 * @generated
	 */
	void setTask(TaskDescription value);

	/**
	 * Returns the value of the '<em><b>Validation</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The data validation pipeline. It is empty if the module leaves the section out.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Validation</em>' containment reference.
	 * @see #setValidation(PipelineDefinition)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_Validation()
	 * @model containment="true" required="true"
	 * @generated
	 */
	PipelineDefinition getValidation();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getValidation <em>Validation</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Validation</em>' containment reference.
	 * @see #getValidation()
	 * @generated
	 */
	void setValidation(PipelineDefinition value);

	/**
	 * Returns the value of the '<em><b>Preparation</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The data preparation pipeline. It is empty if the module leaves the section out.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Preparation</em>' containment reference.
	 * @see #setPreparation(PipelineDefinition)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_Preparation()
	 * @model containment="true" required="true"
	 * @generated
	 */
	PipelineDefinition getPreparation();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getPreparation <em>Preparation</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Preparation</em>' containment reference.
	 * @see #getPreparation()
	 * @generated
	 */
	void setPreparation(PipelineDefinition value);

	/**
	 * Returns the value of the '<em><b>Model</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The actual model configuration to use.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Model</em>' containment reference.
	 * @see #setModel(Instance)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_Model()
	 * @model containment="true" required="true"
	 * @generated
	 */
	Instance getModel();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getModel <em>Model</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Model</em>' containment reference.
	 * @see #getModel()
	 * @generated
	 */
	void setModel(Instance value);

	/**
	 * Returns the value of the '<em><b>Gof</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The goodness of fit pipeline. It is empty if the module leaves the section out.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Gof</em>' containment reference.
	 * @see #setGof(Block)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_Gof()
	 * @model containment="true" required="true"
	 * @generated
	 */
	Block getGof();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getGof <em>Gof</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Gof</em>' containment reference.
	 * @see #getGof()
	 * @generated
	 */
	void setGof(Block value);

	/**
	 * Returns the value of the '<em><b>Learning Use Case</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The learning use-case pipeline; derived from the learning task if the
	 *   module does not write it out.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Learning Use Case</em>' containment reference.
	 * @see #setLearningUseCase(Block)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_LearningUseCase()
	 * @model containment="true"
	 * @generated
	 */
	Block getLearningUseCase();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getLearningUseCase <em>Learning Use Case</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Learning Use Case</em>' containment reference.
	 * @see #getLearningUseCase()
	 * @generated
	 */
	void setLearningUseCase(Block value);

	/**
	 * Returns the value of the '<em><b>Prediction Use Case</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The prediction use-case pipeline; derived from the learning task if the
	 *   module does not write it out.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Prediction Use Case</em>' containment reference.
	 * @see #setPredictionUseCase(PipelineDefinition)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_PredictionUseCase()
	 * @model containment="true"
	 * @generated
	 */
	PipelineDefinition getPredictionUseCase();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getPredictionUseCase <em>Prediction Use Case</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Prediction Use Case</em>' containment reference.
	 * @see #getPredictionUseCase()
	 * @generated
	 */
	void setPredictionUseCase(PipelineDefinition value);

	/**
	 * Returns the value of the '<em><b>Testing Use Case</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The testing use case: assesses the learned model on the test data; derived
	 *   from the learning task if the module does not write it out and the task has test data.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Testing Use Case</em>' containment reference.
	 * @see #setTestingUseCase(Block)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_TestingUseCase()
	 * @model containment="true"
	 * @generated
	 */
	Block getTestingUseCase();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getTestingUseCase <em>Testing Use Case</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Testing Use Case</em>' containment reference.
	 * @see #getTestingUseCase()
	 * @generated
	 */
	void setTestingUseCase(Block value);

	/**
	 * Returns the value of the '<em><b>Resampling Use Case</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * The resampling use case: assesses the learning on parts of the training data;
	 *   derived from the learning task if the module does not write it out and the task
	 *   states resampling schemes.
	 * 
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Resampling Use Case</em>' containment reference.
	 * @see #setResamplingUseCase(Block)
	 * @see de.evoal.languages.v202704.mll.MllPackage#getMachineLearningModule_ResamplingUseCase()
	 * @model containment="true"
	 * @generated
	 */
	Block getResamplingUseCase();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.mll.MachineLearningModule#getResamplingUseCase <em>Resampling Use Case</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Resampling Use Case</em>' containment reference.
	 * @see #getResamplingUseCase()
	 * @generated
	 */
	void setResamplingUseCase(Block value);

} // MachineLearningModule
