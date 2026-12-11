package de.evoal.optimisation.gp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.models.AttributeNameMarks;
import de.evoal.optimisation.api.models.AttributeNames;

import de.evoal.optimisation.gp.api.ExpressionTypes;

/**
 * The types of a test DL module that imports the genetic programming library, and trees built
 *   from them. The variables name the inputs by their {@code 'input'}.
 */
public final class Expressions {
    /**
     * The DL types of all loaded modules by their qualified names.
     */
    private final Map<String, ClassDefinition> definitions = new HashMap<>();

    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    /**
     * The name of the test module.
     */
    private final String module;

    /**
     * @param resource The test DL module on the class path, e.g.
     *   {@code de/evoal/optimisation/gp/test/terms.dl}.
     */
    public Expressions(final String resource) {
        dynamicClasses.registerPackage(CorePackage.eINSTANCE);
        final DefinitionModule loaded = LanguageHelper.loadFromClasspath(resource);
        module = loaded.getName();

        for(final Resource each : loaded.eResource().getResourceSet().getResources()) {
            each.getAllContents()
                .forEachRemaining(this::addIfType);
        }
    }

    /**
     * @return The feature of structured data ({@code data 'name' of instance T}) of the test type
     *   T, as a configuration refers to it.
     */
    public EReference structuredData(final String name, final String type) {
        final EReference reference = EcoreFactory.eINSTANCE.createEReference();
        reference.setName(name);
        reference.setEType(test(type));
        reference.setContainment(true);

        return reference;
    }

    /**
     * @return The problem data {@code 'symbolic-regression'} with the values, pairs of the name
     *   of an attribute and its value.
     */
    public EObject symbolicRegression(final Object... namesAndValues) {
        final EObject data = node(library("symbolic-regression"));
        for(int i = 0; i + 1 < namesAndValues.length; i += 2) {
            data.eSet(data.eClass().getEStructuralFeature((String) namesAndValues[i]), namesAndValues[i + 1]);
        }

        return data;
    }

    /**
     * @return A constant of the test type with the value.
     */
    public EObject constant(final String type, final double value) {
        final EObject constant = node(test(type));
        constant.eSet(constant.eClass().getEStructuralFeature(ExpressionTypes.VALUE), value);

        return constant;
    }

    /**
     * @return The provider of the classes of the DL types.
     */
    public DynamicEClassProvider dynamicClasses() {
        return dynamicClasses;
    }

    /**
     * @return A function node of the library with its operands.
     */
    public EObject function(final String type, final EObject... operands) {
        final EObject node = node(library(type));
        final List<EReference> containments = node.eClass().getEAllContainments();
        for(int i = 0; i < operands.length; ++i) {
            node.eSet(containments.get(i), operands[i]);
        }

        return node;
    }

    /**
     * @return The class of a DL type of the library.
     */
    public EClass library(final String name) {
        return type(ExpressionTypes.MODULE + "." + name);
    }

    /**
     * @return The names of the inputs of a run whose problem gives the problem data: the
     *   attributes of the type of its {@code inputs}.
     */
    public AttributeNames namesOf(final EObject problemData) {
        final Problem problem = ModelFactory.eINSTANCE.createProblem();
        problem.setName("regression");
        problem.setProblemData((Configuration) problemData);

        return new AttributeNames(problem, new AttributeNameMarks());
    }

    /**
     * @return A new object of the class.
     */
    public EObject node(final EClass type) {
        return dynamicClasses.getEObject(type);
    }

    /**
     * @return The class of a DL type of the test module.
     */
    public EClass test(final String name) {
        return type(module + "." + name);
    }

    /**
     * @return The class of the DL type with the qualified name.
     */
    public EClass type(final String qualifiedName) {
        final ClassDefinition definition = definitions.get(qualifiedName);
        if(definition == null) {
            throw new IllegalArgumentException("Unknown DL type " + qualifiedName + ", known: " + definitions.keySet());
        }

        return dynamicClasses.toEClass(definition);
    }

    /**
     * @return A variable node that names the input.
     */
    public EObject variable(final String input) {
        final EObject variable = node(library("variable"));
        variable.eSet(variable.eClass().getEStructuralFeature(ExpressionTypes.INPUT), input);

        return variable;
    }

    private void addIfType(final EObject element) {
        if(element instanceof ClassDefinition definition
           && definition.eContainer() instanceof Module owner) {
            definitions.put(owner.getName() + "." + definition.getName(), definition);
        }
    }
}
