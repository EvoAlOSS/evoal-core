package de.evoal.optimisation.main.search;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.apache.commons.math3.util.Pair;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.OLPackage;
import de.evoal.languages.v202704.ol.ProblemInstance;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.producer.SpaceProducer;
import de.evoal.optimisation.main.constraints.ConstraintGroupCheck;
import de.evoal.optimisation.main.constraints.ImportedDataModules;
import de.evoal.optimisation.main.producer.OptimisationModuleLoader;

/**
 * Prepares the optimisation configuration of an OL file for the search applications:
 *   it loads the file, sets up the search and optimisation space and a class for the data
 *   that only the configuration names (e.g. the inputs and the target of the fitness cases of a
 *   symbolic regression), transforms the OL model into the runtime model, binds the DDL modules
 *   imported by the OL module of the problem ({@link ImportedDataModules}), checks its
 *   constraint groups ({@link ConstraintGroupCheck}) and binds the runtime model to
 *   {@link OptimisationBlackboardEntries#OPTIMISATION_CONFIGURATION}.
 * <p>
 * The problem of a run is the problem of its algorithm configuration
 *   ({@code configure … for <problem>}, {@link #problemOf}). It may be specified in the same
 *   module or in an imported one ({@code import "optimisation" from '…';}).
 */
@ApplicationScoped
@Slf4j
public class OptimisationConfigurationSetup {
    @Inject
    private Blackboard board;

    /**
     * Checks the constraint groups of the configuration.
     */
    @Inject
    private ConstraintGroupCheck constraintGroups;

    @Inject
    private EClassProvider eClassProvider;

    @Inject
    private OptimisationModuleLoader loader;

    @Inject
    private SpaceProducer spaceProducer;

    @Inject
    private OptimisationModelTransformer transformer;

    /**
     * Adds the data descriptions that the contents of the root name and that have no feature,
     *   in the order of their occurrence.
     */
    private static void collectDataWithoutFeature(final EObject root, final Set<DataDescription> unmapped) {
        EcoreUtil.<Object>getAllContents(root, true)
                 .forEachRemaining(element -> dataWithoutFeature(element).ifPresent(unmapped::add));
    }

    /**
     * @return The data description that the element names, if it is a data reference whose data
     *   has no feature.
     */
    private static Optional<DataDescription> dataWithoutFeature(final Object element) {
        if(!(element instanceof TypeDefinitionReference reference)
           || !(reference.getDefinition() instanceof DataDescription description)) {
            return Optional.empty();
        }

        final boolean hasFeature = EAnnotationHelper.findFeatureOf(description).isPresent();

        return hasFeature ? Optional.empty() : Optional.of(description);
    }

    /**
     * @param module The OL module of the configuration.
     * @return The problem of the run: the problem of the algorithm configuration.
     * @throws IllegalArgumentException if the module configures no algorithm, its problem
     *   cannot be found, or the module specifies another problem than the one of its
     *   algorithm.
     */
    public static ProblemInstance problemOf(final de.evoal.languages.v202704.ol.OptimisationModule module) {
        final AlgorithmInstance algorithm = module.getAlgorithm();
        if(algorithm == null) {
            throw new IllegalArgumentException("The module '" + module.getName() + "' configures no algorithm "
                                               + "(configure … for <problem>).");
        }

        final ProblemInstance problem = algorithm.getProblem();
        if(problem == null || problem.eIsProxy()) {
            final String referenced = referencedProblem(algorithm);
            throw new IllegalArgumentException("The algorithm of the module '" + module.getName() + "' is configured "
                                               + "for the problem '" + referenced + "', which cannot be "
                                               + "found. Specify it in the module or import its module with "
                                               + "import \"optimisation\" from '…';.");
        }

        final ProblemInstance own = module.getProblem();
        if(own != null && own != problem) {
            throw new IllegalArgumentException("The module '" + module.getName() + "' specifies the problem '"
                                               + own.getName() + "', but configures its algorithm for the problem '"
                                               + problem.getName() + "'. A module may only specify the problem of its "
                                               + "algorithm.");
        }

        return problem;
    }

    /**
     * @return The problem reference of the algorithm as written in the OL file.
     */
    private static String referencedProblem(final AlgorithmInstance algorithm) {
        final List<INode> nodes = NodeModelUtils.findNodesForFeature(algorithm,
                                                                     OLPackage.Literals.ALGORITHM_INSTANCE__PROBLEM);
        if(nodes.isEmpty()) {
            return "?";
        }

        final INode first = nodes.getFirst();

        return NodeModelUtils.getTokenText(first);
    }

    /**
     * Loads and prepares the configuration.
     *
     * @param configurationFile The OL file.
     * @return The runtime model of the configuration.
     */
    public OptimisationModule setUp(final String configurationFile) {
        final de.evoal.languages.v202704.ol.OptimisationModule configurationModel = loader.load(configurationFile);
        final ProblemInstance problem = problemOf(configurationModel);
        setupSpaces(problem);
        final AlgorithmInstance algorithm = configurationModel.getAlgorithm();
        setupConfigurationData(problem, algorithm);

        final List<DataDescriptionModule> importedModules = ImportedDataModules.of(problem);
        board.bind(OptimisationBlackboardEntries.IMPORTED_DATA_MODULES, importedModules);

        final Space optimisationSpace = spaceProducer.optimisationSpace();
        final Space searchSpace = spaceProducer.searchSpace();
        final Space merged = optimisationSpace.merge(searchSpace);

        final OptimisationModule runtimeModel = transformer.transform(configurationModel, merged);
        constraintGroups.check(runtimeModel);
        board.bind(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, runtimeModel);

        return runtimeModel;
    }

    /**
     * Gives the data that the problem, its problem data ({@code given}) or the algorithm
     *   configuration names, but that is neither searched nor optimised, a feature of its own
     *   class, e.g. the inputs and the target of the fitness cases of
     *   {@code given 'symbolic-regression'}. Without a feature, the configuration could not refer
     *   to the data.
     */
    void setupConfigurationData(final ProblemInstance problem, final AlgorithmInstance algorithm) {
        final Set<DataDescription> unmapped = new LinkedHashSet<>();
        collectDataWithoutFeature(problem, unmapped);
        collectDataWithoutFeature(algorithm, unmapped);

        if(!unmapped.isEmpty()) {
            eClassProvider.eClassForConfigurationData(unmapped);
        }
    }

    private void setupSpaces(final ProblemInstance problem) {
        final String problemName = problem.getName();
        log.info("Setting up search and optimisation space of the problem '{}'.", problemName);

        final Pair<EClass, EClass> spaceClasses = eClassProvider.eClassFor(problem);
        final EClass searchClass = spaceClasses.getFirst();
        final EClass optimisationClass = spaceClasses.getSecond();

        spaceProducer.setSearchSpace(new Space(searchClass));
        spaceProducer.setOptimisationSpace(new Space(optimisationClass));
    }
}
