package de.evoal.pipeline;

import java.util.List;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.EnumDataDescription;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * The data of {@code enums.ddl}: the nominal enum {@code c} (red, green, blue), {@code d} of
 *   the same enum, the ordinal enum {@code s} (small, medium, large), the integer {@code n} and
 *   the real {@code x}.
 */
public final class EnumSpace {
    /**
     * The module with the conditions on the data.
     */
    public final GeneratorModule module =
            LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/enum-conditions.generator");

    public final Space space = new Space(new EClassProvider(new DynamicEClassProvider()).eClassFor(module));

    public EStructuralFeature feature(final String name) {
        return space.find(name).orElseThrow();
    }

    /**
     * @return The literal as a value of the data.
     */
    public EEnumLiteral literal(final String data, final String name) {
        final EEnum type = (EEnum) feature(data).getEType();

        return type.getEEnumLiteral(name);
    }

    /**
     * @return The literals of the data's enum as a configuration states them.
     */
    public List<EnumLiteralDefinition> literalsOf(final String data) {
        final EStructuralFeature feature = feature(data);
        final EnumDataDescription description = (EnumDataDescription) new EAnnotationHelper().dataDescriptionOf(feature)
                                                                                             .orElseThrow();

        return description.getType().getLiterals();
    }

    /**
     * @return A row with the values, without the data whose value is {@code null}.
     */
    public TypedEObject row(final String c, final String d, final String s) {
        final TypedEObject row = space.newEObject();
        set(row, "c", c);
        set(row, "d", d);
        set(row, "s", s);

        return row;
    }

    private void set(final TypedEObject row, final String data, final String name) {
        if(name != null) {
            row.eSet(feature(data), literal(data, name));
        }
    }
}
