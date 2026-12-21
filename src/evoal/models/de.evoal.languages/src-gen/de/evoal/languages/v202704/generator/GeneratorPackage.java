/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator;

import de.evoal.languages.v202704.base.BasePackage;

import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;

import de.evoal.languages.v202704.execution.ExecutionPackage;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

/**
 * <!-- begin-user-doc -->
 * The <b>Package</b> for the model.
 * It contains accessors for the meta objects to represent
 * <ul>
 *   <li>each class,</li>
 *   <li>each feature of each class,</li>
 *   <li>each enum,</li>
 *   <li>and each data type</li>
 * </ul>
 * <!-- end-user-doc -->
 * @see de.evoal.languages.v202704.generator.GeneratorFactory
 * @model kind="package"
 * @generated
 */
public interface GeneratorPackage extends EPackage
{
	/**
	 * The package name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNAME = "generator";

	/**
	 * The package namespace URI.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_URI = "https://evoal.de/v202704/languages/generator";

	/**
	 * The package namespace name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	String eNS_PREFIX = "gen";

	/**
	 * The singleton instance of the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	GeneratorPackage eINSTANCE = de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl.init();

	/**
	 * The meta object id for the '{@link de.evoal.languages.v202704.generator.impl.GeneratorModuleImpl <em>Module</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see de.evoal.languages.v202704.generator.impl.GeneratorModuleImpl
	 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getGeneratorModule()
	 * @generated
	 */
	int GENERATOR_MODULE = 0;

	/**
	 * The feature id for the '<em><b>Imports</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GENERATOR_MODULE__IMPORTS = BasePackage.MODULE__IMPORTS;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GENERATOR_MODULE__NAME = BasePackage.MODULE__NAME;

	/**
	 * The feature id for the '<em><b>Constants</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GENERATOR_MODULE__CONSTANTS = BasePackage.MODULE__CONSTANTS;

	/**
	 * The feature id for the '<em><b>Pipelines</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GENERATOR_MODULE__PIPELINES = BasePackage.MODULE_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Body</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GENERATOR_MODULE__BODY = BasePackage.MODULE_FEATURE_COUNT + 1;

	/**
	 * The number of structural features of the '<em>Module</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int GENERATOR_MODULE_FEATURE_COUNT = BasePackage.MODULE_FEATURE_COUNT + 2;

	/**
	 * The meta object id for the '{@link de.evoal.languages.v202704.generator.impl.PipelineDefinitionImpl <em>Pipeline Definition</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see de.evoal.languages.v202704.generator.impl.PipelineDefinitionImpl
	 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getPipelineDefinition()
	 * @generated
	 */
	int PIPELINE_DEFINITION = 1;

	/**
	 * The feature id for the '<em><b>Constraints</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PIPELINE_DEFINITION__CONSTRAINTS = ExecutionPackage.NAMED_VARIABLE__CONSTRAINTS;

	/**
	 * The feature id for the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PIPELINE_DEFINITION__NAME = ExecutionPackage.NAMED_VARIABLE__NAME;

	/**
	 * The feature id for the '<em><b>EAnnotations</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PIPELINE_DEFINITION__EANNOTATIONS = ExecutionPackage.NAMED_VARIABLE__EANNOTATIONS;

	/**
	 * The feature id for the '<em><b>Steps</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PIPELINE_DEFINITION__STEPS = ExecutionPackage.NAMED_VARIABLE_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Pipeline Definition</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PIPELINE_DEFINITION_FEATURE_COUNT = ExecutionPackage.NAMED_VARIABLE_FEATURE_COUNT + 1;

	/**
	 * The meta object id for the '{@link de.evoal.languages.v202704.generator.impl.StepImpl <em>Step</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see de.evoal.languages.v202704.generator.impl.StepImpl
	 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getStep()
	 * @generated
	 */
	int STEP = 2;

	/**
	 * The number of structural features of the '<em>Step</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int STEP_FEATURE_COUNT = ExpressionsPackage.LITERAL_FEATURE_COUNT + 0;

	/**
	 * The meta object id for the '{@link de.evoal.languages.v202704.generator.impl.PipelineStepImpl <em>Pipeline Step</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see de.evoal.languages.v202704.generator.impl.PipelineStepImpl
	 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getPipelineStep()
	 * @generated
	 */
	int PIPELINE_STEP = 3;

