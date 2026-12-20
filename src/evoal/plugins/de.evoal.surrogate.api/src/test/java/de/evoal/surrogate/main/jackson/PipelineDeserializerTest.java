package de.evoal.surrogate.main.jackson;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;

import de.evoal.surrogate.api.function.PipelineSteps;

/**
 * The prediction pipeline of a model file is read back as it was written, and the messages about a file
 *   that does not fit the model or the installed plugins name the feature or the type.
 */
public class PipelineDeserializerTest {
    private final PipelineSteps steps = new PipelineSteps();

    private final EAttribute x = EcoreFactory.eINSTANCE.createEAttribute();

    private final JsonMapper mapper = mapper();

    /**
     * @return The mapper of a model with the feature x:0.
     */
    private JsonMapper mapper() {
        x.setName("x:0");
        x.setEType(EcorePackage.Literals.EDOUBLE);
        final EClass row = EcoreFactory.eINSTANCE.createEClass();
        row.setName("row");
        row.getEStructuralFeatures()
           .add(x);
        final Space space = new Space(row);

        final SimpleModule module = new SimpleModule();
        module.addSerializer(PipelineDefinition.class, new PipelineSerializer());
        module.addDeserializer(PipelineDefinition.class,
                               new PipelineDeserializer(steps.loader(), space, steps.transformer()));

        return JsonMapper.builder()
                         .addModule(module)
                         .build();
    }

    /**
     * @return The text of a pipeline that normalises x:0.
     */
    private String store() {
        final Map<String, List<Double>> parameters = Map.of("minimum", List.of(2.0), "maximum", List.of(4.0));
        final ConcreteStep normalisation = steps.preparation(PipelineSteps.MIN_MAX, List.of(x), parameters);
        normalisation.getReads()
                     .add(x);
        final PipelineDefinition pipeline = PipelineSteps.pipeline("predicting", normalisation);

        return mapper.writeValueAsString(pipeline);
    }

    private String messageOf(final String text) {
        final RuntimeException e = Assertions.assertThrows(RuntimeException.class,
                                                           () -> mapper.readValue(text, PipelineDefinition.class));

        return e.getMessage();
    }

    @Nested
    @DisplayName("given the pipeline of a model file")
    class PipelineOfAFile {
        @Test
        public void itIsReadAsItWasWritten() {
            // given
            final String stored = store();

            // when
            final PipelineDefinition read = mapper.readValue(stored, PipelineDefinition.class);

            // then
            final ConcreteStep step = (ConcreteStep) read.getSteps().getFirst();
            Assertions.assertEquals(List.of(x), step.getReads());
            Assertions.assertEquals(stored, mapper.writeValueAsString(read));
        }
    }

    @Nested
    @DisplayName("given a feature that the model does not have")
    class UnknownFeature {
        @Test
        public void aStepThatReadsItIsAnErrorWithItsName() {
            // given
            final String text = store().replace("\"reads\":[\"x:0\"]", "\"reads\":[\"x:7\"]");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertTrue(message.contains("The model file refers to the unknown feature 'x:7'."), message);
        }

        @Test
        public void anAttributeWithItIsAnErrorWithItsName() {
            // given
            final String text = store().replace("\"data\":[\"x:0\"]", "\"data\":[\"x:7\"]");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertTrue(message.contains("The model file refers to the unknown feature 'x:7'."), message);
        }
    }

    @Nested
    @DisplayName("given a type that is not installed")
    class UnknownType {
        @Test
        public void aNameThatItsModuleDoesNotHaveIsNamed() {
            // given
            final String text = store().replace("min-max-normalisation", "rank-normalisation");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertTrue(message.contains("The model file refers to the unknown type "
                                                   + "'de.evoal.surrogate.pipeline.rank-normalisation' of a pipeline "
                                                   + "step."), message);
        }

        @Test
        public void aNameWithoutModuleIsNamed() {
            // given
            final String text = store().replace(PipelineSteps.MIN_MAX, "normalisation");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertTrue(message.contains("The model file refers to the unknown type 'normalisation' of a "
                                                   + "pipeline step."), message);
        }
    }
}
