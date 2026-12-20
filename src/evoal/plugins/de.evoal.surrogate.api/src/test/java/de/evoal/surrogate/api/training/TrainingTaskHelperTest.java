package de.evoal.surrogate.api.training;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.ecore.io.EObjectIOFactory;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.v202704.mll.MllFactory;
import de.evoal.languages.v202704.mll.TaskDescription;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * Which data {@link TrainingTaskHelper} loads for the loaders and for the goodness of fit on
 *   the training data (#325), and which rows it leaves out (#356).
 */
public class TrainingTaskHelperTest {
    @TempDir
    private File directory;

    private final TrainingTaskHelper helper = new TrainingTaskHelper();

    private InterpreterState context;

    private EAttribute x;

    private EAttribute y;

    private MockedStatic<EObjectIOFactory> io;

    private static EAttribute attribute(final EClass type, final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        // as EClassProvider creates it for a data description (#355)
        attribute.setUnsettable(true);
        type.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    private File file(final String name) throws IOException {
        final File file = new File(directory, name);
        Assertions.assertTrue(file.createNewFile());

        return file;
    }

    @BeforeEach
    void setUp() {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(type);
        x = attribute(type, "x:0");
        y = attribute(type, "y:0");

        context = new InterpreterState();
        context.setSpace(new Space(type));

        final TaskDescription task = MllFactory.eINSTANCE.createTaskDescription();
        task.setName("learning-task");
        task.getLearningData().add(new File(directory, "task.json").getPath());
        context.put(task, task);

        io = Mockito.mockStatic(EObjectIOFactory.class);
        io.when(() -> EObjectIOFactory.reader(Mockito.any(), Mockito.any()))
          .thenAnswer(invocation -> Mockito.mock(EObjectReader.class));
    }

    @AfterEach
    void tearDown() {
        io.close();
    }

    private void verifyRead(final File file, final List<EStructuralFeature> features, final int times) {
        io.verify(() -> EObjectIOFactory.reader(Mockito.eq(file),
                                                Mockito.argThat(space -> List.copyOf(space).equals(features))),
                  Mockito.times(times));
    }

    /**
     * Gives the helper the features of the learning task, which the space of the state has.
     */
    private void useFeaturesOfTask(final EStructuralFeature... features) throws ReflectiveOperationException {
        final Space space = context.getSpace()
                                   .subSpace(List.of(features));
        final EAnnotationHelper provider = Mockito.mock(EAnnotationHelper.class);
        Mockito.when(provider.subSpaceOf(Mockito.any(), Mockito.any()))
               .thenReturn(space);
        final Field field = TrainingTaskHelper.class.getDeclaredField("provider");
        field.setAccessible(true);
        field.set(helper, provider);
    }

    @Test
    public void withoutALoaderTheFilesAndFeaturesOfTheTaskAreRead() throws Exception {
        // given
        final File task = file("task.json");
        useFeaturesOfTask(x, y);

        // when
        helper.loadInputStreams(context, List.of())
              .count();

        // then
        verifyRead(task, List.of(x, y), 1);
    }

    @Test
    public void withoutALoaderStructuredDataOfTheTaskIsRejected() throws Exception {
        // given
        file("task.json");
        final EReference model = EcoreFactory.eINSTANCE.createEReference();
        model.setName("f");
        context.getSpace()
               .getEClass()
               .getEStructuralFeatures()
               .add(model);
        useFeaturesOfTask(x, model);

        // when
        final IllegalStateException e =
                Assertions.assertThrows(IllegalStateException.class,
                                        () -> helper.loadInputStreams(context, List.of()));

        // then
        Assertions.assertEquals("'resample' cannot read the structured data [f], since a data file cannot hold models. "
                                + "Remove it from the input and output features.", e.getMessage());
        io.verifyNoInteractions();
    }

    @Test
    public void theTrainingDataLoaderReadsItsFilesWithItsFeatures() throws IOException {
        // given
        final File stated = file("stated.json");

        // when
        helper.loadTrainingData(context, List.of(stated.getPath()), List.of(x, y)).count();

        // then
        verifyRead(stated, List.of(x, y), 1);
    }

    @Test
    public void theTestDataLoaderReadsItsFilesWithItsFeatures() throws IOException {
        // given
        final File stated = file("test.json");

        // when
        helper.loadTestData(context, List.of(stated.getPath()), List.of(x, y)).count();

        // then
        verifyRead(stated, List.of(x, y), 1);
    }

    @Test
    public void aRowWithoutAValueForAFeatureIsLeftOut() throws Exception {
        // given: (0, 1), (2, no value), (no value for x, 3)
        final File stated = file("stated.json");
        final TypedEObject zero = row(0.0, 1.0);
        final TypedEObject noOutput = row(2.0, null);
        final TypedEObject noInput = row(null, 3.0);

        final EObjectReader reader = Mockito.mock(EObjectReader.class);
        Mockito.when(reader.hasNext()).thenReturn(true, true, true, false);
        Mockito.when(reader.next()).thenReturn(zero, noOutput, noInput);
        io.when(() -> EObjectIOFactory.reader(Mockito.eq(stated), Mockito.any())).thenReturn(reader);

        // when
        final List<TypedEObject> rows = helper.loadTrainingData(context, List.of(stated.getPath()),
                                                                List.of(x, y)).toList();

        // then: the row with a 0 is kept (#355, #356)
        Assertions.assertEquals(List.of(zero), rows);
    }

    private TypedEObject row(final Double xValue, final Double yValue) {
        final TypedEObject row = context.getSpace().newEObject();
        if(xValue != null) row.eSet(x, xValue);
        if(yValue != null) row.eSet(y, yValue);

        return row;
    }

    @Test
    public void aMissingFileIsNotSkipped() throws IOException {
        // given
        final File stated = file("stated.json");
        final File missing = new File(directory, "missing.json");
        final List<String> files = List.of(stated.getPath(), missing.getPath());

        // when
        final IllegalArgumentException e =
                Assertions.assertThrows(IllegalArgumentException.class,
                                        () -> helper.loadTrainingData(context, files, List.of(x, y)));

        // then
        Assertions.assertEquals("The data file '" + missing + "' does not exist.", e.getMessage());
    }

    @Test
    public void aFolderIsNotSkipped() {
        // given
        final List<String> files = List.of(directory.getPath());

        // when
        final IllegalArgumentException e =
                Assertions.assertThrows(IllegalArgumentException.class,
                                        () -> helper.loadTestData(context, files, List.of(x, y)));

        // then
        Assertions.assertEquals("The data file '" + directory + "' is a directory.", e.getMessage());
    }

    @Test
    public void theTestDataLoaderNeedsFiles() {
        // when / then
        Assertions.assertThrows(IllegalStateException.class,
                                () -> helper.loadTestData(context, List.of(), List.of(x, y)));
    }
}
