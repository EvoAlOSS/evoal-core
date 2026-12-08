package de.evoal.core.main.ecore;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.QuoteMode;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.ecore.io.DataFiles;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.utils.EvoalIOException;

/**
 * Reads the rows of a CSV file with a header line as objects of a space. Every feature of the
 *   space needs a column of its name, other columns are ignored.
 * <p>
 * A cell is read strictly, as a whole:
 * <ul>
 *   <li>Numbers are decimal numbers with an optional sign, point and exponent ({@code 1e-05},
 *     {@code -2.5E3}), or one of {@code NaN}, {@code Infinity} and {@code -Infinity} for
 *     {@code float} and {@code double} features. Spaces around the number are ignored. Java
 *     suffixes ({@code 1d}), hexadecimal numbers and units ({@code 601µ}) are errors.</li>
 *   <li>{@code int} and {@code long} features accept every number that is exactly a whole number
 *     in their range, also when written as a decimal ({@code 3.0}, {@code 3E2}).</li>
 *   <li>Booleans are {@code true} or {@code false} in any case.</li>
 *   <li>Enums are the name of one of their literals.</li>
 *   <li>Strings are taken as written.</li>
 * </ul>
 * An unquoted empty cell has no value, so its feature stays unset, while a quoted {@code ""} is
 *   the empty string (#356). A line that is entirely empty is skipped with a warning. A row with
 *   fewer or more cells than the header, or a cell that cannot be read, throws an
 *   {@link IllegalArgumentException} that names the line (and the column and the cell). The
 *   callers name the file ({@link de.evoal.core.api.ecore.stream.FileBasedEObjectStreamSupplier}).
 */
@Slf4j
@Dependent
@Named("csv-eObject-reader")
public class CSVEObjectReader implements EObjectReader {
    /**
     * A decimal number: an optional sign, digits with an optional point, and an optional
     *   exponent.
     */
    private static final Pattern DECIMAL = Pattern.compile(
            "[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?");

    /**
     * The format of the file: RFC 4180 with a header line. The strict quote mode makes the parser
     *   return {@code null} for an unquoted empty cell, a cell without a value, while a quoted
     *   {@code ""} stays an empty string (#356).
     */
    private static final CSVFormat FORMAT = CSVFormat.RFC4180.builder()
                                                             .setHeader()
                                                             .setQuoteMode(QuoteMode.ALL_NON_NULL)
                                                             .get();

    /**
     * The words for the special values of {@code float} and {@code double}, as
     *   {@link Double#toString(double)} writes them.
     */
    private static final List<String> SPECIAL_VALUES = List.of("NaN", "Infinity", "-Infinity");

    /**
     * The number of columns of the header, which every row must have.
     */
    private int columns;

    /**
     * The file that is read, named in warnings.
     */
    private File file;

    private Iterator<CSVRecord> iterator;

    private CSVParser parser;

    /**
     * The next row that is not entirely empty, or {@code null} if it has not been read yet.
     */
    private CSVRecord pending;

    private Space specification;

    @Override
    public void close() throws Exception {
        parser.close();
    }

    /**
     * Closes the parser after a failed {@link #init(File, Space)}, which the caller cannot close.
     */
    private void closeQuietly() {
        try {
            parser.close();
        } catch(final IOException e) {
            log.warn("Failed to close the CSV parser.", e);
        }
    }

    @Override
    public boolean hasNext() {
        while(pending == null && iterator.hasNext()) {
            final CSVRecord record = iterator.next();

            if(isEmptyLine(record)) {
                log.warn("Skipping the empty line {} of {}.", lineOf(record), file.getAbsolutePath());
            } else {
                pending = record;
            }
        }

        return pending != null;
    }

    /**
     * @throws IllegalArgumentException if a feature of the space has no column.
     */
    @Override
    public EObjectReader init(final File inputFile, final Space specification) throws EvoalIOException {
        log.info("Creating CSV EObject reader for {}.", specification);
        this.specification = specification;
        this.file = inputFile;

        try {
            final InputStream input = DataFiles.newInputStream(inputFile);
            parser = CSVParser.parse(input, StandardCharsets.UTF_8, FORMAT);
            iterator = parser.iterator();
        } catch(final IOException e) {
            throw new EvoalIOException("Failed to parse CSV file " + inputFile, e);
        }

        final List<String> names = parser.getHeaderNames();
        log.info("Found the columns {} in the input file.", names);
        columns = names.size();

        for(final EStructuralFeature feature : specification) {
            final String name = feature.getName();
            if(!names.contains(name)) {
                closeQuietly();
                throw new IllegalArgumentException("The file has no column '" + name + "'. Its columns are " + names
                                                   + ".");
            }
        }

        return this;
    }

    /**
     * @return {@code true} if the text is a decimal number.
     */
    private static boolean isDecimal(final String text) {
        return DECIMAL.matcher(text).matches();
    }

    /**
     * @return {@code true} if the record is a line without any character.
     */
    private static boolean isEmptyLine(final CSVRecord record) {
        if(record.size() != 1) {
            return false;
        }

        final String cell = record.get(0);

        return cell == null || cell.isEmpty();
    }

    /**
     * @return The line of the record: the header is line 1, so record n is line n + 1 unless a
     *   quoted cell spans lines.
     */
    private static long lineOf(final CSVRecord record) {
        return record.getRecordNumber() + 1;
    }

