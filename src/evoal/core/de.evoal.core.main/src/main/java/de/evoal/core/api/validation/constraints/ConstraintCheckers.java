package de.evoal.core.api.validation.constraints;

import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Provider;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.apache.deltaspike.core.api.provider.BeanProvider;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.core.api.dynamic.ValueConverter;

/**
 * Creates the configured checker of a constraint annotation, e.g.
 *   {@code @LowerBoundary { boundary := 0.0; }}, in one of its roles. The checker is the
 *   {@link ConstraintCheckerComponent} named by the fully-qualified name of the annotation's
 *   type. It is configured with the annotation, converted like any other DL instance, and comes
 *   with the {@code severity} of the annotation, which every constraint has.
 *
 * <ul>
 *   <li>{@link #forConfiguration(Instance)} serves the configuration checks when a
 *     configuration is loaded.</li>
 *   <li>{@link #forRuntime(Instance)} serves the checks of values of a run, e.g. the rows of
 *     the pipeline step {@code 'constraint-validation'}. It fails for an annotation that cannot
 *     be checked at run time, so the component that asks stops at its start.</li>
 * </ul>
 * An annotation type without a checker (e.g. {@code @Literature}) has no checker in either
 *   role.
 */
@ApplicationScoped
@Slf4j
public class ConstraintCheckers {
    /**
     * The attribute of every constraint that states how serious a violation is.
     */
    public static final String SEVERITY = "severity";

    /**
     * Converts the annotations into the configurations of their checkers.
     */
    @Inject
    private Provider<ValueConverter> converters;

    /**
     * Looks up the checker of an annotation type. Tests override it to run without CDI.
     *
     * @param name The fully-qualified name of the annotation type, e.g.
     *   {@code de.evoal.core.constraints.LowerBoundary}.
     * @return A new checker of the annotation type, empty if the type has none.
     */
    protected Optional<ConstraintCheckerComponent> componentNamed(final @NonNull String name) {
        final ConstraintCheckerComponent component =
                BeanProvider.getContextualReference(name, true, ConstraintCheckerComponent.class);

        return Optional.ofNullable(component);
    }

    /**
     * Converts the annotation into the configuration of its checker. Tests override it to run
     *   without CDI.
     *
     * @param annotation The annotation, e.g. {@code @UpperBoundary { boundary := 1.0; }}.
     * @return The annotation as an object of the runtime model.
     * @throws InitializationException if the annotation cannot be converted.
     */
    protected EObject configurationOf(final @NonNull Instance annotation) throws InitializationException {
        try {
            return (EObject) converters.get()
                                       .setTargetType(null)
                                       .convert(annotation);
        } catch(final RuntimeException e) {
            throw new InitializationException(e.getMessage(), e);
        }
    }

    /**
     * Configures the checker with the annotation.
     *
     * @return The configured checker with the severity of the annotation.
     * @throws InitializationException if the annotation cannot configure the checker.
     */
    private <C extends ConstraintCheckerComponent> ConfiguredChecker<C> configure(final C checker,
                                                                                  final Instance annotation)
            throws InitializationException {
        final EObject configuration = configurationOf(annotation);
        checker.init(configuration);
        final Severity severity = severityOf(configuration);

        return new ConfiguredChecker<>(checker, severity);
    }

    /**
     * @param annotation The annotation, e.g. {@code @UpperBoundary { boundary := 1.0; }}.
     * @return The configured checker of the configuration with the severity of the annotation,
     *   or empty if its type has none (e.g. {@code @Literature}) or its checker checks only
     *   values of a run.
     * @throws InitializationException if the annotation cannot configure its checker.
     */
    public Optional<ConfiguredChecker<ConfigurationChecker>> forConfiguration(final @NonNull Instance annotation)
            throws InitializationException {
        final String name = nameOf(annotation.getDefinition());
        final Optional<ConstraintCheckerComponent> component = componentNamed(name);
        if(component.isEmpty()) {
            log.debug("The annotation {} has no checker.", name);

            return Optional.empty();
        }

        if(!(component.get() instanceof ConfigurationChecker checker)) {
            log.debug("The annotation {} has no checker of the configuration.", name);

            return Optional.empty();
        }

        return Optional.of(configure(checker, annotation));
    }

    /**
     * @param annotation The annotation, e.g. {@code @UpperBoundary { boundary := 1.0; }}.
     * @return The configured checker of the values of a run with the severity of the annotation,
     *   or empty if its type has none (e.g. {@code @Literature}).
     * @throws InitializationException if the annotation cannot configure its checker, if its
     *   checker checks only the configuration (e.g. {@code @Requires}), or if the configured
     *   annotation cannot be checked at run time (e.g. a {@code @MultiVariateConstraint} with a
     *   path expression). The message names the annotation and the reason.
     */
    public Optional<ConfiguredChecker<RuntimeChecker>> forRuntime(final @NonNull Instance annotation)
            throws InitializationException {
        final String name = nameOf(annotation.getDefinition());
        final Optional<ConstraintCheckerComponent> component = componentNamed(name);
        if(component.isEmpty()) {
            log.debug("The annotation {} has no checker.", name);

            return Optional.empty();
        }

        final String label = "@" + annotation.getDefinition().getName();
        if(!(component.get() instanceof RuntimeChecker checker)) {
            throw new InitializationException("The annotation " + label + " cannot be checked at run time: it is "
                                              + "only checked when the configuration is loaded.");
        }

        final ConfiguredChecker<RuntimeChecker> configured = configure(checker, annotation);
        final Optional<String> problem = checker.runtimeProblem();
        if(problem.isPresent()) {
            throw new InitializationException("The annotation " + label + " cannot be checked at run time: "
                                              + problem.get() + ".");
        }

        return Optional.of(configured);
    }

    /**
     * @param definition A DL type.
     * @return The fully-qualified name of the DL type, which names its checker.
     */
    public static String nameOf(final @NonNull ClassDefinition definition) {
        return definition.eContainer() instanceof Module module
               ? module.getName() + "." + definition.getName()
               : definition.getName();
    }

    /**
     * @param configuration The converted annotation.
     * @return The severity of the annotation, {@code error} for an annotation type that does not
     *   extend {@code Constraint}.
     * @throws InitializationException if the severity is no literal of {@code Severity}.
     */
    private static Severity severityOf(final EObject configuration) throws InitializationException {
        final EStructuralFeature feature = configuration.eClass().getEStructuralFeature(SEVERITY);
        if(feature == null) {
            return Severity.ERROR;
        }

        try {
            return Severity.of(configuration.eGet(feature));
        } catch(final IllegalArgumentException e) {
            throw new InitializationException(e.getMessage(), e);
        }
    }
}
