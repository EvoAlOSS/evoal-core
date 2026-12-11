package de.evoal.core.api.ecore.models;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.slf4j.LoggerFactory;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.StructuredDataDescription;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

public class EcoreModelsTest {
    /**
     * A branch in its own file that extends the node of {@code nodes.ecore}.
     */
    private static final String BRANCH = metamodel("branch", "http://evoal.de/test/branch", """
              <eClassifiers xsi:type="ecore:EClass" name="Branch" eSuperTypes="nodes.ecore#//Node">
                <eStructuralFeatures xsi:type="ecore:EReference" name="children" lowerBound="1" upperBound="3"
                    eType="ecore:EClass nodes.ecore#//Node" containment="true"/>
              </eClassifiers>
            """);

    private static final List<EPackage> NO_GENERATED_PACKAGES = List.of();

    /**
     * A tree of nodes: an abstract node, a leaf in this file and a branch in {@code branch.ecore}.
     */
    private static final String NODES = metamodel("nodes", "http://evoal.de/test/nodes", """
              <eClassifiers xsi:type="ecore:EClass" name="Node" abstract="true"/>
              <eClassifiers xsi:type="ecore:EClass" name="Leaf" eSuperTypes="#//Node">
                <eStructuralFeatures xsi:type="ecore:EAttribute" name="weight" lowerBound="1" eType="#//Weight"/>
              </eClassifiers>
              <eClassifiers xsi:type="ecore:EDataType" name="Weight" instanceClassName="double">
                <eAnnotations source="http:///org/eclipse/emf/ecore/util/ExtendedMetaData">
                  <details key="minExclusive" value="0.0"/>
                  <details key="maxInclusive" value="1.0"/>
                </eAnnotations>
              </eClassifiers>
              <eSubpackages name="extra" nsURI="http://evoal.de/test/nodes/extra" nsPrefix="extra">
                <eClassifiers xsi:type="ecore:EClass" name="Marker" eSuperTypes="#//Node"/>
              </eSubpackages>
            """);

    @TempDir
    private Path folder;

    /**
     * @return The URI of a data description in the folder of the test, which the files are relative to.
     */
    private URI base() {
        final Path file = folder.resolve("search.ddl");
        final String path = file.toString();

        return URI.createFileURI(path);
    }

    /**
     * @param models The models that load the files.
     * @param root The root class, e.g. {@code nodes.ecore#//Leaf}.
     * @param files The metamodel files.
     * @return The failure of loading the root class.
     */
    private IllegalStateException failureOf(final EcoreModels models, final String root, final String... files) {
        return Assertions.assertThrows(IllegalStateException.class, () -> load(models, root, files));
    }

    /**
     * @param models The models that load the files.
     * @param root The root class, e.g. {@code nodes.ecore#//Leaf}.
     * @param files The metamodel files.
     * @return The root class, loaded relative to {@link #base()}.
     */
    private EClass load(final EcoreModels models, final String root, final String... files) {
        final List<String> names = List.of(files);
        final URI base = base();

        return models.classOf(names, root, base, "the test");
    }

    /**
     * @param name The name and the namespace prefix of the package.
     * @param nsURI The namespace URI of the package.
     * @param classifiers The classifiers of the package (XMI text).
     * @return A metamodel with the given namespace URI and classifiers (XMI text).
     */
    private static String metamodel(final String name, final String nsURI, final String classifiers) {
        return """
               <?xml version="1.0" encoding="UTF-8"?>
               <ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                   xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="%s" nsURI="%s" nsPrefix="%s">
               %s
               </ecore:EPackage>
               """.formatted(name, nsURI, name, classifiers);
    }

    /**
     * Writes a file into the folder of the test.
     *
     * @param name The name of the file, relative to the folder.
     * @param text The text of the file.
     * @return The file.
     */
    private Path write(final String name, final String text) throws IOException {
        final Path file = folder.resolve(name);
        final Path parent = file.getParent();
        Files.createDirectories(parent);
        Files.writeString(file, text);

        return file;
    }

