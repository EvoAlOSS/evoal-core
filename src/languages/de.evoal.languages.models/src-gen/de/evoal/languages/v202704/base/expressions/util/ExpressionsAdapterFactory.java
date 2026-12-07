/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.expressions.util;

import de.evoal.languages.v202704.base.expressions.*;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;

import org.eclipse.emf.common.notify.impl.AdapterFactoryImpl;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * The <b>Adapter Factory</b> for the model.
 * It provides an adapter <code>createXXX</code> method for each class of the model.
 * <!-- end-user-doc -->
 * @see de.evoal.languages.v202704.base.expressions.ExpressionsPackage
 * @generated
 */
public class ExpressionsAdapterFactory extends AdapterFactoryImpl
{
	/**
	 * The cached model package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected static ExpressionsPackage modelPackage;

	/**
	 * Creates an instance of the adapter factory.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public ExpressionsAdapterFactory()
	{
		if (modelPackage == null)
		{
			modelPackage = ExpressionsPackage.eINSTANCE;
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
	protected ExpressionsSwitch<Adapter> modelSwitch =
		new ExpressionsSwitch<Adapter>()
		{
			@Override
			public Adapter caseExpression(Expression object)
			{
				return createExpressionAdapter();
			}
			@Override
			public Adapter caseReadExpression(ReadExpression object)
			{
				return createReadExpressionAdapter();
			}
			@Override
			public Adapter caseConstantExpression(ConstantExpression object)
			{
				return createConstantExpressionAdapter();
			}
			@Override
			public Adapter caseWriteExpression(WriteExpression object)
			{
				return createWriteExpressionAdapter();
			}
			@Override
			public Adapter caseOrExpression(OrExpression object)
			{
				return createOrExpressionAdapter();
			}
			@Override
			public Adapter caseXorExpression(XorExpression object)
			{
				return createXorExpressionAdapter();
			}
			@Override
			public Adapter caseAndExpression(AndExpression object)
			{
				return createAndExpressionAdapter();
			}
			@Override
			public Adapter caseNotExpression(NotExpression object)
			{
				return createNotExpressionAdapter();
			}
			@Override
			public Adapter caseComparisonExpression(ComparisonExpression object)
			{
				return createComparisonExpressionAdapter();
			}
			@Override
			public Adapter casePartialComparisonExpression(PartialComparisonExpression object)
			{
				return createPartialComparisonExpressionAdapter();
			}
			@Override
			public Adapter caseAddOrSubtractExpression(AddOrSubtractExpression object)
			{
				return createAddOrSubtractExpressionAdapter();
			}
			@Override
			public Adapter caseMultiplyDivideModuloExpression(MultiplyDivideModuloExpression object)
			{
				return createMultiplyDivideModuloExpressionAdapter();
			}
			@Override
			public Adapter casePowerOfExpression(PowerOfExpression object)
			{
				return createPowerOfExpressionAdapter();
			}
			@Override
			public Adapter caseUnaryAddOrSubtractExpression(UnaryAddOrSubtractExpression object)
			{
				return createUnaryAddOrSubtractExpressionAdapter();
			}
			@Override
			public Adapter caseLiteral(Literal object)
			{
				return createLiteralAdapter();
			}
			@Override
			public Adapter caseNumberLiteral(NumberLiteral object)
			{
				return createNumberLiteralAdapter();
			}
			@Override
			public Adapter caseIntegerLiteral(IntegerLiteral object)
			{
				return createIntegerLiteralAdapter();
			}
			@Override
			public Adapter caseRealLiteral(RealLiteral object)
			{
				return createRealLiteralAdapter();
			}
			@Override
			public Adapter caseStringLiteral(StringLiteral object)
			{
				return createStringLiteralAdapter();
			}
			@Override
			public Adapter caseInstance(Instance object)
			{
				return createInstanceAdapter();
			}
			@Override
			public Adapter caseAttribute(Attribute object)
			{
				return createAttributeAdapter();
			}
			@Override
			public Adapter caseValueReference(ValueReference object)
			{
				return createValueReferenceAdapter();
			}
			@Override
			public Adapter caseAttributeReference(AttributeReference object)
			{
				return createAttributeReferenceAdapter();
			}
			@Override
			public Adapter caseSelfReference(SelfReference object)
			{
				return createSelfReferenceAdapter();
			}
			@Override
			public Adapter caseConfigurationReference(ConfigurationReference object)
			{
				return createConfigurationReferenceAdapter();
			}
			@Override
			public Adapter caseValueDefinitionReference(ValueDefinitionReference object)
			{
				return createValueDefinitionReferenceAdapter();
			}
			@Override
			public Adapter caseAttributeDefinitionReference(AttributeDefinitionReference object)
			{
				return createAttributeDefinitionReferenceAdapter();
			}
			@Override
			public Adapter caseLiteralDefinitionReference(LiteralDefinitionReference object)
			{
				return createLiteralDefinitionReferenceAdapter();
			}
			@Override
			public Adapter caseTypeDefinitionReference(TypeDefinitionReference object)
			{
				return createTypeDefinitionReferenceAdapter();
			}
			@Override
			public Adapter caseBooleanLiteral(BooleanLiteral object)
			{
				return createBooleanLiteralAdapter();
			}
			@Override
			public Adapter caseCall(Call object)
			{
				return createCallAdapter();
			}
			@Override
			public Adapter casePathExpression(PathExpression object)
			{
				return createPathExpressionAdapter();
			}
			@Override
			public Adapter caseParantheses(Parantheses object)
			{
				return createParanthesesAdapter();
			}
			@Override
			public Adapter caseArray(Array object)
			{
				return createArrayAdapter();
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
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.Expression <em>Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.Expression
	 * @generated
	 */
	public Adapter createExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.ReadExpression <em>Read Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.ReadExpression
	 * @generated
	 */
	public Adapter createReadExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.ConstantExpression <em>Constant Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.ConstantExpression
	 * @generated
	 */
	public Adapter createConstantExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.WriteExpression <em>Write Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.WriteExpression
	 * @generated
	 */
	public Adapter createWriteExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.OrExpression <em>Or Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.OrExpression
	 * @generated
	 */
	public Adapter createOrExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.XorExpression <em>Xor Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.XorExpression
	 * @generated
	 */
	public Adapter createXorExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.AndExpression <em>And Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.AndExpression
	 * @generated
	 */
	public Adapter createAndExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.NotExpression <em>Not Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.NotExpression
	 * @generated
	 */
	public Adapter createNotExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.ComparisonExpression <em>Comparison Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.ComparisonExpression
	 * @generated
	 */
	public Adapter createComparisonExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.PartialComparisonExpression <em>Partial Comparison Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.PartialComparisonExpression
	 * @generated
	 */
	public Adapter createPartialComparisonExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression <em>Add Or Subtract Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression
	 * @generated
	 */
	public Adapter createAddOrSubtractExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression <em>Multiply Divide Modulo Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression
	 * @generated
	 */
	public Adapter createMultiplyDivideModuloExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.PowerOfExpression <em>Power Of Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.PowerOfExpression
	 * @generated
	 */
	public Adapter createPowerOfExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression <em>Unary Add Or Subtract Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression
	 * @generated
	 */
	public Adapter createUnaryAddOrSubtractExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.Literal <em>Literal</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.Literal
	 * @generated
	 */
	public Adapter createLiteralAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.NumberLiteral <em>Number Literal</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.NumberLiteral
	 * @generated
	 */
	public Adapter createNumberLiteralAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.IntegerLiteral <em>Integer Literal</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.IntegerLiteral
	 * @generated
	 */
	public Adapter createIntegerLiteralAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.RealLiteral <em>Real Literal</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.RealLiteral
	 * @generated
	 */
	public Adapter createRealLiteralAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.StringLiteral <em>String Literal</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.StringLiteral
	 * @generated
	 */
	public Adapter createStringLiteralAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.Instance <em>Instance</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.Instance
	 * @generated
	 */
	public Adapter createInstanceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.Attribute <em>Attribute</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.Attribute
	 * @generated
	 */
	public Adapter createAttributeAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.ValueReference <em>Value Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.ValueReference
	 * @generated
	 */
	public Adapter createValueReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.AttributeReference <em>Attribute Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.AttributeReference
	 * @generated
	 */
	public Adapter createAttributeReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.SelfReference <em>Self Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.SelfReference
	 * @generated
	 */
	public Adapter createSelfReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.ConfigurationReference <em>Configuration Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.ConfigurationReference
	 * @generated
	 */
	public Adapter createConfigurationReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.ValueDefinitionReference <em>Value Definition Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.ValueDefinitionReference
	 * @generated
	 */
	public Adapter createValueDefinitionReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.AttributeDefinitionReference <em>Attribute Definition Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.AttributeDefinitionReference
	 * @generated
	 */
	public Adapter createAttributeDefinitionReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.LiteralDefinitionReference <em>Literal Definition Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.LiteralDefinitionReference
	 * @generated
	 */
	public Adapter createLiteralDefinitionReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.TypeDefinitionReference <em>Type Definition Reference</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.TypeDefinitionReference
	 * @generated
	 */
	public Adapter createTypeDefinitionReferenceAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.BooleanLiteral <em>Boolean Literal</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.BooleanLiteral
	 * @generated
	 */
	public Adapter createBooleanLiteralAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.Call <em>Call</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.Call
	 * @generated
	 */
	public Adapter createCallAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.PathExpression <em>Path Expression</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.PathExpression
	 * @generated
	 */
	public Adapter createPathExpressionAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.Parantheses <em>Parantheses</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.Parantheses
	 * @generated
	 */
	public Adapter createParanthesesAdapter()
	{
		return null;
	}

	/**
	 * Creates a new adapter for an object of class '{@link de.evoal.languages.v202704.base.expressions.Array <em>Array</em>}'.
	 * <!-- begin-user-doc -->
	 * This default implementation returns null so that we can easily ignore cases;
	 * it's useful to ignore a case when inheritance will catch all the cases anyway.
	 * <!-- end-user-doc -->
	 * @return the new adapter.
	 * @see de.evoal.languages.v202704.base.expressions.Array
	 * @generated
	 */
	public Adapter createArrayAdapter()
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

} //ExpressionsAdapterFactory
