package de.evoal.optimisation.api.run;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.literature.CitationList;
import de.evoal.core.api.literature.LiteratureContributor;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.dynamic.ClassMapping;
import de.evoal.models.v202704.dynamic.DynamicFactory;
import de.evoal.models.v202704.dynamic.DynamicPackage;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.main.constraints.ConstraintCompiler;

/**
 * The literature of a run ({@link RunLiterature}): the keys of the configuration, its contributors and the
 *   declarations of its problem, and the bibliography file of the output folder.
 */
public class RunLiteratureTest {
    /**
     * The DL types of the configuration and a declaration, with their literature.
     */
    private static final String DL = """
            module test {
                type Literature {
                    keys : array string;
                }

                @Literature { keys := ["algorithm2000paper"]; }
                type algorithm {}

                @Literature { keys := ["operator2001paper"]; }
                type operator {}

                @Literature { keys := ["base2002paper"]; }
                abstract type writer {}

                type 'my-writer' extends writer {}

                @Literature { keys := ["block2003paper"]; }
                def void 'building-block'(array data features);

                def void constraint(expression comparison, string group);

                @Literature { keys := ["measure2004paper"]; }
                abstract type 'constraint-measure' {}

                type 'exact-measure' extends 'constraint-measure' {}
            }
            """;

    private final ConstraintCompiler compiler = Mockito.mock(ConstraintCompiler.class);

    private final RunLiterature literature = new RunLiterature();

    private DefinitionModule module;

    @TempDir
    private Path outputFolder;

    private static Call call(final FunctionDefinition function) {
        final Call call = ExpressionsFactory.eINSTANCE.createCall();
        call.setFunction(function);

        return call;
    }

    /**
     * @return A configuration: an algorithm with an operator (single instance attribute) and
     *   writers (array of instances, the second one a duplicate of the first's type).
     */
    @SuppressWarnings("unchecked")
    private OptimisationModule configuration() {
        final EClass operatorClass = dynamicClassOf("operator");
        final EClass writerClass = dynamicClassOf("my-writer");
        final EClass measureClass = dynamicClassOf("exact-measure");
        final ClassDefinition algorithmType = type("algorithm");
        final EClass algorithmClass = dynamicClass(algorithmType, "operator", "writers", "measure");

        final EObject operator = EcoreUtil.create(operatorClass);
        final EObject measure = EcoreUtil.create(measureClass);
        final EObject firstWriter = EcoreUtil.create(writerClass);
        final EObject secondWriter = EcoreUtil.create(writerClass);
        final List<EObject> writers = List.of(firstWriter, secondWriter);

        final EObject algorithm = EcoreUtil.create(algorithmClass);
        final EStructuralFeature operatorFeature = algorithmClass.getEStructuralFeature("operator");
        final EStructuralFeature measureFeature = algorithmClass.getEStructuralFeature("measure");
        final EStructuralFeature writersFeature = algorithmClass.getEStructuralFeature("writers");
        algorithm.eSet(operatorFeature, operator);
        algorithm.eSet(measureFeature, measure);
        ((List<Object>) algorithm.eGet(writersFeature)).addAll(writers);

        final OptimisationModule configuration = ModelFactory.eINSTANCE.createOptimisationModule();
        configuration.setAlgorithm((Configuration) algorithm);

        return configuration;
    }

    /**
     * @return The declarations of a problem: one call of the function with the given name.
     */
    private List<Call> declarationsCalling(final String functionName) {
        final FunctionDefinition function = function(functionName);
        final Call call = call(function);

        return List.of(call);
    }

    /**
     * @return A dynamic class of the DL type, as the dynamic class provider creates it, with
     *   instance attributes ({@code instance} and {@code array instance} in the DL are
     *   attributes of the dynamic class, not references).
     */
    private static EClass dynamicClass(final ClassDefinition definition, final String... instanceAttributes) {
        final EPackage pack = EcoreFactory.eINSTANCE.createEPackage();
        pack.setName("test");
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final String name = definition.getName();
        eClass.setName(name);
        eClass.getESuperTypes().add(CorePackage.Literals.CONFIGURATION);
        pack.getEClassifiers().add(eClass);

        for(final String attributeName : instanceAttributes) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            final boolean isArray = attributeName.endsWith("s");
            attribute.setName(attributeName);
            attribute.setEType(EcorePackage.Literals.EJAVA_OBJECT);
            attribute.setUpperBound(isArray ? -1 : 1);
            eClass.getEStructuralFeatures().add(attribute);
        }

        final EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
        annotation.setSource(DynamicPackage.eNS_URI);
        final ClassMapping mapping = DynamicFactory.eINSTANCE.createClassMapping();
        mapping.setSource(definition);
        mapping.setTarget(eClass);
        annotation.getContents().add(mapping);
        eClass.getEAnnotations().add(annotation);

