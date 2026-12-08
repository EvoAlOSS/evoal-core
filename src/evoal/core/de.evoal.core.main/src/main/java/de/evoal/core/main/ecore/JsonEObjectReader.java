package de.evoal.core.main.ecore;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EStructuralFeature;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.ObjectMapper;

import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.ecore.io.DataFiles;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.api.utils.Requirements;

/**
 * Reads the objects of a JSON file: an array of objects, each an array of entries with a
 *   {@code name} and a {@code value}. Entries without a feature of the space are ignored.
 * <p>
 * A value is converted to the type of its feature without losing information: an integer
 *   number of a {@code double} feature is read as a {@code double}, a number that does not fit an
 *   {@code int}, {@code long}, {@code float} or {@code double} feature is an error. For
 *   {@code float} and {@code double} features the strings {@code "NaN"}, {@code "Infinity"} and
 *   {@code "-Infinity"} are read as the special values, as EvoAl's JSON writer writes them. An
 *   enum is the name of one of its literals. A value of the wrong kind, such as another string for a
 *   number or a number for a boolean, throws an {@link IllegalArgumentException} that names the
 *   feature, the value and the number of the object in the file. The callers name the file
 *   ({@link de.evoal.core.api.ecore.stream.FileBasedEObjectStreamSupplier}).
 */
@Slf4j
@Dependent
@Named("json-eObject-reader")
public class JsonEObjectReader implements EObjectReader {
    /**
     * The strings that EvoAl's JSON writer writes for the special values of {@code float} and
     *   {@code double}.
     */
    private static final List<String> SPECIAL_VALUES = List.of("NaN", "Infinity", "-Infinity");

    /**
     * Maps the name of a feature to the feature itself.
     */
    private final Map<String, EStructuralFeature> columnToFeature = new HashMap<>();

    /**
     * The number of the object that is read next, starting at 1.
     */
    private int index = 1;

    /**
     * For parsing a JSON file.
     */
    private JsonParser jsonParser;

    /**
     * The space of the objects.
     */
    private Space specification;

    private void assertEndArray() {
        final JsonToken token = jsonParser.currentToken();
        Requirements.requireEqual(token, JsonToken.END_ARRAY);
        jsonParser.nextToken();
    }

    private void assertEndObject() {
        final JsonToken token = jsonParser.currentToken();
        Requirements.requireEqual(token, JsonToken.END_OBJECT);
        jsonParser.nextToken();
    }

    private void assertStartArray() {
        final JsonToken token = jsonParser.currentToken();
        Requirements.requireEqual(token, JsonToken.START_ARRAY);
        jsonParser.nextToken();
    }

    @Override
    public void close() throws Exception {
        jsonParser.close();
    }

    /**
     * Closes the parser after a failed {@link #init(File, Space)}, which the caller cannot close.
     */
    private void closeQuietly() {
        try {
            jsonParser.close();
        } catch(final JacksonException e) {
            log.warn("Failed to close the JSON parser.", e);
        }
    }

    /**
     * Converts a value to the type of its feature.
     *
     * @return The value as the feature's type. Values of other types than numbers, booleans,
     *   enums and strings are returned unchanged.
     * @throws IllegalArgumentException if the value is of the wrong kind or does not fit.
     */
    private static Object convert(final EStructuralFeature feature, final Object value) {
        final EClassifier type = feature.getEType();
        final boolean numericFeature = NumericConversions.isNumeric(type);
        final boolean floatingPoint = EClassifierHelper.isDouble(type) || EClassifierHelper.isFloat(type);

        if(floatingPoint && value instanceof String text && SPECIAL_VALUES.contains(text)) {
            return NumericConversions.toType(Double.parseDouble(text), type);
        }

        if(numericFeature) {
            if(!(value instanceof Number)) {
                throw new IllegalArgumentException("a number is expected");
            }

            final Object converted = NumericConversions.toType(value, type);
            if(isInfinite(converted)) {
                final String name = type.getInstanceClass().getSimpleName();
                throw new IllegalArgumentException("the number is outside the range of a " + name);
            }

            return converted;
        } else if(EClassifierHelper.isBoolean(type) && !(value instanceof Boolean)) {
            throw new IllegalArgumentException("true or false is expected");
        } else if(EClassifierHelper.isString(type) && !(value instanceof String)) {
            throw new IllegalArgumentException("a string is expected");
        } else if(type instanceof EEnum eEnum) {
            final String name = String.valueOf(value);

            return EClassifierHelper.toNamedLiteral(eEnum, name);
        }

        return value;
    }

