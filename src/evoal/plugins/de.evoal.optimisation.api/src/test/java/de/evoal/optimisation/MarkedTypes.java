package de.evoal.optimisation;

import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.models.AttributeNameMarks;
import de.evoal.optimisation.api.models.AttributeNames;

/**
 * The types of {@code de/evoal/optimisation/test/imported/types.dl} with string attributes marked
 *   with {@code @AttributeName}, and problems whose data gives the names: the problem
 *   {@code 'regression'} with {@code given 'test-regression' { inputs := ...; }}.
 */
public final class MarkedTypes {
    /**
     * The name of the problems.
     */
    public static final String PROBLEM = "regression";

    /**
     * The qualified name of the module of the types.
     */
    public static final String TYPES = "de.evoal.optimisation.test.imported.types.";

    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    private final AttributeNameMarks marks = new AttributeNameMarks();

    private final DefinitionModule types;

    /**
     * Loads the types.
     */
    public MarkedTypes() {
        dynamicClasses.registerPackage(CorePackage.eINSTANCE);
        types = LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/imported/types.dl");
    }

    /**
     * @return The attribute of the type of {@code types.dl}.
     */
    public EAttribute attributeOf(final String type, final String name) {
        final EClass eClass = classOf(type);

        return (EAttribute) eClass.getEStructuralFeature(name);
    }

    /**
     * @return The class of the type of {@code types.dl}.
     */
    public EClass classOf(final String name) {
        final ClassDefinition type = types.getTypes()
                                          .stream()
                                          .filter(definition -> name.equals(definition.getName()))
                                          .findFirst()
                                          .orElseThrow();

        return dynamicClasses.toEClass(type);
    }

    /**
     * @return The provider of the classes of the DL types.
     */
    public DynamicEClassProvider dynamicClasses() {
        return dynamicClasses;
    }

    /**
     * @return A class with a real attribute per name, in a package of its own.
     */
    public static EClass inputsNamed(final String... names) {
        final EClass inputs = EcoreFactory.eINSTANCE.createEClass();
        inputs.setName("inputs");
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(inputs);
        for(final String name : names) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            inputs.getEStructuralFeatures().add(attribute);
        }

        return inputs;
    }

    /**
     * @return The reader of the markings.
     */
    public AttributeNameMarks marks() {
        return marks;
    }

    /**
     * @return A model object of the type with the attribute values, pairs of name and value.
     */
    public EObject object(final String type, final Object... values) {
        final EClass eClass = classOf(type);
        final EObject object = EcoreUtil.create(eClass);
        for(int i = 0; i + 1 < values.length; i += 2) {
            final EStructuralFeature feature = eClass.getEStructuralFeature((String) values[i]);
            object.eSet(feature, values[i + 1]);
        }

        return object;
    }

    /**
     * @return The names of the problem.
     */
    public AttributeNames namesOf(final Problem problem) {
        return new AttributeNames(problem, marks);
    }

    /**
     * @return The names of the problem whose 'inputs' is structured data of the type.
     */
    public AttributeNames namesOfInputs(final EClass inputsType) {
        final Problem problem = problemWithInputs(inputsType);

        return namesOf(problem);
    }

    /**
     * @return The problem {@value #PROBLEM} with the data, {@code null} for none.
     */
    public static Problem problem(final Configuration data) {
        final Problem problem = ModelFactory.eINSTANCE.createProblem();
        problem.setName(PROBLEM);
        problem.setProblemData(data);

        return problem;
    }

    /**
     * @return The data of the type of {@code types.dl}, with the value of the attribute.
     */
    public Configuration problemData(final String type, final String attribute, final Object value) {
        final EClass eClass = classOf(type);
        final Configuration data = (Configuration) EcoreUtil.create(eClass);
        final EStructuralFeature feature = eClass.getEStructuralFeature(attribute);
        data.eSet(feature, value);

        return data;
    }

    /**
     * @return The problem whose {@code 'test-regression'} has the structured data of the type as
     *   {@code inputs}.
     */
    public Problem problemWithInputs(final EClass inputsType) {
        final EReference inputs = structuredData("inputs", inputsType);
        final Configuration data = problemData("test-regression", "inputs", inputs);

        return problem(data);
    }

    /**
     * @return The feature of structured data ({@code data 'name' of instance T}) as the
     *   configuration refers to it.
     */
    public static EReference structuredData(final String name, final EClass type) {
        final EReference reference = EcoreFactory.eINSTANCE.createEReference();
        reference.setName(name);
        reference.setEType(type);
        reference.setContainment(true);

        return reference;
    }

    /**
     * @return The concrete classes of the types of {@code types.dl}.
     */
    public List<EClass> concreteSubtypesOf(final EClass type) {
        return dynamicClasses.concreteSubclassesOf(type);
    }
}