	/**
	 * The feature id for the '<em><b>Definition</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PIPELINE_STEP__DEFINITION = STEP_FEATURE_COUNT + 0;

	/**
	 * The number of structural features of the '<em>Pipeline Step</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int PIPELINE_STEP_FEATURE_COUNT = STEP_FEATURE_COUNT + 1;

	/**
	 * The meta object id for the '{@link de.evoal.languages.v202704.generator.impl.ConcreteStepImpl <em>Concrete Step</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see de.evoal.languages.v202704.generator.impl.ConcreteStepImpl
	 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getConcreteStep()
	 * @generated
	 */
	int CONCRETE_STEP = 4;

	/**
	 * The feature id for the '<em><b>Instance</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONCRETE_STEP__INSTANCE = STEP_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Reads</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONCRETE_STEP__READS = STEP_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>Writes</b></em>' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONCRETE_STEP__WRITES = STEP_FEATURE_COUNT + 2;

	/**
	 * The number of structural features of the '<em>Concrete Step</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int CONCRETE_STEP_FEATURE_COUNT = STEP_FEATURE_COUNT + 3;

	/**
	 * The meta object id for the '{@link de.evoal.languages.v202704.generator.impl.ApplyStatementImpl <em>Apply Statement</em>}' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see de.evoal.languages.v202704.generator.impl.ApplyStatementImpl
	 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getApplyStatement()
	 * @generated
	 */
	int APPLY_STATEMENT = 5;

	/**
	 * The feature id for the '<em><b>File</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLY_STATEMENT__FILE = ExecutionPackage.STATEMENT_FEATURE_COUNT + 0;

	/**
	 * The feature id for the '<em><b>Count</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLY_STATEMENT__COUNT = ExecutionPackage.STATEMENT_FEATURE_COUNT + 1;

	/**
	 * The feature id for the '<em><b>All</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLY_STATEMENT__ALL = ExecutionPackage.STATEMENT_FEATURE_COUNT + 2;

	/**
	 * The feature id for the '<em><b>Pipelines</b></em>' reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLY_STATEMENT__PIPELINES = ExecutionPackage.STATEMENT_FEATURE_COUNT + 3;

	/**
	 * The number of structural features of the '<em>Apply Statement</em>' class.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	int APPLY_STATEMENT_FEATURE_COUNT = ExecutionPackage.STATEMENT_FEATURE_COUNT + 4;


	/**
	 * Returns the meta object for class '{@link de.evoal.languages.v202704.generator.GeneratorModule <em>Module</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Module</em>'.
	 * @see de.evoal.languages.v202704.generator.GeneratorModule
	 * @generated
	 */
	EClass getGeneratorModule();

	/**
	 * Returns the meta object for the containment reference list '{@link de.evoal.languages.v202704.generator.GeneratorModule#getPipelines <em>Pipelines</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Pipelines</em>'.
	 * @see de.evoal.languages.v202704.generator.GeneratorModule#getPipelines()
	 * @see #getGeneratorModule()
	 * @generated
	 */
	EReference getGeneratorModule_Pipelines();

	/**
	 * Returns the meta object for the containment reference '{@link de.evoal.languages.v202704.generator.GeneratorModule#getBody <em>Body</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Body</em>'.
	 * @see de.evoal.languages.v202704.generator.GeneratorModule#getBody()
	 * @see #getGeneratorModule()
	 * @generated
	 */
	EReference getGeneratorModule_Body();

	/**
	 * Returns the meta object for class '{@link de.evoal.languages.v202704.generator.PipelineDefinition <em>Pipeline Definition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Pipeline Definition</em>'.
	 * @see de.evoal.languages.v202704.generator.PipelineDefinition
	 * @generated
	 */
	EClass getPipelineDefinition();

	/**
	 * Returns the meta object for the containment reference list '{@link de.evoal.languages.v202704.generator.PipelineDefinition#getSteps <em>Steps</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Steps</em>'.
	 * @see de.evoal.languages.v202704.generator.PipelineDefinition#getSteps()
	 * @see #getPipelineDefinition()
	 * @generated
	 */
	EReference getPipelineDefinition_Steps();

	/**
	 * Returns the meta object for class '{@link de.evoal.languages.v202704.generator.Step <em>Step</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Step</em>'.
	 * @see de.evoal.languages.v202704.generator.Step
	 * @generated
	 */
	EClass getStep();