    @Override
    public boolean hasNext() {
        final JsonToken token = jsonParser.currentToken();

        return !JsonToken.END_ARRAY.equals(token);
    }

    @Override
    public EObjectReader init(final File inputFile, final Space specification) throws EvoalIOException {
        log.info("Creating JSON EObject reader for {}.", specification);
        this.specification = specification;

        specification.forEach(f -> columnToFeature.put(f.getName(), f));

        try {
            final ObjectMapper mapper = new ObjectMapper();
            final InputStream input = DataFiles.newInputStream(inputFile);
            jsonParser = mapper.createParser(input);
        } catch(final JacksonException | IOException e) {
            throw new EvoalIOException("Failure while reading " + inputFile, e);
        }

        try {
            jsonParser.nextToken();
            assertStartArray();
        } catch(final JacksonException e) {
            closeQuietly();
            throw new EvoalIOException("Failure while reading " + inputFile, e);
        } catch(final RuntimeException e) {
            closeQuietly();
            throw e;
        }

        return this;
    }

    /**
     * @return {@code true} if the value is an infinite {@code float} or {@code double}.
     */
    private static boolean isInfinite(final Object value) {
        return value instanceof Double d && d.isInfinite() || value instanceof Float f && f.isInfinite();
    }

    /**
     * @throws IllegalArgumentException if a value cannot be read as the type of its feature.
     */
    @Override
    public TypedEObject next() {
        return readEObject();
    }

    /**
     * Reads one object. A feature without an entry, or whose entry has no value or the value
     *   {@code null}, stays unset: it has no value (#356). An entry that is no feature of the space
     *   is ignored, whatever its value.
     */
    private TypedEObject readEObject() {
        final int number = index++;
        assertStartArray();

        final TypedEObject result = specification.newEObject();
        while(!JsonToken.END_ARRAY.equals(jsonParser.currentToken())) {
            final JsonToken start = jsonParser.currentToken();
            Requirements.requireEqual(start, JsonToken.START_OBJECT);

            String name = null;
            Object value = null;
            JsonToken unsupported = null;

            while(!JsonToken.END_OBJECT.equals(jsonParser.currentToken())) {
                final String fieldName = jsonParser.nextName();

                if("name".equals(fieldName)) {
                    name = jsonParser.nextStringValue();
                } else if("value".equals(fieldName)) {
                    final JsonToken token = jsonParser.nextValue();

                    if(token == JsonToken.VALUE_NUMBER_FLOAT) {
                        value = jsonParser.getDoubleValue();
                    } else if(token == JsonToken.VALUE_STRING) {
                        value = jsonParser.getValueAsString();
                    } else if(token == JsonToken.VALUE_FALSE) {
                        value = false;
                    } else if(token == JsonToken.VALUE_TRUE) {
                        value = true;
                    } else if(token == JsonToken.VALUE_NUMBER_INT) {
                        value = jsonParser.getNumberValue();
                    } else if(token != JsonToken.VALUE_NULL) {
                        unsupported = token;
                        jsonParser.skipChildren();
                    }
                }
            }
            assertEndObject();

            if(!columnToFeature.containsKey(name)) {
                log.debug("Skipping field {}.", name);
            } else if(unsupported != null) {
                throw new IllegalArgumentException("The value of feature '" + name + "' in object " + number
                                                   + " is not a number, boolean or string but " + unsupported + ".");
            } else if(value == null) {
                log.debug("Field {} has no value.", name);
            } else {
                final EStructuralFeature feature = columnToFeature.get(name);
                final Object converted = valueOf(feature, value, number);
                result.eSet(feature, converted);
            }
        }

        assertEndArray();

        return result;
    }

    /**
     * @return The value as the type of the feature.
     * @throws IllegalArgumentException naming the feature, the value and the number of the object
     *   if the value cannot be read as the feature's type.
     */
    private Object valueOf(final EStructuralFeature feature, final Object value, final int number) {
        try {
            return convert(feature, value);
        } catch(final IllegalArgumentException e) {
            final String name = feature.getName();
            final String reason = e.getMessage();
            throw new IllegalArgumentException("Cannot read the value " + value + " of feature '" + name
                                               + "' in object " + number + ": " + reason + ".", e);
        }
    }
}
