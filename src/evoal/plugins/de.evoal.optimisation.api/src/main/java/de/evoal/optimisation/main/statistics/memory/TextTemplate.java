package de.evoal.optimisation.main.statistics.memory;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import tools.jackson.databind.JsonNode;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import freemarker.cache.FileTemplateLoader;
import freemarker.cache.StrongCacheStorage;
import freemarker.cache.TemplateLoader;
import freemarker.core.TemplateClassResolver;
import freemarker.template.Configuration;
import freemarker.template.SimpleObjectWrapper;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import freemarker.template.Version;

import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.statistics.writer.ModelToText;
import de.evoal.optimisation.api.statistics.writer.ModelToTextException;

/**
 * Runs an Apache FreeMarker template on a model (DL type {@code 'text-template'}), the
 *   template-based approach of model-to-text transformation (Czarnecki and Helsen 2006,
 *   doi:10.1147/sj.453.0621).
 * <p>
 * The template sees the model as {@code model}, the same tree as the JSON of the memory model
 *   ({@link ModelTrees}): {@code type}, the full name of the type of an object (the DL type or
 *   {@code <nsURI>#//<class>}), and {@code values}, the values of its features by name in the
 *   order of the features. A contained object has the same form, an array is a list, an enum
 *   literal its name and a non-finite number one of the strings {@code "NaN"},
 *   {@code "Infinity"} and {@code "-Infinity"}. A missing value is missing in the template.
 * <p>
 * The template is a file. A relative path is resolved against the working directory, the
 *   execution folder of the run. Included and imported templates are found relative to the
 *   folder of the template, and FreeMarker refuses names outside of it (e.g.
 *   {@code ../common.ftl}). The template and every included or imported one are found by their
 *   exact names, also after {@code <#setting locale="de">}: the localized lookup of FreeMarker is
 *   off, so a variant such as {@code common_de.ftl} or {@code common_.ftl} is never used. EvoAl
 *   has no localized templates, and the advisory of CVE-2026-84939 names this setting as the
 *   mitigation. Every file that FreeMarker loads is recorded as a configuration file
 *   of the run ({@link RunRecord#configuration}), so the provenance holds a copy of it. A loaded
 *   file is never loaded again, so editing it during the run does not change the later texts.
 * <p>
 * FreeMarker is configured so that the text does not depend on the platform and templates stay
 *   data-only, with the safety settings of the generator's {@code template} sink: locale
 *   {@link Locale#ROOT}, no localized lookup, time zone UTC, numbers in the format {@code computer} (e.g.
 *   {@code 0.5}, {@code 1000}), booleans as {@code true} and {@code false}, only plain data is
 *   exposed ({@link SimpleObjectWrapper}), {@code ?new} and {@code ?api} are disabled, and an
 *   error stops the template. The text has {@code \n} line ends, also for a template with
 *   {@code \r\n} line ends.
 * <p>
 * The template is parsed when the transformation is created ({@link #init}), so a missing file
 *   or a syntax error stops the run at its start. Included and imported templates are loaded when
 *   the template first uses them, so a missing or broken one does not stop the start, but fails
 *   on every model. An error while the template runs on a model is reported as
 *   {@link ModelToTextException}.
 */
@Dependent
@Named("de.evoal.optimisation.core.text-template")
public class TextTemplate implements ModelToText {
    /**
     * The version of FreeMarker's behaviour.
     */
    private static final Version VERSION = Configuration.VERSION_2_3_34;

    /**
     * Reads the template file of the configuration.
     */
    @Inject
    private AttributeHelper attributes;

    /**
     * The parsed template, {@code null} before {@link #init}.
     */
    private Template template;

    /**
     * The template file, {@code null} before {@link #init}.
     */
    private File templateFile;

    /**
     * @return The FreeMarker configuration that loads templates from the folder.
     */
    private static Configuration configuration(final File folder) throws IOException {
        final FileTemplateLoader files = new FileTemplateLoader(folder);
        final TemplateLoader loader = new RecordingTemplateLoader(files);
        final String encoding = StandardCharsets.UTF_8.name();
        final TimeZone utc = TimeZone.getTimeZone("UTC");
        final SimpleObjectWrapper wrapper = new SimpleObjectWrapper(VERSION);
        final StrongCacheStorage cache = new StrongCacheStorage();

        final Configuration configuration = new Configuration(VERSION);
        configuration.setTemplateLoader(loader);
        // a loaded template is never loaded again, so a file that is edited during the run
        // cannot change the later texts
        configuration.setCacheStorage(cache);
        configuration.setTemplateUpdateDelayMilliseconds(Long.MAX_VALUE);
        configuration.setDefaultEncoding(encoding);
        configuration.setLocale(Locale.ROOT);
        configuration.setLocalizedLookup(false);
        configuration.setTimeZone(utc);
        configuration.setNumberFormat("computer");
        configuration.setBooleanFormat("c");
        configuration.setObjectWrapper(wrapper);
        configuration.setNewBuiltinClassResolver(TemplateClassResolver.ALLOWS_NOTHING_RESOLVER);
        configuration.setAPIBuiltinEnabled(false);
        configuration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        configuration.setLogTemplateExceptions(false);
        configuration.setWrapUncheckedExceptions(true);
        configuration.setFallbackOnNullLoopVariable(false);

        return configuration;
    }

