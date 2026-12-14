package de.evoal.optimisation.api.statistics.memory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadConstraints;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoalIOException;

/**
 * A file of a memory model. Reading it reports it as an input of the execution ({@link RunRecord}).
 *
 * @param file The file, for the messages.
 * @param content The JSON object of the file or a part of it.
 */
record MemoryModelDocument(Path file, JsonNode content) {
    /**
     * Reads the files. A model is as deep as its run made it, so the depth has no limit.
     */
    private static final JsonMapper MAPPER = createMapper();

    /**
     * @return The array of the property.
     * @throws EvoalIOException if there is no such array.
     */
    JsonNode array(final String name) throws EvoalIOException {
        final JsonNode value = content.get(name);
        if(value == null || !value.isArray()) {
            throw problem("has no array '" + name + "'");
        }

        return value;
    }

    private static JsonMapper createMapper() {
        final StreamReadConstraints constraints = StreamReadConstraints.builder()
                                                                       .maxNestingDepth(Integer.MAX_VALUE)
                                                                       .maxStringLength(Integer.MAX_VALUE)
                                                                       .build();
        final JsonFactory factory = JsonFactory.builder()
                                               .streamReadConstraints(constraints)
                                               .build();

        return JsonMapper.builder(factory)
                         .build();
    }

    /**
     * @return Whether the object has a value for the property.
     */
    boolean has(final String name) {
        return content.hasNonNull(name);
    }

    /**
     * @return The whole number of the property.
     * @throws EvoalIOException if there is no such number, it is negative or it exceeds an
     *   {@code int}.
     */
    int integer(final String name) throws EvoalIOException {
        final JsonNode value = content.get(name);
        final boolean isInteger = value != null && value.isIntegralNumber() && value.canConvertToInt();
        if(!isInteger || value.intValue() < 0) {
            throw problem("has no whole number '" + name + "' that is not negative");
        }

        return value.intValue();
    }

    /**
     * @return The whole numbers of the array of the property.
     * @throws EvoalIOException if there is no such array or it has an element that is no whole number of
     *   an {@code int}.
     */
    List<Integer> integers(final String name) throws EvoalIOException {
        final List<Integer> numbers = new ArrayList<>();
        for(final JsonNode element : array(name)) {
            if(!element.isIntegralNumber() || !element.canConvertToInt()) {
                throw problem("has an element in '" + name + "' that is no whole number");
            }

            final int number = element.intValue();
            numbers.add(number);
        }

        return numbers;
    }

    /**
     * @return The object of the property.
     * @throws EvoalIOException if there is no such object.
     */
    MemoryModelDocument object(final String name) throws EvoalIOException {
        final JsonNode value = content.get(name);
        if(value == null || !value.isObject()) {
            throw problem("has no object '" + name + "'");
        }

        return new MemoryModelDocument(file, value);
    }

    /**
     * @return The objects of the array of the property.
     * @throws EvoalIOException if there is no such array or it has an element that is no object.
     */
    List<MemoryModelDocument> objects(final String name) throws EvoalIOException {
        final List<MemoryModelDocument> objects = new ArrayList<>();
        for(final JsonNode element : array(name)) {
            if(!element.isObject()) {
                throw problem("has an element in '" + name + "' that is no object");
            }

            final MemoryModelDocument object = new MemoryModelDocument(file, element);
            objects.add(object);
        }

        return objects;
    }

    /**
     * @return The exception for a file whose content is wrong.
     */
    EvoalIOException problem(final String reason) {
        return new EvoalIOException("The memory model file '" + file + "' " + reason + ".");
    }

    /**
     * Reads a file and checks its format version.
     *
     * @throws EvoalIOException if the file cannot be read, is no JSON object or has another format
     *   version.
     */
    static MemoryModelDocument read(final Path file) throws EvoalIOException {
        RunRecord.current()
                 .input(file);

        final JsonNode content;
        try(InputStream input = Files.newInputStream(file)) {
            content = MAPPER.readTree(input);
        } catch(final IOException | JacksonException e) {
            throw new EvoalIOException("Cannot read the memory model file '" + file + "': " + e.getMessage(), e);
        }

        final MemoryModelDocument document = new MemoryModelDocument(file, content);
        document.requireVersion();

        return document;
    }

    private void requireVersion() throws EvoalIOException {
        final JsonNode version = content.get("formatVersion");
        final String writtenVersion = version == null || !version.isString() ? String.valueOf(version)
                                                                             : version.stringValue();
        if(!Objects.equals(writtenVersion, MemoryModelFormat.VERSION)) {
            throw problem("has the format version '" + writtenVersion + "', but this EvoAl reads only '"
                          + MemoryModelFormat.VERSION + "'");
        }
    }

    /**
     * @param owner The part of the file with the property, for the message, e.g. {@code the data 'f'}.
     * @return The text of the property.
     * @throws EvoalIOException if there is no such text.
     */
    String text(final String name, final String owner) throws EvoalIOException {
        final JsonNode value = content.get(name);
        if(value == null || !value.isString()) {
            throw problem("has no text '" + name + "' for " + owner);
        }

        return value.stringValue();
    }

    /**
     * @param owner The part of the file with the property, for the message.
     * @return The texts of the array of the property.
     * @throws EvoalIOException if there is no such array or it has an element that is no text.
     */
    List<String> texts(final String name, final String owner) throws EvoalIOException {
        final List<String> texts = new ArrayList<>();
        for(final JsonNode element : array(name)) {
            if(!element.isString()) {
                throw problem("has an element in '" + name + "' of " + owner + " that is no text");
            }

            final String text = element.stringValue();
            texts.add(text);
        }

        return texts;
    }
}
