package de.evoal.core.api.utils;

import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.RealType;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.generator.ConcreteStep;
import de.evoal.languages.v202704.generator.GeneratorModule;

import de.evoal.core.junit.dsl.LanguageHelper;

public class AttributeHelperRegressionTest {
    private void assertAttributeTypeOfA(final AttributeDefinition attribute) {
        Assertions.assertNotNull(attribute);
        Assertions.assertEquals("a", attribute.getName());
        Assertions.assertInstanceOf(ArrayType.class, attribute.getType());
        final ArrayType typeA = (ArrayType) attribute.getType();
        Assertions.assertInstanceOf(RealType.class, typeA.getElements());
    }

    private void assertAttributeTypeOfC(final AttributeDefinition attribute) {
        Assertions.assertNotNull(attribute);
        Assertions.assertInstanceOf(ArrayType.class, attribute.getType());
        final ArrayType typeC = (ArrayType) attribute.getType();
        Assertions.assertInstanceOf(ArrayType.class, typeC.getElements());
        final ArrayType typetypeC = (ArrayType) typeC.getElements();
        Assertions.assertInstanceOf(RealType.class, typetypeC.getElements());
    }

    private void assertAttributeTypeOfM(final AttributeDefinition attribute) {
        Assertions.assertNotNull(attribute);
        Assertions.assertInstanceOf(RealType.class, attribute.getType());
    }

    /**
     * @return The attribute of the type with the given name.
     */
    private Optional<AttributeDefinition> attributeNamed(final ClassDefinition type, final String name) {
        return type.getAttributes()
                   .stream()
                   .map(AttributeDefinition.class::cast)
                   .filter(attribute -> name.equals(attribute.getName()))
                   .findFirst();
    }

    @Nested
    @DisplayName("given the definition module of the shekel generator")
    public class GivenTheDefinitionModule {
        @Test
        public void theShekelTypeHasItsThreeAttributes() {
            // given
            final String path = "de/evoal/core/api/utils/regressions/generator.dl";

            // when
            final DefinitionModule model = LanguageHelper.loadFromClasspath(path);

            // then
            Assertions.assertNotNull(model);
            Assertions.assertNotNull(model.getTypes());
            Assertions.assertEquals(1, model.getTypes().size());

            final ClassDefinition type = model.getTypes().get(0);
            Assertions.assertEquals("shekel", type.getName());
            Assertions.assertNull(type.getSuperType());
            Assertions.assertEquals(3, type.getAttributes().size());

            final Optional<AttributeDefinition> attributeA = attributeNamed(type, "a");
            final Optional<AttributeDefinition> attributeC = attributeNamed(type, "c");
            final Optional<AttributeDefinition> attributeM = attributeNamed(type, "m");

            assertAttributeTypeOfA(attributeA.get());
            assertAttributeTypeOfC(attributeC.get());
            assertAttributeTypeOfM(attributeM.get());
        }
    }

    @Nested
    @DisplayName("given the configuration of the shekel generator")
    public class GivenTheGeneratorConfiguration {
        @Test
        public void theAttributesOfTheStepHaveTheirDefinitions() {
            // given
            final String path = "de/evoal/core/api/utils/regressions/shekel.generator";

            // when
            final GeneratorModule configuration = LanguageHelper.loadFromClasspath(path);

            // then
            // fetch step configuration for testee
            final ConcreteStep step = (ConcreteStep) configuration.getPipelines().get(0).getSteps().get(0);

            Assertions.assertNotNull(step);
            Assertions.assertNotNull(step.getInstance());
            Assertions.assertEquals(3, step.getInstance().getAttributes().size());

            final Attribute attributeA = step.getInstance().findAttribute("a");
            final Attribute attributeC = step.getInstance().findAttribute("c");
            final Attribute attributeM = step.getInstance().findAttribute("m");

            assertAttributeTypeOfA(attributeA.getDefinition());
            assertAttributeTypeOfC(attributeC.getDefinition());
            assertAttributeTypeOfM(attributeM.getDefinition());
        }
    }
}
