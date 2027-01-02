package de.evoal.optimisation.pso.main.mover;

import java.util.Map;
import java.util.function.Function;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;

import org.mockito.Mockito;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;

/**
 * Creates the movers for the tests, also of other packages, initialised with a configuration
 *   whose attributes have the given values.
 */
public final class Movers {
    private Movers() {
    }

    /**
     * @return An attractive and repulsive mover initialised with the values of the attributes.
     */
    public static AttractiveRepulsiveMover attractiveRepulsiveMover(final FeatureBoundaries boundaries,
                                                                    final Space searchSpace,
                                                                    final Map<String, Object> values) {
        return initialised(values, helper -> new AttractiveRepulsiveMover(boundaries, searchSpace, helper));
    }

    /**
     * @param name The name of a literal of the DL enumeration {@code 'boundary-handling'}.
     * @return The literal.
     */
    public static EEnumLiteral boundaryHandling(final String name) {
        return literal(name);
    }

    /**
     * @return A constriction factor mover initialised with the values of the attributes.
     */
    static ConstrictionFactorMover constrictionFactorMover(final FeatureBoundaries boundaries,
                                                           final Space searchSpace,
                                                           final Map<String, Object> values) {
        return initialised(values, helper -> new ConstrictionFactorMover(boundaries, searchSpace, helper));
    }

    /**
     * @return A FIPS mover initialised with the values of the attributes.
     */
    static FIPSMover fipsMover(final FeatureBoundaries boundaries,
                               final Space searchSpace,
                               final Map<String, Object> values) {
        return initialised(values, helper -> new FIPSMover(boundaries, searchSpace, helper));
    }

    /**
     * @param boundaries The boundaries of the search variables.
     * @param searchSpace The search space.
     * @param values The values of the attributes of the configuration, by name, e.g.
     *   {@code 'boundary-handling'} with a literal of {@link #boundaryHandling}.
     * @return An inertia weight mover initialised with the values of the attributes.
     */
    public static InertiaWeightMover inertiaWeightMover(final FeatureBoundaries boundaries,
                                                        final Space searchSpace,
                                                        final Map<String, Object> values) {
        return initialised(values, helper -> new InertiaWeightMover(boundaries, searchSpace, helper));
    }

    /**
     * Creates a mover with a helper that reads the values from a configuration and initialises it
     *   with the configuration.
     */
    private static <M extends AbstractMover<?>> M initialised(final Map<String, Object> values,
                                                              final Function<AttributeHelper, M> constructor) {
        final EObject configuration = Mockito.mock(EObject.class);
        final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
        values.forEach((name, value) -> Mockito.<Object>when(helper.lookup(configuration, name)).thenReturn(value));

        final M mover = constructor.apply(helper);
        mover.init(configuration);

        return mover;
    }

    private static EEnumLiteral literal(final String name) {
        final EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
        literal.setName(name);

        return literal;
    }

    /**
     * @param name The name of a literal of the DL enumeration {@code 'velocity-initialisation'}.
     * @return The literal.
     */
    public static EEnumLiteral velocityInitialisation(final String name) {
        return literal(name);
    }
}