    /**
     * Reads and parses the template file ({@code template}).
     *
     * @throws InitializationException if the template file cannot be read or has a syntax error.
     */
    @Override
    public ModelToText init(final EObject configuration) throws InitializationException {
        final String path = attributes.lookupRequired(configuration, "template");
        final File file = new File(path);

        return load(file);
    }

    /**
     * Parses the template file.
     *
     * @return This transformation.
     * @throws InitializationException if the template file cannot be read or has a syntax error.
     */
    TextTemplate load(final File file) throws InitializationException {
        final File absoluteFile = file.getAbsoluteFile();
        if(!absoluteFile.isFile() || !absoluteFile.canRead()) {
            throw new InitializationException("The template '" + absoluteFile + "' of 'text-template' cannot be read.");
        }

        final File folder = absoluteFile.getParentFile();
        final String name = absoluteFile.getName();
        try {
            final Configuration configuration = configuration(folder);
            template = configuration.getTemplate(name);
        } catch(final IOException e) {
            final String reason = e.getMessage();
            throw new InitializationException("The template '" + absoluteFile + "' of 'text-template' cannot be "
                                              + "parsed: " + reason, e);
        }

        templateFile = absoluteFile;

        return this;
    }

    /**
     * @return The JSON tree as the plain Java values that {@link SimpleObjectWrapper} exposes:
     *   objects as maps in the order of their properties, arrays as lists, strings, numbers and
     *   booleans, {@code null} for a missing value.
     */
    static Object toTemplateData(final JsonNode node) {
        if(node.isObject()) {
            final Map<String, Object> values = new LinkedHashMap<>();
            for(final Map.Entry<String, JsonNode> property : node.properties()) {
                final String name = property.getKey();
                final JsonNode propertyNode = property.getValue();
                final Object value = toTemplateData(propertyNode);
                values.put(name, value);
            }

            return values;
        } else if(node.isArray()) {
            final List<Object> elements = new ArrayList<>();
            node.valueStream()
                .map(TextTemplate::toTemplateData)
                .forEach(elements::add);

            return elements;
        } else if(node.isNumber()) {
            return node.numberValue();
        } else if(node.isBoolean()) {
            return node.booleanValue();
        } else if(node.isString()) {
            return node.stringValue();
        } else if(node.isNull()) {
            return null;
        }

        throw new IllegalStateException("Unsupported JSON node " + node.getNodeType() + ".");
    }

    /**
     * Runs the template on the model.
     *
     * @return The text with {@code \n} line ends.
     * @throws ModelToTextException if the template fails on the model.
     * @throws IllegalStateException if the transformation is not initialised.
     */
    @Override
    public String transform(final EObject model) throws ModelToTextException {
        if(template == null) {
            throw new IllegalStateException("'text-template' is used before it is initialised.");
        }

        final JsonNode tree = ModelTrees.toModel(model);
        final Object modelData = toTemplateData(tree);
        final Map<String, Object> data = new LinkedHashMap<>();
        data.put("model", modelData);

        final StringWriter text = new StringWriter();
        try {
            template.process(data, text);
        } catch(final TemplateException | IOException e) {
            final EClass modelClass = model.eClass();
            final String type = EcoreModels.typeNameOf(modelClass);
            final String reason = e.getMessage();
            throw new ModelToTextException("The template '" + templateFile + "' fails on a model of the type '"
                                           + type + "': " + reason, e);
        }

        return text.toString()
                   .replace("\r\n", "\n");
    }

    /**
     * Loads the templates from the files of its delegate and records every file it finds as a
     *   configuration file of the run, the main template and every included or imported one.
     */
    private static final class RecordingTemplateLoader implements TemplateLoader {
        private final TemplateLoader delegate;

        private RecordingTemplateLoader(final TemplateLoader delegate) {
            this.delegate = delegate;
        }

        @Override
        public void closeTemplateSource(final Object source) throws IOException {
            delegate.closeTemplateSource(source);
        }

        @Override
        public Object findTemplateSource(final String name) throws IOException {
            final Object source = delegate.findTemplateSource(name);
            if(source instanceof File file) {
                final String path = file.getAbsolutePath();
                final URI uri = URI.createFileURI(path);
                RunRecord.current()
                         .configuration(uri);
            }

            return source;
        }

        @Override
        public long getLastModified(final Object source) {
            return delegate.getLastModified(source);
        }

        @Override
        public Reader getReader(final Object source, final String encoding) throws IOException {
            return delegate.getReader(source, encoding);
        }
    }
}
