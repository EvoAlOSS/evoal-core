package de.evoal.surrogate.main.literature;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.eclipse.emf.common.util.URI;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

import de.evoal.surrogate.api.io.onnx.ONNXModelStorage;
import de.evoal.surrogate.protobuf.GraphProto;
import de.evoal.surrogate.protobuf.ModelProto;
import de.evoal.surrogate.protobuf.StringStringEntryProto;

public class SurrogateLiteratureTest {
    /**
     * @return The model information in the JSON text.
     */
    private static JsonNode modelOf(final String json) {
        final JsonMapper mapper = JsonMapper.builder()
                                            .build();

        return mapper.readTree(json);
    }

    /**
     * @return An ONNX model file with an empty graph, with or without model information.
     */
    private static File onnx(final Path folder, final Optional<String> information) throws IOException {
        final GraphProto.Builder graph = GraphProto.newBuilder()
                                                   .setName("empty");
        final ModelProto.Builder model = ModelProto.newBuilder()
                                                   .setIrVersion(10)
                                                   .setGraph(graph);
        if(information.isPresent()) {
            final StringStringEntryProto entry = StringStringEntryProto.newBuilder()
                                                                       .setKey(ONNXModelStorage.CONFIGURATION_KEY)
                                                                       .setValue(information.get())
                                                                       .build();
            model.addMetadataProps(entry);
        }

        final File file = folder.resolve("model.onnx").toFile();
        try(final OutputStream os = new FileOutputStream(file)) {
            model.build().writeTo(os);
        }

        return file;
    }

    @Nested
    @DisplayName("given a model file")
    class ModelFile {
        @Test
        public void theNamesOfAModelFileAreItsTypeItsDefinitionsAndItsPipelineSteps() {
            // given
            final String model = """
                    {
                      "inputFeatures": ["x:0"],
                      "name": "de.evoal.surrogate.smile.ml.epsilon-svr",
                      "definitions": ["de.evoal.surrogate.smile.ml.epsilon-svr",
                                      "de.evoal.surrogate.smile.ml.pearson"],
                      "predictionPipeline": {
                        "type": "pipeline-definition",
                        "name": "predicting",
                        "steps": [
                          {"type": "pipeline-step",
                           "definition": {"type": "pipeline-definition", "name": "preparation", "steps": []}},
                          {"type": "concrete-step", "reads": ["x:0"], "writes": ["y:0"],
                           "configuration": {"type": "instance",
                                             "class-definition": "de.evoal.surrogate.pipeline.model-prediction",
                                             "attributes": []}}
                        ]
                      }
                    }
                    """;
            final JsonNode information = modelOf(model);

            // when
            final Set<String> names = SurrogateLiterature.namesIn(information);

            // then: each once, in the order of the file
            Assertions.assertEquals(List.of("de.evoal.surrogate.smile.ml.epsilon-svr",
                                            "de.evoal.surrogate.smile.ml.pearson",
                                            "de.evoal.surrogate.pipeline.model-prediction"),
                                    List.copyOf(names));
        }

        @Test
        public void aModelFileWithoutDefinitionsGivesItsTypeAndItsPipelineSteps() {
            // given: written before the definitions were recorded
            final String model = """
                    {"name": "de.evoal.surrogate.smile.ml.gaussian-process", "predictionPipeline": null}
                    """;
            final JsonNode information = modelOf(model);

            // when
            final Set<String> names = SurrogateLiterature.namesIn(information);

            // then
            Assertions.assertEquals(List.of("de.evoal.surrogate.smile.ml.gaussian-process"), List.copyOf(names));
        }

        @Test
        public void anOnnxModelFileGivesTheModelInformationOfItsMetadata(@TempDir final Path folder)
                throws IOException {
            // given
            final Optional<String> information = Optional.of("""
                    {"name": "de.evoal.surrogate.smile.ml.gradient-boosting"}
                    """);
            final File file = onnx(folder, information);

            // when
            final Optional<JsonNode> model = SurrogateLiterature.modelInformation(file);

            // then
            final Set<String> names = SurrogateLiterature.namesIn(model.orElseThrow());
            Assertions.assertEquals(List.of("de.evoal.surrogate.smile.ml.gradient-boosting"), List.copyOf(names));
        }

