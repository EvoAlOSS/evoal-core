package de.evoal.core.api.interpreter;

import lombok.extern.slf4j.Slf4j;

import de.evoal.languages.v202704.execution.Function;
import de.evoal.languages.v202704.execution.Program;
import de.evoal.models.core.ecore.Space;

@Slf4j
public class ProgramInterpreter {

    private final java.util.function.Function<InterpreterState, ProgramExecutionSwitch> executionSupplier;

    public ProgramInterpreter() {
        executionSupplier = (state) -> new ProgramExecutionSwitch(state);
    }

    public ProgramInterpreter(java.util.function.Function<InterpreterState, ProgramExecutionSwitch> supplier) {
        executionSupplier = supplier;
    }

    public void execute(final Program program, final Space space) {
        log.info("Executing program '{}'.", program.getMain().getName());
        final InterpreterState state = new InterpreterState();
        state.setSpace(space);

        final ProgramExecutionSwitch executionSwitch = executionSupplier.apply(state);

        executionSwitch.doSwitch(program);
    }
}