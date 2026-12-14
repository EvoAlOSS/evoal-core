package de.evoal.optimisation.main.statistics.memory;

import java.io.File;
import java.lang.reflect.Field;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import freemarker.cache.CacheStorage;
import freemarker.cache.StrongCacheStorage;
import freemarker.template.Configuration;
import freemarker.template.Template;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.statistics.writer.ModelToTextException;

/**
 * The FreeMarker template on a model ({@link TextTemplate}): the template data of a DL model and
 *   of an Ecore model, the fixed formats, the line ends, the errors when the template is loaded
 *   and when it runs, included templates, the disabled built-ins and the recorded template files.
 */
public class TextTemplateTest {
    /**
     * Prints an expression of the expressions DL file infix, the short type name of an
     *   operator, the value of a constant and {@code x<index>} for a variable.
     */
    private static final String EXPRESSION_TEMPLATE = """
            <#macro term node><#assign kind = node.type?replace("^.*[./#]", "", "r")>\
            <#if kind == "plus">(<@term node.values.left/> + <@term node.values.right/>)\
            <#elseif kind == "constant">${node.values.value}\
            <#elseif kind == "variable">x${node.values.index}\
            <#else>?</#if></#macro><@term model/>""";

    @TempDir
    private Path folder;

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    /**
     * @return The FreeMarker configuration of the loaded template.
     */
    private static Configuration configurationOf(final TextTemplate template) throws Exception {
        final Field field = TextTemplate.class.getDeclaredField("template");
        field.setAccessible(true);
        final Template parsed = (Template) field.get(template);

        return parsed.getConfiguration();
    }

    private static void set(final EObject object, final String name, final Object value) {
        final EClass type = object.eClass();
        final EStructuralFeature feature = type.getEStructuralFeature(name);
        object.eSet(feature, value);
    }

    /**
     * @return The transformation with the template file of the given content.
     */
    private TextTemplate templateOf(final String name, final String content) throws Exception {
        final Path path = write(name, content);
        final File file = path.toFile();
        final TextTemplate template = new TextTemplate();

        return template.load(file);
    }

    /**
     * @return The file in the temporary folder.
     */
    private Path write(final String name, final String content) throws Exception {
        final Path file = folder.resolve(name);
        final Path parent = file.getParent();
        Files.createDirectories(parent);

        return Files.writeString(file, content);
    }

    @Nested
    @DisplayName("given a model of the expressions DL file")
    class DlModel {
        private DefinitionModule module;

        @Test
        public void aMissingIncludeFailsWhenTheTemplateRunsNotWhenItIsLoaded() throws Exception {
            // given
            final TextTemplate template = templateOf("including.ftl", "<#include \"missing.ftl\">");
            final EObject constant = constant(0.5);

            // when
            final Executable transforming = () -> template.transform(constant);

            // then
            Assertions.assertThrows(ModelToTextException.class, transforming);
        }

        @Test
        public void aMissingTemplateFileIsRejected() {
            // given
            final Path missingPath = folder.resolve("missing.ftl");
            final File missing = missingPath.toFile();
            final TextTemplate template = new TextTemplate();

            // when
            final Executable loading = () -> template.load(missing);

            // then
            final InitializationException error = Assertions.assertThrows(InitializationException.class, loading);
            final boolean namesTheFile = error.getMessage()
                                              .contains("missing.ftl");
            Assertions.assertTrue(namesTheFile);
        }

        @Test
        public void aMissingValueIsMissingInTheTemplate() throws Exception {
            // given
            final TextTemplate template = templateOf("labelled.ftl",
                                                     "${model.values.inner???c} ${model.values.weight!\"-\"}");
            final EObject labelled = create("labelled");

            // when
            final String text = template.transform(labelled);

            // then
            Assertions.assertEquals("false -", text);
        }

        @Test
        public void anErrorWhileTheTemplateRunsIsReported() throws Exception {
            // given
            final TextTemplate template = templateOf("error.ftl", "${model.values.unknown}");
            final EObject constant = constant(0.5);

            // when
            final Executable transforming = () -> template.transform(constant);

            // then
            final ModelToTextException error = Assertions.assertThrows(ModelToTextException.class, transforming);
            final boolean namesTheType = error.getMessage()
                                              .contains("de.evoal.optimisation.test.models.expressions.constant");
            Assertions.assertTrue(namesTheType);
        }

