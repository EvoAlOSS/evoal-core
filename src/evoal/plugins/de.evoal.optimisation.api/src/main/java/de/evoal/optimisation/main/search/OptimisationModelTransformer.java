package de.evoal.optimisation.main.search;

import java.util.Collection;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.apache.commons.math3.util.Pair;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.api.ecore.misc.ConcurrentEClassAccess;
import de.evoal.core.api.languages.ParameterEvaluator;
import de.evoal.languages.interpreter.Constants;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.Direction;
import de.evoal.languages.v202704.ol.OptimisationGoal;
import de.evoal.languages.v202704.ol.ProblemInstance;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.optimisation.execution.ExecutionPackage;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;
import de.evoal.models.v202704.optimisation.model.TargetGoal;

/**
 * Transforms a parsed OL file into the runtime model of the optimisation
 *   ({@link OptimisationModule}): the problem with its spaces, goals,
 *   optimisation function, statistics writers and data ({@code given}),
 *   the algorithm configuration and the statistics writers of the algorithm.
 *   Configurations become dynamic objects of their DL types, and the
 *   {@code configured-by} constraints are checked on the result.
 * <p>
 * Components read the data of the problem from the runtime model on the
 *   blackboard, e.g. with
 *   {@code @Inject @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
 *   access = "problem.problemData") Configuration data},
 *   which is {@code null} if the problem gives no data. All runs of a configuration
 *   share the runtime model, so components only read the data.
 */
@ApplicationScoped
public class OptimisationModelTransformer extends ModelTransformer {
    /**
     * Factory for creating the ecore-based model.
     */
    private final static ModelFactory factory = ModelFactory.eINSTANCE;

    /**
     * Finds the feature of a space class that belongs to a data description.
     */
    @Inject
    private EAnnotationHelper eAnnotationHelper;

    /**
     * Dependency for generating dynamic ecore classes.
     */
    @Inject
    private EClassProvider eClassProvider;

    @Override
    protected Collection<EPackage> mappedPackages() {
        return List.of(CorePackage.eINSTANCE, ExecutionPackage.eINSTANCE);
    }

    /**
     * @return The constant target of the goal.
     * @throws IllegalArgumentException if the target is no finite number, with the target and the
     *   data of the goal in the message.
     */
    private static Number targetOf(final de.evoal.languages.v202704.ol.TargetGoal goal) {
        final Expression target = goal.getValue();

        try {
            return ParameterEvaluator.evaluateFiniteNumber(target);
        } catch(final IllegalArgumentException e) {
            final String data = goal.getData()
                                    .getDefinition()
                                    .getName();
            final String reason = e.getMessage();

            throw new IllegalArgumentException("The target of '" + data + "' cannot be used: " + reason, e);
        }
    }

    /**
     * Transforms a parsed OL file into the runtime model.
     *
     * @param model The parsed OL file.
     * @param space The merged search and optimisation space, used to resolve data references.
     * @return The runtime model.
     * @throws IllegalArgumentException if a {@code document} list contains something other than
     *   instances, the target of a goal is no finite number, the data of the problem is no
     *   configuration, or a configuration has a type that its reference does not allow (e.g. data
     *   of the problem whose type does not extend {@code 'problem-data'}).
     */
    public OptimisationModule transform(final de.evoal.languages.v202704.ol.OptimisationModule model,
                                        final Space space) {
        this.space = space;

        final OptimisationModule result = factory.createOptimisationModule();

        final AlgorithmInstance algorithm = model.getAlgorithm();
        final ProblemInstance problem = algorithm.getProblem();

        final Problem runtimeProblem = transform(problem);
        result.setProblem(runtimeProblem);

        final Configuration runtimeAlgorithm = transform(algorithm);
        result.setAlgorithm(runtimeAlgorithm);

        final ArrayExpression algorithmDocumentation = algorithm.getDocumentation();
        final List<Configuration> documentation = result.getDocumentation();
        transformDocumentation(algorithmDocumentation, "the algorithm", documentation);

        return checkConfiguredBy(result);
    }

    /**
     * @return The algorithm configuration as a dynamic object of its DL type.
     */
    private Configuration transform(final AlgorithmInstance algorithm) {
        return createDynamic(algorithm);
    }

