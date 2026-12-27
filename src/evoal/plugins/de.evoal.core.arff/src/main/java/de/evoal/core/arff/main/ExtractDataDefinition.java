package de.evoal.core.arff.main;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import weka.core.Attribute;
import weka.core.Instances;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.BlackboardValue;
import de.evoal.core.api.cdi.MainClass;
import de.evoal.core.api.languages.Overrides;
import de.evoal.core.api.provenance.RunRecord;

import de.evoal.core.arff.cdi.ArffBlackboardEntries;
import de.evoal.core.arff.io.ArffFiles;

/**
 * Writes a DDL module for the attributes of an ARFF file. The module is named after the
 *   relation. A numeric attribute becomes {@code cardinal real data}, a nominal attribute with
 *   the values {@code false} and {@code true} {@code nominal boolean data}, another nominal or a
 *   string attribute {@code nominal string data}. The scale types are not inferred from the
 *   data, they are the starting point of a review.
 * <p>
 * Only the header of the ARFF file is read. The record of the run goes to
 *   {@code provenance/<output file name>}. The application has no configuration file, so it
 *   rejects the overrides of {@code core:override}.
 */
@ApplicationScoped
@Application(
        name = ExtractDataDefinition.NAME,
        documentation = "Writes a DDL file (arff:output) for the attributes of an ARFF file (arff:input)."
)
public class ExtractDataDefinition implements MainClass {
    /**
     * The indentation of one level of the DDL file.
     */
    private static final String INDENT = "    ";

    /**
     * The name of the application, the value of {@code -Bcore:main}.
     */
    public static final String NAME = "extract-data-definition-from-arff";

    /**
     * The values of a nominal attribute that becomes a boolean, in lower case, as the ARFF reader
     *   reads them.
     */
    private static final Set<String> TRUTH_VALUES = Set.of("false", "true");

    @Inject
    @BlackboardValue(ArffBlackboardEntries.ARFF_INPUT)
    private File arffFile;

    @Inject
    private Blackboard board;

    @Inject
    @BlackboardValue(ArffBlackboardEntries.OUTPUT_FILE)
    private File ddlFile;

    /**
     * @param structure The attributes of an ARFF file.
     * @return The DDL module of the attributes, indented with four spaces, lines ending with
     *   {@code \n}.
     * @throws IllegalArgumentException if an attribute has a type that a DDL file cannot describe
     *   or a name that a DDL file cannot write.
     */
    public static String ddlOf(final Instances structure) {
        final String relation = structure.relationName();
        final String module = quoted(relation);
        final String data = IntStream.range(0, structure.numAttributes())
                                     .mapToObj(structure::attribute)
                                     .map(ExtractDataDefinition::lineOf)
                                     .collect(Collectors.joining());

        return "module " + module + " {\n" + INDENT + "data:\n" + data + "}\n";
    }

    /**
     * @return Whether the values of a nominal attribute are exactly {@code false} and
     *   {@code true}, in any case and order. Two labels that differ only in case, such as
     *   {@code False} and {@code false}, are no boolean.
     */
    private static boolean isTruthValue(final Attribute attribute) {
        final Set<String> values = IntStream.range(0, attribute.numValues())
                                            .mapToObj(attribute::value)
                                            .map(value -> value.toLowerCase(Locale.ROOT))
                                            .collect(Collectors.toSet());
        final boolean twoValues = attribute.numValues() == TRUTH_VALUES.size();

        return twoValues && values.equals(TRUTH_VALUES);
    }

    /**
     * @return The DDL line of an attribute.
     */
    private static String lineOf(final Attribute attribute) {
        final String scale = scaleOf(attribute);
        final String representation = representationOf(attribute);
        final String attributeName = attribute.name();
        final String name = quoted(attributeName);

        return INDENT + INDENT + scale + " " + representation + " data " + name + ";\n";
    }

    /**
     * @return The name in single quotes, so a name such as {@code data} or {@code x:0} is a
     *   valid DDL name.
     */
    private static String quoted(final String name) {
        final boolean unquotable = name.contains("'") || name.contains("\\");

        if(unquotable) {
            throw new IllegalArgumentException("The name " + name
                                               + " contains ' or \\, which a DDL name cannot contain.");
        }

        return "'" + name + "'";
    }

    private static String representationOf(final Attribute attribute) {
        return switch(attribute.type()) {
            case Attribute.NOMINAL -> isTruthValue(attribute) ? "boolean" : "string";
            case Attribute.STRING -> "string";
            case Attribute.NUMERIC -> "real";
            default -> throw unsupported(attribute);
        };
    }

    /**
     * Writes the DDL file.
     *
     * @throws de.evoal.core.api.utils.EvoAlShutDownException With exit code 3 if the command line
     *   gives overrides, before anything is read or written.
     * @throws IllegalStateException if the ARFF file cannot be read or has an attribute that a
     *   DDL file cannot describe, so the application ends with an error code. No DDL file is
     *   written then.
     */
    @Override
    public void run() {
        Overrides.rejectIfGiven(board, NAME);

        final Path executionFolder = Path.of("");
        final Path arffPath = arffFile.toPath();
        final Path ddlPath = ddlFile.toPath();
        ArffRunRecord.start(executionFolder, ddlFile);
        RunRecord.current().input(arffPath);
        RunRecord.current().output(ddlPath);

        try {
            final Instances structure = ArffFiles.readStructure(arffFile);
            final String ddl = ddlOf(structure);
            Files.writeString(ddlPath, ddl, StandardCharsets.UTF_8);
        } catch(final Exception e) {
            throw new IllegalStateException("Failed to extract a DDL file " + ddlFile + " from " + arffFile + ".", e);
        }
    }

    private static String scaleOf(final Attribute attribute) {
        return switch(attribute.type()) {
            case Attribute.NOMINAL, Attribute.STRING -> "nominal";
            case Attribute.NUMERIC -> "cardinal";
            default -> throw unsupported(attribute);
        };
    }

    private static IllegalArgumentException unsupported(final Attribute attribute) {
        final String type = Attribute.typeToString(attribute);
        final String name = attribute.name();

        return new IllegalArgumentException("The " + type + " attribute '" + name + "' has no DDL type. Only"
                                            + " numeric, nominal and string attributes have one.");
    }
}
