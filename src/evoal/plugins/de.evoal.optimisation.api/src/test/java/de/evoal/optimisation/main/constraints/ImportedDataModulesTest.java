package de.evoal.optimisation.main.constraints;

import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.List;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.StreamSupport;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.language.api.ExportedModels;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ol.OptimisationModule;
import de.evoal.languages.v202704.ol.ProblemInstance;

/**
 * The DDL modules imported by the OL module of a problem ({@link ImportedDataModules}), read from the
 *   checked-in exports of {@code de/evoal/optimisation/test/exported}: in {@code with-estimated},
 *   {@code search.ol} imports {@code data.ddl}, which declares the features, and {@code estimated.ddl}, which
 *   declares no data and refers to the data of {@code data.ddl}.
 */
public class ImportedDataModulesTest {
    /**
     * @return The problem of the configuration of a checked-in export.
     */
    private static ProblemInstance problemOf(final String name) {
        try {
            final URL index = ImportedDataModulesTest.class.getClassLoader()
                                                           .getResource("de/evoal/optimisation/test/exported/" + name
                                                                        + "/export/index.json");
            final List<Resource> resources = ExportedModels.read(Path.of(index.toURI()).getParent());
            final OptimisationModule module = (OptimisationModule) resources.getLast().getContents().getFirst();

            return module.getProblem();
        } catch(final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    @Nested
    @DisplayName("given an OL module that imports a DDL module with data and one with estimated correlations")
    class DataAndEstimatedModules {
        private final ProblemInstance problem = problemOf("with-estimated");

        @Test
        public void aDdlModuleRefersToTheDataOfAnImportedDdlModule() {
            // when
            final List<DataDescriptionModule> modules = ImportedDataModules.of(problem);

            // then
            final DataDescriptionModule data = modules.get(0);
            final DataDescriptionModule estimated = modules.get(1);
            final EList<Call> constraints = estimated.getConstraints();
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

        @Test
        public void theImportedModulesComeInTheOrderOfTheImports() {
            // when
            final List<DataDescriptionModule> modules = ImportedDataModules.of(problem);

            // then
            final List<String> names = modules.stream()
                                              .map(DataDescriptionModule::getName)
                                              .toList();
            Assertions.assertEquals(List.of("data", "estimated"), names);
        }
    }

    @Nested
    @DisplayName("given an OL module whose problem imports only the DDL module with data")
    class DataModuleOnly {
        @Test
        public void aModuleWithoutImportsOfDataHasNone() {
            // given
            final ProblemInstance problem = problemOf("problem");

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

    @Nested
    @DisplayName("given an OL module with imports of all languages, two of them of files with the same name")
    class ImportsOfAllLanguages {
        @Test
        public void theDdlModulesComeInTheOrderOfTheImportsAlsoThoseThatNoReferenceNames() {
            // given
            final ProblemInstance problem = problemOf("all-languages");

            // when
            final List<DataDescriptionModule> modules = ImportedDataModules.of(problem);

            // then
            final List<String> names = modules.stream()
                                              .map(DataDescriptionModule::getName)
                                              .toList();
            final List<String> expected = List.of("same-name", "other.same-name", "unused");
            Assertions.assertEquals(expected, names);
        }
    }

    /**
     * A copy of an exported module in a resource of its own: the copy has no list of the files of its imports,
     *   which only {@link ExportedModels} attaches to the resources of an export.
     */
    @Nested
    @DisplayName("given an OL module that does not come from an export")
    class ModuleNotFromAnExport {
        @Test
        public void theFilesOfItsImportsAreUnknown() {
            // given
            final ProblemInstance exportedProblem = problemOf("problem");
            final EObject exportedModule = EcoreUtil.getRootContainer(exportedProblem);
            final OptimisationModule module = (OptimisationModule) EcoreUtil.copy(exportedModule);
            final URI uri = URI.createURI("problem.ol");
            final Resource resource = new ResourceImpl(uri);
            resource.getContents().add(module);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> ImportedDataModules.of(module.getProblem()));

            // then
            Assertions.assertTrue(e.getMessage().contains("it was not read through evoal-lang"), e.getMessage());
        }
    }
}