    @Nested
    @DisplayName("given a branch metamodel that extends the nodes metamodel")
    class NodesAndBranch {
        private final EcoreModels models = new EcoreModels(NO_GENERATED_PACKAGES);

        @Test
        public void aFileNamedTwiceIsLoadedOnce() {
            // when
            final EClass branch = load(models, "branch.ecore#//Branch", "nodes.ecore", "branch.ecore");
            final EClass leaf = load(models, "nodes.ecore#//Leaf", "nodes.ecore");

            // then
            final EPackage nodesOfTheBranch = branch.getESuperTypes()
                                                    .getFirst()
                                                    .getEPackage();
            final EPackage nodesOfTheLeaf = leaf.getEPackage();
            Assertions.assertSame(nodesOfTheBranch, nodesOfTheLeaf);
        }

        @Test
        public void aReferenceToAFileThatIsNotListedIsReported() {
            // when
            final IllegalStateException failure = failureOf(models, "branch.ecore#//Branch", "branch.ecore");

            // then
            final String message = failure.getMessage();
            final boolean namesTheFile = message.contains("nodes.ecore, which is not in 'files'");
            Assertions.assertTrue(namesTheFile, message);
        }

        @Test
        public void classesOfSeveralFilesAreLoadedTogether() {
            // when
            final EClass branch = load(models, "branch.ecore#//Branch", "nodes.ecore", "branch.ecore");

            // then
            final String name = branch.getName();
            final EReference children = (EReference) branch.getEStructuralFeature("children");
            final EClass node = children.getEReferenceType();
            final EClass superType = branch.getESuperTypes()
                                           .getFirst();
            final List<String> subclasses = models.concreteSubclassesOf(node)
                                                  .stream()
                                                  .map(EcoreModels::typeNameOf)
                                                  .toList();
            final List<String> expected = List.of("http://evoal.de/test/branch#//Branch",
                                                  "http://evoal.de/test/nodes#//Leaf",
                                                  "http://evoal.de/test/nodes#//extra/Marker");
            Assertions.assertEquals("Branch", name);
            Assertions.assertSame(node, superType);
            Assertions.assertEquals(expected, subclasses);
        }

        @BeforeEach
        public void writeMetamodels() throws IOException {
            write("nodes.ecore", NODES);
            write("branch.ecore", BRANCH);
        }
    }

    @Nested
    @DisplayName("given the nodes metamodel")
    class Nodes {
        private final EcoreModels models = new EcoreModels(NO_GENERATED_PACKAGES);

        @Test
        public void aRootOfAnotherFileOrNoClassIsReported() {
            // when
            final IllegalStateException otherFile = failureOf(models, "tree.ecore#//Leaf", "nodes.ecore");
            final IllegalStateException noClass = failureOf(models, "nodes.ecore#//Weight", "nodes.ecore");
            final IllegalStateException noHash = failureOf(models, "nodes.ecore", "nodes.ecore");

            // then
            final String otherFileMessage = otherFile.getMessage();
            final String noClassMessage = noClass.getMessage();
            final String noHashMessage = noHash.getMessage();
            final boolean namesTheOtherFile = otherFileMessage.contains("names the file 'tree.ecore', which is not in "
                                                                        + "'files'");
            final boolean namesNoClass = noClassMessage.contains("is no class of");
            final boolean namesNoHash = noHashMessage.contains("has no '#'");
            Assertions.assertTrue(namesTheOtherFile, otherFileMessage);
            Assertions.assertTrue(namesNoClass, noClassMessage);
            Assertions.assertTrue(namesNoHash, noHashMessage);
        }

        @Test
        public void boundariesComeFromTheFacets() {
            // given
            final EClass leaf = load(models, "nodes.ecore#//Leaf", "nodes.ecore");
            final EAttribute weight = (EAttribute) leaf.getEStructuralFeature("weight");

            // when
            final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries().get(weight);

            // then
            final FeatureBoundaries.Boundaries expected = new FeatureBoundaries.Boundaries(0.0, false, 1.0, true);
            Assertions.assertEquals(expected, boundaries);
        }

