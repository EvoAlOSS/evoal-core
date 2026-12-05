package de.evoal.core.arff;

import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * A space with the number types that a DDL file cannot declare but an Ecore model can: a
 *   {@code float f}, a {@code long l}, a {@code short h} and a {@code byte y}.
 */
public final class NumberTypesData {
    /**
     * The header of an ARFF file with an attribute for every feature.
     */
    public static final String HEADER = """
            @relation numbers
            @attribute f numeric
            @attribute l numeric
            @attribute h numeric
            @attribute y numeric
            @data
            """;

    public final EStructuralFeature f;
    public final EStructuralFeature h;
    public final EStructuralFeature l;
    public final Space space;
    public final EStructuralFeature y;

    public NumberTypesData() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("numbers");

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.setName("numbers");
        ePackage.setNsURI("http://www.evoal.de/test/arff/numbers");
        ePackage.getEClassifiers().add(eClass);

        final EAttribute fAttribute = attribute("f", EcorePackage.Literals.EFLOAT);
        final EAttribute lAttribute = attribute("l", EcorePackage.Literals.ELONG);
        final EAttribute hAttribute = attribute("h", EcorePackage.Literals.ESHORT);
        final EAttribute yAttribute = attribute("y", EcorePackage.Literals.EBYTE);
        final List<EAttribute> attributes = List.of(fAttribute, lAttribute, hAttribute, yAttribute);
        eClass.getEStructuralFeatures().addAll(attributes);

        space = new Space(eClass);
        f = space.find("f").orElseThrow();
        l = space.find("l").orElseThrow();
        h = space.find("h").orElseThrow();
        y = space.find("y").orElseThrow();
    }

    private static EAttribute attribute(final String name, final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);

        return attribute;
    }

    /**
     * @return An object with the given values.
     */
    public TypedEObject row(final float fValue, final long lValue, final short hValue, final byte yValue) {
        final TypedEObject row = space.newEObject();
        row.eSet(f, fValue);
        row.eSet(l, lValue);
        row.eSet(h, hValue);
        row.eSet(y, yValue);

        return row;
    }
}
