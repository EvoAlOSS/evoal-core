package de.evoal.optimisation.pso.main.configuration;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.main.validation.constraints.LowerBoundaryChecker;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;
import de.evoal.core.main.validation.constraints.RequiresBoundariesChecker;
import de.evoal.core.main.validation.constraints.UpperBoundaryChecker;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.PathExpression;

/**
 * Runs the checkers of {@code @LowerBoundary}, {@code @UpperBoundary},
 *   {@code @MultiVariateConstraint} and {@code @RequiresBoundaries} on every instance of a loaded
 *   configuration, as the configuration check of a run does: the annotations of the instance's
 *   type and its super types against the instance, and the annotations of each set attribute
 *   against its value. The checkers are configured from the annotations by hand, because the
 *   tests run without CDI. Other annotations are skipped.
 */
final class ConstraintViolationsHelper {
    private ConstraintViolationsHelper() {
    }

    /**
     * @return The checker of a {@code @LowerBoundary} or {@code @UpperBoundary}.
     */
    private static ConstraintCheckerComponent boundaryChecker(final Class<? extends ConstraintCheckerComponent> type,
                                                              final Instance annotation) {
        final Object boundary = valueOf(annotation, "boundary", null);
        final Object inclusive = valueOf(annotation, "inclusive", true);

        return create(type, new Class<?>[] {Number.class, boolean.class}, boundary, inclusive);
    }

    private static void check(final Expression constraint,
                              final Object value,
                              final String subject,
                              final List<String> violations) {
        checkerOf(constraint).ifPresent(checker -> {
            if(checker.check(value) instanceof ConstraintCheck.Violated violated) {
                violations.add(subject + " " + violated.message());
            }
        });
    }

    /**
     * @return The configured checker of the annotation, or empty for an annotation that this
     *   helper does not check.
     */
    private static Optional<ConstraintCheckerComponent> checkerOf(final Expression constraint) {
        if(!(constraint instanceof Instance annotation) || annotation.getDefinition() == null) {
            return Optional.empty();
        }

        return switch(annotation.getDefinition().getName()) {
            case "LowerBoundary" -> Optional.of(boundaryChecker(LowerBoundaryChecker.class, annotation));
            case "UpperBoundary" -> Optional.of(boundaryChecker(UpperBoundaryChecker.class, annotation));
            case "MultiVariateConstraint" -> Optional.of(multiVariateChecker(annotation));
            case "RequiresBoundaries" -> Optional.of(requiresBoundariesChecker(annotation));
            default -> Optional.empty();
        };
    }

    /**
     * Calls the configuring constructor of a checker, which the checkers keep package-private
     *   for their own tests.
     */
    private static ConstraintCheckerComponent create(final Class<? extends ConstraintCheckerComponent> type,
                                                     final Class<?>[] parameters,
                                                     final Object... arguments) {
        try {
            final Constructor<? extends ConstraintCheckerComponent> constructor =
                    type.getDeclaredConstructor(parameters);
            constructor.setAccessible(true);

            return constructor.newInstance(arguments);
        } catch(final ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot configure " + type.getSimpleName() + ".", e);
        }
    }

    /**
     * @return Whether the attribute has an annotation that this helper checks.
     */
    private static boolean hasCheckedConstraint(final AttributeDefinition attribute) {
        return attribute.getConstraints()
                        .stream()
                        .map(ConstraintViolationsHelper::checkerOf)
                        .anyMatch(Optional::isPresent);
    }

    /**
     * @return The checker of a {@code @MultiVariateConstraint}.
     */
    private static ConstraintCheckerComponent multiVariateChecker(final Instance annotation) {
        final Expression expression = annotation.findAttribute("expression").getValue();

        return new MultiVariateChecker(expression);
    }

    /**
     * @param module A loaded configuration.
     * @return One line per violated annotation, the subject first, e.g.
     *   {@code 'c1' is -0.5, but must be >= 0.0}, in the order of the instances and attributes.
     */
    static List<String> of(final EObject module) {
        final List<String> violations = new ArrayList<>();
        final ConstantEvaluator evaluator = new ConstantEvaluator();

        final TreeIterator<EObject> contents = module.eAllContents();
        while(contents.hasNext()) {
            final EObject element = contents.next();
            if(!(element instanceof Instance instance) || instance.getDefinition() == null) {
                continue;
            }

            final ClassDefinition definition = instance.getDefinition();
            for(ClassDefinition type = definition; type != null; type = type.getSuperType()) {
                for(final Expression constraint : type.getConstraints()) {
                    check(constraint, instance, "'" + definition.getName() + "'", violations);
                }
            }

            for(final AttributeDefinition attribute : definition.getAllAttributes()) {
                final Attribute value = instance.findAttribute(attribute);
                if(value == null || !hasCheckedConstraint(attribute)) {
                    continue;
                }

                final Object computed = evaluator.doSwitch(value.getValue());
                for(final Expression constraint : attribute.getConstraints()) {
                    check(constraint, computed, "'" + attribute.getName() + "'", violations);
                }
            }
        }

        return violations;
    }

    /**
     * @return The path of the annotation's path attribute, e.g.
     *   {@code /algorithm/problem/searchSpace}.
     */
    private static String pathOf(final Instance annotation, final String name) {
        final Expression value = annotation.findAttribute(name).getValue();
        if(value instanceof PathExpression path) {
            return path.getPath();
        }

        final TreeIterator<EObject> contents = value.eAllContents();
        while(contents.hasNext()) {
            if(contents.next() instanceof PathExpression path) {
                return path.getPath();
            }
        }

        final String annotationName = annotation.getDefinition().getName();
        throw new IllegalArgumentException("The attribute '" + name + "' of @" + annotationName + " has no path.");
    }

    /**
     * @return The checker of a {@code @RequiresBoundaries}.
     */
    private static ConstraintCheckerComponent requiresBoundariesChecker(final Instance annotation) {
        final String features = pathOf(annotation, "features");
        final Object lower = valueOf(annotation, "lower", false);
        final Object upper = valueOf(annotation, "upper", false);
        final Class<?>[] parameters = {String.class, boolean.class, boolean.class};

        return create(RequiresBoundariesChecker.class, parameters, features, lower, upper);
    }

    /**
     * @return The computed value of the annotation's attribute, or the DL default if the
     *   annotation does not set it.
     */
    private static Object valueOf(final Instance annotation, final String name, final Object fallback) {
        final Attribute attribute = annotation.findAttribute(name);

        return attribute == null ? fallback : new ConstantEvaluator().doSwitch(attribute.getValue());
    }
}
