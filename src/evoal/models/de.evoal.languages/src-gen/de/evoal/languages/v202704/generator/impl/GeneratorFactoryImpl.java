/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator.impl;

import de.evoal.languages.v202704.generator.*;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

import org.eclipse.emf.ecore.impl.EFactoryImpl;

import org.eclipse.emf.ecore.plugin.EcorePlugin;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Factory</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class GeneratorFactoryImpl extends EFactoryImpl implements GeneratorFactory
{
	/**
	 * Creates the default factory implementation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static GeneratorFactory init()
	{
		try
		{
			GeneratorFactory theGeneratorFactory = (GeneratorFactory)EPackage.Registry.INSTANCE.getEFactory(GeneratorPackage.eNS_URI);
			if (theGeneratorFactory != null)
			{
				return theGeneratorFactory;
			}
		}
		catch (Exception exception)
		{
			EcorePlugin.INSTANCE.log(exception);
		}
		return new GeneratorFactoryImpl();
	}

	/**
	 * Creates an instance of the factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public GeneratorFactoryImpl()
	{
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EObject create(EClass eClass)
	{
		switch (eClass.getClassifierID())
		{
			case GeneratorPackage.GENERATOR_MODULE: return createGeneratorModule();
			case GeneratorPackage.PIPELINE_DEFINITION: return createPipelineDefinition();
			case GeneratorPackage.PIPELINE_STEP: return createPipelineStep();
			case GeneratorPackage.CONCRETE_STEP: return createConcreteStep();
			case GeneratorPackage.APPLY_STATEMENT: return createApplyStatement();
			case GeneratorPackage.SPLIT_WRITE_STATEMENT: return createSplitWriteStatement();
			case GeneratorPackage.SPLIT_TARGET: return createSplitTarget();
			default:
				throw new IllegalArgumentException("The class '" + eClass.getName() + "' is not a valid classifier");
		}
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public GeneratorModule createGeneratorModule()
	{
		GeneratorModuleImpl generatorModule = new GeneratorModuleImpl();
		return generatorModule;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public PipelineDefinition createPipelineDefinition()
	{
		PipelineDefinitionImpl pipelineDefinition = new PipelineDefinitionImpl();
		return pipelineDefinition;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public PipelineStep createPipelineStep()
	{
		PipelineStepImpl pipelineStep = new PipelineStepImpl();
		return pipelineStep;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ConcreteStep createConcreteStep()
	{
		ConcreteStepImpl concreteStep = new ConcreteStepImpl();
		return concreteStep;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ApplyStatement createApplyStatement()
	{
		ApplyStatementImpl applyStatement = new ApplyStatementImpl();
		return applyStatement;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public SplitWriteStatement createSplitWriteStatement()
	{
		SplitWriteStatementImpl splitWriteStatement = new SplitWriteStatementImpl();
		return splitWriteStatement;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public SplitTarget createSplitTarget()
	{
		SplitTargetImpl splitTarget = new SplitTargetImpl();
		return splitTarget;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public GeneratorPackage getGeneratorPackage()
	{
		return (GeneratorPackage)getEPackage();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @deprecated
	 * @generated
	 */
	@Deprecated
	public static GeneratorPackage getPackage()
	{
		return GeneratorPackage.eINSTANCE;
	}

} //GeneratorFactoryImpl
