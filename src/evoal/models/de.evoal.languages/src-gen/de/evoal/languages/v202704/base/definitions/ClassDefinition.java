/**
 * (c) EvoAl Project
 */
package de.evoal.languages.v202704.base.definitions;

import org.eclipse.emf.common.util.EList;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Class Definition</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A ClassDefinition defines a dict-like structured type.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.ClassDefinition#getAttributes <em>Attributes</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.ClassDefinition#getSuperType <em>Super Type</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.ClassDefinition#isAbstract <em>Abstract</em>}</li>
 *   <li>{@link de.evoal.languages.v202704.base.definitions.ClassDefinition#isFinal <em>Final</em>}</li>
 * </ul>
 *
 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getClassDefinition()
 * @model
 * @generated
 */
public interface ClassDefinition extends TypeDefinition
{
	/**
	 * Returns the value of the '<em><b>Attributes</b></em>' containment reference list.
	 * The list contents are of type {@link de.evoal.languages.v202704.base.definitions.AttributeDefinition}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * A collection of attributes.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Attributes</em>' containment reference list.
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getClassDefinition_Attributes()
	 * @model containment="true" ordered="false"
	 * @generated
	 */
	EList<AttributeDefinition> getAttributes();

	/**
	 * Returns the value of the '<em><b>Super Type</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * A type definition may has a super type (similar to OOP).
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Super Type</em>' reference.
	 * @see #setSuperType(ClassDefinition)
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getClassDefinition_SuperType()
	 * @model
	 * @generated
	 */
	ClassDefinition getSuperType();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.definitions.ClassDefinition#getSuperType <em>Super Type</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Super Type</em>' reference.
	 * @see #getSuperType()
	 * @generated
	 */
	void setSuperType(ClassDefinition value);

	/**
	 * Returns the value of the '<em><b>Abstract</b></em>' attribute.
	 * The default value is <code>"false"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Declares this type as abstract (prevents instance creation of this type.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Abstract</em>' attribute.
	 * @see #setAbstract(boolean)
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getClassDefinition_Abstract()
	 * @model default="false" required="true"
	 * @generated
	 */
	boolean isAbstract();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.definitions.ClassDefinition#isAbstract <em>Abstract</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Abstract</em>' attribute.
	 * @see #isAbstract()
	 * @generated
	 */
	void setAbstract(boolean value);

	/**
	 * Returns the value of the '<em><b>Final</b></em>' attribute.
	 * The default value is <code>"false"</code>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Declares this type as final: no type may extend it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Final</em>' attribute.
	 * @see #setFinal(boolean)
	 * @see de.evoal.languages.v202704.base.definitions.DefinitionsPackage#getClassDefinition_Final()
	 * @model default="false" required="true"
	 * @generated
	 */
	boolean isFinal();

	/**
	 * Sets the value of the '{@link de.evoal.languages.v202704.base.definitions.ClassDefinition#isFinal <em>Final</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Final</em>' attribute.
	 * @see #isFinal()
	 * @generated
	 */
	void setFinal(boolean value);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model nameRequired="true"
	 *        annotation="https://typemf.dev/generator body='// a cyclic supertype chain, e.g. a extends b and b extends a, ends at the first class visited again\nconst visited = new Set&lt;ClassDefinition&gt;();\nlet current: ClassDefinition | undefined = this;\nwhile(current !== undefined &amp;&amp; !visited.has(current)) {\n  visited.add(current);\n  const attribute = current.getAttributes().find(candidate =&gt; candidate.getName() === name);\n  if(attribute !== undefined) {\n    return attribute;\n  }\n  current = current.getSuperType();\n}\n\nreturn undefined;'"
	 * @generated
	 */
	AttributeDefinition findAttribute(String name);

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @model kind="operation" ordered="false"
	 *        annotation="https://typemf.dev/generator body='const attributes = new BasicEList&lt;AttributeDefinition&gt;();\n\n// a cyclic supertype chain, e.g. a extends b and b extends a, ends at the first class visited again\nconst visited = new Set&lt;ClassDefinition&gt;();\nlet current: ClassDefinition | undefined = this;\nwhile(current !== undefined &amp;&amp; !visited.has(current)) {\n  visited.add(current);\n  attributes.addAll(current.getAttributes());\n  current = current.getSuperType();\n}\n\nreturn attributes;'"
	 * @generated
	 */
	EList<AttributeDefinition> getAllAttributes();

} // ClassDefinition