        @BeforeEach
        public void writeMetamodel() throws IOException {
            write("nodes.ecore", NODES);
        }
    }

    @Nested
    @DisplayName("given missing or broken metamodel files")
    class BrokenFiles {
        private final EcoreModels models = new EcoreModels(NO_GENERATED_PACKAGES);

        @Test
        public void aMissingFileIsReportedWithBothPlaces() {
            // when
            final IllegalStateException failure = failureOf(models, "missing.ecore#//X", "missing.ecore");

            // then
            final String message = failure.getMessage();
            final boolean namesTheFile = message.startsWith("The test cannot be loaded: the file 'missing.ecore' is "
                                                            + "found neither at ");
            final boolean namesTheSecondPlace = message.contains(" nor at ");
            Assertions.assertTrue(namesTheFile, message);
            Assertions.assertTrue(namesTheSecondPlace, message);
        }

        @Test
        public void aPackageWithoutNamespaceIsReported() throws IOException {
            // given
            final String withoutNamespace = NODES.replace(" nsURI=\"http://evoal.de/test/nodes\"", "");
            write("nodes.ecore", withoutNamespace);

            // when
            final IllegalStateException failure = failureOf(models, "nodes.ecore#//Leaf", "nodes.ecore");

            // then
            final String message = failure.getMessage();
            final boolean namesTheProblem = message.contains("has no namespace URI");
            Assertions.assertTrue(namesTheProblem, message);
        }

        @Test
        public void aReferenceThatDoesNotResolveIsReported() throws IOException {
            // given
            final String unresolved = BRANCH.replace("nodes.ecore#//Node\"", "nodes.ecore#//Tree\"");
            write("nodes.ecore", NODES);
            write("branch.ecore", unresolved);

            // when
            final IllegalStateException failure = failureOf(models, "branch.ecore#//Branch", "nodes.ecore",
                                                            "branch.ecore");

            // then
            final String message = failure.getMessage();
            final boolean namesTheReference = message.contains("nodes.ecore#//Tree does not resolve");
            Assertions.assertTrue(namesTheReference, message);
        }
    }

    @Nested
    @DisplayName("given a metamodel file that is not beside the data description")
    class FileInAnotherFolder {
        @Test
        public void theFileIsSearchedInTheWorkingDirectory() throws IOException {
            // given
            final Path file = write("models/nodes.ecore", NODES);
            final Path workingDirectory = Path.of("").toAbsolutePath();
            final Path relative = workingDirectory.relativize(file);
            final String name = relative.toString();
            final Path description = folder.resolve("configuration/search.ddl");
            final String descriptionPath = description.toString();
            final URI elsewhere = URI.createFileURI(descriptionPath);
            final List<String> files = List.of(name);
            final EcoreModels models = new EcoreModels(NO_GENERATED_PACKAGES);

            // when
            final EClass leaf = models.classOf(files, name + "#//Leaf", elsewhere, "the test");

            // then
            final String leafName = leaf.getName();
            Assertions.assertEquals("Leaf", leafName);
        }
    }

    @Nested
    @DisplayName("given a generated package with the namespace of the nodes metamodel")
    class GeneratedPackage {
        @Test
        public void aFileThatDiffersFromItIsReported() {
            // given
            final EPackage generated = generated(false);
            final List<EPackage> packages = List.of(generated);
            final EcoreModels models = new EcoreModels(packages);

            // when
            final IllegalStateException failure = failureOf(models, "nodes.ecore#//Leaf", "nodes.ecore");

            // then
            final String message = failure.getMessage();
            final boolean namesTheDifference = message.contains("differs from the generated package "
                                                                + "http://evoal.de/test/nodes: 'Leaf.weight' is "
                                                                + "missing");
            Assertions.assertTrue(namesTheDifference, message);
        }

