package de.evoal.core.main.validation.constraints;

import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.interpreter.InvalidComparisonException;
import de.evoal.languages.interpreter.MissingEnumValue;
import de.evoal.languages.interpreter.NonBooleanOperandException;
import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.PathExpression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.expressions.ValueReference;
import de.evoal.languages.v202704.base.types.EnumDefinitionReference;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.languages.ExpressionText;
import de.evoal.core.api.languages.paths.PathException;
import de.evoal.core.api.languages.paths.PathParser;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.api.validation.constraints.RuntimeChecker;

/**
 * Checks {@code @MultiVariateConstraint} on a type at run time: its {@code 'expression'} has to
 *   be true for every object of the type, e.g. {@code self.'c1' + self.'c2' >= 4.0}. {@code self}
 *   is an {@code EObject} of the type, e.g. structured data of a row, and an attribute reference
 *   reads the feature of the same name, also of an instance in an attribute, e.g.
 *   {@code self.'mover'.'c1'}. A condition with a path expression or a function call cannot be
 *   checked at run time ({@link #runtimeProblem()}). {@code evoal-lang} checks the condition on
 *   the instances of the configuration before the run.
 */
@Dependent
@Named("de.evoal.core.constraints.MultiVariateConstraint")
public class MultiVariateChecker implements RuntimeChecker {
    /**
     * The functions on the selections of path expressions, declared in
     *   {@code de.evoal.core.constraints}.
     */
    private static final Set<String> SELECTION_FUNCTIONS = Set.of("count", "exists", "max", "min");

    /**
     * The module that declares the {@link #SELECTION_FUNCTIONS}.
     */
    private static final String SELECTION_FUNCTIONS_MODULE = "de.evoal.core.constraints";

    /**
     * The condition of the constraint.
     */
    private Expression expression;

    public MultiVariateChecker() {
    }