	/**
	 * Returns the meta object for class '{@link de.evoal.languages.v202704.generator.PipelineStep <em>Pipeline Step</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Pipeline Step</em>'.
	 * @see de.evoal.languages.v202704.generator.PipelineStep
	 * @generated
	 */
	EClass getPipelineStep();

	/**
	 * Returns the meta object for the reference '{@link de.evoal.languages.v202704.generator.PipelineStep#getDefinition <em>Definition</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference '<em>Definition</em>'.
	 * @see de.evoal.languages.v202704.generator.PipelineStep#getDefinition()
	 * @see #getPipelineStep()
	 * @generated
	 */
	EReference getPipelineStep_Definition();

	/**
	 * Returns the meta object for class '{@link de.evoal.languages.v202704.generator.ConcreteStep <em>Concrete Step</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Concrete Step</em>'.
	 * @see de.evoal.languages.v202704.generator.ConcreteStep
	 * @generated
	 */
	EClass getConcreteStep();

	/**
	 * Returns the meta object for the containment reference '{@link de.evoal.languages.v202704.generator.ConcreteStep#getInstance <em>Instance</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Instance</em>'.
	 * @see de.evoal.languages.v202704.generator.ConcreteStep#getInstance()
	 * @see #getConcreteStep()
	 * @generated
	 */
	EReference getConcreteStep_Instance();

	/**
	 * Returns the meta object for the containment reference list '{@link de.evoal.languages.v202704.generator.ConcreteStep#getReads <em>Reads</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Reads</em>'.
	 * @see de.evoal.languages.v202704.generator.ConcreteStep#getReads()
	 * @see #getConcreteStep()
	 * @generated
	 */
	EReference getConcreteStep_Reads();

	/**
	 * Returns the meta object for the containment reference list '{@link de.evoal.languages.v202704.generator.ConcreteStep#getWrites <em>Writes</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference list '<em>Writes</em>'.
	 * @see de.evoal.languages.v202704.generator.ConcreteStep#getWrites()
	 * @see #getConcreteStep()
	 * @generated
	 */
	EReference getConcreteStep_Writes();

	/**
	 * Returns the meta object for class '{@link de.evoal.languages.v202704.generator.ApplyStatement <em>Apply Statement</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for class '<em>Apply Statement</em>'.
	 * @see de.evoal.languages.v202704.generator.ApplyStatement
	 * @generated
	 */
	EClass getApplyStatement();

	/**
	 * Returns the meta object for the attribute '{@link de.evoal.languages.v202704.generator.ApplyStatement#getFile <em>File</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>File</em>'.
	 * @see de.evoal.languages.v202704.generator.ApplyStatement#getFile()
	 * @see #getApplyStatement()
	 * @generated
	 */
	EAttribute getApplyStatement_File();

	/**
	 * Returns the meta object for the containment reference '{@link de.evoal.languages.v202704.generator.ApplyStatement#getCount <em>Count</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the containment reference '<em>Count</em>'.
	 * @see de.evoal.languages.v202704.generator.ApplyStatement#getCount()
	 * @see #getApplyStatement()
	 * @generated
	 */
	EReference getApplyStatement_Count();

	/**
	 * Returns the meta object for the attribute '{@link de.evoal.languages.v202704.generator.ApplyStatement#isAll <em>All</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the attribute '<em>All</em>'.
	 * @see de.evoal.languages.v202704.generator.ApplyStatement#isAll()
	 * @see #getApplyStatement()
	 * @generated
	 */
	EAttribute getApplyStatement_All();

	/**
	 * Returns the meta object for the reference list '{@link de.evoal.languages.v202704.generator.ApplyStatement#getPipelines <em>Pipelines</em>}'.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the meta object for the reference list '<em>Pipelines</em>'.
	 * @see de.evoal.languages.v202704.generator.ApplyStatement#getPipelines()
	 * @see #getApplyStatement()
	 * @generated
	 */
	EReference getApplyStatement_Pipelines();

	/**
	 * Returns the factory that creates the instances of the model.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the factory that creates the instances of the model.
	 * @generated
	 */
	GeneratorFactory getGeneratorFactory();

