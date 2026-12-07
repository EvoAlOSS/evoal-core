package de.evoal.optimisation.main.search;

import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ol.OptimisationModule;
import de.evoal.languages.v202704.ol.ProblemInstance;

/**
 * The problem of a run ({@link OptimisationConfigurationSetup#problemOf}) for OL modules from
 *   the classpath (as in a plugin jar), in {@code de/evoal/optimisation/test/imported}: the
 *   module {@code problem.ol} specifies the problem {@code 'sphere'}, the other modules import
 *   it or specify their own problem {@code 'local'}.
 */
public class ProblemOfTest {
    private static final String FOLDER = "de/evoal/optimisation/test/imported/";

    private static OptimisationModule load(final String file) {
        return LanguageHelper.loadFromClasspath(FOLDER + file);
    }

    @Nested
    @DisplayName("given a module whose algorithm uses an imported problem")
    class ImportedProblem {
        @Test
        public void theImportedProblemMayBeReferencedByItsQualifiedName() {
            // given
            final OptimisationModule module = load("qualified.ol");

            // when
            final ProblemInstance problem = OptimisationConfigurationSetup.problemOf(module);

            // then
            final String name = problem.getName();
            Assertions.assertEquals("sphere", name);
        }

        @Test
        public void theProblemOfTheAlgorithmMayComeFromAnImportedModule() {
            // given
            final OptimisationModule module = load("configuration.ol");

            // when
            final ProblemInstance problem = OptimisationConfigurationSetup.problemOf(module);

            // then
            final ProblemInstance ownProblem = module.getProblem();
            final String name = problem.getName();
            final Resource moduleResource = module.eResource();
            final Resource problemResource = problem.eResource();
            Assertions.assertNull(ownProblem);
            Assertions.assertEquals("sphere", name);
            Assertions.assertNotSame(moduleResource, problemResource);
        }
    }

    @Nested
    @DisplayName("given a module that specifies the problem of its algorithm")
    class OwnProblem {
        @Test
        public void theProblemOfTheSameModuleIsUsedAsBefore() {
            // given
            final OptimisationModule module = load("same-module.ol");

            // when
            final ProblemInstance problem = OptimisationConfigurationSetup.problemOf(module);

            // then
            final ProblemInstance ownProblem = module.getProblem();
            Assertions.assertSame(ownProblem, problem);
        }
    }

    @Nested
    @DisplayName("given a module without a usable problem")
    class InvalidModules {
        @Test
        public void aModuleWithAnotherProblemThanItsAlgorithmIsRejected() {
            // given
            final OptimisationModule module = load("two-problems.ol");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> OptimisationConfigurationSetup.problemOf(module));

            // then
            final String message = e.getMessage();
            final boolean namesTheOwnProblem = message.contains("specifies the problem 'local'");
            final boolean namesTheProblemOfTheAlgorithm = message.contains("for the problem 'sphere'");
            Assertions.assertTrue(namesTheOwnProblem, message);
            Assertions.assertTrue(namesTheProblemOfTheAlgorithm, message);
        }

        @Test
        public void aModuleWithoutAlgorithmIsRejected() {
            // given
            final OptimisationModule module = load("problem.ol");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> OptimisationConfigurationSetup.problemOf(module));

            // then
            final String message = e.getMessage();
            final boolean namesTheModule =
                    message.contains("'de.evoal.optimisation.test.imported.problem' configures no algorithm");
            Assertions.assertTrue(namesTheModule, message);
        }

        @Test
        public void anUnresolvedProblemIsReportedWithItsNameAndTheModule() {
            // given
            final OptimisationModule module = LanguageHelper.loadFromClasspathAllowingErrors(FOLDER + "unresolved.ol");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> OptimisationConfigurationSetup.problemOf(module));

            // then
            final String message = e.getMessage();
            final boolean namesTheProblem = message.contains("'nonexistent'");
            final boolean namesTheModule = message.contains("'de.evoal.optimisation.test.imported.unresolved'");
            Assertions.assertTrue(namesTheProblem, message);
            Assertions.assertTrue(namesTheModule, message);
        }
    }
}
