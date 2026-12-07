package de.evoal.optimisation.main.search;

import java.io.File;
import java.util.Locale;

import lombok.extern.slf4j.Slf4j;

import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.ColumnType;
import de.evoal.optimisation.api.statistics.writer.WriterContext;

/**
 * Helper functions for loading stuff for heuristic search.
 */
@Slf4j
public final class HeuristicSearchUtils {
    /**
     * The extension of OL files, in lower case.
     */
    private static final String OL_EXTENSION = ".ol";

    private HeuristicSearchUtils() {
    }

    /**
     * Adds a column to the writer context and binds it to a value.
     *
     * @param context The writer context of the evaluation.
     * @param name The name of the column.
     * @param type The type of the values of the column.
     * @param value The value of the column.
     * @return The new column.
     */
    public static Column addColumn(final WriterContext context,
                                   final String name,
                                   final ColumnType type,
                                   final Object value) {
        final Column col = new Column(name, type);
        context.addColumn(col);
        context.bindColumn(col, value);

        return col;
    }

    /**
     * Calculates the output folder of the runs of an OL file: the folder inside the output folder
     *   that is named like the OL file without its extension {@code .ol} (in any case), e.g.
     *   {@code search.v2.ol} gives {@code search.v2}. A name without this extension, or a name
     *   that is only the extension, is kept whole.
     *
     * @param outputFolder The output folder given on the command line.
     * @param heuristicFile The OL file.
     * @return The output folder of the runs.
     */
    public static File calculateOutputBaseDir(final File outputFolder, final File heuristicFile) {
        final String fileName = heuristicFile.getName();
        final String folderName = withoutOlExtension(fileName);

        return new File(outputFolder, folderName);
    }

    /**
     * @return The file name without a trailing {@code .ol} (in any case), the whole name if it
     *   does not end with it or if nothing else would remain.
     */
    private static String withoutOlExtension(final String fileName) {
        final String lowerCaseName = fileName.toLowerCase(Locale.ROOT);
        final boolean hasExtension = lowerCaseName.endsWith(OL_EXTENSION);
        final boolean hasBaseName = fileName.length() > OL_EXTENSION.length();

        if(!hasExtension || !hasBaseName) {
            return fileName;
        }

        final int baseNameLength = fileName.length() - OL_EXTENSION.length();

        return fileName.substring(0, baseNameLength);
    }
}
