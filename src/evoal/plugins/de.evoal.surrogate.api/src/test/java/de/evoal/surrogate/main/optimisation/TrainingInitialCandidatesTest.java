package de.evoal.surrogate.main.optimisation;

import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.ecore.io.EObjectIOFactory;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.surrogate.api.SurrogateBlackboardEntries;

/**
 * Where the 'training-population' takes its training data from, and what its candidates have.
 */
class TrainingInitialCandidatesTest {
    @Mock
    private Blackboard board;

    @Mock
    private AttributeHelper helper;

    @InjectMocks
    private TrainingInitialCandidates population;

    @Mock
    private RandomService randomService;

    /**
     * The data of the problem has the search variable {@code x:0} and the output {@code y:0}.
     */
    @Spy
    private Space searchSpace = searchSpace();

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        // as EClassProvider creates it for a data description (#355)
        attribute.setUnsettable(true);

        return attribute;
    }

    /**
     * @return The space of the search variable, a part of the data of the problem.
     */
    private static Space searchSpace() {
        final EAttribute variable = attribute("x:0");
        final EAttribute output = attribute("y:0");
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().addAll(List.of(variable, output));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(type);

        return new Space(type).subSpace(List.<EStructuralFeature>of(variable));
    }

    /**
     * @return A 'training-population' configuration without 'training-file'.
     */
    private static EObject withoutTrainingFile() {
        final EAttribute file = EcoreFactory.eINSTANCE.createEAttribute();
        file.setName("training-file");
        file.setEType(EcorePackage.Literals.ESTRING);

        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("training-population");
        type.getEStructuralFeatures().add(file);

        final EPackage pkg = EcoreFactory.eINSTANCE.createEPackage();
        pkg.setName("test");
        pkg.setNsURI("http://www.evoal.de/test/training-population");
        pkg.getEClassifiers().add(type);

        return EcoreUtil.create(type);
    }

    @Test
    void withoutTrainingFileAndRunDataThePopulationIsRejected() {
        final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                  () -> population.init(withoutTrainingFile()));

        Assertions.assertTrue(e.getMessage().contains("-Bsurrogate:training-data-file=<file>"), e.getMessage());
    }

    @Test
    void withoutTrainingFileThePopulationUsesTheRunData() {
        Mockito.when(board.getOrNull(SurrogateBlackboardEntries.SURROGATE_TRAINING_DATA_FILE))
               .thenReturn("training.json");

        Assertions.assertDoesNotThrow(() -> population.init(withoutTrainingFile()));
    }

    @Nested
    @DisplayName("given a file with training data")
    class TrainingFile {
        @TempDir
        private File directory;

        private MockedStatic<EObjectIOFactory> io;

        private EObject configuration;

        @BeforeEach
        void setUp() throws IOException {
            final File file = new File(directory, "training.csv");
            Assertions.assertTrue(file.createNewFile());

            final String filename = file.getPath();
            configuration = withoutTrainingFile();
            final EStructuralFeature trainingFile = configuration.eClass().getEStructuralFeature("training-file");
            configuration.eSet(trainingFile, filename);
            Mockito.when(helper.lookup(configuration, "training-file")).thenReturn(filename);
            Mockito.when(board.getOrNull(SurrogateBlackboardEntries.SURROGATE_TRAINING_DATA_FILE)).thenReturn(filename);
            Mockito.when(randomService.random(Mockito.anyString())).thenReturn(new Random(42));

            io = Mockito.mockStatic(EObjectIOFactory.class);
        }

        @AfterEach
        void tearDown() {
            io.close();
        }

        /**
         * Gives the file rows with the values of their columns. A row can lack a column of the file.
         */
        private void useRows(final List<Map<String, Double>> rows) {
            io.when(() -> EObjectIOFactory.reader(Mockito.any(), Mockito.any()))
              .thenAnswer(invocation -> new RowReader(rows, invocation.getArgument(1)));
        }

        /**
         * @return The different values of the search variable in many candidates.
         */
        private Set<Object> drawnValues() {
            final EStructuralFeature variable = searchSpace.find("x:0").orElseThrow();

            return population.create()
                             .limit(100)
                             .map(candidate -> candidate.eGet(variable))
                             .collect(Collectors.toSet());
        }

        @Test
        void aCandidateHasNoOutput() throws Exception {
            // given
            useRows(List.of(Map.of("x:0", 1.0, "y:0", 5.0)));

            // when
            population.init(configuration);
            final TypedEObject candidate = population.create()
                                                     .findFirst()
                                                     .orElseThrow();

            // then
            final EStructuralFeature output = candidate.eClass().getEStructuralFeature("y:0");
            Assertions.assertEquals(searchSpace, candidate.eSpace());
            Assertions.assertFalse(candidate.eIsSet(output));
        }

        @Test
        void aCandidateOfTheRunDataHasNoOutput() throws Exception {
            // given
            useRows(List.of(Map.of("x:0", 1.0, "y:0", 5.0)));

            // when
            population.init(withoutTrainingFile());
            final TypedEObject candidate = population.create()
                                                     .findFirst()
                                                     .orElseThrow();

            // then
            Assertions.assertEquals(searchSpace, candidate.eSpace());
        }

        @Test
        void aFileWithoutOutputsGivesCandidates() throws Exception {
            // given
            useRows(List.of(Map.of("x:0", 1.0), Map.of("x:0", 2.0)));

            // when
            population.init(configuration);

            // then
            Assertions.assertEquals(Set.of(1.0, 2.0), drawnValues());
        }

        @Test
        void aRowWithoutAnOutputCounts() throws Exception {
            // given
            useRows(List.of(Map.of("x:0", 1.0, "y:0", 5.0), Map.of("x:0", 2.0)));

            // when
            population.init(configuration);

            // then
            Assertions.assertEquals(Set.of(1.0, 2.0), drawnValues());
        }

        @Test
        void aRowWithoutTheSearchVariableIsLeftOut() throws Exception {
            // given
            useRows(List.of(Map.of("x:0", 1.0, "y:0", 5.0), Map.of("y:0", 6.0)));

            // when
            population.init(configuration);

            // then
            Assertions.assertEquals(Set.of(1.0), drawnValues());
        }

        @Test
        void aMissingFileIsNamed() throws Exception {
            // given
            final String missing = new File(directory, "missing.csv").getPath();
            Mockito.when(helper.lookup(configuration, "training-file")).thenReturn(missing);
            population.init(configuration);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> population.create());

            // then
            Assertions.assertEquals("The data file '" + missing + "' does not exist.", e.getMessage());
        }
    }

    /**
     * Reads rows in the place of a data file. As the readers of EvoAl, it ignores columns that the
     *   space does not have and leaves a feature without a value unset.
     */
    private static final class RowReader implements EObjectReader {
        private final Iterator<Map<String, Double>> rows;

        private final Space space;

        private RowReader(final List<Map<String, Double>> rows, final Space space) {
            this.rows = rows.iterator();
            this.space = space;
        }

        @Override
        public void close() {
            // nothing is open
        }

        @Override
        public boolean hasNext() {
            return rows.hasNext();
        }

        @Override
        public EObjectReader init(final File file, final Space specification) {
            return this;
        }

        @Override
        public TypedEObject next() {
            final Map<String, Double> row = rows.next();
            final TypedEObject result = space.newEObject();
            space.stream()
                 .filter(feature -> row.containsKey(feature.getName()))
                 .forEach(feature -> result.eSet(feature, row.get(feature.getName())));

            return result;
        }
    }
}
