/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.definitions;

import de.evoal.languages.v202704.base.expressions.Instance;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Constrained</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Constraint aspect. Any element inheriting this class can hold annotations.
 * 
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.Constrained#getConstraints <em>Constraints</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getConstrained()
 * @model abstract="true"
 * @generated
 */
public interface Constrained extends EObject
{
	/**
	 * Returns the value of the '<em><b>Constraints</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.expressions.Instance}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The annotations, e.g. @LowerBoundary { boundary := 0.0; }.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Constraints</em>' containment reference list.
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getConstrained_Constraints()
	 * @model containment="true" ordered="false"
	 *        annotation="http://www.eclipse.org/OCL/Collection nullFree='false'"
	 * @generated
	 */
	EList<Instance> getConstraints();

} // Constrained
