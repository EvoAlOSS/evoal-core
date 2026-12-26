package de.evoal.pipeline.impl.components.benchmarks;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.CalculatingComponent;

/**
 * The rows of the tests of a benchmark that reads n real variables and writes one real value.
 */
final class OneValueRows {
    private final Space space;

    private final List<EStructuralFeature> xs = new ArrayList<>();

    private final EStructuralFeature y;

    /**
     * @param variables The number of variables, n.
     */
    OneValueRows(final int variables) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Space");
        for(int i = 0; i < variables; ++i) {
            final EAttribute x = attribute("x:" + i);
            xs.add(x);
            eClass.getEStructuralFeatures().add(x);
        }
        y = attribute("y");
        eClass.getEStructuralFeatures().add(y);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        space = new Space(eClass);
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    /**
     * Gives the benchmark the variables as its reads and the value as its one write.
     */
    void bind(final CalculatingComponent benchmark) {
        benchmark.setFeatures(space, space.subSpace(xs), space.subSpace(List.of(y)));
    }

    /**
     * @return A configuration of the DL type with the name, without attributes.
     */
    static EObject configuration(final String type) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName(type);
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return EcoreUtil.create(eClass);
    }

    /**
     * Starts the benchmark as a step built in Java with the variables and one value, which it rejects.
     *
     * @param variables The number of variables, n.
     * @param type The name of the DL type of the benchmark.
     * @return The message of the exception of {@code init}.
     */
    static String rejection(final CalculatingComponent benchmark, final int variables, final String type) {
        new OneValueRows(variables).bind(benchmark);

        return Assertions.assertThrows(InitializationException.class, () -> benchmark.init(configuration(type)))
                         .getMessage();
    }

    /**
     * @return The value that the benchmark writes for the variables, one variable for each read.
     */
    static double evaluate(final CalculatingComponent benchmark, final double... variables) {
        final OneValueRows rows = new OneValueRows(variables.length);
        rows.bind(benchmark);
        final TypedEObject row = new TypedEObject(rows.space);
        for(int i = 0; i < variables.length; ++i) {
            row.eSet(rows.xs.get(i), variables[i]);
        }

        return benchmark.apply(row).eGetAsDouble(rows.y);
    }
}