        @Test
        public void anIncludeIsFoundByItsExactNameAfterTheTemplateSetsALocale() throws Exception {
            // given
            write("common.ftl", "common");
            final Path localized = write("common_de.ftl", "localized");
            final TextTemplate template = templateOf("main.ftl", "<#setting locale=\"de\"><#include \"common.ftl\">");
            final EObject constant = constant(0.5);

            // when
            final String text = template.transform(constant);

            // then
            Assertions.assertEquals("common", text);
            final List<Path> recorded = RunRecord.current()
                                                 .configurationFiles();
            // FreeMarker loads the files by their canonical paths (on macOS /private/var instead of /var)
            final Path variant = localized.toRealPath();
            final boolean recordsTheVariant = recorded.contains(variant);
            Assertions.assertFalse(recordsTheVariant);
        }

        @Test
        public void anIncludeIsFoundByItsExactNameAtTheRootLocale() throws Exception {
            // given
            write("common.ftl", "common");
            final Path stray = write("common_.ftl", "stray");
            final TextTemplate template = templateOf("main.ftl", "<#include \"common.ftl\">");
            final EObject constant = constant(0.5);

            // when
            final String text = template.transform(constant);

            // then
            Assertions.assertEquals("common", text);
            final List<Path> recorded = RunRecord.current()
                                                 .configurationFiles();
            // FreeMarker loads the files by their canonical paths (on macOS /private/var instead of /var)
            final Path variant = stray.toRealPath();
            final boolean recordsTheVariant = recorded.contains(variant);
            Assertions.assertFalse(recordsTheVariant);
        }

        @Test
        public void anIncludeOutsideOfTheFolderOfTheTemplateIsRefused() throws Exception {
            // given
            write("common.ftl", "${model.values.value}");
            final TextTemplate template = templateOf("templates/main.ftl", "<#include \"../common.ftl\">");
            final EObject constant = constant(0.5);

            // when
            final Executable transforming = () -> template.transform(constant);

            // then
            Assertions.assertThrows(ModelToTextException.class, transforming);
        }

        @Test
        public void aSyntaxErrorIsRejectedWhenTheTemplateIsLoaded() throws Exception {
            // given
            final Path path = write("broken.ftl", "<#if model>unclosed");
            final File file = path.toFile();
            final TextTemplate template = new TextTemplate();

            // when
            final Executable loading = () -> template.load(file);

            // then
            Assertions.assertThrows(InitializationException.class, loading);
        }

        @Test
        public void aTemplateThatIsEditedDuringTheRunIsNotLoadedAgain() throws Exception {
            // given
            final Path included = write("operand.ftl", "first");
            final TextTemplate template = templateOf("including.ftl", "<#include \"operand.ftl\">");
            final EObject constant = constant(0.5);
            final String before = template.transform(constant);

            // when
            Files.writeString(included, "second");
            final Instant later = Instant.now()
                                         .plusSeconds(3600);
            final FileTime laterTime = FileTime.from(later);
            Files.setLastModifiedTime(included, laterTime);
            final String after = template.transform(constant);

            // then
            Assertions.assertEquals("first", before);
            Assertions.assertEquals("first", after);

            final Configuration configuration = configurationOf(template);
            final long updateDelay = configuration.getTemplateUpdateDelayMilliseconds();
            final CacheStorage cache = configuration.getCacheStorage();
            final boolean keepsEveryTemplate = cache instanceof StrongCacheStorage;
            Assertions.assertEquals(Long.MAX_VALUE, updateDelay);
            Assertions.assertTrue(keepsEveryTemplate);
        }

        private EClass classOf(final String name) {
            final ClassDefinition type = module.getTypes()
                                               .stream()
                                               .filter(definition -> name.equals(definition.getName()))
                                               .findFirst()
                                               .orElseThrow();

            return provider.toEClass(type);
        }

        private EObject constant(final double value) {
            final EObject constant = create("constant");
            set(constant, "value", value);

            return constant;
        }

        private EObject create(final String name) {
            final EClass type = classOf(name);

            return EcoreUtil.create(type);
        }

        @Test
        public void initReadsTheTemplateFileOfTheConfiguration() throws Exception {
            // given
            final Path file = write("expression.ftl", EXPRESSION_TEMPLATE);
            final String path = file.toString();
            final EObject configuration = create("constant");
            final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);
            Mockito.doReturn(path)
                   .when(attributes)
                   .lookupRequired(configuration, "template");
            final TextTemplate template = new TextTemplate();
            final Field field = TextTemplate.class.getDeclaredField("attributes");
            field.setAccessible(true);
            field.set(template, attributes);
            final EObject constant = constant(0.5);

            // when
            template.init(configuration);

            // then
            final String text = template.transform(constant);
            Assertions.assertEquals("0.5", text);
        }

