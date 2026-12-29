package de.evoal.pipeline;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes small memory models of runs that search the model {@code f} of {@code tree-data.ddl} and
 *   minimise {@code error}.
 */
public final class MemoryModels {
    private static final String BRANCH = treeOf(1, treeOf(2, ""));

    private static final String FINISHED = """
            { "formatVersion" : "2027.4.0", "numberOfIterations" : 2, "best" : [ 1 ],
              "metrics" : { "run.start" : 0, "run.end" : 0 } }
            """;

    private static final String INFORMATION = """
            {
              "formatVersion" : "2027.4.0",
              "searchSpace" : [ {
                "name" : "f", "type" : "model", "modelType" : "de.evoal.pipeline.test.trees.tree"
              } ],
              "optimisationSpace" : [ { "name" : "error", "type" : "real" } ],
              "metrics" : { "run.start" : 0 },
              "setup" : { "evoalVersion" : "test", "seed" : "1", "run" : 0%s }
            }
            """;

    private static final String ITERATION = """
            {
              "formatVersion" : "2027.4.0",
              "number" : %d,
              "individuals" : [ %s ],
              "steps" : [ ],
              "ranks" : [ { "number" : 0, "members" : [ %d ] }, { "number" : 1, "members" : [ %d ] } ],
              "bestSoFar" : %d,
              "metrics" : { "iteration.end" : 0 }
            }
            """;

    private static final String INFORMATION_WITH_REFERENCES = """
            {
              "formatVersion" : "2027.4.0",
              "searchSpace" : [ {
                "name" : "%s", "type" : "model", "modelType" : "de.evoal.pipeline.test.references.comparison"
              } ],
              "optimisationSpace" : [ { "name" : "error", "type" : "real" } ],
              "metrics" : { "run.start" : 0 },
              "setup" : { "evoalVersion" : "test", "seed" : "1", "run" : 0 }
            }
            """;

    private MemoryModels() {
    }

    private static String individual(final int id, final String model, final String error) {
        return """
                { "id" : %d, "input" : { "f" : %s }, "output" : { "error" : %s }, "fitness" : [ ],
                  "relationships" : [ ] }""".formatted(id, model, error);
    }

    private static String treeOf(final int value, final String children) {
        return """
                { "type" : "de.evoal.pipeline.test.trees.tree",
                  "values" : { "value" : %d, "children" : [ %s ] } }""".formatted(value, children);
    }

    private static void write(final Path folder, final String position) throws IOException {
        final String leaf = treeOf(0, "");
        final String first = individual(0, leaf, "2.5");
        final String withoutValues = individual(2, "null", "null");
        final String best = individual(1, BRANCH, "0.5");

        Files.createDirectories(folder);
        Files.writeString(folder.resolve("execution-information.json"), INFORMATION.formatted(position));
        Files.writeString(folder.resolve("iteration-0.json"),
                          ITERATION.formatted(0, first + ", " + withoutValues, 0, 2, 0));
        Files.writeString(folder.resolve("iteration-1.json"), ITERATION.formatted(1, first + ", " + best, 1, 0, 1));
        Files.writeString(folder.resolve("execution-finished.json"), FINISHED);
    }

    /**
     * Writes a run with two iterations whose candidates are models that refer to data of the problem.
     *
     * @param folder The folder of the memory model.
     * @param model The name of the search data.
     * @param signal The name of the data that the models refer to.
     */
    public static void writeReferences(final Path folder, final String model, final String signal)
            throws IOException {
        write(folder, "");
        final String comparison = """
                { "type" : "de.evoal.pipeline.test.references.comparison",
                  "values" : { "signal" : "%s", "threshold" : 2.5 } }""".formatted(signal);
        for(int i = 0; i < 2; i++) {
            final Path iteration = folder.resolve("iteration-" + i + ".json");
            final String candidates = individual(0, comparison, "2.5") + ", " + individual(1, comparison, "0.5");
            final String content = ITERATION.formatted(i, candidates, i, 1 - i, i)
                                            .replace("\"f\"", "\"" + model + "\"");
            Files.writeString(iteration, content);
        }
        final Path information = folder.resolve("execution-information.json");
        final String content = INFORMATION_WITH_REFERENCES.formatted(model);
        Files.writeString(information, content);
    }

    /**
     * Writes the repetitions of an evaluation into the folders {@code repetition-<n>}, with two digits.
     */
    public static void writeRepetitions(final Path folder, final int numberOfRepetitions) throws IOException {
        for(int i = 0; i < numberOfRepetitions; i++) {
            final Path runFolder = folder.resolve("repetition-%02d".formatted(i));
            write(runFolder, ", \"repetition\" : " + i + ", \"numberOfRepetitions\" : " + numberOfRepetitions);
        }
    }

    /**
     * Writes a run with two iterations. In the first one, individual 0 is the best one, and individual 2
     *   has neither a model nor an objective. In the second one, individual 1 is the best one, whose
     *   model has two nodes, before individual 0, whose model has one.
     */
    public static void writeRun(final Path folder) throws IOException {
        write(folder, "");
    }

    /**
     * Writes one repetition for each of two targets into {@code target-<m>/repetition-0}.
     */
    public static void writeTargets(final Path folder) throws IOException {
        for(int i = 0; i < 2; i++) {
            final Path runFolder = folder.resolve("target-" + i + "/repetition-0");
            write(runFolder, ", \"repetition\" : 0, \"numberOfRepetitions\" : 1, \"target\" : " + i
                             + ", \"numberOfTargets\" : 2");
        }
    }
}
