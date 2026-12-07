package de.evoal.optimisation.main.constraints;

import java.util.Iterator;
import java.util.List;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.StreamSupport;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ol.OptimisationModule;
import de.evoal.languages.v202704.ol.ProblemInstance;

import de.evoal.optimisation.main.search.OptimisationConfigurationSetup;

/**
 * The DDL modules imported by the OL module of a problem ({@link ImportedDataModules}), loaded
 *   from {@code de/evoal/optimisation/test/imported}: {@code with-estimated.ol} imports
 *   {@code data.ddl}, which declares the features, and {@code estimated.ddl}, which declares no
 *   data and refers to the data of {@code data.ddl}.
 */
public class ImportedDataModulesTest {
    private static OptimisationModule load(final String file) {
        return LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/imported/" + file);
    }

    @Nested
    @DisplayName("given an OL module that imports a DDL module with data and one with estimated correlations")
    class DataAndEstimatedModules {
        private ProblemInstance problem;

        @Test
        public void aDdlModuleRefersToTheDataOfAnImportedDdlModule() {
            // when
            final List<DataDescriptionModule> modules = ImportedDataModules.of(problem);

            // then
            final DataDescriptionModule data = modules.get(0);
            final DataDescriptionModule estimated = modules.get(1);
            final EList<Expression> constraints = estimated.getConstraints();
            final Iterator<EObject> contents = EcoreUtil.getAllContents(constraints, true);
            final Spliterator<EObject> spliterator = Spliterators.spliteratorUnknownSize(contents, 0);
            final EObject referenced = StreamSupport.stream(spliterator, false)
                                                    .map(EObject::eCrossReferences)
                                                    .flatMap(EList::stream)
                                                    .filter(DataDescription.class::isInstance)
                                                    .findFirst()
                                                    .orElseThrow();
            final boolean declaresNoData = estimated.getDescriptions().isEmpty();
            final DataDescription firstDescription = data.getDescriptions().getFirst();
            final String referencedName = ((DataDescription) referenced).getName();

            Assertions.assertTrue(declaresNoData);
            Assertions.assertSame(firstDescription, referenced);
            Assertions.assertEquals("x", referencedName);
        }

        @BeforeEach
        public void setUp() {
            final OptimisationModule module = load("with-estimated.ol");
            problem = OptimisationConfigurationSetup.problemOf(module);
        }

        @Test
        public void theImportedModulesComeInTheOrderOfTheImports() {
            // when
            final List<DataDescriptionModule> modules = ImportedDataModules.of(problem);

            // then
            final List<String> names = modules.stream()
                                              .map(DataDescriptionModule::getName)
                                              .toList();
            final List<String> expected = List.of("de.evoal.optimisation.test.imported.data",
                                                  "de.evoal.optimisation.test.imported.estimated");
            Assertions.assertEquals(expected, names);
        }
    }

    @Nested
    @DisplayName("given an OL module whose problem imports only the DDL module with data")
    class DataModuleOnly {
        @Test
        public void aModuleWithoutImportsOfDataHasNone() {
            // given
            final OptimisationModule module = load("problem.ol");
            final ProblemInstance problem = module.getProblem();

            // when
            final List<DataDescriptionModule> modules = ImportedDataModules.of(problem);

            // then
            final List<String> names = modules.stream()
                                              .map(DataDescriptionModule::getName)
                                              .toList();
            final List<String> expected = List.of("de.evoal.optimisation.test.imported.data");
            Assertions.assertEquals(expected, names);
        }
    }
}
