package de.evoal.optimisation.api.model;

import de.evoal.models.core.cdi.ConfiguredBy;
import de.evoal.models.core.cdi.EvoalComponent;

/**
 * Prepares the data of a problem ({@code given} in the problem of an OL file) at the start of
 *   every run, e.g., loads the graph of a routing problem or reads and checks the reference
 *   table of a regression. A type of problem data, a DL type that extends
 *   {@code 'problem-data'}, may have a provider, but need not.
 * <p>
 * A provider is a bean that is named after the fully-qualified name of its DL type,
 *   {@code @Named("<module>.<type>")}, and that is {@link de.evoal.core.api.cdi.RunScoped}, so
 *   every run prepares the data anew and nested optimisations get their own instance. At the
 *   start of each run, before the algorithm and the fitness pipeline are created, the
 *   {@link de.evoal.optimisation.api.run.SearchRunner} looks up the provider of the type of the
 *   data, or of its nearest DL supertype that has one
 *   ({@link de.evoal.optimisation.api.run.ProblemDataProviders}), and initialises it with the
 *   configuration of the data ({@link #init}). At most one type of the chain may have a provider,
 *   otherwise the run stops. A type without a provider is allowed: the run logs it and goes on.
 * <p>
 * Components of the run inject the concrete provider class and ask it for the prepared data,
 *   e.g., {@code @Inject TspGraphProvider graph;} and {@code graph.graph()}. They get the
 *   instance of their run. The threads that evaluate the candidates of a run share it, so the
 *   prepared data must not change after {@link #init}. The configuration itself is shared by
 *   all runs of a configuration and is only read. Components that need no prepared data read
 *   the configuration with
 *   {@code @Inject @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
 *   access = "problem.problemData") Configuration data}.
 * <p>
 * {@link AbstractProblemDataProvider} is the base class of providers: it fails with a clear
 *   message if a component asks for the data of a provider that has not been initialised.
 */
@ConfiguredBy(ProblemDataProvider.CONFIGURING_TYPE)
public interface ProblemDataProvider extends EvoalComponent<ProblemDataProvider> {
    /**
     * The fully-qualified name of the DL type that all types of problem data extend.
     */
    String CONFIGURING_TYPE = "de.evoal.optimisation.core.problem-data";
}