        @Test
        public void theExtensionOfAnOnnxModelFileCanBeInUpperCase(@TempDir final Path folder) throws IOException {
            // given
            final File lowerCase = onnx(folder, Optional.empty());
            final Path upperCase = folder.resolve("upper.ONNX");
            Files.copy(lowerCase.toPath(), upperCase);

            // when
            final Optional<JsonNode> model = SurrogateLiterature.modelInformation(upperCase.toFile());

            // then
            Assertions.assertTrue(model.isEmpty());
        }

        @Test
        public void aForeignOnnxModelHasNoModelInformation(@TempDir final Path folder) throws IOException {
            // given
            final File file = onnx(folder, Optional.empty());

            // when
            final Optional<JsonNode> model = SurrogateLiterature.modelInformation(file);

            // then
            Assertions.assertTrue(model.isEmpty());
        }
    }

    @Nested
    @DisplayName("given an evoal-lang that fails")
    class FailingTool {
        private SurrogateLiterature literature;

        private DefinitionModuleLoader loader;

        private final Set<String> names = new LinkedHashSet<>(List.of("de.evoal.surrogate.smile.ml.epsilon-svr",
                                                                      "de.evoal.surrogate.smile.ml.pearson"));

        @BeforeEach
        void setUp() {
            loader = Mockito.mock(DefinitionModuleLoader.class);
            literature = new SurrogateLiterature();
            literature.loader = loader;
        }

        @Test
        public void aFailedExportOfTheModulesEndsTheRunWithoutALookupPerType() {
            // given
            Mockito.when(loader.loadModules(ArgumentMatchers.anyList()))
                   .thenThrow(new EvoAlShutDownException(1));

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> literature.definitionsNamed(names));

            // then
            Assertions.assertEquals(1, e.getErrorCode());
            Mockito.verify(loader, Mockito.never())
                   .load(ArgumentMatchers.any(URI.class));
        }

        /**
         * {@link de.evoal.core.api.languages.DefinitionModules} ends the run with the exit code 1 if it cannot
         *   read the export of {@code evoal-lang}, e.g. one of another version of the format, instead of
         *   reporting the modules as not found.
         */
        @Test
        public void anExportThatCannotBeReadEndsTheRunOnceWithoutALookupPerType() {
            // given
            Mockito.when(loader.loadModules(ArgumentMatchers.anyList()))
                   .thenThrow(new EvoAlShutDownException(ModuleLoaderBase.TOOL_FAILURE));
            Mockito.when(loader.load(ArgumentMatchers.any(URI.class)))
                   .thenThrow(new IllegalArgumentException("The DL module is not found."));

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> literature.definitionsNamed(names));

            // then
            Assertions.assertEquals(1, e.getErrorCode());
            Mockito.verify(loader, Mockito.times(1))
                   .loadModules(ArgumentMatchers.anyList());
            Mockito.verify(loader, Mockito.never())
                   .load(ArgumentMatchers.any(URI.class));
        }

        @Test
        public void aFailedLookupOfATypeEndsTheRunWithoutTheLookupOfTheNextType() {
            // given
            Mockito.when(loader.loadModules(ArgumentMatchers.anyList()))
                   .thenThrow(new IllegalArgumentException("The DL module is not found."));
            Mockito.when(loader.load(ArgumentMatchers.any(URI.class)))
                   .thenThrow(new EvoAlShutDownException(1));

            // when
            final EvoAlShutDownException e = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                     () -> literature.definitionsNamed(names));

            // then
            Assertions.assertEquals(1, e.getErrorCode());
            Mockito.verify(loader, Mockito.times(1))
                   .load(ArgumentMatchers.any(URI.class));
        }
    }
}
