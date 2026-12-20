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
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.ExecutionPackage;
import de.evoal.models.v202704.optimisation.model.ModelPackage;

import de.evoal.core.api.languages.AttributeEvaluator;

/**
 * The definitions that {@link ConfigurationLiterature} finds in instance literals that are not
 *   converted into configurations, e.g. the arguments of a builtin function (#334), and in calls.
 */
public class ConfigurationLiteratureTest {
    private static Call call(final FunctionDefinition function) {
        final Call call = ExpressionsFactory.eINSTANCE.createCall();
        call.setFunction(function);

        return call;
    }

    private static FunctionDefinition function(final String name) {
        final FunctionDefinition function = DefinitionsFactory.eINSTANCE.createFunctionDefinition();
        function.setName(name);

        return function;
    }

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

    @Nested
    @DisplayName("given a statement of a training that calls 'resample' with a scheme")
    public class GivenACallInATrainingRun {
        @Test
        public void theFunctionAndTheTypesOfItsArgumentsAreAdded() {
            // given
            final FunctionDefinition resample = function("resample");
            final ClassDefinition scheme = type("leave-one-out-cross-validation");
            final Call call = call(resample);
            call.getParameters().add(instance(scheme));
            final CallStatement statement = ExecutionFactory.eINSTANCE.createCallStatement();
            statement.setCall(call);
            final Block block = ExecutionFactory.eINSTANCE.createBlock();
            block.getStatements().add(statement);

            final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
            final Set<EPackage> packages = Set.of(ExecutionPackage.eINSTANCE, ExpressionsPackage.eINSTANCE);
            final ConfigurationLiterature walker = new ConfigurationLiterature(evaluator, packages, t -> false,
                    List.of());

            // when
            final List<Definition> definitions = walker.definitions(block);

            // then
            Assertions.assertEquals(List.of(resample, scheme), definitions);
        }
    }

    @Nested
    @DisplayName("given an algorithm of a search with a call in an attribute value")
    public class GivenACallInASearch {
        @Test
        public void onlyTheTypeOfTheAlgorithmIsAdded() {
            // given
            final ClassDefinition algorithmType = type("local-search");
            final Attribute attribute = ExpressionsFactory.eINSTANCE.createAttribute();
            attribute.setValue(call(function("size")));
            final Instance algorithm = instance(algorithmType);
            algorithm.getAttributes().add(attribute);

            final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
            final Set<EPackage> packages = Set.of(ModelPackage.eINSTANCE);
            final ConfigurationLiterature walker = new ConfigurationLiterature(evaluator, packages, t -> false,
                    List.of());

            // when
            final List<Definition> definitions = walker.definitions(algorithm);

            // then
            Assertions.assertEquals(List.of(algorithmType), definitions);
        }
    }
}
