package de.evoal.optimisation.gp.main;

import java.io.File;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

import de.evoal.optimisation.gp.api.ExpressionEvaluator;
import de.evoal.optimisation.gp.api.ExpressionEvaluator.CompiledExpression;
import de.evoal.optimisation.gp.api.ExpressionFunction;
import de.evoal.optimisation.gp.api.ExpressionFunctions;
import de.evoal.optimisation.gp.api.ExpressionTypes;

/**
 * The error of an expression on the fitness cases of the problem (DL type
 *   {@code 'symbolic-regression-fitness'}, symbolic regression): the expression of a candidate is
 *   evaluated on every fitness case with the values of its inputs, and the error measure compares
 *   the predictions with the targets. The fitness cases come from the problem data
 *   {@code 'symbolic-regression'} ({@link SymbolicRegressionData}), which the run prepares before
 *   the function is loaded. The function takes their arrays in {@link #init} without copying
 *   them: the problem data does not change them after it prepared them, and the function only
 *   reads them, so the threads that evaluate the candidates share plain arrays and no proxy of
 *   the run-scoped problem data. It checks when it is loaded that the problem gives the data and
 *   that every tree of the search data can be evaluated. It is deterministic and only reads the
 *   candidate.
 */
@Dependent
@Named("de.evoal.optimisation.gp.genetic-programming.symbolic-regression-fitness")
@Slf4j
public class SymbolicRegressionFitness extends OptimisationFunctionImpl {
    /**
     * The name of the DL type for messages.
     */
    private static final String NAME = "'symbolic-regression-fitness'";

    /**
     * The fitness cases of the run.
     */
    @Inject
    private SymbolicRegressionData data;

    @Inject
    private DynamicEClassProvider dynamicClasses;

    /**
     * The objective that gets the error.
     */
    private EStructuralFeature error;

    /**
     * Evaluates the expressions.
     */
    private ExpressionEvaluator evaluator;

    /**
     * The search data with the expression.
     */
    private EReference function;

    @Inject
    private AttributeHelper helper;

    /**
     * The error measure.
     */
    private RegressionError measure;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    @Inject @Named("search-space")
    private Space searchSpace;

    /**
     * The fitness cases, the arrays of the problem data, which are only read.
     */
    private ReferenceTable table;

    /**
     * Reads and checks the configuration.
     *
     * @throws IllegalArgumentException if the configuration cannot be used.
     */
    void configure(final EObject configuration) {
        function = functionOf(configuration);
        error = objectiveOf(configuration);
        final EEnumLiteral measureLiteral = helper.lookup(configuration, "measure");
        measure = RegressionError.of(measureLiteral);
    }

    /**
     * @param root The root of an expression.
     * @return The error of the expression on the fitness cases.
     * @throws IllegalArgumentException if the candidate has no expression, i.e. the root is
     *   {@code null}.
     */
    double errorOf(final EObject root) {
        Requirements.requireTrue(root != null,
                                 () -> "The candidate has no expression in '" + function.getName() + "'.");

        final CompiledExpression expression = evaluator.compile(root);
        final double[][] inputs = table.inputs();
        final double[] predictions = new double[table.size()];
        for(int i = 0; i < predictions.length; ++i) {
            final double[] row = inputs[i];
            predictions[i] = expression.evaluate(row);
        }

        final double[] targets = table.targets();

        return measure.of(targets, predictions);
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the candidate has no expression in the {@code function}.
     */
    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        final EObject root = (EObject) candidate.eGet(function);
        final double value = errorOf(root);

        final Object converted = NumericConversions.toType(value, error.getEType());
        final TypedEObject result = optimisationSpace.newEObject();
        result.eSet(error, converted);

        return result;
    }

    private EReference functionOf(final EObject configuration) {
        final EStructuralFeature functionData = helper.lookup(configuration, "function");
        final EStructuralFeature found = searchSpace.find(functionData.getName()).orElse(null);
        if(!(found instanceof EReference reference)) {
            throw new IllegalArgumentException("The 'function' of " + NAME + " has to be structured search data, but '"
                                               + functionData.getName() + "' is not.");
        }

        final EClass rootType = reference.getEReferenceType();
        if(!ExpressionTypes.isExpression(rootType)) {
            throw new IllegalArgumentException("The 'function' of " + NAME + " has to be an 'expression', but '"
                                               + functionData.getName() + "' is " + rootType.getName() + ".");
        }

        return reference;
    }

    @Override
    public OptimisationFunction init(final EObject configuration) {
        configure(configuration);
        useFitnessCases();

        final File file = data.file();
        log.info("Symbolic regression of '{}' on the {} fitness cases of '{}'.", function.getName(), table.size(),
                 file);

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The function only reads the candidate and the fitness cases.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }

    /**
     * @return The objective that gets the error. That it is real data, the annotation
     *   {@code @RequiresRepresentation} of the DL type checks when the configuration is loaded.
     */
    private EStructuralFeature objectiveOf(final EObject configuration) {
        final EStructuralFeature errorData = helper.lookup(configuration, "error");
        final String errorName = errorData.getName();
        final String message = "The 'error' of " + NAME + " has to be optimisation data, but '" + errorName
                               + "' is not.";

        return optimisationSpace.find(errorName)
                                .orElseThrow(() -> new IllegalArgumentException(message));
    }

    /**
     * Takes the fitness cases out of the problem data of the run, the map of the inputs as a copy
     *   and the arrays as they are, and checks that every tree of the {@code function} can be
     *   evaluated with its inputs.
     *
     * @throws IllegalArgumentException if the problem gives no {@code 'symbolic-regression'} or a
     *   tree cannot be evaluated.
     */
    void useFitnessCases() {
        if(!data.isInitialised()) {
            throw new IllegalArgumentException(NAME + " needs the problem data 'symbolic-regression', but the problem "
                                               + "of the run gives none: add given 'symbolic-regression' { inputs := "
                                               + "...; 'fitness-cases' := ...; 'target' := ...; } to the problem.");
        }

        final Map<String, Integer> dataColumns = data.columns();
        final Map<String, Integer> columns = Map.copyOf(dataColumns);
        final double[][] inputs = data.inputs();
        final double[] targets = data.targets();
        table = new ReferenceTable(inputs, targets);

        final Map<String, ExpressionFunction> functions = ExpressionFunctions.standard();
        evaluator = new ExpressionEvaluator(functions, columns);
        final EClass rootType = function.getEReferenceType();
        final List<EClass> types = dynamicClasses.concreteSubclassesOf(rootType);
        final List<String> problems = evaluator.problemsOf(types);
        if(!problems.isEmpty()) {
            throw new IllegalArgumentException("The expressions of '" + function.getName() + "' cannot be evaluated by "
                                               + NAME + ": " + String.join("; ", problems) + ".");
        }
    }
}
