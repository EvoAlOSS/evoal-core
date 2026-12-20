package de.evoal.optimisation.main.statistics.models;

import java.io.File;
import java.lang.reflect.Field;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.Diagnostician;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.Rank;

import de.evoal.optimisation.ReferenceTypes;
import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.api.builder.ValueDrawer;
import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.models.EcoreModelTypes;
import de.evoal.optimisation.api.run.CurrentRun;
import de.evoal.optimisation.api.run.RunParameters;

/**
 * 'model-xmi' on the 2048 policy types of the tests as an Ecore metamodel.
 */
public class ModelXmiWriterTest {
    private ModelBuilder builder;

    private int built;

    /**
     * The loaded metamodels.
     */
    private EcoreModels ecoreModels;

    private EReference feature;

    /**
     * The position of the run in an evaluation, {@code null} for a single run.
     */
    private EvaluationPosition position;

    @TempDir
    private Path output;

    private EClass policy;

    private Space searchSpace;

    private IndividualRecord individual(final int id) {
        final TypedEObject input = searchSpace.newEObject();
        final EObject model = builder.build(policy, built++);
        input.eSet(feature, model);

        final IndividualRecord individual = MemoryFactory.eINSTANCE.createIndividualRecord();
        individual.setId(id);
        individual.setInput(input);

        return individual;
    }

    private static void inject(final Object target, final String name, final Object value) throws Exception {
        final Class<?> type = target.getClass();
        final Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * @return An iteration with the ranks and the best individual so far.
     */
    private static Iteration iteration(final int number, final IndividualRecord bestSoFar,
                                       final List<List<IndividualRecord>> ranks) {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(number);
        for(int i = 0; i < ranks.size(); i++) {
            final Rank rank = MemoryFactory.eINSTANCE.createRank();
            final List<IndividualRecord> members = ranks.get(i);
            rank.setNumber(i);
            rank.getMembers().addAll(members);
            iteration.getRanks().add(rank);
        }
        iteration.setBestSoFar(bestSoFar);

        return iteration;
    }

    /**
     * @return An iteration with one rank of the members and the best individual so far.
     */
    private static Iteration iterationWithOneRank(final int number, final IndividualRecord bestSoFar,
                                                  final IndividualRecord... members) {
        final List<IndividualRecord> rank = List.of(members);
        final List<List<IndividualRecord>> ranks = List.of(rank);

        return iteration(number, bestSoFar, ranks);
    }

    @BeforeEach
    public void loadMetamodel() throws Exception {
        final URI base = resourceUri("/de/evoal/optimisation/test/models/ecore/policy.ecore");
        ecoreModels = new EcoreModels(List.of());
        final List<String> metamodelFiles = List.of("policy.ecore", "conditions.ecore");
        policy = ecoreModels.classOf(metamodelFiles, "policy.ecore#//Policy", base, "the test");

        feature = modelFeature("policy", policy);
        searchSpace = spaceWith(feature);

        final FeatureBoundaries boundaries = new FeatureBoundaries();
        final EcoreModelTypes source = new EcoreModelTypes(ecoreModels);
        final List<EClass> roots = List.of(policy);
        final ModelTypes types = new ModelTypes(source, new ValueDrawer(boundaries), roots);
        final BuildSettings settings = new BuildSettings(new TreeMethod.Grow(6), BuildSettings.NO_SIZE_LIMIT, 0.5);
        final RandomGenerator random = RandomService.withSeed(5)
                                                    .random("de.evoal.optimisation.test.model-xmi");
        builder = new ModelBuilder(types, new ValueDrawer(boundaries), settings, random);
    }

    private static EReference modelFeature(final String name, final EClass type) {
        final EReference reference = EcoreFactory.eINSTANCE.createEReference();
        reference.setName(name);
        reference.setContainment(true);
        reference.setEType(type);

        return reference;
    }

    private EObject read(final String name) {
        final ResourceSetImpl set = new ResourceSetImpl();
        final Map<String, Object> factories = set.getResourceFactoryRegistry()
                                                 .getExtensionToFactoryMap();
        factories.put("xmi", new XMIResourceFactoryImpl());

        final EPackage policyPackage = policy.getEPackage();
        final EClass entry = (EClass) policyPackage.getEClassifier("Entry");
        final EPackage conditions = entry.getEStructuralFeature("condition")
                                         .getEType()
                                         .getEPackage();
        final String policyNsUri = policyPackage.getNsURI();
        final String conditionsNsUri = conditions.getNsURI();
        set.getPackageRegistry().put(policyNsUri, policyPackage);
        set.getPackageRegistry().put(conditionsNsUri, conditions);

        final File file = output.resolve("models")
                                .resolve("policy")
                                .resolve(name)
                                .toFile();
        final String path = file.getAbsolutePath();
        final URI uri = URI.createFileURI(path);
        final Resource resource = set.getResource(uri, true);

        return resource.getContents().getFirst();
    }

    /**
     * @return The URI of the resource on the class path of the tests.
     */
    private URI resourceUri(final String path) throws URISyntaxException {
        final URL resource = getClass().getResource(path);
        final String location = resource.toURI()
                                        .toString();

        return URI.createURI(location);
    }

    private static Space spaceWith(final EStructuralFeature... features) {
        final EClass space = EcoreFactory.eINSTANCE.createEClass();
        space.setName("Space");
        final List<EStructuralFeature> featureList = List.of(features);
        space.getEStructuralFeatures().addAll(featureList);
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(space);

        return new Space(space);
    }

    private ModelXmiWriter startedWriter(final String candidates) throws Exception {
        final ModelXmiWriter writer = writer(searchSpace, feature, candidates);
        final EObject configuration = EcoreFactory.eINSTANCE.createEObject();
        writer.init(configuration);
        writer.start();

        return writer;
    }

    private ModelXmiWriter writer(final Space space, final EStructuralFeature data, final String candidates)
            throws Exception {
        final EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
        literal.setName(candidates);

        final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);
        Mockito.when(attributes.lookup(Mockito.any(EObject.class), Mockito.eq("feature")))
               .thenReturn(data);
        Mockito.when(attributes.lookup(Mockito.any(EObject.class), Mockito.eq("candidates")))
               .thenReturn(literal);

        final File folder = output.toFile();
        final RunParameters parameters = new RunParameters(0, folder, position, null);
        final CurrentRun currentRun = CurrentRun.of(parameters);

        final ModelXmiWriter writer = new ModelXmiWriter();
        inject(writer, "attributes", attributes);
        inject(writer, "searchSpace", space);
        inject(writer, "currentRun", currentRun);
        inject(writer, "ecoreModels", ecoreModels);

        return writer;
    }

