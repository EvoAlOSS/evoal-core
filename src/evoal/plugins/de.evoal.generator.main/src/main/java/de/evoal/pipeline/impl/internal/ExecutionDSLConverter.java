package de.evoal.pipeline.impl.internal;

import java.util.Map;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.languages.ParameterEvaluator;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.CounterRange;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.ForStatement;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.execution.Statement;
import de.evoal.languages.v202704.execution.ValueRange;
import de.evoal.languages.v202704.execution.util.ExecutionSwitch;
import de.evoal.languages.v202704.generator.PipelineDefinition;
import de.evoal.languages.v202704.generator.Step;
import de.evoal.languages.v202704.generator.WriteStatement;

/**
 * Copies the statements of a generator module into those of the program. The copied expressions
 *   refer to the copies of the loop variables and to the converted pipelines, which are the ones
 *   that have a value while the program runs. Steps in the arguments of a call are converted like
 *   the steps of a pipeline.
 */
public class ExecutionDSLConverter extends ExecutionSwitch<Object> {
    /**
     * The name of the module that declares {@value #EXECUTE}.
     */
    private static final String BASE_MODULE = "de.evoal.pipeline.base";

    /**
     * What {@value #EXECUTE} executes, for messages.
     */
    private static final String EXECUTABLE = "pipeline, name of a pipeline or array of steps, e.g. 'main', \"main\" "
                                             + "or [pipeline 'main']";

    /**
     * The name of the built-in function that executes a pipeline.
     */
    private static final String EXECUTE = "execute";

    private final GeneratorDSLConverter converter;

    private final ExecutionFactory execFactory = ExecutionFactory.eINSTANCE;

    private final ExpressionsFactory exprFactory = ExpressionsFactory.eINSTANCE;

    /**
     * The variables of the program by those of the module: pipelines and, as soon as their loop
     *   is converted, loop variables.
     */
    private final Map<NamedVariable, NamedVariable> variables;

    /**
     * @param converter The converter of the generator module, which converts the pipelines and the write statements.
     * @param variables The variables of the program by those of the module, shared with the converter.
     */
    public ExecutionDSLConverter(final GeneratorDSLConverter converter,
                                 final Map<NamedVariable, NamedVariable> variables) {
        this.converter = converter;
        this.variables = variables;
    }

    @Override
    public Block caseBlock(final Block block) {
        final Block result = execFactory.createBlock();

        block.getStatements()
                .stream()
                .map(this::doSwitch)
                .map(Statement.class::cast)
                .forEach(result.getStatements()::add);

        return result;
    }

    /**
     * Copies a call of a built-in function. {@code execute} gets what it executes, see
     *   {@link #toExecutable}.
     *
     * @throws IllegalArgumentException if {@code execute} has not exactly one parameter, or cannot
     *   execute it.
     */
    @Override
    public CallStatement caseCallStatement(final CallStatement obj) {
        final Call call = obj.getCall();
        final Call copy = exprFactory.createCall();
        copy.setFunction(call.getFunction());

        if(isExecute(call)) {
            if(call.getParameters().size() != 1) {
                throw new IllegalArgumentException("execute needs one " + EXECUTABLE + ".");
            }

            final Expression parameter = call.getParameters()
                                             .getFirst();
            final Expression executable = toExecutable(parameter);
            copy.getParameters().add(executable);
        } else {
            call.getParameters()
                .stream()
                .map(this::copy)
                .forEach(copy.getParameters()::add);
        }

        final CallStatement result = execFactory.createCallStatement();
        result.setCall(copy);

        return result;
    }

    @Override
    public CounterRange caseCounterRange(final CounterRange obj) {
        final CounterRange result = execFactory.createCounterRange();

        result.setStart(copy(obj.getStart()));
        result.setEnd(copy(obj.getEnd()));
        result.setIncrement(copy(obj.getIncrement()));

        return result;
    }

    @Override
    public ForStatement caseForStatement(final ForStatement obj) {
        final ForStatement result = execFactory.createForStatement();
        // first, since the body refers to the copy of the variable
        result.setVar(caseNamedVariable(obj.getVar()));
        result.setBody(caseBlock(obj.getBody()));
        result.setRange((de.evoal.languages.v202704.execution.Range)doSwitch(obj.getRange()));

        return result;
    }

    @Override
    public NamedVariable caseNamedVariable(final NamedVariable obj) {
        final NamedVariable result = execFactory.createNamedVariable();
        result.setName(obj.getName());
        variables.put(obj, result);

        return result;
    }

    /**
     * Converts a {@code write} statement of either form into the call of its function.
     */
    @Override
    public Object caseStatement(final Statement obj) {
        if(obj instanceof WriteStatement statement) {
            return converter.doSwitch(statement);
        }

        return super.caseStatement(obj);
    }

    @Override
    public ValueRange caseValueRange(final ValueRange obj) {
        final ValueRange result = execFactory.createValueRange();

        obj.getElements()
                .stream()
                .map(this::copy)
                .forEach(result.getElements()::add);

        return result;
    }

    /**
     * @return A copy of the expression that refers to the variables of the program and contains
     *   the converted steps.
     */
    Expression copy(final Expression expression) {
        final EcoreUtil.Copier copier = new EcoreUtil.Copier() {
            @Override
            public EObject copy(final EObject original) {
                if(original instanceof Step step) {
                    return (EObject) converter.doSwitch(step);
                }

                return super.copy(original);
            }

            @Override
            public EObject get(final Object original) {
                final EObject copy = super.get(original);
                if(copy != null) {
                    return copy;
                }

                // a variable is no part of the expression, so the copier does not copy it
                return original instanceof NamedVariable variable ? variables.get(variable) : null;
            }
        };
        final Expression copy = (Expression) copier.copy(expression);
        copier.copyReferences();

        return copy;
    }

    /**
     * @return Whether the call is the built-in function {@code execute} of the pipeline module.
     */
    private static boolean isExecute(final Call call) {
        final FunctionDefinition definition = call.getFunction();
        if(definition == null || !EXECUTE.equals(definition.getName())) {
            return false;
        }

        return definition.eContainer() instanceof DefinitionModule module && BASE_MODULE.equals(module.getName());
    }

    /**
     * Converts the parameter of {@code execute}: a reference to a pipeline or an array of steps is
     *   copied. Any other expression has to be the name of a pipeline of the module as a string. It
     *   becomes a reference to the converted pipeline, so an unknown name is rejected before the
     *   program runs.
     *
     * @throws IllegalArgumentException if the parameter is none of them.
     */
    private Expression toExecutable(final Expression parameter) {
        final boolean isPipeline = parameter instanceof ValueDefinitionReference reference
                                   && reference.getDefinition() instanceof PipelineDefinition;
        // the grammar does not mix steps with other elements
        final boolean isArrayOfSteps = parameter instanceof ArrayExpression array
                                       && array.getValues()
                                               .stream()
                                               .anyMatch(Step.class::isInstance);
        if(isPipeline || isArrayOfSteps) {
            return copy(parameter);
        }

        final String name = ParameterEvaluator.evaluate(parameter, String.class, EXECUTABLE);

        return converter.referenceToPipeline(name);
    }
}
