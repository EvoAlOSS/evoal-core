package de.evoal.core.main.validation;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.dl.DlFactory;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.OLFactory;
import de.evoal.languages.v202704.ol.OptimisationModule;

import static de.evoal.core.main.validation.ValidationModels.array;
import static de.evoal.core.main.validation.ValidationModels.assignment;
import static de.evoal.core.main.validation.ValidationModels.attribute;
import static de.evoal.core.main.validation.ValidationModels.instance;
import static de.evoal.core.main.validation.ValidationModels.type;

/**
 * Tests the paths that {@link OlPath} builds for OL and DL elements.
 */
public class OlPathTest {
    @Nested
    @DisplayName("given an OL algorithm ea whose instance genetic has the mutator array [m, m]")
    public class GivenAnOlInstanceInAnArray {
        @Test
        public void theInstanceInTheArrayHasThePathOfTheConfiguration() {
            // given
            final AttributeDefinition mutatorAttribute = attribute("mutator");
            final AttributeDefinition instanceAttribute = attribute("instance");
            final ClassDefinition mutatorType = type("mutator");
            final Instance first = instance(mutatorType);
            final Instance second = instance(mutatorType);
            final ClassDefinition geneticType = type("genetic", mutatorAttribute);
            final ArrayExpression mutators = array(first, second);
            final Instance genetic = instance(geneticType, assignment(mutatorAttribute, mutators));
            final AlgorithmInstance algorithmInstance = OLFactory.eINSTANCE.createAlgorithmInstance();
            final ClassDefinition eaType = type("ea", instanceAttribute);
            final Attribute instanceAssignment = assignment(instanceAttribute, genetic);
            final AlgorithmInstance algorithm = instance(algorithmInstance, eaType, instanceAssignment);
            final OptimisationModule module = OLFactory.eINSTANCE.createOptimisationModule();
            module.setAlgorithm(algorithm);

            // when
            final String algorithmPath = OlPath.of(algorithm);
            final String geneticPath = OlPath.of(genetic);
            final String secondPath = OlPath.of(second);

            // then
            Assertions.assertEquals("algorithm", algorithmPath);
            Assertions.assertEquals("algorithm.instance", geneticPath);
            Assertions.assertEquals("algorithm.instance.mutator[1]", secondPath);
        }
    }

    @Nested
    @DisplayName("given a DL type Type whose attribute probability has an annotation")
    public class GivenADlAnnotationOnAnAttribute {
        @Test
        public void theAnnotationHasThePathOfTheAttribute() {
            // given
            final AttributeDefinition probability = attribute("probability");
            final Instance annotation = instance(type("Annotation"));
            probability.getConstraints().add(annotation);
            final ClassDefinition type = type("Type", probability);
            final DefinitionModule module = DlFactory.eINSTANCE.createDefinitionModule();
            module.getTypes().add(type);

            // when
            final String typePath = OlPath.of(type);
            final String annotationPath = OlPath.of(annotation);

            // then
            Assertions.assertEquals("Type", typePath);
            Assertions.assertEquals("Type.probability", annotationPath);
        }
    }

    @Nested
    @DisplayName("given instances outside a module")
    public class GivenElementsOutsideAModule {
        @Test
        public void anElementHasThePathOfItsAttributes() {
            // given
            final AttributeDefinition child = attribute("child");
            final Instance inner = instance(type("Inner"));
            final Instance outer = instance(type("Outer", child), assignment(child, inner));

            // when
            final String outerPath = OlPath.of(outer);
            final String innerPath = OlPath.of(inner);

            // then
            Assertions.assertEquals("", outerPath);
            Assertions.assertEquals("child", innerPath);
        }
    }
}
