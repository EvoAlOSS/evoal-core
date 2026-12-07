package de.evoal.core.main.validation;

import java.nio.file.Paths;

import jakarta.enterprise.event.Event;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.OLFactory;
import de.evoal.languages.v202704.ol.OptimisationModule;

import de.evoal.core.api.validation.model.Diagnostics;

import static de.evoal.core.main.validation.ValidationModels.assignment;
import static de.evoal.core.main.validation.ValidationModels.attribute;
import static de.evoal.core.main.validation.ValidationModels.instance;
import static de.evoal.core.main.validation.ValidationModels.type;
import static org.mockito.Mockito.verify;

/**
 * Tests that the {@link AttributeExistsValidator} reports a missing required attribute with its
 *   path.
 */
@ExtendWith(MockitoExtension.class)
public class AttributeExistsValidatorTest {
    @Captor
    private ArgumentCaptor<Diagnostics> diagnostics;

    @Mock
    private Event<Diagnostics> events;

    @InjectMocks
    private AttributeExistsValidator validator;

    @Nested
    @DisplayName("given an algorithm ea with the attributes given, optional and required, of which only given is set")
    public class GivenAMissingRequiredAttribute {
        @Test
        public void theMissingAttributeIsReportedWithItsPath() {
            // given
            final AttributeDefinition given = attribute("given");
            final AttributeDefinition optional = attribute("optional");
            optional.setOptional(true);
            final AttributeDefinition required = attribute("required");
            final AlgorithmInstance algorithmInstance = OLFactory.eINSTANCE.createAlgorithmInstance();
            final ClassDefinition eaType = type("ea", given, optional, required);
            final IntegerLiteral value = ExpressionsFactory.eINSTANCE.createIntegerLiteral();
            final Attribute givenAssignment = assignment(given, value);
            final AlgorithmInstance algorithm = instance(algorithmInstance, eaType, givenAssignment);
            final OptimisationModule module = OLFactory.eINSTANCE.createOptimisationModule();
            module.setAlgorithm(algorithm);
            final String path = Paths.get("search.ol")
                                     .toAbsolutePath()
                                     .toString();
            final URI uri = URI.createFileURI(path);
            final Resource resource = new ResourceImpl(uri);
            resource.getContents().add(module);

            // when
            validator.validate(resource);

            // then
            verify(events).fire(diagnostics.capture());
            final Diagnostics diagnostic = diagnostics.getValue();
            final String context = diagnostic.context().toString();
            Assertions.assertEquals(Diagnostics.Level.Error, diagnostic.level());
            Assertions.assertEquals("Required attribute 'required' not specified.", diagnostic.message());
            Assertions.assertEquals("File: \"search.ol\" Path: \"algorithm.required\"", context);
        }
    }
}
