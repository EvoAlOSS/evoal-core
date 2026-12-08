package de.evoal.core.arff;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * A space with the single data {@code c} of an enum, one of whose literals has a blank.
 */
class EnumData {
    private final DataDescriptionModule module = LanguageHelper.parse("test.ddl", """
            module test {
                types:
                    nominal enum 'colour' ( red, 'light blue', green );
                data:
                    data 'c' of enum 'colour';
            }
            """);

    final Space space = new Space(new EClassProvider(new DynamicEClassProvider()).eClassFor(module));

    final EStructuralFeature colour = space.find("c").orElseThrow();

    /**
     * @param literal The name of the literal, {@code null} for a missing value.
     */
    TypedEObject row(final String literal) {
        final EEnum type = (EEnum) colour.getEType();
        final TypedEObject row = space.newEObject();
        if(literal != null) {
            row.eSet(colour, type.getEEnumLiteral(literal));
        }

        return row;
    }
}
