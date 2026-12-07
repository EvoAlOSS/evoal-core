package de.evoal.core.main.validation;

import java.util.ArrayList;
import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.definitions.Parameter;
import de.evoal.languages.v202704.base.expressions.Expression;

import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.context.DiagnosticsContext;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.main.validation.constraints.TestCheckers;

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
    private List<Argument> arguments() {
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

        new CallConstraintValidator(recording).validate(calls.eResource());

        return arguments;
    }

    /**
     * An argument the validator passed on: the function, the parameter and the computed value.
     */
    private record Argument(String function, Parameter parameter, Object value) {
    }

    @Nested
    @DisplayName("given the calls of functions with annotated parameters")
    public class GivenCallsWithAnnotatedParameters {
        @Test
        public void eachArgumentIsCheckedAgainstTheAnnotationsOfItsParameter() {
            // when
            final List<ConstraintCheck> checks = arguments().stream()
                                                            .map(argument -> TestCheckers.check(argument.parameter(),
                                                                                                argument.value()))
                                                            .toList();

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
            final List<Argument> arguments = arguments();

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
