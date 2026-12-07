/**
 * (c) EvoAl Project
 */
package de.evoal.languages.model.dynamic.impl;

import de.evoal.languages.model.dynamic.DynamicPackage;
import de.evoal.languages.model.dynamic.Mapping;

import org.eclipse.emf.ecore.EClass;

import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Mapping</b></em>'.
 * <!-- end-user-doc -->
 *
 * @generated
 */
public abstract class MappingImpl extends MinimalEObjectImpl.Container implements Mapping
{
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected MappingImpl()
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
		return DynamicPackage.Literals.MAPPING;
	}

} //MappingImpl
