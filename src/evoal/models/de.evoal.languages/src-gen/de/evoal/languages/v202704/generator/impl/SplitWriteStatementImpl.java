/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.generator.impl;

import de.evoal.languages.v202704.base.expressions.Instance;

import de.evoal.languages.v202704.generator.GeneratorPackage;
import de.evoal.languages.v202704.generator.SplitTarget;
import de.evoal.languages.v202704.generator.SplitWriteStatement;

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Split Write Statement</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.generator.impl.SplitWriteStatementImpl#getScheme <em>Scheme</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.generator.impl.SplitWriteStatementImpl#getTargets <em>Targets</em>}</li>
 * </ul>
 *
 * @generated
 */
public class SplitWriteStatementImpl extends WriteStatementImpl implements SplitWriteStatement
{
	/**
	 * The cached value of the '{@link #getScheme() <em>Scheme</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getScheme()
	 * @generated
	 * @ordered
	 */
	protected Instance scheme;

	/**
	 * The cached value of the '{@link #getTargets() <em>Targets</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTargets()
	 * @generated
	 * @ordered
	 */
	protected EList<SplitTarget> targets;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected SplitWriteStatementImpl()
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
		return GeneratorPackage.Literals.SPLIT_WRITE_STATEMENT;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Instance getScheme()
	{
		return scheme;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetScheme(Instance newScheme, NotificationChain msgs)
	{
		Instance oldScheme = scheme;
		scheme = newScheme;
		if (eNotificationRequired())
		{
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME, oldScheme, newScheme);
			if (msgs == null) msgs = notification; else msgs.add(notification);
		}
		return msgs;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setScheme(Instance newScheme)
	{
		if (newScheme != scheme)
		{
			NotificationChain msgs = null;
			if (scheme != null)
				msgs = ((InternalEObject)scheme).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME, null, msgs);
			if (newScheme != null)
				msgs = ((InternalEObject)newScheme).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME, null, msgs);
			msgs = basicSetScheme(newScheme, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME, newScheme, newScheme));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<SplitTarget> getTargets()
	{
		if (targets == null)
		{
			targets = new EObjectContainmentEList<SplitTarget>(SplitTarget.class, this, GeneratorPackage.SPLIT_WRITE_STATEMENT__TARGETS);
		}
		return targets;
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
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME:
				return basicSetScheme(null, msgs);
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__TARGETS:
				return ((InternalEList<?>)getTargets()).basicRemove(otherEnd, msgs);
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
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME:
				return getScheme();
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__TARGETS:
				return getTargets();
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
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME:
				setScheme((Instance)newValue);
				return;
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__TARGETS:
				getTargets().clear();
				getTargets().addAll((Collection<? extends SplitTarget>)newValue);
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
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME:
				setScheme((Instance)null);
				return;
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__TARGETS:
				getTargets().clear();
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
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__SCHEME:
				return scheme != null;
			case GeneratorPackage.SPLIT_WRITE_STATEMENT__TARGETS:
				return targets != null && !targets.isEmpty();
		}
		return super.eIsSet(featureID);
	}

} //SplitWriteStatementImpl
