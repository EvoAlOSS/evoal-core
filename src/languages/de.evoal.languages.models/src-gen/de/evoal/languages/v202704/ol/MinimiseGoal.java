/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.ol;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Minimise Goal</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * 
 * Optimisation goal for minimisation.
 * 
 * <!-- end-model-doc -->
 *
 *
 * @see de.evoal.languages.v202704.ol.OLPackage#getMinimiseGoal()
 * @model
 * @generated
 */
public interface MinimiseGoal extends OptimisationGoal
{
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * 
	 * Returns the optimisation direction
	 * 
	 * <!-- end-model-doc -->
	 * @model kind="operation" required="true"
	 *        annotation="https://typemf.dev/generator body='return Direction.Minimise;'"
	 * @generated
	 */
	Direction getDirection();

} // MinimiseGoal
