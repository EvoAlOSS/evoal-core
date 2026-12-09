package de.evoal.core.main.validation;

import java.nio.file.Path;
import java.nio.file.Paths;

import jakarta.enterprise.event.Event;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.StringLiteral;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.ClassDefinitionReference;
import de.evoal.languages.v202704.base.types.EnumDefinitionReference;
import de.evoal.languages.v202704.base.types.Type;
import de.evoal.languages.v202704.base.types.TypesFactory;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.dl.DlFactory;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.OLFactory;
import de.evoal.languages.v202704.ol.OptimisationModule;

import de.evoal.core.api.validation.model.Diagnostics;

import static de.evoal.core.main.validation.ValidationModels.array;
import static de.evoal.core.main.validation.ValidationModels.assignment;
import static de.evoal.core.main.validation.ValidationModels.instance;
import static de.evoal.core.main.validation.ValidationModels.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Tests that the {@link AttributeTypeValidator} reports values that do not fit the type of
 *   their attribute, with their path.
 */
@ExtendWith(MockitoExtension.class)
public class AttributeTypeValidatorTest {
    /**
     * {@code nominal enum 'density-kind' ( 'source-based', both )}.
     */
    private final EnumDefinition densityKind = enumeration("density-kind", "source-based", "both");

    @Captor
    private ArgumentCaptor<Diagnostics> diagnostics;

    @Mock
    private Event<Diagnostics> events;

    /**
     * {@code abstract type recombination}.
     */
    private final ClassDefinition recombination = type("recombination");

    /**
     * {@code abstract type 'gene-exchange' extends recombination}.
     */
    private final ClassDefinition geneExchange = subtype("gene-exchange", recombination);

    /**
     * {@code type 'sbx-crossover' extends recombination}.
     */
    private final ClassDefinition sbx = subtype("sbx-crossover", recombination);

    /**
     * {@code type 'uniform-crossover' extends 'gene-exchange'}.
     */
    private final ClassDefinition uniform = subtype("uniform-crossover", geneExchange);

    @InjectMocks
    private AttributeTypeValidator validator;

    /**
     * @return The resource of {@code algorithm := test { attribute := value; }}.
     */
    private static Resource configuration(final AttributeDefinition attribute, final Expression value) {
        final AlgorithmInstance algorithmInstance = OLFactory.eINSTANCE.createAlgorithmInstance();
        final ClassDefinition testType = type("test", attribute);
        final Attribute valueAssignment = assignment(attribute, value);
        final AlgorithmInstance algorithm = instance(algorithmInstance, testType, valueAssignment);
        final OptimisationModule module = OLFactory.eINSTANCE.createOptimisationModule();
        module.setAlgorithm(algorithm);

        return resource("search.ol", module);
    }

    private static EnumDefinition enumeration(final String name, final String... literals) {
        final EnumDefinition enumeration = DefinitionsFactory.eINSTANCE.createEnumDefinition();
        enumeration.setName(name);
        for(final String literal : literals) {
            final EnumLiteralDefinition definition = DefinitionsFactory.eINSTANCE.createEnumLiteralDefinition();
            definition.setName(literal);
            enumeration.getLiterals().add(definition);
        }
        return enumeration;
    }

    private static EnumDefinitionReference enumOf(final EnumDefinition enumeration) {
        final EnumDefinitionReference reference = TypesFactory.eINSTANCE.createEnumDefinitionReference();
        reference.setDefinition(enumeration);
        return reference;
    }

    private static ClassDefinitionReference instanceOf(final ClassDefinition type) {
        final ClassDefinitionReference reference = TypesFactory.eINSTANCE.createClassDefinitionReference();
        reference.setDefinition(type);
        return reference;
    }

    private static ValueDefinitionReference literal(final EnumDefinition enumeration, final String name) {
        final ValueDefinitionReference reference = ExpressionsFactory.eINSTANCE.createValueDefinitionReference();
        final EnumLiteralDefinition definition = enumeration.getLiterals()
                                                            .stream()
                                                            .filter(literal -> literal.getName().equals(name))
                                                            .findFirst()
                                                            .orElseThrow();
        reference.setDefinition(definition);
        return reference;
    }