    /**
     * @return The problem with its search and optimisation space classes, goals,
     *   optimisation function, statistics writers and data, if it gives any.
     */
    private Problem transform(final ProblemInstance problem) {
        final Problem result = factory.createProblem();
        final String name = problem.getName();
        result.setName(name);

        final Pair<EClass, EClass> spaceClasses = eClassProvider.eClassFor(problem);
        final EClass searchClass = spaceClasses.getFirst();
        final EClass optimisationClass = spaceClasses.getSecond();

        result.setSearchSpace(searchClass);
        result.setOptimisationSpace(optimisationClass);

        for(final OptimisationGoal goal : problem.getOptimisationSpace()) {
            final de.evoal.models.v202704.optimisation.model.OptimisationGoal runtimeGoal
                    = transform(goal, optimisationClass);
            result.getGoals()
                  .add(runtimeGoal);
        }

        final Instance function = problem.getOptimisationFunction();
        final Configuration configuration = createDynamic(function);
        result.setOptimisationFunction(configuration);

        final ArrayExpression problemDocumentation = problem.getDocumentation();
        final String owner = "problem '" + name + "'";
        final List<Configuration> documentation = result.getDocumentation();
        transformDocumentation(problemDocumentation, owner, documentation);

        final Instance problemData = problem.getProblemData();
        if(problemData != null) {
            final Configuration data = transformProblemData(problemData, name);
            result.setProblemData(data);
        }

        return result;
    }

    /**
     * Converts the data of a problem ({@code given} in OL) into a configuration of its DL type
     *   and prepares its class for concurrent reads, since evaluation threads may read the data.
     *   That the type extends {@code 'problem-data'} is checked with the other
     *   {@code configured-by} constraints on the whole runtime model.
     *
     * @param problemData The data as given in the OL file.
     * @param problem The name of the problem, used in the error message.
     * @return The data as a configuration.
     * @throws IllegalArgumentException if the DL type of the data does not extend
     *   {@code configuration}.
     */
    private Configuration transformProblemData(final Instance problemData, final String problem) {
        final EObject data = createDynamic(problemData);

        if(!(data instanceof Configuration configuration)) {
            final String type = DynamicEClassProvider.dlTypeOf(data);
            final String message = "The data of problem '" + problem + "' has the type '" + type
                    + "', which does not extend 'problem-data'.";
            throw new IllegalArgumentException(message);
        }

        final EClass dataClass = configuration.eClass();
        ConcurrentEClassAccess.prepare(dataClass);

        return configuration;
    }

    /**
     * @param classifier The optimisation space class that contains the goal's feature.
     * @return The goal (maximise, minimise or target) referring to its feature.
     */
    private de.evoal.models.v202704.optimisation.model.OptimisationGoal transform(final OptimisationGoal goal,
                                                                                  final EClass classifier) {
        final Direction direction = goal.getDirection();
        final de.evoal.models.v202704.optimisation.model.OptimisationGoal result = switch(direction) {
            case MAXIMISE -> factory.createMaximiseGoal();
            case MINIMISE -> factory.createMinimiseGoal();
            case TARGET -> transform((de.evoal.languages.v202704.ol.TargetGoal) goal);
        };

        final DataDescription description = (DataDescription) goal.getData().getDefinition();
        final EStructuralFeature feature = eAnnotationHelper.featureOf(classifier, description);
        result.setData(feature);

        return result;
    }

    /**
     * @return The target goal with its constant target or the marker that the target is
     *   taken from the evaluation, and the configuration of its distance. The data is set
     *   by the caller.
     */
    private TargetGoal transform(final de.evoal.languages.v202704.ol.TargetGoal goal) {
        final TargetGoal result = factory.createTargetGoal();
        final boolean fromEvaluation = goal.isFromEvaluation();
        result.setFromEvaluation(fromEvaluation);

        if(!goal.isFromEvaluation()) {
            final Number target = targetOf(goal);
            result.setValue(target);
        }

        final Instance distanceInstance = goal.getDistance();
        final Configuration distance = createDynamic(distanceInstance);
        result.setDistance(distance);

        return result;
    }

    /**
     * Converts the statistics writers of a {@code document := [...]} list into
     *   configurations.
     *
     * @param documentation The writer list from the OL file, or {@code null} if none is given.
     * @param owner The owner of the list in domain terms, used in the error message.
     * @param target The list the configurations are added to.
     * @throws IllegalArgumentException if the list contains something other than instances and constants with one
     *   instance.
     */
    private void transformDocumentation(final ArrayExpression documentation,
                                        final String owner,
                                        final List<Configuration> target) {
        if(documentation == null) {
            return;
        }

        for(final Expression writer : documentation.getValues()) {
            if(!(Constants.writtenValueOf(writer) instanceof Instance instance)) {
                final String message = "The documentation of " + owner + " may only contain instances, but contains '"
                        + writer + "'.";
                throw new IllegalArgumentException(message);
            }

            final Configuration configuration = createDynamic(instance);
            target.add(configuration);
        }
    }
}
