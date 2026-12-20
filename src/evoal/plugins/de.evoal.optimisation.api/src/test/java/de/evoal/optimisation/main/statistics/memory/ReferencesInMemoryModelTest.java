package de.evoal.optimisation.main.statistics.memory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

import de.evoal.optimisation.ReferenceTypes;
import de.evoal.optimisation.ReferenceTypes.Route;
import de.evoal.optimisation.api.statistics.memory.ModelTreeReader;
import de.evoal.optimisation.api.statistics.memory.ReferencedData;

/**
 * Models that refer to data of the problem in the memory model: {@link ModelTrees} writes the name of the
 *   data, {@link ModelTreeReader} finds the data again among the imported DDL modules
 *   ({@link ReferencedData}), and the template of {@code 'text-template'} sees the name.
 */
public class ReferencesInMemoryModelTest {
    private static final JsonMapper JSON = JsonMapper.builder()
                                                     .build();

    private final DataDescriptionModule others = load("other-signals.ddl");

    private final DataDescriptionModule signals = load("signals.ddl");

    private static DataDescriptionModule load(final String name) {
        return LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/references/" + name);
    }

    private static JsonNode treeOf(final EObject model) {
        final String written = ModelTrees.toModel(model)
                                         .toString();

        return JSON.readTree(written);
    }

    @Nested
    @DisplayName("given a comparison of the speed")
    class ComparisonOfTheSpeed {
        @ParameterizedTest
        @EnumSource
        public void theMemoryModelHasTheNameOfTheData(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);
            final EObject comparison = types.create("Comparison", "signal", speed, "threshold", 2.5);

            // when
            final JsonNode tree = treeOf(comparison);

            // then
            final JsonNode signal = tree.get("values")
                                        .get("signal");
            Assertions.assertEquals("speed", signal.stringValue());
        }

        @ParameterizedTest
        @EnumSource
        public void theReaderFindsTheDataOfTheImportedModule(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ReferencedData referenced = new ReferencedData(List.of(signals), new EClassProvider());
            final EStructuralFeature speed = referenced.featureOf("speed");
            final EObject comparison = types.create("Comparison", "signal", speed, "threshold", 2.5);
            final EObject model = types.create("Not", "inner", comparison);
            final ModelTreeReader reader = new ModelTreeReader(types.typeSource(), referenced);

            // when
            final JsonNode tree = treeOf(model);
            final EClass formula = types.classOf("Formula");
            final EObject read = reader.read(tree, formula, "f");

            // then
            Assertions.assertTrue(EcoreUtil.equals(model, read));
            final EObject inner = (EObject) ReferenceTypes.get(read, "inner");
            Assertions.assertSame(speed, ReferenceTypes.get(inner, "signal"));
        }

        @ParameterizedTest
        @EnumSource
        public void aReferenceWithoutValueStaysWithoutValue(final Route route) {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final ReferencedData referenced = new ReferencedData(List.of(signals), new EClassProvider());
            final EObject choice = types.create("Choice");
            final ModelTreeReader reader = new ModelTreeReader(types.typeSource(), referenced);

            // when
            final JsonNode tree = treeOf(choice);
            final EClass type = types.classOf("Choice");
            final EObject read = reader.read(tree, type, "f");

            // then
            final EStructuralFeature signal = types.featureOf("Choice", "signal");
            Assertions.assertFalse(read.eIsSet(signal));
        }

        @ParameterizedTest
        @EnumSource
        public void theTemplateSeesTheNameOfTheData(final Route route, @TempDir final Path folder) throws Exception {
            // given
            final ReferenceTypes types = new ReferenceTypes(route);
            final EAttribute speed = ReferenceTypes.realData("speed", 0.0, 30.0);
            final EObject comparison = types.create("Comparison", "signal", speed, "threshold", 2.5);
            final Path file = folder.resolve("formula.ftl");
            Files.writeString(file, "${model.values.signal} > ${model.values.threshold}");
            final TextTemplate template = new TextTemplate().load(file.toFile());

            // when
            final String text = template.transform(comparison);

            // then
            Assertions.assertEquals("speed > 2.5", text);
        }
    }

    @Nested
    @DisplayName("given the data of the imported DDL modules")
    class DataOfTheModules {
        private final EClassProvider provider = new EClassProvider();

        @Test
        public void dataThatNoStepUsesGetsOneFeature() {
            // given
            final ReferencedData first = new ReferencedData(List.of(signals), provider);
            final ReferencedData second = new ReferencedData(List.of(signals), provider);

            // when
            final EStructuralFeature feature = first.featureOf("load");

            // then: every reader of the execution uses the same feature
            Assertions.assertEquals("load", feature.getName());
            Assertions.assertSame(feature, first.featureOf("load"));
            Assertions.assertSame(feature, second.featureOf("load"));
        }

        @Test
        public void dataOfAStepKeepsItsFeature() {
            // given
            final EStructuralFeature ofStep = provider.eClassForConfigurationData(signals.getDescriptions())
                                                      .getEStructuralFeature("load");
            final ReferencedData referenced = new ReferencedData(List.of(others, signals), provider);

            // then
            Assertions.assertSame(ofStep, referenced.featureOf("load"));
            final DataDescription load = signals.getDescriptions()
                                                .getLast();
            final EStructuralFeature ofDescription = EAnnotationHelper.findFeatureOf(load)
                                                                      .orElseThrow();
            Assertions.assertSame(ofStep, ofDescription);
        }

        @Test
        public void anUnknownNameIsAnError() {
            // given
            final ReferencedData referenced = new ReferencedData(List.of(signals), provider);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> referenced.featureOf("height"));

            // then
            Assertions.assertEquals("no imported DDL module declares the data 'height' that the model refers to. The "
                                    + "file has to import the DDL module of the run with this data. The imported ones "
                                    + "are [de.evoal.optimisation.test.references.signals]", e.getMessage());
        }

        @Test
        public void aNameOfTwoModulesIsAnError() {
            // given
            final ReferencedData referenced = new ReferencedData(List.of(signals, others), provider);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> referenced.featureOf("speed"));

            // then
            Assertions.assertEquals("the model refers to the data 'speed', which several imported DDL modules "
                                    + "declare: [de.evoal.optimisation.test.references.signals, "
                                    + "de.evoal.optimisation.test.references.other-signals]. The file has to "
                                    + "import only the one of the run", e.getMessage());
        }

        @Test
        public void theReaderNamesThePlaceOfAnUnknownName() {
            // given
            final ReferenceTypes types = new ReferenceTypes(Route.DL);
            final EAttribute height = ReferenceTypes.realData("height", 0.0, 1.0);
            final EObject comparison = types.create("Comparison", "signal", height, "threshold", 0.5);
            final ReferencedData referenced = new ReferencedData(List.of(signals), provider);
            final ModelTreeReader reader = new ModelTreeReader(types.typeSource(), referenced);
            final JsonNode tree = treeOf(comparison);
            final EClass formula = types.classOf("Formula");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> reader.read(tree, formula, "f"));

            // then
            final String message = e.getMessage();
            Assertions.assertTrue(message.contains("signal"), message);
            Assertions.assertTrue(message.contains("declares the data 'height'"), message);
        }
    }
}
