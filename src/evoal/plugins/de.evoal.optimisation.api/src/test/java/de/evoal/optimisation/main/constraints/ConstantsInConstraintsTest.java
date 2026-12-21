package de.evoal.optimisation.main.constraints;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.commons.math3.util.Pair;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ol.OptimisationModule;

import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.LinearForm;
import de.evoal.optimisation.api.correlations.BuildingBlock;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationRange;
import de.evoal.optimisation.api.correlations.Correlations;

/**
 * The section {@code constraints} of a DDL module that uses the constants of the module
 *   ({@code de/evoal/optimisation/test/constants/search.ddl}).
 */
public class ConstantsInConstraintsTest {
    private static List<String> names(final List<EStructuralFeature> features) {
        return features.stream()
                       .map(EStructuralFeature::getName)
                       .toList();
    }

    @Nested
    @DisplayName("given a problem whose DDL module uses constants in its constraints")
    class ProblemWithConstants {
        private final EAnnotationHelper annotations = new EAnnotationHelper();

        private final OptimisationModule module =
                LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/constants/search.ol");

        private final Pair<EClass, EClass> spaces = new EClassProvider().eClassFor(module.getProblem());

        private final List<EStructuralFeature> objectives = spaces.getSecond()
                                                                  .getEAllStructuralFeatures();

        private final List<EStructuralFeature> searched = spaces.getFirst()
                                                                .getEAllStructuralFeatures();

        @Test
        public void theConstraintHasTheValuesOfTheConstants() {
            // when
            final Constraints constraints = new ConstraintCompiler(annotations).compile(searched, objectives);

            // then: 2 * 1.5 - 1 - (x0 + 1.5 * x1)
            final Constraint constraint = constraints.all()
                                                     .getFirst();
            final LinearForm form = constraint.linearForm()
                                              .orElseThrow();
            final Map<String, Double> coefficients =
                    form.coefficients()
                        .entrySet()
                        .stream()
                        .collect(Collectors.toMap(entry -> entry.getKey().getName(), Map.Entry::getValue));
            Assertions.assertEquals("strict", constraint.group());
            Assertions.assertEquals(2.0, form.constant());
            Assertions.assertEquals(Map.of("x0", -1.0, "x1", -1.5), coefficients);
        }

        @Test
        public void theLinkageHasTheDataTheRangeAndTheCoefficientOfTheConstants() {
            // when
            final Correlations correlations = new CorrelationCompiler(annotations).compile(searched, objectives);

            // then
            final Correlation correlation = correlations.all()
                                                        .getFirst();
            final BuildingBlock block = correlations.buildingBlocks()
                                                    .getFirst();
            final String first = correlation.first()
                                            .getName();
            final List<String> features = names(block.features());
            final CorrelationRange lowerHalf = new CorrelationRange(-1.5, 0.0);
            Assertions.assertEquals("x0", first);
            Assertions.assertEquals(lowerHalf, correlation.firstRange());
            Assertions.assertEquals(0.5, correlation.coefficient());
            Assertions.assertEquals(List.of("x0", "x1"), features);
        }
    }
}