        @Test
        public void aFileWithItsNamespaceLeadsToItsClasses() throws IOException {
            // given
            write("branch.ecore", BRANCH);
            final EPackage generated = generated(true);
            final List<EPackage> packages = List.of(generated);
            final EcoreModels models = new EcoreModels(packages);

            // when
            final EClass branch = load(models, "branch.ecore#//Branch", "nodes.ecore", "branch.ecore");

            // then
            final EClass node = (EClass) generated.getEClassifier("Node");
            final EClassifier leaf = generated.getEClassifier("Leaf");
            final EClass superType = branch.getESuperTypes()
                                           .getFirst();
            final EReference children = (EReference) branch.getEStructuralFeature("children");
            final EClass childType = children.getEReferenceType();
            final List<EClass> subclasses = models.concreteSubclassesOf(node);
            final boolean leafIsASubclass = subclasses.contains(leaf);
            Assertions.assertSame(node, superType);
            Assertions.assertSame(node, childType);
            Assertions.assertTrue(leafIsASubclass);
        }

        /**
         * @param withWeight Whether the leaf has the attribute {@code weight} of the file.
         * @return A package as a plugin's generated code gives it: the classes of {@code nodes.ecore}
         *   and a resource with the namespace URI.
         */
        private EPackage generated(final boolean withWeight) {
            final EcoreFactory factory = EcoreFactory.eINSTANCE;
            final EPackage ePackage = factory.createEPackage();
            ePackage.setName("nodes");
            ePackage.setNsURI("http://evoal.de/test/nodes");
            ePackage.setNsPrefix("nodes");

            final EClass node = factory.createEClass();
            node.setName("Node");
            node.setAbstract(true);

            final EDataType weightType = factory.createEDataType();
            weightType.setName("Weight");
            weightType.setInstanceClassName("double");

            final EClass leaf = factory.createEClass();
            leaf.setName("Leaf");
            leaf.getESuperTypes().add(node);
            if(withWeight) {
                final EAttribute weight = factory.createEAttribute();
                weight.setName("weight");
                weight.setLowerBound(1);
                weight.setEType(weightType);
                leaf.getEStructuralFeatures().add(weight);
            }

            final EPackage extra = factory.createEPackage();
            extra.setName("extra");
            extra.setNsURI("http://evoal.de/test/nodes/extra");
            extra.setNsPrefix("extra");
            final EClass marker = factory.createEClass();
            marker.setName("Marker");
            marker.getESuperTypes().add(node);
            extra.getEClassifiers().add(marker);

            final List<EClassifier> classifiers = List.of(node, leaf, weightType);
            ePackage.getEClassifiers().addAll(classifiers);
            ePackage.getESubpackages().add(extra);

            final String nsURI = ePackage.getNsURI();
            final URI uri = URI.createURI(nsURI);
            final Resource resource = new XMIResourceImpl(uri);
            resource.getContents().add(ePackage);

            return ePackage;
        }

        @BeforeEach
        public void writeMetamodel() throws IOException {
            write("nodes.ecore", NODES);
        }
    }

    @Nested
    @DisplayName("given a data description of an 'ecore-model' instance")
    class EcoreModelData {
        @Test
        public void dataWithoutTheAnnotationKeepsItsDlType() throws IOException {
            // given
            final StructuredDataDescription tree = parse("""
                    import "definitions" from 'de.evoal.core.ecore';

                    module search {
                        data:
                            data 'tree' of instance 'ecore-model';
                    }
                    """);

            // when
            final boolean hasEcoreType = EcoreModels.hasEcoreType(tree);

            // then
            Assertions.assertFalse(hasEcoreType);
        }

        @Test
        public void dataWithTheAnnotationIsAContainmentOfTheNamedClass() throws IOException {
            // given
            write("nodes.ecore", NODES);
            write("branch.ecore", BRANCH);
            final StructuredDataDescription tree = parse("""
                    import "definitions" from 'de.evoal.core.ecore';

                    module search {
                        data:
                            @EcoreType { files := [ "nodes.ecore", "branch.ecore" ]; root := "branch.ecore#//Branch"; }
                            data 'tree' of instance 'ecore-model';
                    }
                    """);
            final EcoreModels models = new EcoreModels(NO_GENERATED_PACKAGES);
            final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();
            final EClassProvider provider = new EClassProvider(dynamicClasses, models);
            final List<DataDescription> descriptions = List.of(tree);

            // when
            final EClass space = provider.eClassForConfigurationData(descriptions);

            // then
            final boolean hasEcoreType = EcoreModels.hasEcoreType(tree);
            final EReference feature = (EReference) space.getEStructuralFeature("tree");
            final EClass type = feature.getEReferenceType();
            final String typeName = EcoreModels.typeNameOf(type);
            final boolean containment = feature.isContainment();
            Assertions.assertTrue(hasEcoreType);
            Assertions.assertTrue(containment);
            Assertions.assertEquals("http://evoal.de/test/branch#//Branch", typeName);
        }

