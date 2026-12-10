package de.evoal.optimisation.api.model;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.exceptions.InitializationException;

/**
 * Base class of the {@link ProblemDataProvider}s. It keeps whether the provider has been
 *   initialised: a subclass prepares the data in {@link #prepare} and calls
 *   {@link #requireInitialised()} in every method that gives prepared data. So a component that
 *   asks for data that the problem of its run does not give (no {@code given} of the type of
 *   the provider) gets a message instead of missing data.
 * <p>
 * The methods are not final, since CDI cannot proxy a {@link de.evoal.core.api.cdi.RunScoped}
 *   bean with final methods. A subclass overrides {@link #prepare}, not {@link #init}.
 */
public abstract class AbstractProblemDataProvider implements ProblemDataProvider {
    /**
     * Whether {@link #prepare} has succeeded. It is set after the data is prepared and read
     *   first by the methods that give it, so evaluation threads see the prepared data.
     */
    private volatile boolean initialised;

    /**
     * Prepares the data and marks the provider as initialised.
     *
     * @param configuration The data of the problem, a configuration of the DL type of the
     *   provider or of one of its subtypes.
     * @return The provider itself.
     * @throws InitializationException if the data cannot be prepared.
     */
    @Override
    public ProblemDataProvider init(final EObject configuration) throws InitializationException {
        prepare(configuration);
        initialised = true;

        return this;
    }

    /**
     * @return {@code true} iff the provider has been initialised.
     */
    public boolean isInitialised() {
        return initialised;
    }

    /**
     * Prepares the data of the problem, e.g., loads the file that the configuration names.
     *   The configuration is shared by all runs of a configuration and must not be changed.
     *
     * @param configuration The data of the problem.
     * @throws InitializationException if the data cannot be prepared.
     */
    protected abstract void prepare(final EObject configuration) throws InitializationException;

    /**
     * Checks that the provider has been initialised, before it gives prepared data.
     *
     * @throws IllegalStateException if it has not been initialised, with the name of the
     *   provider in the message.
     */
    protected void requireInitialised() {
        if(initialised) {
            return;
        }

        throw new IllegalStateException("The problem data provider '" + getClass().getName()
                                        + "' has no data: the problem of the run gives no data of its type "
                                        + "('given' in the OL file), but a component asks for it.");
    }
}
