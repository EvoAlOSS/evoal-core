package de.evoal.core.api.literature;

import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.EPackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;
import de.evoal.languages.v202704.base.expressions.Instance;

import de.evoal.core.api.languages.AttributeEvaluator;

/**
 * The definitions that {@link ConfigurationLiterature} finds in instance literals that are not
 *   converted into configurations, e.g. the arguments of a builtin function (#334).
 */
public class ConfigurationLiteratureTest {
    private static Instance instance(final ClassDefinition type) {
        final Instance instance = ExpressionsFactory.eINSTANCE.createInstance();
        instance.setDefinition(type);

        return instance;
    }

    private static ClassDefinition type(final String name) {
        final ClassDefinition type = DefinitionsFactory.eINSTANCE.createClassDefinition();
        type.setName(name);

        return type;
    }

    @Nested
    @DisplayName("given a 'block-cross-validation' literal whose attribute blocks is a 'k-means-blocks' literal")
    public class GivenANestedInstanceLiteral {
        private ClassDefinition blocks;

        private Instance literal;

        private ClassDefinition scheme;

        @BeforeEach
        void createLiteral() {
            scheme = type("block-cross-validation");
            blocks = type("k-means-blocks");

            final Attribute attribute = ExpressionsFactory.eINSTANCE.createAttribute();
            attribute.setValue(instance(blocks));
            literal = instance(scheme);
            literal.getAttributes().add(attribute);
        }

        @Test
        public void aSkippedTypeIsLeftOutWithItsAttributeValues() {
            // given
            final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
            final Set<EPackage> packages = Set.of(ExpressionsPackage.eINSTANCE);
            final List<LiteratureContributor> contributors = List.of();
            final ConfigurationLiterature walker = new ConfigurationLiterature(evaluator,
                                                                               packages,
                                                                               scheme::equals,
                                                                               contributors);

            // when
            final List<?> definitions = walker.definitions(literal);

            // then
            Assertions.assertEquals(List.of(), definitions);
        }

        @Test
        public void theTypeAndThoseOfTheAttributeValuesAreAddedIfNoneIsSkipped() {
            // given
            final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
            final Set<EPackage> packages = Set.of(ExpressionsPackage.eINSTANCE);
            final List<LiteratureContributor> contributors = List.of();
            final ConfigurationLiterature walker = new ConfigurationLiterature(evaluator,
                                                                               packages,
                                                                               t -> false,
                                                                               contributors);

            // when
            final List<?> definitions = walker.definitions(literal);

            // then
            Assertions.assertEquals(List.of(scheme, blocks), definitions);
        }
    }
}
