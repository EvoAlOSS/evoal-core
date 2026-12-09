package de.evoal.surrogate.main.internal;

import java.util.Map;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.ExpressionText;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallModelFunction;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.CounterRange;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.ForStatement;
import de.evoal.languages.v202704.execution.ModelFunction;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.execution.Range;
import de.evoal.languages.v202704.execution.Statement;
import de.evoal.languages.v202704.execution.ValueRange;
import de.evoal.languages.v202704.execution.util.ExecutionSwitch;
import de.evoal.languages.v202704.generator.PipelineDefinition;
import de.evoal.languages.v202704.generator.Step;

@Slf4j
public class ExecutionModelConverter extends ExecutionSwitch<Object> {
    /**
     * Factory for creating execution model elements.
     */
    private final static ExecutionFactory execFactory = ExecutionFactory.eINSTANCE;

    /**
     * What {@value #EXECUTE} executes, for messages.
     */
    private static final String EXECUTABLE = "pipeline or array of steps, e.g. 'validation' or [pipeline 'validation']";

    /**
     * The function that executes a pipeline.
     */
    private static final String EXECUTE = "de.evoal.pipeline.base.execute";

    /**
     * Factory for creating expressions.
     */
    private final static ExpressionsFactory exprFactory = ExpressionsFactory.eINSTANCE;

    /**
     * The function that computes the goodness of fit.
     */
    private static final String GOF_CALCULATOR = "de.evoal.surrogate.pipeline.gof-calculator";

    /**
     * The converter for converting expressions.
     */
    private final ExpressionConverter converter;

    @Setter
    private ModelFunction gofFunction = null;

    /**
     * The variables mapping used.
     */
    private final Map<NamedVariable, NamedVariable> variables;

    public ExecutionModelConverter(final Map<NamedVariable, NamedVariable> variables,
                                   final ExpressionConverter converter) {
        this.variables = variables;
        this.converter = converter;
    }

    /**
     * @param name The qualified name of a function.
     * @return Whether the call is a call of the function.
     */
    private static boolean calls(final Call call, final String name) {
        final FunctionDefinition function = call.getFunction();
        final DefinitionModule module = (DefinitionModule) function.eContainer();
        final String functionName = module.getName() + "." + function.getName();

        return name.equals(functionName);
    }

    @Override
    public Block caseBlock(final Block block) {
        final Block result = execFactory.createBlock();

        block.getStatements()
                .stream()
                .map(this::doSwitch)
                .map(Statement.class::cast)
                .forEachOrdered(result.getStatements()::add);

        return result;
    }

    /**
     * Copies a call of a built-in function. A call of {@code 'gof-calculator'} becomes a call of the
     *   model function with the statements of {@code specify gof}.
     *
     * @throws IllegalArgumentException if {@code execute} has not exactly one parameter, or cannot
     *   execute it.
     */
    @Override
    public Statement caseCallStatement(final CallStatement statement) {
        final Call call = statement.getCall();
        if(calls(call, GOF_CALCULATOR)) {
            final CallModelFunction result = execFactory.createCallModelFunction();
            result.setFunction(gofFunction);

            return result;
        }

        if(calls(call, EXECUTE)) {
            requireExecutable(call);
        }

        final Call copy = exprFactory.createCall();
        copy.setFunction(call.getFunction());
        call.getParameters()
            .stream()
            .map(converter::doSwitch)
            .forEachOrdered(copy.getParameters()::add);

        final CallStatement result = execFactory.createCallStatement();
        result.setCall(copy);

        return result;
    }

    @Override
    public CounterRange caseCounterRange(final CounterRange obj) {
        log.info("Copying counter range.");
        final CounterRange result = execFactory.createCounterRange();

        result.setStart(converter.doSwitch(obj.getStart()));
        result.setEnd(converter.doSwitch(obj.getEnd()));
        result.setIncrement(converter.doSwitch(obj.getIncrement()));

        return result;
    }

    @Override
    public ForStatement caseForStatement(final ForStatement obj) {
        final ForStatement result = execFactory.createForStatement();
        // first, since the body refers to the copy of the variable
        result.setVar(caseNamedVariable(obj.getVar()));
        result.setBody(caseBlock(obj.getBody()));
        result.setRange((Range) doSwitch(obj.getRange()));

        return result;
    }

    @Override
    public NamedVariable caseNamedVariable(final NamedVariable variable) {
        final NamedVariable result = execFactory.createNamedVariable();
        result.setName(variable.getName());

        variables.put(variable, result);
        return result;
    }

    @Override
    public ValueRange caseValueRange(final ValueRange obj) {
        log.info("Copying value range.");
        final ValueRange result = execFactory.createValueRange();

        obj.getElements()
                .stream()
                .map(converter::doSwitch)
                .forEach(result.getElements()::add);

        return result;
    }

    @Override
    public Object defaultCase(EObject object) {
        log.error("Not yet supported {}.", object);
        throw new UnsupportedOperationException();
    }

    /**
     * @throws IllegalArgumentException if the parameters of {@code execute} are not exactly one
     *   reference to a pipeline or array of steps. Unlike a generator file, an MLL file does not
     *   name a pipeline by a string.
     */
    private static void requireExecutable(final Call call) {
        if(call.getParameters().size() != 1) {
            throw new IllegalArgumentException("execute needs one " + EXECUTABLE + ".");
        }

        final Expression parameter = call.getParameters()
                                         .getFirst();
        final boolean isPipeline = parameter instanceof ValueDefinitionReference reference
                                   && reference.getDefinition() instanceof PipelineDefinition;
        // the grammar does not mix steps with other elements
        final boolean isArrayOfSteps = parameter instanceof ArrayExpression array
                                       && array.getValues()
                                               .stream()
                                               .anyMatch(Step.class::isInstance);
        if(isPipeline || isArrayOfSteps) {
            return;
        }

        final String text = ExpressionText.of(parameter);

        throw new IllegalArgumentException(text + " is no " + EXECUTABLE + ".");
    }
}
