/**
 * Copyright Text	(c) EvoAl project
 */
package de.evoal.models.v202704.optimisation.execution.util;

import de.evoal.models.core.cdi.EvoalComponent;

import de.evoal.models.v202704.optimisation.execution.*;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;

import org.eclipse.emf.common.notify.impl.AdapterFactoryImpl;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * The <b>Adapter Factory</b> for the model.
 * It provides an adapter <code>createXXX</code> method for each class of the model.
 * <!-- end-user-doc -->
 * @see de.evoal.models.v202704.optimisation.execution.ExecutionPackage
 * @generated
 */
public class ExecutionAdapterFactory extends AdapterFactoryImpl
{
	/**
	 * The cached model package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected static ExecutionPackage modelPackage;

	/**
	 * Creates an instance of the adapter factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public ExecutionAdapterFactory()
	{
		if (modelPackage == null)
		{
			modelPackage = ExecutionPackage.eINSTANCE;
		}
	}

	/**
	 * Returns whether this factory is applicable for the type of the object.
	 * <!-- begin-user-doc -->
	 * This implementation returns <code>true</code> if the object is either the model's package or is an instance object of the model.
	 * <!-- end-user-doc -->
	 * @return whether this factory is applicable for the type of the object.
	 * @generated
	 */
	@Override
	public boolean isFactoryForType(Object object)
	{
		if (object == modelPackage)
		{
			return true;
		}
		if (object instanceof EObject)
		{
			return ((EObject)object).eClass().getEPackage() == modelPackage;
		}
		return false;
	}

	/**
	 * The switch that delegates to the <code>createXXX</code> methods.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ExecutionSwitch<Adapter> modelSwitch =
		new ExecutionSwitch<Adapter>()
		{
			@Override
			public Adapter caseOptimisationFunction(OptimisationFunction object)
			{
				return createOptimisationFunctionAdapter();
			}
			@Override
			public Adapter caseTerminationCriterion(TerminationCriterion object)
			{
				return createTerminationCriterionAdapter();
			}
			@Override
			public Adapter caseSelection(Selection object)
			{
				return createSelectionAdapter();
			}
			@Override
			public Adapter caseOptimisationValue(OptimisationValue object)
			{
				return createOptimisationValueAdapter();
			}
			@Override
			public Adapter caseOptimisationValueWithDistance(OptimisationValueWithDistance object)
			{
				return createOptimisationValueWithDistanceAdapter();
			}
			@Override
			public <T extends EvoalComponent<T>> Adapter caseEvoalComponent(EvoalComponent<T> object)
			{
				return createEvoalComponentAdapter();
			}
			@Override
			public <T> Adapter caseComparable(Comparable<T> object)
			{
				return createComparableAdapter();
			}
			@Override
			public Adapter defaultCase(EObject object)
			{
				return createEObjectAdapter();
			}
		};

	/**
	 * Creates an adapter for the <code>target</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param target the object to adapt.
	 * @return the adapter for the <code>target</code>.
	 * @generated
	 */
	@Override
	public Adapter createAdapter(Notifier target)
	{
		return modelSwitch.doSwitch((EObject)target);
	}


	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.models.v202704.optimisation.execution.OptimisationFunction <em>Optimisation Function</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.models.v202704.optimisation.execution.OptimisationFunction
	 * @generated
	 */
	public Adapter createOptimisationFunctionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.models.v202704.optimisation.execution.TerminationCriterion <em>Termination Criterion</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.models.v202704.optimisation.execution.TerminationCriterion
	 * @generated
	 */
	public Adapter createTerminationCriterionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.models.v202704.optimisation.execution.Selection <em>Selection</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.models.v202704.optimisation.execution.Selection
	 * @generated
	 */
	public Adapter createSelectionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.models.v202704.optimisation.execution.OptimisationValue <em>Optimisation Value</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.models.v202704.optimisation.execution.OptimisationValue
	 * @generated
	 */
	public Adapter createOptimisationValueAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance <em>Optimisation Value With Distance</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.models.v202704.optimisation.execution.OptimisationValueWithDistance
	 * @generated
	 */
	public Adapter createOptimisationValueWithDistanceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.models.core.cdi.EvoalComponent <em>Evoal Component</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.models.core.cdi.EvoalComponent
	 * @generated
	 */
	public Adapter createEvoalComponentAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link java.lang.Comparable <em>Comparable</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see java.lang.Comparable
	 * @generated
	 */
	public Adapter createComparableAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for the default case.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @generated
	 */
	public Adapter createEObjectAdapter()
	{
		return null;
	}

} //ExecutionAdapterFactory
