package de.evoal.surrogate.main.internal;

import java.io.File;
import java.nio.file.InvalidPathException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallModelFunction;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ForStatement;
import de.evoal.languages.v202704.execution.Statement;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;
import de.evoal.models.v202704.pipeline.PipelineStep;

/**
 * Finds missing data files of a training before its first use case runs. The files are those that the
 *   steps {@code 'training-data-loader'} and {@code 'test-data-loader'} of the use cases name after the
 *   derivation, also in the pipelines that the use cases run. A file of {@code learning from} that no step
 *   reads is not needed.
 * <p>
 * A step can write a file that a loader reads afterwards. So a file that an earlier step names, e.g. in the
 *   {@code filename} of a {@code writer}, is not checked here. In the body of a loop, this also holds for a file
 *   that a later step of the body names, since an earlier iteration can write it. Such a file fails when it is
 *   read, as does a file that disappears during the run.
 * <p>
 * An object checks one program.
 */
public class DataFileCheck {
    /**
     * The attributes with the files of the loaders, by the DL types of the loaders.
     */
    private static final Map<String, String> FILES_OF_LOADERS
            = Map.of("de.evoal.surrogate.pipeline.training-data-loader", "training-files",
                     "de.evoal.surrogate.pipeline.test-data-loader", "testing-files");

    /**
     * The places in an MLL file that name the files, by the attributes of the loaders.
     */
    private static final Map<String, String> SECTIONS = Map.of("training-files", "learning from",
                                                               "testing-files", "testing with");

    /**
     * A variable in a file name, e.g. <code>${i:2}</code>, whose value only the run knows.
     */
    private static final Pattern VARIABLE = Pattern.compile("\\$\\{[^}]*}");

    /**
     * Whether the steps only name their files and the loaders are not checked, in the first walk over the body of a
     *   loop.
     */
    private boolean isCollectingNames;

    /**
     * The paths that the steps before the current one name.
     */
    private final List<Pattern> namedPaths = new ArrayList<>();

    /**
     * What is wrong with the files, each problem once and in the order in which the steps run.
     */
    private final Set<String> problems = new LinkedHashSet<>();

    /**
     * The pipelines around the current step. A pipeline that runs itself is not followed again.
     */
    private final Set<PipelineDefinition> running = new LinkedHashSet<>();

    /**
     * @param name A file name, or another text of a configuration.
     * @return The file as the steps open it, relative to the working folder, without {@code .} and {@code ..}.
     */
    private static File absolute(final String name) {
        final File file = new File(name).getAbsoluteFile();
        try {
            return file.toPath()
                       .normalize()
                       .toFile();
        } catch(final InvalidPathException e) {
            // a text that is no file name, or on Windows a variable with a colon
            return file;
        }
    }

    private void check(final Block block) {
        block.getStatements()
             .forEach(this::check);
    }

    private void check(final ConcreteStep step) {
        final EObject configuration = step.getConfiguration();
        final String type = DynamicEClassProvider.dlTypeOf(configuration);
        final String attribute = FILES_OF_LOADERS.get(type);
        if(attribute == null) {
            rememberNamesIn(configuration);
            return;
        }

        if(isCollectingNames) {
            return;
        }

        final Object files = configuration.eGet(configuration.eClass()
                                                             .getEStructuralFeature(attribute));
        // the loader itself rejects elements that are no names
        if(DynamicArrays.toJava(files) instanceof List<?> names) {
            names.stream()
                 .filter(String.class::isInstance)
                 .map(String.class::cast)
                 .forEach(name -> checkFile(name, configuration.eClass().getName(), attribute));
        }
    }

    /**
     * Checks the steps that an argument of a function runs, e.g. the pipeline or the array of
     *   {@code 'execute'}.
     */
    private void check(final Expression argument) {
        switch(argument) {
            case ArrayExpression array -> array.getValues()
                                               .forEach(this::check);
            case ConcreteStep step -> check(step);
            case PipelineStep step -> check(step.getDefinition());
            case ValueDefinitionReference reference
                    when reference.getDefinition() instanceof PipelineDefinition pipeline -> check(pipeline);
            default -> {
                // runs no step
            }
        }
    }

    private void check(final PipelineDefinition pipeline) {
        if(!running.add(pipeline)) {
            return;
        }

        pipeline.getSteps()
                .forEach(this::check);
        running.remove(pipeline);
    }

    private void check(final Statement statement) {
        switch(statement) {
            case CallModelFunction call -> check(call.getFunction()
                                                     .getBody());
            case CallStatement call -> call.getCall()
                                           .getParameters()
                                           .forEach(this::check);
            case ForStatement loop -> checkLoop(loop);
            default -> {
                // runs no step
            }
        }
    }

    private void checkFile(final String name, final String step, final String attribute) {
        final File file = absolute(name);
        final String path = file.getPath();
        final boolean isNamedBefore = namedPaths.stream()
                                                .anyMatch(pattern -> pattern.matcher(path)
                                                                            .matches());
        if(isNamedBefore || file.exists() && !file.isDirectory()) {
            return;
        }

        final String problem = file.isDirectory() ? "is a folder" : "does not exist";
        problems.add("The data file '" + path + "' of the step '" + step + "' " + problem + ". Correct its name in '"
                     + SECTIONS.get(attribute) + "' of the learning task or in '" + attribute + "' of the step.");
    }

    /**
     * Checks the steps of a loop. The files that the steps of its body name count as named for all loaders of the
     *   body, also for one before the step that names the file.
     */
    private void checkLoop(final ForStatement loop) {
        final boolean wasCollectingNames = isCollectingNames;
        isCollectingNames = true;
        check(loop.getBody());
        isCollectingNames = wasCollectingNames;

        check(loop.getBody());
    }

    /**
     * @return The pattern of the path of the file. A variable in its name stands for any text.
     */
    private static Pattern patternOf(final String name) {
        final String path = absolute(name).getPath();
        final String expression = Arrays.stream(VARIABLE.split(path, -1))
                                        .map(Pattern::quote)
                                        .collect(Collectors.joining(".*"));

        return Pattern.compile(expression, Pattern.DOTALL);
    }

    /**
     * Remembers the texts of a configuration, since each of them can be the name of a file that the step writes.
     */
    private void rememberNamesIn(final EObject configuration) {
        configuration.eClass()
                     .getEAllStructuralFeatures()
                     .stream()
                     .map(configuration::eGet)
                     .filter(String.class::isInstance)
                     .map(String.class::cast)
                     .map(DataFileCheck::patternOf)
                     .forEach(namedPaths::add);
    }

    /**
     * Checks the data files of the program.
     *
     * @param module The converted module, whose derived use cases name their files.
     * @throws IllegalArgumentException if files are missing or are folders, with each of them.
     */
    public void requireFiles(final @NonNull PipelineModule module) {
        check(module.getProgram()
                    .getMain()
                    .getBody());

        if(!problems.isEmpty()) {
            final String text = String.join(" ", problems);
            throw new IllegalArgumentException("The training does not start, since data files are missing. " + text);
        }
    }
}