    private Diagnostics reported() {
        verify(events).fire(diagnostics.capture());
        return diagnostics.getValue();
    }

    private static Resource resource(final String file, final EObject module) {
        final Path path = Paths.get(file);
        final String absolutePath = path.toAbsolutePath()
                                        .toString();
        final URI uri = URI.createFileURI(absolutePath);
        final Resource resource = new ResourceImpl(uri);
        resource.getContents().add(module);
        return resource;
    }

    private static StringLiteral string(final String value) {
        final StringLiteral literal = ExpressionsFactory.eINSTANCE.createStringLiteral();
        literal.setLiteral(value);
        return literal;
    }

    private static ClassDefinition subtype(final String name, final ClassDefinition superType) {
        final ClassDefinition type = type(name);
        type.setSuperType(superType);
        return type;
    }

    private static AttributeDefinition typed(final String name, final Type type) {
        final AttributeDefinition attribute = ValidationModels.attribute(name);
        attribute.setType(type);
        return attribute;
    }

    @Nested
    @DisplayName("given an attribute that expects an instance of 'gene-exchange'")
    public class GivenAnInstanceAttribute {
        @Test
        public void anInstanceOfAnotherTypeIsReportedWithItsPath() {
            // given: the algorithm linkage sets crossover to an 'sbx-crossover' instance
            final ClassDefinitionReference geneExchangeReference = instanceOf(geneExchange);
            final AttributeDefinition crossover = typed("crossover", geneExchangeReference);
            final Instance sbxCrossover = instance(sbx);
            final Resource resource = configuration(crossover, sbxCrossover);

            // when
            validator.validate(resource);

            // then
            final Diagnostics diagnostic = reported();
            Assertions.assertEquals(Diagnostics.Level.Error, diagnostic.level());
            Assertions.assertEquals("'crossover' expects an instance of 'gene-exchange', but 'sbx-crossover' is not a "
                                    + "subtype of it.",
                                    diagnostic.message());
            Assertions.assertEquals("File: \"search.ol\" Path: \"algorithm.crossover\"",
                                    diagnostic.context().toString());
        }

        @Test
        public void anInstanceOfASubtypeIsAccepted() {
            // given: the algorithm linkage sets crossover to a 'uniform-crossover' instance
            final ClassDefinitionReference geneExchangeReference = instanceOf(geneExchange);
            final AttributeDefinition crossover = typed("crossover", geneExchangeReference);
            final Instance uniformCrossover = instance(uniform);
            final Resource resource = configuration(crossover, uniformCrossover);

            // when
            validator.validate(resource);

            // then
            verify(events, never()).fire(any());
        }

        @Test
        public void anAssignedStringIsReported() {
            // given: the algorithm linkage sets crossover to the string "uniform"
            final ClassDefinitionReference geneExchangeReference = instanceOf(geneExchange);
            final AttributeDefinition crossover = typed("crossover", geneExchangeReference);
            final StringLiteral uniformString = string("uniform");
            final Resource resource = configuration(crossover, uniformString);

            // when
            validator.validate(resource);

            // then
            final Diagnostics diagnostic = reported();
            Assertions.assertEquals("'crossover' expects an instance of 'gene-exchange', but the value is the string "
                                    + "\"uniform\".",
                                    diagnostic.message());
        }

        @Test
        public void aDlDefaultOfAnotherTypeIsReportedWithItsPath() {
            // given: the DL type linkage has a crossover of type 'gene-exchange' with an 'sbx-crossover' default
            final ClassDefinitionReference geneExchangeReference = instanceOf(geneExchange);
            final AttributeDefinition crossover = typed("crossover", geneExchangeReference);
            final Instance sbxCrossover = instance(sbx);
            crossover.setInitialisation(sbxCrossover);
            final DefinitionModule module = DlFactory.eINSTANCE.createDefinitionModule();
            final ClassDefinition linkage = type("linkage", crossover);
            module.getTypes().add(linkage);
            final Resource resource = resource("optimisation.dl", module);

            // when
            validator.validate(resource);

            // then
            final Diagnostics diagnostic = reported();
            Assertions.assertEquals("'crossover' expects an instance of 'gene-exchange', but 'sbx-crossover' is not a "
                                    + "subtype of it.",
                                    diagnostic.message());
            Assertions.assertEquals("File: \"optimisation.dl\" Path: \"linkage.crossover\"",
                                    diagnostic.context().toString());
        }
    }