        return eClass;
    }

    /**
     * @return A dynamic class of the DL type with the given name, without instance attributes.
     */
    private EClass dynamicClassOf(final String typeName) {
        final ClassDefinition definition = type(typeName);

        return dynamicClass(definition);
    }

    private FunctionDefinition function(final String name) {
        return module.getFunctions()
                     .stream()
                     .filter(function -> name.equals(function.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Class<?> type = target.getClass();
        final Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @BeforeEach
    public void setUp() throws Exception {
        module = LanguageHelper.parse("test.dl", DL);

        // the components read the attributes with their defaults, the test stores them directly
        final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);
        Mockito.when(evaluator.readAttribute(Mockito.any(), Mockito.any())).thenCallRealMethod();
        Mockito.when(evaluator.attributeToJava(Mockito.any(), Mockito.anyString(), Mockito.any()))
               .thenAnswer(invocation -> {
                   final EObject configuration = invocation.getArgument(0);
                   final String name = invocation.getArgument(1);
                   final EStructuralFeature feature = configuration.eClass().getEStructuralFeature(name);

                   return configuration.eGet(feature);
               });
        final List<LiteratureContributor> noContributors = List.of();

        inject(literature, "constraintCompiler", compiler);
        inject(literature, "evaluator", evaluator);
        inject(literature, "contributors", noContributors);
    }

    private ClassDefinition type(final String name) {
        return module.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    @Nested
    @DisplayName("given a configuration of an algorithm with an operator, a measure and two writers")
    class AlgorithmConfiguration {
        private OptimisationModule configuration;

        @Test
        public void aContributorAddsTheLiteratureOfWhatAConfigurationLoads() throws Exception {
            // given: a contributor that knows the algorithm, e.g. as the user of a model file
            final LiteratureContributor contributor = this::literatureOfTheAlgorithm;
            final List<LiteratureContributor> contributors = List.of(contributor);
            inject(literature, "contributors", contributors);

            // when
            final CitationList citations = literature.collect(configuration);
            final List<String> keys = citations.keys();

            // then: right after the algorithm's own literature
            final List<String> expected = List.of("berger2024evoal", "algorithm2000paper", "block2003paper",
                                                  "operator2001paper", "base2002paper");
            Assertions.assertEquals(expected, keys);
        }

        /**
         * @return The literature that a contributor knows for the algorithm: the building block.
         */
        private List<Definition> literatureOfTheAlgorithm(final EObject loaded) {
            final String name = loaded.eClass()
                                      .getName();
            if(!"algorithm".equals(name)) {
                return List.of();
            }

            final FunctionDefinition block = function("building-block");

            return List.of(block);
        }

        @BeforeEach
        public void setUp() {
            configuration = configuration();
        }

        @Test
        public void theConstraintMeasureCountsOnlyForAProblemWithConstraints() {
            // given
            final Problem withoutConstraints = ModelFactory.eINSTANCE.createProblem();
            final List<Call> withoutConstraintDeclarations = declarationsCalling("building-block");
            configuration.setProblem(withoutConstraints);
            Mockito.when(compiler.declarations(withoutConstraints)).thenReturn(withoutConstraintDeclarations);

            final OptimisationModule constrained = configuration();
            final Problem withConstraints = ModelFactory.eINSTANCE.createProblem();
            final List<Call> constraintDeclarations = declarationsCalling("constraint");
            constrained.setProblem(withConstraints);
            Mockito.when(compiler.declarations(withConstraints)).thenReturn(constraintDeclarations);

            // when
            final CitationList withoutCitations = literature.collect(configuration);
            final CitationList withCitations = literature.collect(constrained);

            // then
            final List<String> withoutKeys = withoutCitations.keys();
            final List<String> withKeys = withCitations.keys();
            final boolean withoutHasTheMeasure = withoutKeys.contains("measure2004paper");
            final boolean withHasTheMeasure = withKeys.contains("measure2004paper");
            final String withoutDescription = withoutKeys.toString();
            final String withDescription = withKeys.toString();

            Assertions.assertFalse(withoutHasTheMeasure, withoutDescription);
            Assertions.assertTrue(withHasTheMeasure, withDescription);
        }

        @Test
        public void theDeclarationsOfTheProblemAddTheirLiterature() {
            // given
            final Problem problem = ModelFactory.eINSTANCE.createProblem();
            final List<Call> declarations = declarationsCalling("building-block");
            configuration.setProblem(problem);
            Mockito.when(compiler.declarations(problem)).thenReturn(declarations);

            // when
            final CitationList citations = literature.collect(configuration);

            // then
            final List<String> keys = citations.keys();
            final String lastKey = keys.getLast();

            Assertions.assertEquals("block2003paper", lastKey);
        }

        @Test
        public void theFileIsWrittenOncePerConfigurationAndFolder() throws IOException {
            // given
            final Path file = outputFolder.resolve(RunLiterature.FILE_NAME);
            final File folder = outputFolder.toFile();

            // when
            literature.start(configuration, folder);
            final String first = Files.readString(file);
            Files.delete(file);
            literature.start(configuration, folder);

            // then: the first run wrote the EvoAl paper (the test keys have no entries), the
            //   second run of the same configuration did not write the file again
            final boolean startsWithTheEvoalPaper = first.startsWith("@inproceedings{berger2024evoal,");
            final boolean fileExists = Files.exists(file);
            final List<String> keys = literature.keys();
            final List<String> expectedKeys = List.of("berger2024evoal", "algorithm2000paper", "operator2001paper",
                                                      "base2002paper");

            Assertions.assertTrue(startsWithTheEvoalPaper, first);
            Assertions.assertFalse(fileExists);
            Assertions.assertEquals(expectedKeys, keys);
        }

        @Test
        public void theWalkEntersNestedInstancesAndAddsTheSuperTypesEachKeyOnce() {
            // when
            final CitationList citations = literature.collect(configuration);

            // then: the EvoAl paper of core.main first, then in the order of the configuration
            final List<String> keys = citations.keys();
            final List<String> expectedKeys = List.of("berger2024evoal", "algorithm2000paper", "operator2001paper",
                                                      "base2002paper");

            Assertions.assertEquals(expectedKeys, keys);
        }

        @Test
        public void withoutAnOutputFolderOnlyTheKeysAreCollected() {
            // when
            literature.start(configuration, null);

            // then
            final List<String> keys = literature.keys();
            final int numberOfKeys = keys.size();

            Assertions.assertEquals(4, numberOfKeys);
        }
    }
}