    /**
     * @throws IllegalArgumentException if the row has fewer or more cells than the header, or if a
     *   cell cannot be read as the type of its feature.
     * @throws NoSuchElementException if there is no further row.
     */
    @Override
    public TypedEObject next() {
        if(!hasNext()) {
            throw new NoSuchElementException("The file has no further row.");
        }

        final CSVRecord record = pending;
        pending = null;

        final TypedEObject result = specification.newEObject();
        final long line = lineOf(record);
        log.debug("Reading line {}.", line);

        if(record.size() != columns) {
            throw new IllegalArgumentException("Line " + line + " has " + record.size() + " cells, but the header has "
                                               + columns + ".");
        }

        for(final EStructuralFeature feature : specification) {
            final String name = feature.getName();
            final String cell = record.get(name);

            if(cell == null) {
                // a cell without a value: the feature stays unset
                continue;
            }

            final Object value = valueOf(cell, feature, record);
            result.eSet(feature, value);
        }

        return result;
    }

    /**
     * @throws IllegalArgumentException if the text is no decimal number.
     */
    private static void requireDecimal(final String text) {
        if(!isDecimal(text)) {
            throw new IllegalArgumentException("not a decimal number");
        }
    }

    /**
     * @return The cell as a boolean.
     * @throws IllegalArgumentException if the cell is neither {@code true} nor {@code false}.
     */
    private static boolean toBoolean(final String cell) {
        final String text = cell.strip();
        final boolean isTrue = "true".equalsIgnoreCase(text);
        final boolean isFalse = "false".equalsIgnoreCase(text);

        if(!isTrue && !isFalse) {
            throw new IllegalArgumentException("a boolean must be true or false");
        }

        return isTrue;
    }

    /**
     * @return The cell as a {@code double}.
     * @throws IllegalArgumentException if the cell is no decimal number, or a finite number
     *   outside the range of a {@code double}.
     */
    private static double toDouble(final String cell) {
        final String text = cell.strip();
        if(SPECIAL_VALUES.contains(text)) {
            return Double.parseDouble(text);
        }

        requireDecimal(text);
        final double value = Double.parseDouble(text);
        if(Double.isInfinite(value)) {
            throw new IllegalArgumentException("the number is outside the range of a double");
        }

        return value;
    }

    /**
     * @return The cell as a {@code float}.
     * @throws IllegalArgumentException if the cell is no decimal number, or a finite number
     *   outside the range of a {@code float}.
     */
    private static float toFloat(final String cell) {
        final String text = cell.strip();
        if(SPECIAL_VALUES.contains(text)) {
            return Float.parseFloat(text);
        }

        requireDecimal(text);
        final float value = Float.parseFloat(text);
        if(Float.isInfinite(value)) {
            throw new IllegalArgumentException("the number is outside the range of a float");
        }

        return value;
    }

    /**
     * @return The cell as an {@code int}.
     * @throws IllegalArgumentException if the cell is not exactly a whole number in the range of
     *   an {@code int}.
     */
    private static int toInteger(final String cell) {
        final BigDecimal number = toWholeNumberCandidate(cell);

        try {
            return number.intValueExact();
        } catch(final ArithmeticException e) {
            throw new IllegalArgumentException("an int must be a whole number from " + Integer.MIN_VALUE + " to "
                                               + Integer.MAX_VALUE, e);
        }
    }

    /**
     * @return The cell as a {@code long}.
     * @throws IllegalArgumentException if the cell is not exactly a whole number in the range of
     *   a {@code long}.
     */
    private static long toLong(final String cell) {
        final BigDecimal number = toWholeNumberCandidate(cell);

        try {
            return number.longValueExact();
        } catch(final ArithmeticException e) {
            throw new IllegalArgumentException("a long must be a whole number from " + Long.MIN_VALUE + " to "
                                               + Long.MAX_VALUE, e);
        }
    }

    /**
     * @return The cell as a decimal number, still to be checked for a whole number.
     * @throws IllegalArgumentException if the cell is no decimal number.
     */
    private static BigDecimal toWholeNumberCandidate(final String cell) {
        final String text = cell.strip();
        requireDecimal(text);

        return new BigDecimal(text);
    }

    /**
     * @return The value of the cell for the feature.
     * @throws IllegalArgumentException naming the line, the column and the cell if the cell
     *   cannot be read as the feature's type.
     */
    private Object valueOf(final String cell, final EStructuralFeature feature, final CSVRecord record) {
        final EClassifier type = feature.getEType();
        final String name = feature.getName();

        try {
            if(EClassifierHelper.isBoolean(type)) {
                return toBoolean(cell);
            } else if(EClassifierHelper.isInteger(type)) {
                return toInteger(cell);
            } else if(EClassifierHelper.isLong(type)) {
                return toLong(cell);
            } else if(EClassifierHelper.isFloat(type)) {
                return toFloat(cell);
            } else if(EClassifierHelper.isDouble(type)) {
                return toDouble(cell);
            } else if(type instanceof EEnum eEnum) {
                return EClassifierHelper.toNamedLiteral(eEnum, cell);
            }
        } catch(final IllegalArgumentException e) {
            final long line = lineOf(record);
            final String reason = e.getMessage();
            throw new IllegalArgumentException("Cannot read the cell '" + cell + "' of column '" + name + "' in line "
                                               + line + ": " + reason + ".", e);
        }

        return cell;
    }
}
