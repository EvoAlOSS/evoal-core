/**
 * Copyright Text	(c) EvoAl project
 */
package de.evoal.models.v202704.optimisation.memory.impl;

import de.evoal.models.v202704.optimisation.memory.*;

import java.util.Map;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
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
public class MemoryFactoryImpl extends EFactoryImpl implements MemoryFactory
{
	/**
	 * Creates the default factory implementation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static MemoryFactory init()
	{
		try
		{
			MemoryFactory theMemoryFactory = (MemoryFactory)EPackage.Registry.INSTANCE.getEFactory(MemoryPackage.eNS_URI);
			if (theMemoryFactory != null)
			{
				return theMemoryFactory;
			}
		}
		catch (Exception exception)
		{
			EcorePlugin.INSTANCE.log(exception);
		}
		return new MemoryFactoryImpl();
	}

	/**
	 * Creates an instance of the factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public MemoryFactoryImpl()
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
			case MemoryPackage.EXECUTION: return createExecution();
			case MemoryPackage.FITNESS_COMPONENT_DEFINITION: return createFitnessComponentDefinition();
			case MemoryPackage.REPRODUCIBILITY_NOTE: return createReproducibilityNote();
			case MemoryPackage.ITERATION: return createIteration();
			case MemoryPackage.ORDERED_ITERATION_STEP: return createOrderedIterationStep();
			case MemoryPackage.UNORDERED_ITERATION_STEP: return createUnorderedIterationStep();
			case MemoryPackage.RANK: return createRank();
			case MemoryPackage.INDIVIDUAL_RECORD: return createIndividualRecord();
			case MemoryPackage.INDIVIDUAL_STUB: return createIndividualStub();
			case MemoryPackage.IDENTITY: return createIdentity();
			case MemoryPackage.MUTATION: return createMutation();
			case MemoryPackage.RECOMBINATION: return createRecombination();
			case MemoryPackage.REPLACEMENT: return createReplacement();
			case MemoryPackage.INFLUENCE: return createInfluence();
			case MemoryPackage.PROPERTY_ENTRY: return (EObject)createPropertyEntry();
			case MemoryPackage.PROPERTY_DEFINITION: return createPropertyDefinition();
			case MemoryPackage.METRIC_ENTRY: return (EObject)createMetricEntry();
			case MemoryPackage.METRIC_DEFINITION: return createMetricDefinition();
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
	public Object createFromString(EDataType eDataType, String initialValue)
	{
		switch (eDataType.getClassifierID())
		{
			case MemoryPackage.PROPERTY_SCOPE:
				return createPropertyScopeFromString(eDataType, initialValue);
			case MemoryPackage.PROPERTY_VALUE_TYPE:
				return createPropertyValueTypeFromString(eDataType, initialValue);
			case MemoryPackage.METRIC_KIND:
				return createMetricKindFromString(eDataType, initialValue);
			case MemoryPackage.METRIC_VALUE_TYPE:
				return createMetricValueTypeFromString(eDataType, initialValue);
			case MemoryPackage.METRIC_SCOPE:
				return createMetricScopeFromString(eDataType, initialValue);
			default:
				throw new IllegalArgumentException("The datatype '" + eDataType.getName() + "' is not a valid classifier");
		}
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String convertToString(EDataType eDataType, Object instanceValue)
	{
		switch (eDataType.getClassifierID())
		{
			case MemoryPackage.PROPERTY_SCOPE:
				return convertPropertyScopeToString(eDataType, instanceValue);
			case MemoryPackage.PROPERTY_VALUE_TYPE:
				return convertPropertyValueTypeToString(eDataType, instanceValue);
			case MemoryPackage.METRIC_KIND:
				return convertMetricKindToString(eDataType, instanceValue);
			case MemoryPackage.METRIC_VALUE_TYPE:
				return convertMetricValueTypeToString(eDataType, instanceValue);
			case MemoryPackage.METRIC_SCOPE:
				return convertMetricScopeToString(eDataType, instanceValue);
			default:
				throw new IllegalArgumentException("The datatype '" + eDataType.getName() + "' is not a valid classifier");
		}
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Execution createExecution()
	{
		ExecutionImpl execution = new ExecutionImpl();
		return execution;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public FitnessComponentDefinition createFitnessComponentDefinition()
	{
		FitnessComponentDefinitionImpl fitnessComponentDefinition = new FitnessComponentDefinitionImpl();
		return fitnessComponentDefinition;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ReproducibilityNote createReproducibilityNote()
	{
		ReproducibilityNoteImpl reproducibilityNote = new ReproducibilityNoteImpl();
		return reproducibilityNote;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Iteration createIteration()
	{
		IterationImpl iteration = new IterationImpl();
		return iteration;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public OrderedIterationStep createOrderedIterationStep()
	{
		OrderedIterationStepImpl orderedIterationStep = new OrderedIterationStepImpl();
		return orderedIterationStep;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public UnorderedIterationStep createUnorderedIterationStep()
	{
		UnorderedIterationStepImpl unorderedIterationStep = new UnorderedIterationStepImpl();
		return unorderedIterationStep;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Rank createRank()
	{
		RankImpl rank = new RankImpl();
		return rank;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public IndividualRecord createIndividualRecord()
	{
		IndividualRecordImpl individualRecord = new IndividualRecordImpl();
		return individualRecord;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public IndividualStub createIndividualStub()
	{
		IndividualStubImpl individualStub = new IndividualStubImpl();
		return individualStub;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Identity createIdentity()
	{
		IdentityImpl identity = new IdentityImpl();
		return identity;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Mutation createMutation()
	{
		MutationImpl mutation = new MutationImpl();
		return mutation;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Recombination createRecombination()
	{
		RecombinationImpl recombination = new RecombinationImpl();
		return recombination;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Replacement createReplacement()
	{
		ReplacementImpl replacement = new ReplacementImpl();
		return replacement;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Influence createInfluence()
	{
		InfluenceImpl influence = new InfluenceImpl();
		return influence;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Map.Entry<String, Object> createPropertyEntry()
	{
		PropertyEntryImpl propertyEntry = new PropertyEntryImpl();
		return propertyEntry;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public PropertyDefinition createPropertyDefinition()
	{
		PropertyDefinitionImpl propertyDefinition = new PropertyDefinitionImpl();
		return propertyDefinition;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public Map.Entry<String, Number> createMetricEntry()
	{
		MetricEntryImpl metricEntry = new MetricEntryImpl();
		return metricEntry;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public MetricDefinition createMetricDefinition()
	{
		MetricDefinitionImpl metricDefinition = new MetricDefinitionImpl();
		return metricDefinition;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public PropertyScope createPropertyScopeFromString(EDataType eDataType, String initialValue)
	{
		PropertyScope result = PropertyScope.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertPropertyScopeToString(EDataType eDataType, Object instanceValue)
	{
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public PropertyValueType createPropertyValueTypeFromString(EDataType eDataType, String initialValue)
	{
		PropertyValueType result = PropertyValueType.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertPropertyValueTypeToString(EDataType eDataType, Object instanceValue)
	{
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public MetricKind createMetricKindFromString(EDataType eDataType, String initialValue)
	{
		MetricKind result = MetricKind.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertMetricKindToString(EDataType eDataType, Object instanceValue)
	{
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public MetricValueType createMetricValueTypeFromString(EDataType eDataType, String initialValue)
	{
		MetricValueType result = MetricValueType.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertMetricValueTypeToString(EDataType eDataType, Object instanceValue)
	{
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public MetricScope createMetricScopeFromString(EDataType eDataType, String initialValue)
	{
		MetricScope result = MetricScope.get(initialValue);
		if (result == null) throw new IllegalArgumentException("The value '" + initialValue + "' is not a valid enumerator of '" + eDataType.getName() + "'");
		return result;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public String convertMetricScopeToString(EDataType eDataType, Object instanceValue)
	{
		return instanceValue == null ? null : instanceValue.toString();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public MemoryPackage getMemoryPackage()
	{
		return (MemoryPackage)getEPackage();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @deprecated
	 * @generated
	 */
	@Deprecated
	public static MemoryPackage getPackage()
	{
		return MemoryPackage.eINSTANCE;
	}

} //MemoryFactoryImpl