        @Test
        public void nonFiniteNumbersAreTheStringsOfTheJson() throws Exception {
            // given
            final TextTemplate template = templateOf("non-finite.ftl", EXPRESSION_TEMPLATE);
            final EObject notANumber = constant(Double.NaN);
            final EObject infinity = constant(Double.POSITIVE_INFINITY);
            final EObject negativeInfinity = constant(Double.NEGATIVE_INFINITY);
            final EObject left = plus(notANumber, infinity);
            final EObject values = plus(left, negativeInfinity);

            // when
            final String text = template.transform(values);

            // then
            Assertions.assertEquals("((NaN + Infinity) + -Infinity)", text);
        }

        @Test
        public void numbersHaveAFixedFormat() throws Exception {
            // given
            final TextTemplate template = templateOf("numbers.ftl", EXPRESSION_TEMPLATE);
            final EObject half = constant(0.5);
            final EObject thousand = constant(1000.0);
            final EObject small = constant(-1.0E-7);
            final EObject variable = variable(2);
            final EObject left = plus(half, thousand);
            final EObject right = plus(small, variable);
            final EObject numbers = plus(left, right);

            // when
            final String text = template.transform(numbers);

            // then
            Assertions.assertEquals("((0.5 + 1000) + (-1E-7 + x2))", text);
        }

        /**
         * @return {@code plus} with the operands.
         */
        private EObject plus(final EObject left, final EObject right) {
            final EObject plus = create("plus");
            set(plus, "left", left);
            set(plus, "right", right);

            return plus;
        }

        @BeforeEach
        public void setUp() {
            module = LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/expressions.dl");
        }

        @Test
        public void theApiBuiltInIsRefused() throws Exception {
            // given
            final TextTemplate template = templateOf("api.ftl", "${model?api.size()}");
            final EObject constant = constant(0.5);

            // when
            final Executable transforming = () -> template.transform(constant);

            // then
            Assertions.assertThrows(ModelToTextException.class, transforming);
        }

        @Test
        public void theFeaturesAreListedInTheirOrder() throws Exception {
            // given
            final TextTemplate template = templateOf("features.ftl",
                                                     "<#list model.values as name, value>${name};</#list>");
            final EObject half = constant(0.5);
            final EObject one = constant(1.0);
            final EObject sum = plus(half, one);

            // when
            final String text = template.transform(sum);

            // then
            Assertions.assertEquals("left;right;", text);
        }

        @Test
        public void theLineEndsOfTheTextAreNewLines() throws Exception {
            // given
            final TextTemplate template = templateOf("lines.ftl", "first\r\n${model.values.value}\r\n");
            final EObject constant = constant(0.5);

            // when
            final String text = template.transform(constant);

            // then
            Assertions.assertEquals("first\n0.5\n", text);
        }

        @Test
        public void theNewBuiltInIsRefused() throws Exception {
            // given
            final TextTemplate template = templateOf("new.ftl",
                                                     "<#assign e = \"freemarker.template.utility.Execute\"?new()>"
                                                     + "${e(\"id\")}");
            final EObject constant = constant(0.5);

            // when
            final Executable transforming = () -> template.transform(constant);

            // then
            Assertions.assertThrows(ModelToTextException.class, transforming);
        }

        @Test
        public void theShortTypeNameGivesTheOperatorOfATree() throws Exception {
            // given
            final TextTemplate template = templateOf("expression.ftl", EXPRESSION_TEMPLATE);
            final EObject half = constant(0.5);
            final EObject variable = variable(1);
            final EObject sum = plus(half, variable);

            // when
            final String text = template.transform(sum);

            // then
            Assertions.assertEquals("(0.5 + x1)", text);
        }

        @Test
        public void theTemplateAndTheIncludedFilesAreRecorded() throws Exception {
            // given
            final Path included = write("value.ftl", "${model.values.value}");
            final TextTemplate template = templateOf("recorded.ftl", "<#include \"value.ftl\">");
            final EObject constant = constant(0.5);

            // when
            final String text = template.transform(constant);

            // then
            Assertions.assertEquals("0.5", text);
            final List<Path> recorded = RunRecord.current()
                                                 .configurationFiles();
            // FreeMarker loads the files by their canonical paths (on macOS /private/var instead of /var)
            final Path main = folder.resolve("recorded.ftl")
                                    .toRealPath();
            final Path include = included.toRealPath();
            final boolean recordsTheTemplate = recorded.contains(main);
            final boolean recordsTheInclude = recorded.contains(include);
            Assertions.assertTrue(recordsTheTemplate);
            Assertions.assertTrue(recordsTheInclude);
        }