        /**
         * @param ddl The text of the data description.
         * @return The first data of the description, loaded from a file in the folder of the test.
         */
        private StructuredDataDescription parse(final String ddl) throws IOException {
            final Path file = write("search.ddl", ddl);
            final DataDescriptionModule module = LanguageHelper.loadFromFile(file);

            return (StructuredDataDescription) module.getDescriptions().getFirst();
        }
    }

    @Nested
    @DisplayName("given a metamodel with an annotation on a feature")
    class AnnotatedFeature {
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private Level levelBefore;

        private final Logger logger = (Logger) LoggerFactory.getLogger(EcoreModels.class);

        private final EcoreModels models = new EcoreModels(NO_GENERATED_PACKAGES);

        @ParameterizedTest
        @ValueSource(strings = {"https://evoal.de/v202704/models/core/boundaries",
                                "https://evoal.de/v202704/models/core/configured-by",
                                "https://evoal.de/v202704/models/core/scale",
                                "https://evoal.de/v202704/models/dynamic",
                                "https://evoal.de/v202704/models/optimisation/attribute-name",
                                "https://evoal.de/v202610/models/core/scale",
                                "http://www.eclipse.org/emf/2002/GenModel"})
        public void aKnownOrForeignSourceIsNotReported(final String source) throws IOException {
            // given
            final String item = annotatedClass(source);
            writeItems(item);

            // when
            load(models, "items.ecore#//Item", "items.ecore");

            // then
            final List<String> warnings = warnings();
            final List<String> none = List.of();
            Assertions.assertEquals(none, warnings);
        }

        /**
         * @param source The source of the annotation.
         * @return A class with an attribute that carries the annotation (XMI text).
         */
        private String annotatedClass(final String source) {
            return """
                   <eClassifiers xsi:type="ecore:EClass" name="Item">
                     <eStructuralFeatures xsi:type="ecore:EAttribute" name="size" lowerBound="1"
                         eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt">
                       <eAnnotations source="%s">
                         <details key="lower" value="1"/>
                         <details key="lowerInclusive" value="true"/>
                       </eAnnotations>
                     </eStructuralFeatures>
                   </eClassifiers>
                   """.formatted(source);
        }

        @Test
        public void anUnknownSourceInASubpackageIsReported() throws IOException {
            // given
            final String source = "https://evoal.de/v202704/models/core/scales";
            final String item = annotatedClass(source);
            final String classifiers = """
                       <eClassifiers xsi:type="ecore:EClass" name="Box"/>
                       <eSubpackages name="extra" nsURI="http://evoal.de/test/items/extra" nsPrefix="extra">
                       %s
                       </eSubpackages>
                       """.formatted(item);
            writeItems(classifiers);

            // when
            load(models, "items.ecore#//Box", "items.ecore");

            // then
            final List<String> warnings = warnings();
            final String warning = warningAbout(source, "http://evoal.de/test/items#//extra/Item.size");
            final List<String> expected = List.of(warning);
            Assertions.assertEquals(expected, warnings);
        }

        @ParameterizedTest
        @ValueSource(strings = {"https://evoal.de/v202704/models/core/scales",
                                "https://evoal.de/v202704/models/core/DL-Mapping",
                                "https://evoal.de/v202710/models/core/scale",
                                "https://evoal.de/models/core/scale"})
        public void anUnknownSourceIsReportedOnce(final String source) throws IOException {
            // given
            final String item = annotatedClass(source);
            writeItems(item);

            // when
            load(models, "items.ecore#//Item", "items.ecore");
            load(models, "items.ecore#//Item", "items.ecore");

            // then
            final List<String> warnings = warnings();
            final String warning = warningAbout(source, "http://evoal.de/test/items#//Item.size");
            final List<String> expected = List.of(warning);
            Assertions.assertEquals(expected, warnings);
        }

