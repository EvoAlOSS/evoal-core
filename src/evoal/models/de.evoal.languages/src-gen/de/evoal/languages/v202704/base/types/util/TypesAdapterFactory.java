/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.types.util;

import de.evoal.languages.v202704.base.types.*;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;

import org.eclipse.emf.common.notify.impl.AdapterFactoryImpl;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * The <b>Adapter Factory</b> for the model.
 * It provides an adapter <code>createXXX</code> method for each class of the model.
 * <!-- end-user-doc -->
 * @see de.evoal.languages.v202704.base.types.TypesPackage
 * @generated
 */
public class TypesAdapterFactory extends AdapterFactoryImpl
{
	/**
	 * The cached model package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected static TypesPackage modelPackage;

	/**
	 * Creates an instance of the adapter factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public TypesAdapterFactory()
	{
		if (modelPackage == null)
		{
			modelPackage = TypesPackage.eINSTANCE;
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
	protected TypesSwitch<Adapter> modelSwitch =
		new TypesSwitch<Adapter>()
		{
			@Override
			public Adapter caseType(Type object)
			{
				return createTypeAdapter();
			}
			@Override
			public Adapter caseBaseType(BaseType object)
			{
				return createBaseTypeAdapter();
			}
			@Override
			public Adapter caseStringType(StringType object)
			{
				return createStringTypeAdapter();
			}
			@Override
			public Adapter caseIntType(IntType object)
			{
				return createIntTypeAdapter();
			}
			@Override
			public Adapter caseRealType(RealType object)
			{
				return createRealTypeAdapter();
			}
			@Override
			public Adapter caseBooleanType(BooleanType object)
			{
				return createBooleanTypeAdapter();
			}
			@Override
			public Adapter caseVoidType(VoidType object)
			{
				return createVoidTypeAdapter();
			}
			@Override
			public Adapter caseArrayType(ArrayType object)
			{
				return createArrayTypeAdapter();
			}
			@Override
			public Adapter caseExpressionType(ExpressionType object)
			{
				return createExpressionTypeAdapter();
			}
			@Override
			public Adapter caseLiteralType(LiteralType object)
			{
				return createLiteralTypeAdapter();
			}
			@Override
			public Adapter caseDataType(DataType object)
			{
				return createDataTypeAdapter();
			}
			@Override
			public Adapter casePathType(PathType object)
			{
				return createPathTypeAdapter();
			}
			@Override
			public Adapter caseDefinitionReference(DefinitionReference object)
			{
				return createDefinitionReferenceAdapter();
			}
			@Override
			public Adapter caseClassDefinitionReference(ClassDefinitionReference object)
			{
				return createClassDefinitionReferenceAdapter();
			}
			@Override
			public Adapter caseEnumDefinitionReference(EnumDefinitionReference object)
			{
				return createEnumDefinitionReferenceAdapter();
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
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.Type <em>Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.Type
	 * @generated
	 */
	public Adapter createTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.BaseType <em>Base Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.BaseType
	 * @generated
	 */
	public Adapter createBaseTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.StringType <em>String Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.StringType
	 * @generated
	 */
	public Adapter createStringTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.IntType <em>Int Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.IntType
	 * @generated
	 */
	public Adapter createIntTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.RealType <em>Real Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.RealType
	 * @generated
	 */
	public Adapter createRealTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.BooleanType <em>Boolean Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.BooleanType
	 * @generated
	 */
	public Adapter createBooleanTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.VoidType <em>Void Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.VoidType
	 * @generated
	 */
	public Adapter createVoidTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.ArrayType <em>Array Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.ArrayType
	 * @generated
	 */
	public Adapter createArrayTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.ExpressionType <em>Expression Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.ExpressionType
	 * @generated
	 */
	public Adapter createExpressionTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.LiteralType <em>Literal Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.LiteralType
	 * @generated
	 */
	public Adapter createLiteralTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.DataType <em>Data Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.DataType
	 * @generated
	 */
	public Adapter createDataTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.PathType <em>Path Type</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.PathType
	 * @generated
	 */
	public Adapter createPathTypeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.DefinitionReference <em>Definition Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.DefinitionReference
	 * @generated
	 */
	public Adapter createDefinitionReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.ClassDefinitionReference <em>Class Definition Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.ClassDefinitionReference
	 * @generated
	 */
	public Adapter createClassDefinitionReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.types.EnumDefinitionReference <em>Enum Definition Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.types.EnumDefinitionReference
	 * @generated
	 */
	public Adapter createEnumDefinitionReferenceAdapter()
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

} //TypesAdapterFactory
