package de.evoal.core.api.ecore.info;

import java.util.Map;
import java.util.Optional;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.languages.v202704.base.definitions.ScaleType;

import de.evoal.core.api.dynamic.DynamicEClassProvider;

public class AnnotationSourcesTest {
    private static final String SOURCE = "https://evoal.de/v202704/models/core/scale";

    /**
     * @param attribute The attribute that gets the annotation.
     * @param source The source of the annotation.
     * @param details The details of the annotation.
     * @return The annotation.
     */
    private static EAnnotation annotate(final EAttribute attribute,
                                        final String source,
                                        final Map<String, String> details) {
        final EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
        annotation.setSource(source);
        annotation.getDetails().putAll(details);
        attribute.getEAnnotations().add(annotation);

        return annotation;
    }

    /**
     * @return An attribute with real values and without annotations.
     */
    private static EAttribute attribute() {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName("weight");
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    @Nested
    @DisplayName("given an attribute with annotations of several versions")
    class SeveralVersions {
        private final EAttribute attribute = attribute();

        private EAnnotation annotate(final String version) {
            final String source = SOURCE.replace("v202704", version);
            final Map<String, String> noDetails = Map.of();

            return AnnotationSourcesTest.annotate(attribute, source, noDetails);
        }

        @Test
        public void theCurrentVersionWins() {
            // given
            annotate("v202610");
            final EAnnotation current = annotate("v202704");

            // when
            final Optional<EAnnotation> found = AnnotationSources.annotationOf(attribute, SOURCE);

            // then
            final Optional<EAnnotation> expected = Optional.of(current);
            Assertions.assertEquals(expected, found);
        }

        @Test
        public void theLatestEarlierVersionWinsWithoutTheCurrentOne() {
            // given
            annotate("v202604");
            final EAnnotation latest = annotate("v202610");
            annotate("v202510");

            // when
            final Optional<EAnnotation> found = AnnotationSources.annotationOf(attribute, SOURCE);

            // then
            final Optional<EAnnotation> expected = Optional.of(latest);
            Assertions.assertEquals(expected, found);
        }
    }

    @Nested
    @DisplayName("given an attribute with one annotation that is not read")
    class OtherSource {
        @ParameterizedTest
        @ValueSource(strings = {"https://evoal.de/v202710/models/core/scale",
                                "https://evoal.de/v202610/models/core/scales",
                                "https://evoal.de/v2026/models/core/scale",
                                "https://evoal.de/models/core/scale",
                                "http://evoal.de/v202610/models/core/scale"})
        public void noAnnotationIsFound(final String source) {
            // given
            final EAttribute attribute = attribute();
            final Map<String, String> noDetails = Map.of();
            annotate(attribute, source, noDetails);

            // when
            final Optional<EAnnotation> found = AnnotationSources.annotationOf(attribute, SOURCE);

            // then
            final Optional<EAnnotation> nothing = Optional.empty();
            Assertions.assertEquals(nothing, found);
        }

        @Test
        public void anAnnotationWithoutSourceIsIgnored() {
            // given
            final EAttribute attribute = attribute();
            final Map<String, String> noDetails = Map.of();
            annotate(attribute, null, noDetails);

            // when
            final Optional<EAnnotation> found = AnnotationSources.annotationOf(attribute, SOURCE);

            // then
            final Optional<EAnnotation> nothing = Optional.empty();
            Assertions.assertEquals(nothing, found);
        }
    }

    @Nested
    @DisplayName("given annotations of the earlier version v202610")
    class EarlierVersion {
        @Test
        public void theBoundariesAreRead() {
            // given
            final EAttribute attribute = attribute();
            final Map<String, String> details = Map.of(FeatureBoundaries.LOWER, "1.0",
                                                       FeatureBoundaries.LOWER_INCLUSIVE, "true",
                                                       FeatureBoundaries.UPPER, "2.0",
                                                       FeatureBoundaries.UPPER_INCLUSIVE, "false");
            annotate(attribute, "https://evoal.de/v202610/models/core/boundaries", details);

            // when
            final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries().get(attribute);
            final boolean bounded = FeatureBoundaries.isBounded(attribute);

            // then
            final FeatureBoundaries.Boundaries expected = new FeatureBoundaries.Boundaries(1.0, true, 2.0, false);
            Assertions.assertEquals(expected, boundaries);
            Assertions.assertTrue(bounded);
        }

        @Test
        public void theConfiguringTypeOfAFeatureIsRead() {
            // given
            final EAttribute attribute = attribute();
            final Map<String, String> details = Map.of(DynamicEClassProvider.CONFIGURED_BY_TYPE, "com.example.type");
            annotate(attribute, "https://evoal.de/v202610/models/core/configured-by", details);

            // when
            final Optional<String> type = DynamicEClassProvider.findConfiguringType(attribute);

            // then
            final Optional<String> expected = Optional.of("com.example.type");
            Assertions.assertEquals(expected, type);
        }

        @Test
        public void theConfiguringTypeOfAClassIsRead() {
            // given
            final EClass component = EcoreFactory.eINSTANCE.createEClass();
            component.setName("Component");
            component.setInstanceClass(Runnable.class);
            final EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
            annotation.setSource("https://evoal.de/v202610/models/core/configured-by");
            annotation.getDetails().put(DynamicEClassProvider.CONFIGURED_BY_TYPE, "com.example.type");
            component.getEAnnotations().add(annotation);
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(component);
            final DynamicEClassProvider provider = new DynamicEClassProvider();

            // when
            provider.registerPackage(ePackage);

            // then
            final Optional<String> type = provider.findConfiguringType(Runnable.class);
            final Optional<String> expected = Optional.of("com.example.type");
            Assertions.assertEquals(expected, type);
        }

        @Test
        public void theScaleIsRead() {
            // given
            final EAttribute attribute = attribute();
            final Map<String, String> details = Map.of(FeatureScales.SCALE, "ordinal");
            annotate(attribute, "https://evoal.de/v202610/models/core/scale", details);

            // when
            final ScaleType scale = FeatureScales.scaleOf(attribute);

            // then
            Assertions.assertEquals(ScaleType.ORDINAL, scale);
        }
    }
}
