/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.ol;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Maximise Goal</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * 
 * Optimisation goal for maximisation.
 * 
 * <!-- end-model-doc -->
 *
 *
 * @see de.evoal.languages.v202704.ol.OLPackage#getMaximiseGoal()
 * @model
 * @generated
 */
public interface MaximiseGoal extends OptimisationGoal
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
	 *        annotation="https://typemf.dev/generator body='return Direction.Maximise;'"
	 * @generated
	 */
	Direction getDirection();

} // MaximiseGoal