        @Test
        public void theTemplateIsFoundByItsExactNameAtTheRootLocale() throws Exception {
            // given
            final Path stray = write("main_.ftl", "stray");
            final TextTemplate template = templateOf("main.ftl", "main");
            final EObject constant = constant(0.5);

            // when
            final String text = template.transform(constant);

            // then
            Assertions.assertEquals("main", text);
            final List<Path> recorded = RunRecord.current()
                                                 .configurationFiles();
            // FreeMarker loads the files by their canonical paths (on macOS /private/var instead of /var)
            final Path variant = stray.toRealPath();
            final boolean recordsTheVariant = recorded.contains(variant);
            Assertions.assertFalse(recordsTheVariant);
        }

        private EObject variable(final int index) {
            final EObject variable = create("variable");
            set(variable, "index", index);

            return variable;
        }
    }

    @Nested
    @DisplayName("given a policy of an Ecore metamodel")
    class EcoreModel {
        private EPackage conditions;

        /**
         * @return The comparison {@code direction 2 greater direction 0} of the score gains,
         *   inside a conjunction (a list of comparisons).
         */
        private EObject conjunction() {
            final EObject left = create("ScoreGain");
            set(left, "direction", 2);
            final EObject right = create("ScoreGain");
            set(right, "direction", 0);

            final EEnum operators = (EEnum) conditions.getEClassifier("IntegerOperator");
            final EEnumLiteral greaterLiteral = operators.getEEnumLiteral("greater");
            final Object greater = greaterLiteral.getInstance();
            final EObject comparison = create("IntegerComparison");
            set(comparison, "operator", greater);
            set(comparison, "leftOperand", left);
            set(comparison, "rightOperand", right);

            final EObject and = create("AndExpression");
            final EClass andClass = and.eClass();
            final EStructuralFeature comparisons = andClass.getEStructuralFeature("comparisons");
            @SuppressWarnings("unchecked")
            final List<EObject> list = (List<EObject>) and.eGet(comparisons);
            list.add(comparison);

            return and;
        }

        private EObject create(final String name) {
            final EClass type = (EClass) conditions.getEClassifier(name);

            return EcoreUtil.create(type);
        }

        @BeforeEach
        public void setUp() throws Exception {
            final URL resource = getClass().getResource("/de/evoal/optimisation/test/models/ecore/policy.ecore");
            final String location = resource.toURI()
                                            .toString();
            final URI base = URI.createURI(location);
            final List<String> files = List.of("policy.ecore", "conditions.ecore");
            final List<EPackage> noPackages = List.of();
            final EcoreModels models = new EcoreModels(noPackages);
            final EClass policy = models.classOf(files, "policy.ecore#//Policy", base, "the test");

            final EPackage policyPackage = policy.getEPackage();
            final EClass entry = (EClass) policyPackage.getEClassifier("Entry");
            final EClassifier conditionType = entry.getEStructuralFeature("condition")
                                                   .getEType();
            conditions = conditionType.getEPackage();
        }

        @Test
        public void anUnsetAttributeIsMissingInTheTemplate() throws Exception {
            // given
            final URL resource = getClass().getResource("/de/evoal/optimisation/test/models/ecore/kinds.ecore");
            final String location = resource.toURI()
                                            .toString();
            final URI base = URI.createURI(location);
            final EcoreModels models = new EcoreModels(List.of());
            final EClass type = models.classOf(List.of("kinds.ecore"), "kinds.ecore#//OptionalLeaf", base, "the test");
            final EObject optional = EcoreUtil.create(type);
            set(optional, "real", 0.0);
            final TextTemplate template = templateOf("optional.ftl",
                                                     "${model.values.count???c} ${model.values.real???c}");

            // when
            final String text = template.transform(optional);

            // then
            Assertions.assertEquals("false true", text);
        }

        @Test
        public void theTypesAreTheClassesOfTheMetamodelAndEnumLiteralsTheirNames() throws Exception {
            // given
            final TextTemplate template = templateOf("conditions.ftl", """
                    <#macro gain node>${node.type?replace("^.*[./#]", "", "r")}(${node.values.direction})</#macro>\
                    <#list model.values.comparisons as c><@gain c.values.leftOperand/> ${c.values.operator} \
                    <@gain c.values.rightOperand/></#list> [${model.type}]""");
            final EObject conjunction = conjunction();

            // when
            final String text = template.transform(conjunction);

            // then
            Assertions.assertEquals("ScoreGain(2) greater ScoreGain(0) "
                                    + "[http://evoal.de/test/conditions#//AndExpression]",
                                    text);
        }
    }
}
