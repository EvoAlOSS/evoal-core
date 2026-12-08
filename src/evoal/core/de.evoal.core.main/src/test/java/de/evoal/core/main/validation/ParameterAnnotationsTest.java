package de.evoal.core.main.validation;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.event.Event;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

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

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.definitions.Parameter;
import de.evoal.languages.v202704.base.expressions.Expression;

import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.context.DiagnosticsContext;
import de.evoal.core.api.validation.model.Diagnostics;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.main.validation.constraints.TestCheckers;

import static org.mockito.Mockito.verify;

/**
 * Annotations on the parameters of a {@code def}, on {@code functions.dl} and {@code calls.ddl} in
 *   {@code de/evoal/core/test/parameters}: {@code weigh} needs an ordinal feature and a weight
 *   in [0, 1], {@code group} at least two features. The first two calls are valid, the other
 *   three break one rule each.
 */
public class ParameterAnnotationsTest {
    private final EObject calls = LanguageHelper.loadFromClasspath("de/evoal/core/test/parameters/calls.ddl");

    /**
     * @return The arguments of every call, in the order of the calls.
     */
    private static List<Argument> argumentsOf(final EObject module) {
        final List<Argument> arguments = new ArrayList<>();
        final ConstraintValidator recording = new ConstraintValidator() {
            @Override
            public void checkArgument(final @NonNull DiagnosticsContext context,
                                      final @NonNull FunctionDefinition function,
                                      final @NonNull Parameter parameter,
                                      final @NonNull Expression argument) {
                arguments.add(new Argument(function.getName(), parameter, new ConstantEvaluator().doSwitch(argument)));
            }
        };

        final Resource resource = module.eResource();
        new CallConstraintValidator(recording).validate(resource);

        return arguments;
    }

    /**
     * @return The results of the checks of every argument, in the order of the calls.
     */
    private static List<ConstraintCheck> checksOf(final EObject module) {
        return argumentsOf(module).stream()
                                  .map(argument -> TestCheckers.check(argument.parameter(), argument.value()))
                                  .toList();
    }

    /**
     * An argument the validator passed on: the function, the parameter and the computed value.
     */
    private record Argument(String function, Parameter parameter, Object value) {
    }

    @Nested
    @DisplayName("given a statement that passes a loop variable to an annotated parameter")
    @ExtendWith(MockitoExtension.class)
    public class GivenALoopVariable {
        @Captor
        private ArgumentCaptor<Diagnostics> diagnostics;

        @Mock
        private Event<Diagnostics> events;

        @InjectMocks
        private ConstraintValidator validator;

        @Test
        public void theArgumentIsNotCheckedWhichIsNoError() {
            // given
            final EObject module = LanguageHelper.parse("test.generator", """
                    import "definitions" from 'de.evoal.core.test.parameters.functions';

                    module test {
                        begin
                            for i in [1] begin
                                group([i]);
                            end
                        end
                    }
                    """);
            final CallConstraintValidator callValidator = new CallConstraintValidator(validator);

            // when
            callValidator.validate(module.eResource());

            // then
            verify(events).fire(diagnostics.capture());
            Assertions.assertEquals(Diagnostics.Level.Info, diagnostics.getValue().level());
        }
    }

    @Nested
    @DisplayName("given statements that call functions with annotated parameters")
    public class GivenCallStatements {
        @Test
        public void eachArgumentIsCheckedAgainstTheAnnotationsOfItsParameter() {
            // given
            final EObject module = LanguageHelper.parse("test.generator", """
                    import "definitions" from 'de.evoal.core.test.parameters.functions';

                    module test {
                        begin
                            group([1, 2]);
                            for i in [1] begin
                                group([1]);
                            end
                        end
                    }
                    """);

            // when
            final List<ConstraintCheck> checks = checksOf(module);

            // then
            Assertions.assertEquals(2, checks.size());
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, checks.get(0));
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, checks.get(1));
        }
    }

    @Nested
    @DisplayName("given the calls of functions with annotated parameters")
    public class GivenCallsWithAnnotatedParameters {
        @Test
        public void eachArgumentIsCheckedAgainstTheAnnotationsOfItsParameter() {
            // when
            final List<ConstraintCheck> checks = checksOf(calls);

            // then
            // weigh(level, 0.5) and group([level, colour]) are valid
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, checks.get(0));
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, checks.get(1));
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, checks.get(2));

            // weigh(colour, 0.5): colour is nominal
            final ConstraintCheck.Violated nominal = Assertions.assertInstanceOf(ConstraintCheck.Violated.class,
                                                                                 checks.get(3));
            Assertions.assertEquals("needs data of at least ordinal scale, but 'colour' is nominal", nominal.message());
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, checks.get(4));

            // weigh(level, 1.5): the weight is above 1
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, checks.get(5));
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, checks.get(6));

            // group([level]): one feature
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, checks.get(7));
        }

        @Test
        public void theRecordedParametersCarryTheirAnnotations() {
            // when
            final List<Argument> arguments = argumentsOf(calls);

            // then
            final List<String> functions = arguments.stream()
                                                    .map(Argument::function)
                                                    .toList();
            Assertions.assertEquals(List.of("weigh", "weigh", "group", "weigh", "weigh", "weigh", "weigh", "group"),
                                    functions);
            Assertions.assertEquals(1, arguments.get(0).parameter().getConstraints().size());
            Assertions.assertEquals(2, arguments.get(1).parameter().getConstraints().size());
            Assertions.assertEquals(1, arguments.get(2).parameter().getConstraints().size());
        }
    }
}