    /**
     * Creates a configured checker, e.g., for tests.
     */
    public MultiVariateChecker(final Expression expression) {
        this.expression = expression;
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the value is no {@code EObject} or the condition cannot
     *   be evaluated on it, e.g. because an attribute that it reads is not set.
     */
    @Override
    public ConstraintCheck checkRuntimeValue(final Object value) {
        if(!(value instanceof EObject object)) {
            throw new IllegalArgumentException("A @MultiVariateConstraint checks objects, but the value is " + value
                                               + ".");
        }

        final Object result;
        try {
            result = new ObjectEvaluator(object).doSwitch(expression);
        } catch(final InvalidComparisonException | NonBooleanOperandException e) {
            return invalidConstraint(e);
        } catch(final RuntimeException e) {
            final String text = ExpressionText.of(expression);

            throw new IllegalArgumentException("'" + text + "' cannot be evaluated: " + e.getMessage() + ".", e);
        }

        return resultOf(result);
    }

    @Override
    public ConstraintCheckerComponent init(final EObject config) throws InitializationException {
        final EStructuralFeature feature = config.eClass().getEStructuralFeature("expression");
        if(feature == null || !(config.eGet(feature) instanceof Expression condition)) {
            throw new InitializationException("A @MultiVariateConstraint needs an 'expression'.");
        }

        requireValidPaths(condition);
        expression = condition;

        return this;
    }

    /**
     * @return The violation of a condition that cannot be evaluated as it is written, e.g. one
     *   that compares an enum literal with a string.
     */
    private ConstraintCheck invalidConstraint(final RuntimeException cause) {
        final String text = ExpressionText.of(expression);

        return ConstraintCheck.violated("has an invalid constraint '" + text + "': " + cause.getMessage());
    }

    /**
     * @return Whether the function is one of the {@link #SELECTION_FUNCTIONS}.
     */
    private static boolean isSelectionFunction(final FunctionDefinition function) {
        final boolean isDeclaredInConstraints = function != null
                                                && function.eContainer() instanceof Module module
                                                && SELECTION_FUNCTIONS_MODULE.equals(module.getName());

        return isDeclaredInConstraints && SELECTION_FUNCTIONS.contains(function.getName());
    }

    /**
     * @return Why the call cannot be evaluated on a value of the run.
     */
    private String problemOf(final Call call) {
        final String text = ExpressionText.of(expression);
        final FunctionDefinition function = call.getFunction();
        final String name = function == null ? ExpressionText.of(call) : function.getName();
        if(isSelectionFunction(function)) {
            return "its condition '" + text + "' uses '" + name + "' on a selection of the configuration tree, which "
                   + "a value of the run does not have";
        }

        return "its condition '" + text + "' calls '" + name + "', which cannot be evaluated on a value of the run";
    }

    /**
     * Parses every path expression of the condition, so a syntax error is reported once for the
     *   annotation, not for every instance.
     *
     * @throws InitializationException for the first invalid path.
     */
    private static void requireValidPaths(final Expression condition) throws InitializationException {
        // the condition itself can be a path, too
        final TreeIterator<Object> contents = EcoreUtil.getAllContents(Set.of(condition));
        while(contents.hasNext()) {
            if(!(contents.next() instanceof PathExpression path)) {
                continue;
            }

            try {
                PathParser.parse(path.getPath());
            } catch(final PathException e) {
                throw new InitializationException(e.getMessage(), e);
            }
        }
    }

    /**
     * @return Satisfied if the condition evaluated to true, otherwise violated.
     */
    private ConstraintCheck resultOf(final Object result) {
        if(Boolean.TRUE.equals(result)) {
            return ConstraintCheck.satisfied();
        }

        final String text = ExpressionText.of(expression);

        return ConstraintCheck.violated("violates '" + text + "'");
    }

    /**
     * {@inheritDoc}
     *
     * <p>A path expression and the functions {@code count}, {@code exists}, {@code min} and
     *   {@code max} select objects of the configuration tree, which a value of the run does not
     *   have. Other functions cannot be evaluated by the checker at all.</p>
     */
    @Override
    public Optional<String> runtimeProblem() {
        // the condition itself can be a path, too
        final TreeIterator<Object> contents = EcoreUtil.getAllContents(Set.of(expression));
        while(contents.hasNext()) {
            final Object element = contents.next();
            if(element instanceof Call call) {
                return Optional.of(problemOf(call));
            }

            if(element instanceof PathExpression path) {
                final String text = ExpressionText.of(expression);

                return Optional.of("its condition '" + text + "' selects objects of the configuration tree with the "
                                   + "path \"" + path.getPath() + "\", which a value of the run does not have");
            }
        }

        return Optional.empty();
    }

    /**
     * Evaluates the condition on an object of the run: {@code self} is the object, and an
     *   attribute reference yields the value of the feature of the attribute's name. An array of
     *   arrays becomes nested lists. A literal of an enum attribute becomes the literal of the DL
     *   enum, so that the condition can compare it with the literals it names. The attributes of
     *   DL types are not unsettable: an attribute that the object does not set has its default
     *   (the DL default, otherwise 0, {@code false} or the first literal of its enum), and the
     *   condition reads it. EMF cannot tell such a default from a value set to it. Only an enum
     *   attribute whose value is {@code null} is a {@link MissingEnumValue}.
     */
    private static final class ObjectEvaluator extends ConstantEvaluator {
        private final EObject self;

        private ObjectEvaluator(final EObject self) {
            this.self = self;
        }

        @Override
        public Object caseAttributeReference(final AttributeReference reference) {
            final Object target = reference.getTarget() == null ? self : doSwitch(reference.getTarget());
            if(!(target instanceof EObject object)) {
                throw new IllegalStateException("cannot follow '" + ExpressionText.of(reference) + "'");
            }

            return valueOf(object, reference.getAttribute());
        }

        @Override
        public Object caseValueReference(final ValueReference reference) {
            if(reference instanceof ValueDefinitionReference definition
                    && definition.getDefinition() instanceof AttributeDefinition attribute) {
                return valueOf(self, attribute);
            }

            return super.caseValueReference(reference);
        }

        /**
         * @return The literal of the DL enum with the name of the value's literal, a
         *   {@link MissingEnumValue} for no value.
         * @throws IllegalStateException if the enum has no literal of that name.
         */
        private static Object toLiteralDefinition(final EnumDefinition type, final String name, final Object value) {
            if(value == null) {
                return new MissingEnumValue(name);
            }

            final String literal = value instanceof Enumerator enumerator
                                   ? enumerator.getName()
                                   : String.valueOf(value);

            return type.getLiterals()
                       .stream()
                       .filter(candidate -> candidate.getName().equals(literal))
                       .map(EnumLiteralDefinition.class::cast)
                       .findFirst()
                       .orElseThrow(() -> new IllegalStateException("'" + name + "' is '" + literal + "', which is no "
                                                                    + "literal of '" + type.getName() + "'"));
        }

        /**
         * @return The value of the feature with the name of the attribute.
         * @throws IllegalStateException if the object has no such feature or the feature has no
         *   value.
         */
        private static Object valueOf(final EObject object, final AttributeDefinition referenced) {
            final String name = referenced.getName();
            final EStructuralFeature feature = object.eClass().getEStructuralFeature(name);
            if(feature == null) {
                final String type = object.eClass().getName();

                throw new IllegalStateException("'" + name + "' is no attribute of '" + type + "'");
            }

            final Object value = object.eGet(feature);
            if(referenced.getType() instanceof EnumDefinitionReference enumType) {
                return toLiteralDefinition(enumType.getDefinition(), name, value);
            }

            if(value == null) {
                throw new IllegalStateException("'" + name + "' is not set");
            }

            // copies of the lists, with nested lists instead of the array objects of an array of arrays
            return DynamicArrays.toJava(value);
        }
    }
}
