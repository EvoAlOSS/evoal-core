/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.execution.impl;

import de.evoal.languages.v202704.base.definitions.impl.ValueDefinitionImpl;

import de.evoal.languages.v202704.execution.ExecutionPackage;
import de.evoal.languages.v202704.execution.NamedVariable;

import org.eclipse.emf.ecore.EClass;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Named Variable</b></em>'.
 * <!-- end-user-doc -->
 *
 * @generated
 */
public class NamedVariableImpl extends ValueDefinitionImpl implements NamedVariable
{
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected NamedVariableImpl()
	{
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass()
	{
		return ExecutionPackage.Literals.NAMED_VARIABLE;
	}

} //NamedVariableImpl