    @Nested
    @DisplayName("given an attribute that expects an array of instances of 'gene-exchange'")
    public class GivenAnArrayAttribute {
        @Test
        public void anElementOfAnotherTypeIsReportedWithItsIndex() {
            // given: the algorithm linkage sets crossovers to a 'uniform-crossover' and an 'sbx-crossover' instance
            final ArrayType arrayType = TypesFactory.eINSTANCE.createArrayType();
            final ClassDefinitionReference geneExchangeReference = instanceOf(geneExchange);
            arrayType.setElements(geneExchangeReference);
            final AttributeDefinition crossovers = typed("crossovers", arrayType);
            final Instance uniformCrossover = instance(uniform);
            final Instance sbxCrossover = instance(sbx);
            final ArrayExpression crossoverArray = array(uniformCrossover, sbxCrossover);
            final Resource resource = configuration(crossovers, crossoverArray);

            // when
            validator.validate(resource);

            // then
            final Diagnostics diagnostic = reported();
            Assertions.assertEquals("'crossovers' expects an instance of 'gene-exchange', but 'sbx-crossover' is not a "
                                    + "subtype of it.",
                                    diagnostic.message());
            Assertions.assertEquals("File: \"search.ol\" Path: \"algorithm.crossovers[1]\"",
                                    diagnostic.context().toString());
        }
    }

    @Nested
    @DisplayName("given an attribute that expects a literal of the enum 'density-kind'")
    public class GivenAnEnumAttribute {
        @Test
        public void aLiteralOfAnotherEnumIsReported() {
            // given: the algorithm density sets kind to the literal 'check-reaction.warn'
            final EnumDefinition checkReaction = enumeration("check-reaction", "warn");
            final EnumDefinitionReference densityKindReference = enumOf(densityKind);
            final AttributeDefinition kind = typed("kind", densityKindReference);
            final ValueDefinitionReference warn = literal(checkReaction, "warn");
            final Resource resource = configuration(kind, warn);

            // when
            validator.validate(resource);

            // then
            final Diagnostics diagnostic = reported();
            Assertions.assertEquals("'kind' expects a literal of the enum 'density-kind', but 'warn' is a literal of "
                                    + "'check-reaction'.",
                                    diagnostic.message());
        }

        @Test
        public void aLiteralOfTheEnumIsAccepted() {
            // given: the algorithm density sets kind to the literal 'density-kind.both'
            final EnumDefinitionReference densityKindReference = enumOf(densityKind);
            final AttributeDefinition kind = typed("kind", densityKindReference);
            final ValueDefinitionReference both = literal(densityKind, "both");
            final Resource resource = configuration(kind, both);

            // when
            validator.validate(resource);

            // then
            verify(events, never()).fire(any());
        }

        @Test
        public void anAssignedStringIsReported() {
            // given: the algorithm density sets kind to the string "both"
            final EnumDefinitionReference densityKindReference = enumOf(densityKind);
            final AttributeDefinition kind = typed("kind", densityKindReference);
            final StringLiteral bothString = string("both");
            final Resource resource = configuration(kind, bothString);

            // when
            validator.validate(resource);

            // then
            final Diagnostics diagnostic = reported();
            Assertions.assertEquals("'kind' expects a literal of the enum 'density-kind', but the value is the string "
                                    + "\"both\".",
                                    diagnostic.message());
        }
    }

    @Nested
    @DisplayName("given the type hierarchy of recombination, gene-exchange, uniform-crossover and sbx-crossover")
    public class GivenATypeHierarchy {
        @Test
        public void subtypesAreFoundThroughEveryLevel() {
            // when, then
            Assertions.assertTrue(AttributeTypeValidator.isSubtype(uniform, recombination));
            Assertions.assertTrue(AttributeTypeValidator.isSubtype(uniform, uniform));
            Assertions.assertFalse(AttributeTypeValidator.isSubtype(recombination, geneExchange));
            Assertions.assertFalse(AttributeTypeValidator.isSubtype(sbx, geneExchange));
        }
    }
}
