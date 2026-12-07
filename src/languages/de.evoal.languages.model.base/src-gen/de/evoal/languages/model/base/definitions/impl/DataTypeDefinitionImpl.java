/**
 * (c) EvoAl Project
 */
package de.evoal.languages.model.base.definitions.impl;

import de.evoal.languages.model.base.definitions.DataTypeDefinition;
import de.evoal.languages.model.base.definitions.DefinitionsPackage;

import org.eclipse.emf.ecore.EClass;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Data Type Definition</b></em>'.
 * <!-- end-user-doc -->
 *
 * @generated
 */
public abstract class DataTypeDefinitionImpl extends TypeDefinitionImpl implements DataTypeDefinition
{
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected DataTypeDefinitionImpl()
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
		return DefinitionsPackage.Literals.DATA_TYPE_DEFINITION;
	}

} //DataTypeDefinitionImpl
