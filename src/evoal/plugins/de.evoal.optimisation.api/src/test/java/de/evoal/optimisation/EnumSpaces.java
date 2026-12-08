package de.evoal.optimisation;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * A space with data of enums: the nominal {@code c} (red, green, blue) and the ordinal {@code s}
 *   (small, medium, large).
 */
public final class EnumSpaces {
    /** The module that declares the data. */
    public final DataDescriptionModule module = LanguageHelper.parse("test.ddl", """
            module test {
                types:
                    nominal enum 'colour' ( red, green, blue );
                    nominal enum 'paint' ( red );
                    ordinal enum 'size' ( small, medium, large );
                data:
                    data 'c' of enum 'colour';
                    data 's' of enum 'size';
            }
            """);

    public final Space space = new Space(new EClassProvider(new DynamicEClassProvider()).eClassFor(module));

    public final EStructuralFeature c = space.find("c").orElseThrow();

    public final EStructuralFeature s = space.find("s").orElseThrow();

    public static EEnumLiteral literal(final EStructuralFeature feature, final String name) {
        final EEnum type = (EEnum) feature.getEType();

        return type.getEEnumLiteral(name);
    }

    /**
     * @return A row, without a value where the name of the literal is {@code null}.
     */
    public TypedEObject row(final String colour, final String size) {
        final TypedEObject row = space.newEObject();
        set(row, c, colour);
        set(row, s, size);

        return row;
    }

    private static void set(final TypedEObject row, final EStructuralFeature feature, final String name) {
        if(name != null) {
            row.eSet(feature, literal(feature, name));
        }
    }
}
