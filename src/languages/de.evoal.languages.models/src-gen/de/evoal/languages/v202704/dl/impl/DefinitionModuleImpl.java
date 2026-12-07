/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.dl.impl;

import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;

import de.evoal.languages.v202704.base.impl.ModuleImpl;

import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.dl.DlPackage;

import java.util.Collection;

import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Definition Module</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.dl.impl.DefinitionModuleImpl#getTypes <em>Types</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.dl.impl.DefinitionModuleImpl#getFunctions <em>Functions</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.dl.impl.DefinitionModuleImpl#getConstants <em>Constants</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.dl.impl.DefinitionModuleImpl#getEnums <em>Enums</em>}</li>
 * </ul>
 *
 * @generated
 */
public class DefinitionModuleImpl extends ModuleImpl implements DefinitionModule
{
	/**
	 * The cached value of the '{@link #getTypes() <em>Types</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTypes()
	 * @generated
	 * @ordered
	 */
	protected EList<ClassDefinition> types;

	/**
	 * The cached value of the '{@link #getFunctions() <em>Functions</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFunctions()
	 * @generated
	 * @ordered
	 */
	protected EList<FunctionDefinition> functions;

	/**
	 * The cached value of the '{@link #getConstants() <em>Constants</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getConstants()
	 * @generated
	 * @ordered
	 */
	protected EList<ConstantDefinition> constants;

	/**
	 * The cached value of the '{@link #getEnums() <em>Enums</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getEnums()
	 * @generated
	 * @ordered
	 */
	protected EList<EnumDefinition> enums;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected DefinitionModuleImpl()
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
		return DlPackage.Literals.DEFINITION_MODULE;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ClassDefinition> getTypes()
	{
		if (types == null)
		{
			types = new EObjectContainmentEList<ClassDefinition>(ClassDefinition.class, this, DlPackage.DEFINITION_MODULE__TYPES);
		}
		return types;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<FunctionDefinition> getFunctions()
	{
		if (functions == null)
		{
			functions = new EObjectContainmentEList<FunctionDefinition>(FunctionDefinition.class, this, DlPackage.DEFINITION_MODULE__FUNCTIONS);
		}
		return functions;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ConstantDefinition> getConstants()
	{
		if (constants == null)
		{
			constants = new EObjectContainmentEList<ConstantDefinition>(ConstantDefinition.class, this, DlPackage.DEFINITION_MODULE__CONSTANTS);
		}
		return constants;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<EnumDefinition> getEnums()
	{
		if (enums == null)
		{
			enums = new EObjectContainmentEList<EnumDefinition>(EnumDefinition.class, this, DlPackage.DEFINITION_MODULE__ENUMS);
		}
		return enums;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs)
	{
		switch (featureID)
		{
			case DlPackage.DEFINITION_MODULE__TYPES:
				return ((InternalEList<?>)getTypes()).basicRemove(otherEnd, msgs);
			case DlPackage.DEFINITION_MODULE__FUNCTIONS:
				return ((InternalEList<?>)getFunctions()).basicRemove(otherEnd, msgs);
			case DlPackage.DEFINITION_MODULE__CONSTANTS:
				return ((InternalEList<?>)getConstants()).basicRemove(otherEnd, msgs);
			case DlPackage.DEFINITION_MODULE__ENUMS:
				return ((InternalEList<?>)getEnums()).basicRemove(otherEnd, msgs);
		}
		return super.eInverseRemove(otherEnd, featureID, msgs);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType)
	{
		switch (featureID)
		{
			case DlPackage.DEFINITION_MODULE__TYPES:
				return getTypes();
			case DlPackage.DEFINITION_MODULE__FUNCTIONS:
				return getFunctions();
			case DlPackage.DEFINITION_MODULE__CONSTANTS:
				return getConstants();
			case DlPackage.DEFINITION_MODULE__ENUMS:
				return getEnums();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void eSet(int featureID, Object newValue)
	{
		switch (featureID)
		{
			case DlPackage.DEFINITION_MODULE__TYPES:
				getTypes().clear();
				getTypes().addAll((Collection<? extends ClassDefinition>)newValue);
				return;
			case DlPackage.DEFINITION_MODULE__FUNCTIONS:
				getFunctions().clear();
				getFunctions().addAll((Collection<? extends FunctionDefinition>)newValue);
				return;
			case DlPackage.DEFINITION_MODULE__CONSTANTS:
				getConstants().clear();
				getConstants().addAll((Collection<? extends ConstantDefinition>)newValue);
				return;
			case DlPackage.DEFINITION_MODULE__ENUMS:
				getEnums().clear();
				getEnums().addAll((Collection<? extends EnumDefinition>)newValue);
				return;
		}
		super.eSet(featureID, newValue);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eUnset(int featureID)
	{
		switch (featureID)
		{
			case DlPackage.DEFINITION_MODULE__TYPES:
				getTypes().clear();
				return;
			case DlPackage.DEFINITION_MODULE__FUNCTIONS:
				getFunctions().clear();
				return;
			case DlPackage.DEFINITION_MODULE__CONSTANTS:
				getConstants().clear();
				return;
			case DlPackage.DEFINITION_MODULE__ENUMS:
				getEnums().clear();
				return;
		}
		super.eUnset(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean eIsSet(int featureID)
	{
		switch (featureID)
		{
			case DlPackage.DEFINITION_MODULE__TYPES:
				return types != null && !types.isEmpty();
			case DlPackage.DEFINITION_MODULE__FUNCTIONS:
				return functions != null && !functions.isEmpty();
			case DlPackage.DEFINITION_MODULE__CONSTANTS:
				return constants != null && !constants.isEmpty();
			case DlPackage.DEFINITION_MODULE__ENUMS:
				return enums != null && !enums.isEmpty();
		}
		return super.eIsSet(featureID);
	}

} //DefinitionModuleImpl
