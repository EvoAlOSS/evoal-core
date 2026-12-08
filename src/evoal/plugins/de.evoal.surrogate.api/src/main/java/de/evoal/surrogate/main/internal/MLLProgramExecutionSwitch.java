package de.evoal.surrogate.main.internal;

import de.evoal.surrogate.api.function.ModelFunction;
import lombok.extern.slf4j.Slf4j;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import java.util.regex.Pattern;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.surrogate.api.training.TrainingDataManager;


@Dependent
@Slf4j
public class MLLProgramExecutionSwitch extends ProgramExecutionSwitch {
    /**
     * Pattern for finding variable access.
     */
    private final static Pattern varPattern = Pattern.compile("\\$\\{[^}]*}");

    @Inject
    private AttributeEvaluator evaluator;

    @Inject
    private EAnnotationHelper helper;

    private ModelFunction function;

    @Inject
    private TrainingDataManager manager;


    public MLLProgramExecutionSwitch setState(final InterpreterState context) {
        super.context = context;

        return this;
    }
}
