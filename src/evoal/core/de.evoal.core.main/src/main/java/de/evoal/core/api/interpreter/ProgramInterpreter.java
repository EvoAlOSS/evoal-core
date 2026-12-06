package de.evoal.core.api.interpreter;

import de.evoal.models.core.ecore.Space;
import de.evoal.languages.model.execution.*;
import lombok.extern.slf4j.Slf4j;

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