        @Test
        public void anUnknownSourceOfAGeneratedPackageIsReported() throws IOException {
            // given
            final String source = "https://evoal.de/v202704/models/core/scales";
            final String item = annotatedClass(source);
            writeItems(item);
            final EClass itemClass = load(models, "items.ecore#//Item", "items.ecore");
            final EPackage generated = itemClass.getEPackage();
            final List<EPackage> packages = List.of(generated);
            final EcoreModels modelsWithGeneratedPackage = new EcoreModels(packages);
            appender.list.clear();

            // when
            load(modelsWithGeneratedPackage, "items.ecore#//Item", "items.ecore");

            // then
            final List<String> warnings = warnings();
            final String warning = warningAbout(source, "http://evoal.de/test/items#//Item.size");
            final List<String> expected = List.of(warning);
            Assertions.assertEquals(expected, warnings);
        }

        @ParameterizedTest
        @ValueSource(strings = {"v202704", "v202610"})
        public void boundariesOfTheFileWinOverTheFacets(final String version) throws IOException {
            // given
            final String annotated = annotatedClass("https://evoal.de/" + version + "/models/core/boundaries");
            final String withFacets = annotated.replace("ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt",
                                                        "#//Size");
            final String classifiers = withFacets + """
                       <eClassifiers xsi:type="ecore:EDataType" name="Size" instanceClassName="int">
                         <eAnnotations source="http:///org/eclipse/emf/ecore/util/ExtendedMetaData">
                           <details key="minInclusive" value="-5"/>
                         </eAnnotations>
                       </eClassifiers>
                       """;
            writeItems(classifiers);

            // when
            final EClass item = load(models, "items.ecore#//Item", "items.ecore");

            // then
            final EAttribute size = (EAttribute) item.getEStructuralFeature("size");
            final List<EAnnotation> annotations = size.getEAnnotations();
            final int numberOfAnnotations = annotations.size();
            final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries().get(size);
            final FeatureBoundaries.Boundaries expected = new FeatureBoundaries.Boundaries(1, true, Integer.MAX_VALUE,
                                                                                           true);
            Assertions.assertEquals(1, numberOfAnnotations);
            Assertions.assertEquals(expected, boundaries);
        }

        @BeforeEach
        public void recordWarnings() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.WARN);
            appender.start();
            logger.addAppender(appender);
        }

        @AfterEach
        public void stopRecording() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }

        private String warningAbout(final String source, final String feature) {
            return "The annotation '" + source + "' of '" + feature + "' has no effect, because its source is "
                   + "unknown. Known sources are [https://evoal.de/v202704/models/core/boundaries, "
                   + "https://evoal.de/v202704/models/core/scale, "
                   + "https://evoal.de/v202704/models/core/configured-by, https://evoal.de/v202704/models/dynamic, "
                   + "https://evoal.de/v202704/models/optimisation/attribute-name].";
        }

        private List<String> warnings() {
            return appender.list.stream()
                                .map(ILoggingEvent::getFormattedMessage)
                                .toList();
        }

        private void writeItems(final String classifiers) throws IOException {
            final String metamodel = metamodel("items", "http://evoal.de/test/items", classifiers);
            write("items.ecore", metamodel);
        }
    }

    @Nested
    @DisplayName("given a class of a package without namespace")
    class ClassWithoutNamespace {
        @Test
        public void itKeepsItsDlName() {
            // given
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName("Entry");
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.setName("model");
            ePackage.getEClassifiers().add(eClass);

            // when
            final String typeName = EcoreModels.typeNameOf(eClass);

            // then
            final String dlType = DynamicEClassProvider.dlTypeOf(eClass);
            Assertions.assertEquals(dlType, typeName);
        }
    }
}
