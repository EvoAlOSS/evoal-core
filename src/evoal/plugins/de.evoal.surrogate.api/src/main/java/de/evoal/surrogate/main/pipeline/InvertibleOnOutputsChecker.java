package de.evoal.surrogate.main.pipeline;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.validation.constraints.ConfigurationChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.mll.MachineLearningModule;

/**
 * Checks {@code @InvertibleOnOutputs} (on {@code 'preparation-step'}): a preparation step that
 *   is not an {@code 'invertible-preparation-step'} must not name an output feature of the
 *   learning task of its MLL module, because its effect on the output cannot be undone after
 *   the prediction. The checker only checks the configuration.
 */
@Dependent
@Named("de.evoal.surrogate.pipeline.InvertibleOnOutputs")
public class InvertibleOnOutputsChecker implements ConfigurationChecker {
    /**
     * The DL type of the preparation steps whose effect can be undone.
     */
    private static final String INVERTIBLE = "invertible-preparation-step";

    /**
     * The DL module that declares {@link #INVERTIBLE}.
     */
    private static final String MODULE = "de.evoal.surrogate.pipeline";

    @Override
    public ConstraintCheck check(final Object value) {
        if(!(value instanceof Instance instance)) {
            return ConstraintCheck.notCheckable("it is not a parsed step");
        }

        final Optional<MachineLearningModule> module = moduleOf(instance);
        if(module.isEmpty()) {
            return ConstraintCheck.notCheckable("it is not part of an MLL module");
        }

        if(isInvertible(instance.getDefinition())) {
            return ConstraintCheck.satisfied();
        }

        final List<?> outputs = module.get().getTask().getOutputs();
        final Optional<String> output = featuresOf(instance).stream()
                                                            .map(TypeDefinitionReference::getDefinition)
                                                            .filter(outputs::contains)
                                                            .findFirst()
                                                            .map(feature -> feature.getName());

        return output.map(InvertibleOnOutputsChecker::violationFor)
                     .orElseGet(ConstraintCheck::satisfied);
    }

    /**
     * @return The data references of {@code features}.
     */
    private static List<TypeDefinitionReference> featuresOf(final Instance instance) {
        final Attribute attribute = instance.findAttribute("features");
        if(attribute == null || !(attribute.getValue() instanceof ArrayExpression array)) {
            return List.of();
        }

        return array.getValues()
                    .stream()
                    .filter(TypeDefinitionReference.class::isInstance)
                    .map(TypeDefinitionReference.class::cast)
                    .toList();
    }

    @Override
    public ConstraintCheckerComponent init(final EObject configuration) {
        return this;
    }

    private static boolean isInvertible(final ClassDefinition type) {
        for(ClassDefinition current = type; current != null; current = current.getSuperType()) {
            if(INVERTIBLE.equals(current.getName())
                    && current.eContainer() instanceof DefinitionModule module
                    && MODULE.equals(module.getName())) {
                return true;
            }
        }

        return false;
    }

    private static Optional<MachineLearningModule> moduleOf(final EObject element) {
        for(EObject current = element; current != null; current = current.eContainer()) {
            if(current instanceof MachineLearningModule module) {
                return Optional.of(module);
            }
        }

        return Optional.empty();
    }

    /**
     * @return The violation of a step that transforms the given output feature.
     */
    private static ConstraintCheck violationFor(final String output) {
        return ConstraintCheck.violated("transforms the output feature '" + output + "' but cannot be undone after "
                                        + "the prediction; use an invertible preparation step");
    }
}