    private List<String> writtenFiles() throws Exception {
        final Path folder = output.resolve("models")
                                  .resolve("policy");
        try(final Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString())
                        .sorted()
                        .toList();
        }
    }

    @Nested
    @DisplayName("given a writer of the best candidate so far")
    class BestSoFar {
        private ModelXmiWriter writer;

        @BeforeEach
        public void setUp() throws Exception {
            writer = startedWriter("best-so-far");
        }

        @Test
        public void theBestSoFarIsWrittenOnlyWhenItChanges() throws Exception {
            // given
            final IndividualRecord first = individual(1);
            final IndividualRecord second = individual(2);
            final Iteration initial = iterationWithOneRank(0, first, first);
            final Iteration unchanged = iterationWithOneRank(1, first, first, second);
            final Iteration changed = iterationWithOneRank(2, second, second);

            // when
            writer.add(initial);
            writer.add(unchanged);
            writer.add(changed);
            writer.write();

            // then
            final List<String> files = writtenFiles();
            final List<String> expected = List.of("0-1.xmi", "2-2.xmi");
            Assertions.assertEquals(expected, files);
        }
    }

    @Nested
    @DisplayName("given a writer of the best candidates of the last iteration")
    class BestOfLastIteration {
        private ModelXmiWriter writer;

        @BeforeEach
        public void setUp() throws Exception {
            writer = startedWriter("best-of-last-iteration");
        }

        @Test
        public void theFirstRankOfTheLastIterationIsWrittenWhenTheRunEnds() throws Exception {
            // given
            final IndividualRecord first = individual(1);
            final IndividualRecord second = individual(2);
            final IndividualRecord third = individual(3);
            final Iteration initial = iterationWithOneRank(0, first, first);
            final Iteration last = iteration(1, first, List.of(List.of(first, second), List.of(third)));

            // when
            writer.add(initial);
            writer.add(last);
            final List<String> filesBeforeTheEnd = writtenFiles();
            writer.write();

            // then
            Assertions.assertEquals(List.of(), filesBeforeTheEnd);
            Assertions.assertEquals(List.of("1-1.xmi", "1-2.xmi"), writtenFiles());
        }

        @Test
        public void anInterruptedIterationCountsWithThePopulationBeforeIt() throws Exception {
            // given
            final IndividualRecord survivor = individual(1);
            final IndividualRecord cutOff = individual(2);
            final Iteration complete = iterationWithOneRank(0, survivor, survivor);
            final Iteration interrupted = iterationWithOneRank(1, cutOff, survivor);

            // when
            writer.add(complete);
            writer.add(interrupted);
            writer.write();

            // then
            Assertions.assertEquals(List.of("1-1.xmi"), writtenFiles());
        }

        @Test
        public void aLastIterationWithoutRanksGivesNoFile() throws Exception {
            // given
            final Iteration withoutRanks = iteration(0, null, List.of());

            // when
            writer.add(withoutRanks);
            writer.write();

            // then
            Assertions.assertEquals(List.of(), writtenFiles());
        }
    }

    @Nested
    @DisplayName("given evaluations with a writer for each of two data")
    class Evaluations {
        private EReference other;

        private List<String> allFiles() throws Exception {
            final Path models = output.resolve("models");
            try(final Stream<Path> files = Files.walk(models)) {
                return files.filter(file -> !file.equals(models))
                            .map(file -> models.relativize(file).toString())
                            .sorted()
                            .toList();
            }
        }

        private void run(final EvaluationPosition runPosition) throws Exception {
            position = runPosition;
            final EObject configuration = EcoreFactory.eINSTANCE.createEObject();
            final ModelXmiWriter writer = writer(searchSpace, feature, "all");
            final ModelXmiWriter otherWriter = writer(searchSpace, other, "all");
            writer.init(configuration);
            otherWriter.init(configuration);
            writer.start();
            otherWriter.start();

            final IndividualRecord individual = individual(1);
            final EObject model = builder.build(policy, built++);
            individual.getInput()
                      .eSet(other, model);
            final Iteration iteration = iterationWithOneRank(0, individual, individual);
            writer.add(iteration);
            otherWriter.add(iteration);
            writer.write();
            otherWriter.write();
        }

        @BeforeEach
        public void setUp() {
            other = modelFeature("other", policy);
            feature = modelFeature("policy", policy);
            searchSpace = spaceWith(feature, other);
        }

        @Test
        public void bothWritersKeepTheModelsOfTheOtherDataAndDeleteTheRunsOfTheEarlierEvaluation() throws Exception {
            // given
            for(int repetition = 0; repetition < 3; repetition++) {
                run(EvaluationPosition.withTarget(repetition, 3, 0, 1));
            }

            // when
            run(EvaluationPosition.withoutTarget(0, 2));
            run(EvaluationPosition.withoutTarget(1, 2));

            // then
            Assertions.assertEquals(List.of("repetition-0", "repetition-0/other", "repetition-0/other/0-1.xmi",
                                            "repetition-0/policy", "repetition-0/policy/0-1.xmi",
                                            "repetition-1", "repetition-1/other", "repetition-1/other/0-1.xmi",
                                            "repetition-1/policy", "repetition-1/policy/0-1.xmi"),
                                    allFiles());
        }

        @Test
        public void otherFilesInTheFolderStay() throws Exception {
            // given
            final Path foreign = output.resolve("models/repetition-5/notes");
            Files.createDirectories(foreign);

            // when
            run(EvaluationPosition.withoutTarget(0, 1));

            // then
            Assertions.assertTrue(Files.exists(foreign));
        }
    }

    @Nested
    @DisplayName("given an iteration with the best individual in the first rank and another in the second")
    class TwoRanks {
        private IndividualRecord best;

        private Iteration iteration;

        @Test
        public void allWritesEverySurvivorAndBestPerIterationTheFirstRank() throws Exception {
            // when
            final ModelXmiWriter all = startedWriter("all");
            all.add(iteration);
            final List<String> filesOfAll = writtenFiles();

            final ModelXmiWriter bestPerIteration = startedWriter("best-per-iteration");
            bestPerIteration.add(iteration);
            final List<String> filesOfBestPerIteration = writtenFiles();

            // then
            final List<String> expectedOfAll = List.of("0-3.xmi", "0-4.xmi");
            final List<String> expectedOfBestPerIteration = List.of("0-3.xmi");
            Assertions.assertEquals(expectedOfAll, filesOfAll);
            Assertions.assertEquals(expectedOfBestPerIteration, filesOfBestPerIteration);
        }

        @BeforeEach
        public void setUp() {
            best = individual(3);
            final IndividualRecord other = individual(4);
            final List<IndividualRecord> firstRank = List.of(best);
            final List<IndividualRecord> secondRank = List.of(other);
            final List<List<IndividualRecord>> ranks = List.of(firstRank, secondRank);
            iteration = iteration(0, best, ranks);
        }
    }

    @Nested
    @DisplayName("given a writer of all candidates")
    class AllCandidates {
        private ModelXmiWriter writer;

        @Test
        public void anotherToolReadsAWrittenModelWithTheMetamodelFilesAlone() throws Exception {
            // given
            final IndividualRecord individual = individual(8);
            final Iteration iteration = iterationWithOneRank(0, individual, individual);

            // when
            writer.add(iteration);

            // then
            final ResourceSetImpl set = new ResourceSetImpl();
            final Map<String, Object> factories = set.getResourceFactoryRegistry()
                                                     .getExtensionToFactoryMap();
            factories.put("ecore", new EcoreResourceFactoryImpl());
            factories.put("xmi", new XMIResourceFactoryImpl());

            final List<String> metamodelFiles = List.of("policy.ecore", "conditions.ecore");
            for(final String name : metamodelFiles) {
                final URI uri = resourceUri("/de/evoal/optimisation/test/models/ecore/" + name);
                final Resource metamodel = set.getResource(uri, true);
                final EPackage ePackage = (EPackage) metamodel.getContents().getFirst();
                final String nsUri = ePackage.getNsURI();
                set.getPackageRegistry().put(nsUri, ePackage);
            }

            final File file = output.resolve("models/policy/0-8.xmi")
                                    .toFile();
            final String path = file.getAbsolutePath();
            final URI fileUri = URI.createFileURI(path);
            final Resource resource = set.getResource(fileUri, true);
            final EObject model = resource.getContents().getFirst();
            final EClass modelClass = model.eClass();
            final String modelClassName = modelClass.getName();
            final Diagnostic diagnostic = Diagnostician.INSTANCE.validate(model);
            final int severity = diagnostic.getSeverity();

            Assertions.assertNotSame(policy, modelClass);
            Assertions.assertEquals("Policy", modelClassName);
            Assertions.assertEquals(Diagnostic.OK, severity);
        }

        @Test
        public void aWrittenModelReadsBackAsTheModelOfTheCandidate() throws Exception {
            // given
            final IndividualRecord individual = individual(7);
            final TypedEObject input = individual.getInput();
            final EObject model = (EObject) input.eGet(feature);
            final Iteration iteration = iterationWithOneRank(0, individual, individual);

            // when
            writer.add(iteration);

            // then
            final EObject written = read("0-7.xmi");
            final boolean equalModels = EcoreUtil.equals(model, written);
            Assertions.assertTrue(equalModels);

            final Object modelOfTheCandidate = input.eGet(feature);
            final EObject container = model.eContainer();
            final Resource resource = model.eResource();
            Assertions.assertSame(model, modelOfTheCandidate, "the candidate keeps its model");
            Assertions.assertNotNull(container, "the model stays in its candidate");
            Assertions.assertNull(resource, "the model is not moved into the resource");

            final Path file = output.resolve("models/policy/0-7.xmi");
            final String text = Files.readString(file);
            final boolean hasSchemaLocation = text.contains("schemaLocation");
            final boolean hasCarriageReturns = text.contains("\r");
            final boolean declaresThePolicyNamespace = text.contains("xmlns:policy=\"http://evoal.de/test/policy\"");
            Assertions.assertFalse(hasSchemaLocation, text);
            Assertions.assertFalse(hasCarriageReturns, "line ends");
            Assertions.assertTrue(declaresThePolicyNamespace, text);
        }

        @BeforeEach
        public void setUp() throws Exception {
            writer = startedWriter("all");
        }
    }

    @Nested
    @DisplayName("given the model folder of an earlier run")
    class EarlierRun {
        private Path old;

        @BeforeEach
        public void setUp() throws Exception {
            final Path folder = output.resolve("models/policy");
            final Path created = Files.createDirectories(folder);
            old = created.resolve("9-9.xmi");
            Files.writeString(old, "old");
        }

        @Test
        public void theFolderOfAnEarlierRunIsDeleted() throws Exception {
            // when
            startedWriter("all");

            // then
            final boolean exists = Files.exists(old);
            Assertions.assertFalse(exists);
        }
    }

    @Nested
    @DisplayName("given search data that is no model of a metamodel file")
    class NoModelOfAMetamodelFile {
        @Test
        public void modelsOfDlTypesAreRejected() throws Exception {
            // given
            final DefinitionModule module =
                    LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/models/policy.dl");
            final ClassDefinition type = module.getTypes()
                                               .getFirst();
            final EClass dlPolicy = new DynamicEClassProvider().toEClass(type);
            final EReference dlFeature = modelFeature("policy", dlPolicy);
            final Space space = spaceWith(dlFeature);
            final ModelXmiWriter writer = writer(space, dlFeature, "all");
            final EObject configuration = EcoreFactory.eINSTANCE.createEObject();

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                                                                             () -> writer.init(configuration));

            // then
            final String message = failure.getMessage();
            final boolean namesTheProblem = message.contains("has no metamodel file");
            Assertions.assertTrue(namesTheProblem, message);
        }

        @Test
        public void modelsThatReferToDataOfTheProblemAreRejected() throws Exception {
            // given: the reference is in a subtype of the abstract root
            final ReferenceTypes types = new ReferenceTypes(ReferenceTypes.Route.ECORE);
            ecoreModels = types.ecoreModels();
            final EClass formula = types.classOf("Formula");
            final EReference formulaFeature = modelFeature("formula", formula);
            final Space space = spaceWith(formulaFeature);
            final ModelXmiWriter writer = writer(space, formulaFeature, "all");
            final EObject configuration = EcoreFactory.eINSTANCE.createEObject();

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                                                                             () -> writer.init(configuration));

            // then
            final String message = failure.getMessage();
            final String expected = "The 'feature' of 'model-xmi' holds models that refer to data of the problem "
                                    + "('Comparison.signal').";
            Assertions.assertTrue(message.startsWith(expected), message);
        }

        @Test
        public void tabularDataIsRejected() throws Exception {
            // given
            final EAttribute weight = EcoreFactory.eINSTANCE.createEAttribute();
            weight.setName("weight");
            final EClassifier doubleType = EcorePackage.eINSTANCE.getEDouble();
            weight.setEType(doubleType);

            final Space space = spaceWith(weight);
            final ModelXmiWriter writer = writer(space, weight, "all");
            final EObject configuration = EcoreFactory.eINSTANCE.createEObject();

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                                                                             () -> writer.init(configuration));

            // then
            final String message = failure.getMessage();
            final boolean namesTheProblem = message.contains("has to be structured search data");
            Assertions.assertTrue(namesTheProblem, message);
        }
    }

    @Nested
    @DisplayName("given an iteration without ranks")
    class IterationWithoutRanks {
        private final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

        @Test
        public void theBestPerIterationWritesNoModel() throws Exception {
            // given
            final ModelXmiWriter writer = startedWriter("best-per-iteration");

            // when
            writer.add(iteration);

            // then
            final List<String> files = writtenFiles();
            final boolean noFiles = files.isEmpty();
            final String fileNames = files.toString();
            Assertions.assertTrue(noFiles, fileNames);
        }
    }
}
