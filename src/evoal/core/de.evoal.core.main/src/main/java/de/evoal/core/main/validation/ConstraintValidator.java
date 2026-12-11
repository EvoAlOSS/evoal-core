package de.evoal.core.main.validation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.definitions.Parameter;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.core.api.validation.constraints.ConfigurationChecker;
import de.evoal.core.api.validation.constraints.ConfiguredChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.api.validation.constraints.Severity;
import de.evoal.core.api.validation.context.DiagnosticsContext;
import de.evoal.core.api.validation.context.EObjectContext;
import de.evoal.core.api.validation.model.Diagnostics;
import de.evoal.core.api.validation.model.InstanceValidator;

/**
 * Checks the constraint annotations of the DL (e.g. {@code @LowerBoundary}) on every parsed
 *   instance when a configuration is loaded, before the run starts:
 *
 * <ul>
 *   <li>an annotation on an attribute against the value of the attribute, computed by the
 *     languages' interpreter ({@link ConstantEvaluator}). Attributes the instance does not
 *     set are skipped (their DL defaults are checked by
 *     {@link DefaultValueConstraintValidator}).</li>
 *   <li>an annotation on a type, or on one of its super types, against the instance.</li>
 * </ul>
 *
 * A violation is reported at the {@code severity} of the annotation: an error stops the run,
 *   a warning is printed and the run continues. A value that is only known during the run
 *   (e.g. data, or an expression that is evaluated per sample) is reported as an info.
 *   Annotations without a checker of the configuration (e.g. {@code @Literature}) are skipped.
 *   The checkers are the {@link ConfigurationChecker}s of {@link ConstraintCheckers}.
 *
 * <p>This check is meant to move to the Langium validator of the EvoAl IDE extensions once
 *   its language server replaces the Xtext parser.</p>
 */
@Slf4j
@ApplicationScoped
public class ConstraintValidator implements InstanceValidator {
    /**
     * Creates the configured checkers of the annotations.
     */
    @Inject
    private ConstraintCheckers checkerFactory;

    /**
     * The checker of every annotation, empty for annotations without a checker of the
     *   configuration.
     */
    private final Map<Instance, Optional<ConfiguredChecker<ConfigurationChecker>>> checkers = new HashMap<>();

    /**
     * Computes the values of the attributes.
     */
    private final ConstantEvaluator evaluator = new ConstantEvaluator();

    @Inject
    private Event<Diagnostics> events;

    private void apply(final DiagnosticsContext context,
                       final String subject,
                       final Instance annotation,
                       final Object value) {
        final Optional<ConfiguredChecker<ConfigurationChecker>> checker = checkerFor(context, annotation);
        if(checker.isEmpty()) {
            return;
        }

        final ConstraintCheck result = checker.get()
                                              .checker()
                                              .check(value);
        switch(result) {
            case ConstraintCheck.Violated violated -> {
                final Diagnostics.Level level = levelOf(checker.get().severity());
                events.fire(Diagnostics.of(level, context, subject + " " + violated.message() + "."));
            }
            case ConstraintCheck.NotCheckable notCheckable -> {
                final String name = annotation.getDefinition().getName();
                events.fire(Diagnostics.of(Diagnostics.Level.Info, context, subject + " is not checked against @"
                                           + name + ": " + notCheckable.reason() + "."));
            }
            case ConstraintCheck.Satisfied satisfied -> {}
        }
    }

    /**
     * Checks an argument of a call against the annotations of its parameter, e.g.
     *   {@code 1.5} of {@code correlation(data 'x', data 'y', 1.5)} against the bounds of
     *   {@code coefficient}.
     *
     * @param context The context of the diagnostics, the call.
     * @param function The called function.
     * @param parameter The parameter of the function.
     * @param argument The expression that the call passes for the parameter.
     */
    public void checkArgument(final @NonNull DiagnosticsContext context,
                              final @NonNull FunctionDefinition function,
                              final @NonNull Parameter parameter,
                              final @NonNull Expression argument) {
        if(parameter.getConstraints().isEmpty()) {
            return;
        }

        final String subject = "The parameter '" + parameter.getName() + "' of '" + function.getName() + "'";
        final Object computed;
        try {
            computed = evaluator.doSwitch(argument);
        } catch(final RuntimeException e) {
            log.debug("Cannot compute the argument of {}.", subject, e);
            events.fire(Diagnostics.of(Diagnostics.Level.Info, context, subject + " is not checked against its "
                                       + "annotations: its argument cannot be computed before the run."));
            return;
        }

        for(final Instance annotation : parameter.getConstraints()) {
            apply(context, subject, annotation, computed);
        }
    }

    /**
     * Checks a value of an attribute against the annotations of the attribute.
     *
     * @param context The context of the diagnostics.
     * @param attribute The DL attribute.
     * @param value The expression that assigns the value, e.g. the attribute's value in an
     *   instance or its DL default.
     */
    public void checkAttribute(final @NonNull DiagnosticsContext context,
                               final @NonNull AttributeDefinition attribute,
                               final @NonNull Expression value) {
        if(attribute.getConstraints().isEmpty()) {
            return;
        }

        final String subject = "'" + attribute.getName() + "'";
        final Object computed;
        try {
            computed = evaluator.doSwitch(value);
        } catch(final RuntimeException e) {
            log.debug("Cannot compute the value of {}.", subject, e);
            events.fire(Diagnostics.of(Diagnostics.Level.Info, context, subject + " is not checked against its "
                                       + "annotations: its value cannot be computed before the run."));
            return;
        }

        for(final Instance annotation : attribute.getConstraints()) {
            apply(context, subject, annotation, computed);
        }
    }

    /**
     * @return The configured checker of the annotation, or empty if its type has none.
     */
    private Optional<ConfiguredChecker<ConfigurationChecker>> checkerFor(final DiagnosticsContext context,
                                                                         final Instance annotation) {
        return checkers.computeIfAbsent(annotation, a -> createChecker(context, a));
    }

    private Optional<ConfiguredChecker<ConfigurationChecker>> createChecker(final DiagnosticsContext context,
                                                                            final Instance annotation) {
        try {
            return checkerFactory.forConfiguration(annotation);
        } catch(final InitializationException | RuntimeException e) {
            final String qualifiedName = ConstraintCheckers.nameOf(annotation.getDefinition());
            final String name = annotation.getDefinition().getName();
            log.error("Unable to configure the checker of {}.", qualifiedName, e);
            events.fire(Diagnostics.of(Diagnostics.Level.Error, context, "The annotation @" + name + " is invalid: "
                                       + e.getMessage()));
            return Optional.empty();
        }
    }

    /**
     * @return The level of the diagnostics that reports a violation of the given severity.
     */
    static Diagnostics.Level levelOf(final Severity severity) {
        return switch(severity) {
            case ERROR -> Diagnostics.Level.Error;
            case WARNING -> Diagnostics.Level.Warning;
        };
    }

    @Override
    public int priority() {
        return 300;
    }

    @Override
    public void validate(final @NonNull EObjectContext context, final @NonNull Instance instance) {
        final ClassDefinition definition = instance.getDefinition();
        log.debug("Checking the constraints of instance {}.", definition.getName());

        for(ClassDefinition type = definition; type != null; type = type.getSuperType()) {
            for(final Instance annotation : type.getConstraints()) {
                apply(context, "'" + definition.getName() + "'", annotation, instance);
            }
        }

        for(final AttributeDefinition attribute : definition.getAllAttributes()) {
            final Attribute value = instance.findAttribute(attribute);
            if(value != null) {
                checkAttribute(context.child(attribute.getName(), value), attribute, value.getValue());
            }
        }
    }
}
