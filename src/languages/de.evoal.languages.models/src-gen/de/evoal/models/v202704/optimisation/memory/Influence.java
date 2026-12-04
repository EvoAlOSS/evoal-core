/**
 * Copyright Text	(c) EvoAl project
 */
package de.evoal.models.v202704.optimisation.memory;


/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Influence</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * *
 * The target individuals influenced how the source individual was created, e.g.,
 *   the positions that attract or repel a particle in particle swarm optimisation.
 *   The source is not derived from the targets. The targets are recorded individuals
 *   of any earlier iteration of the execution. The property {@code role} names their
 *   role, e.g., {@code personal-best}, {@code neighbourhood-best} or {@code neighbour}.
 * 
 * <!-- end-model-doc -->
 *
 *
 * @see de.evoal.models.v202704.optimisation.memory.MemoryPackage#getInfluence()
 * @model
 * @generated
 */
public interface Influence extends Relationship {
} // Influence
