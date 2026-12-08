package de.evoal.core.arff.io;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import weka.core.Attribute;
import weka.core.Instances;
import weka.core.Utils;

import de.evoal.core.api.ecore.io.DataFiles;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * Writes the features of the space to an ARFF file, one row per object. A file named
 *   {@code .arff.gz} is compressed. The relation is named after the file without {@code .arff}
 *   and {@code .gz}. A number feature becomes a numeric attribute, a boolean feature a nominal
 *   attribute with the values {@code false} and {@code true}, an enum feature a nominal attribute
 *   with the literals of the enum, a string feature a string attribute. A feature without a value
 *   (unset) is written as the missing value {@code ?}.
 *   Weka stores a missing value as NaN, so a real NaN is written as {@code ?}, too, and is
 *   missing when the file is read.
 * <p>
 * Weka writes the header and quotes the names and strings. The rows are written here, since
 *   Weka's {@code ArffSaver} needs libraries that the release does not ship, and so that real
 *   values keep all their digits.
 */
@Slf4j
@Dependent
@Named("arff-eObject-writer")
public class ArffEObjectWriter implements EObjectWriter {
    /**
     * The file extension that the relation name leaves out, in lower case.
     */
    private static final String EXTENSION = ".arff";

    /**
     * The line separator of Weka's header, also used for the rows.
     */
    private static final String LINE_SEPARATOR = "\n";

    /**
     * The features that are written, in the order of the attributes.
     */
    private List<EStructuralFeature> features;

    /**
     * The file that is written.
     */
    private Writer writer;

    /**
     * Writes the features of the object as one row.
     *
     * @throws EvoalIOException if the row cannot be written.
     */
    @Override
    public void add(final TypedEObject object) throws EvoalIOException {
        final StringJoiner row = new StringJoiner(",");

        for(final EStructuralFeature feature : features) {
            final Object value = object.eIsSet(feature) ? object.eGet(feature) : null;
            final EClassifier type = feature.getEType();

            if(isMissing(value)) {
                row.add("?");
            } else if(EClassifierHelper.isString(type) || type instanceof EEnum) {
                final String text = value.toString();
                final String quoted = Utils.quote(text);
                row.add(quoted);
            } else {
                // numbers in Java's notation keep all digits, and Weka reads them, also Infinity
                final String number = value.toString();
                row.add(number);
            }
        }

        try {
            final String line = row.toString();
            writer.write(line);
            writer.write(LINE_SEPARATOR);
        } catch(final IOException e) {
            throw new EvoalIOException("Failed to write a row to an ARFF file.", e);
        }
    }

    /**
     * @return The attribute of a feature.
     * @throws EvoalIOException if the feature is neither a number, a boolean, an enum nor a string.
     */
    private static Attribute attributeOf(final EStructuralFeature feature) throws EvoalIOException {
        final EClassifier type = feature.getEType();
        final String name = feature.getName();

        if(EClassifierHelper.isNumeric(type)) {
            return new Attribute(name);
        } else if(EClassifierHelper.isBoolean(type)) {
            final List<String> truthValues = List.of(Boolean.FALSE.toString(), Boolean.TRUE.toString());

            return new Attribute(name, truthValues);
        } else if(type instanceof EEnum eEnum) {
            final List<String> literals = eEnum.getELiterals()
                                               .stream()
                                               .map(EEnumLiteral::getName)
                                               .toList();

            return new Attribute(name, literals);
        } else if(EClassifierHelper.isString(type)) {
            return new Attribute(name, (List<String>) null);
        }

        final String typeName = type.getName();
        throw new EvoalIOException("Cannot write the feature '" + name + "' of type " + typeName
                                   + " to an ARFF file.");
    }

    @Override
    public void close() throws Exception {
        if(writer != null) {
            writer.close();
        }
    }

    /**
     * Opens the file and writes the header with an attribute for every feature of the space.
     *
     * @throws EvoalIOException if a feature cannot be written or the file cannot be opened.
     */
    @Override
    public EObjectWriter init(final File outputFile, final Space specification) throws EvoalIOException {
        log.info("Creating ARFF writer for {} to file {}.", specification, outputFile);

        features = List.copyOf(specification);

        final ArrayList<Attribute> attributes = new ArrayList<>();
        for(final EStructuralFeature feature : features) {
            final Attribute attribute = attributeOf(feature);
            attributes.add(attribute);
        }

        final String relation = relationOf(outputFile);
        final Instances header = new Instances(relation, attributes, 0);

        try {
            final OutputStream output = DataFiles.newOutputStream(outputFile);
            final Writer encoder = new OutputStreamWriter(output, StandardCharsets.UTF_8);
            writer = new BufferedWriter(encoder);

            final String headerText = header.toString();
            writer.write(headerText);
        } catch(final IOException e) {
            throw new EvoalIOException("Failed to open ARFF file " + outputFile + " for writing.", e);
        }

        return this;
    }

    /**
     * @return Whether the value is written as the missing value {@code ?}: no value, or NaN,
     *   which Weka uses for a missing value.
     */
    private static boolean isMissing(final Object value) {
        return value == null || (value instanceof Double d && d.isNaN()) || (value instanceof Float f && f.isNaN());
    }

    /**
     * @return The name of the file without {@code .arff} and {@code .gz}, in any case.
     */
    private static String relationOf(final File file) {
        final String name = DataFiles.uncompressedName(file);
        final String lowerCase = name.toLowerCase(Locale.ROOT);
        final boolean arff = lowerCase.endsWith(EXTENSION);

        return arff ? name.substring(0, name.length() - EXTENSION.length()) : name;
    }
}