	/**
	 * <!-- begin-user-doc -->
	 * Defines literals for the meta objects that represent
	 * <ul>
	 *   <li>each class,</li>
	 *   <li>each feature of each class,</li>
	 *   <li>each enum,</li>
	 *   <li>and each data type</li>
	 * </ul>
	 * <!-- end-user-doc -->
	 * @generated
	 */
	interface Literals
	{
		/**
		 * The meta object literal for the '{@link de.evoal.languages.v202704.generator.impl.GeneratorModuleImpl <em>Module</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see de.evoal.languages.v202704.generator.impl.GeneratorModuleImpl
		 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getGeneratorModule()
		 * @generated
		 */
		EClass GENERATOR_MODULE = eINSTANCE.getGeneratorModule();

		/**
		 * The meta object literal for the '<em><b>Pipelines</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference GENERATOR_MODULE__PIPELINES = eINSTANCE.getGeneratorModule_Pipelines();

		/**
		 * The meta object literal for the '<em><b>Body</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference GENERATOR_MODULE__BODY = eINSTANCE.getGeneratorModule_Body();

		/**
		 * The meta object literal for the '{@link de.evoal.languages.v202704.generator.impl.PipelineDefinitionImpl <em>Pipeline Definition</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see de.evoal.languages.v202704.generator.impl.PipelineDefinitionImpl
		 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getPipelineDefinition()
		 * @generated
		 */
		EClass PIPELINE_DEFINITION = eINSTANCE.getPipelineDefinition();

		/**
		 * The meta object literal for the '<em><b>Steps</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference PIPELINE_DEFINITION__STEPS = eINSTANCE.getPipelineDefinition_Steps();

		/**
		 * The meta object literal for the '{@link de.evoal.languages.v202704.generator.impl.StepImpl <em>Step</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see de.evoal.languages.v202704.generator.impl.StepImpl
		 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getStep()
		 * @generated
		 */
		EClass STEP = eINSTANCE.getStep();

		/**
		 * The meta object literal for the '{@link de.evoal.languages.v202704.generator.impl.PipelineStepImpl <em>Pipeline Step</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see de.evoal.languages.v202704.generator.impl.PipelineStepImpl
		 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getPipelineStep()
		 * @generated
		 */
		EClass PIPELINE_STEP = eINSTANCE.getPipelineStep();

		/**
		 * The meta object literal for the '<em><b>Definition</b></em>' reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference PIPELINE_STEP__DEFINITION = eINSTANCE.getPipelineStep_Definition();

		/**
		 * The meta object literal for the '{@link de.evoal.languages.v202704.generator.impl.ConcreteStepImpl <em>Concrete Step</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see de.evoal.languages.v202704.generator.impl.ConcreteStepImpl
		 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getConcreteStep()
		 * @generated
		 */
		EClass CONCRETE_STEP = eINSTANCE.getConcreteStep();

		/**
		 * The meta object literal for the '<em><b>Instance</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CONCRETE_STEP__INSTANCE = eINSTANCE.getConcreteStep_Instance();

		/**
		 * The meta object literal for the '<em><b>Reads</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CONCRETE_STEP__READS = eINSTANCE.getConcreteStep_Reads();

		/**
		 * The meta object literal for the '<em><b>Writes</b></em>' containment reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference CONCRETE_STEP__WRITES = eINSTANCE.getConcreteStep_Writes();

		/**
		 * The meta object literal for the '{@link de.evoal.languages.v202704.generator.impl.ApplyStatementImpl <em>Apply Statement</em>}' class.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @see de.evoal.languages.v202704.generator.impl.ApplyStatementImpl
		 * @see de.evoal.languages.v202704.generator.impl.GeneratorPackageImpl#getApplyStatement()
		 * @generated
		 */
		EClass APPLY_STATEMENT = eINSTANCE.getApplyStatement();

		/**
		 * The meta object literal for the '<em><b>File</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute APPLY_STATEMENT__FILE = eINSTANCE.getApplyStatement_File();

		/**
		 * The meta object literal for the '<em><b>Count</b></em>' containment reference feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference APPLY_STATEMENT__COUNT = eINSTANCE.getApplyStatement_Count();

		/**
		 * The meta object literal for the '<em><b>All</b></em>' attribute feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EAttribute APPLY_STATEMENT__ALL = eINSTANCE.getApplyStatement_All();

		/**
		 * The meta object literal for the '<em><b>Pipelines</b></em>' reference list feature.
		 * <!-- begin-user-doc -->
		 * <!-- end-user-doc -->
		 * @generated
		 */
		EReference APPLY_STATEMENT__PIPELINES = eINSTANCE.getApplyStatement_Pipelines();

	}

} //GeneratorPackage
