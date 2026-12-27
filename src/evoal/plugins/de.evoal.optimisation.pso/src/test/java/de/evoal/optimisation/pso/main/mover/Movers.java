package de.evoal.optimisation.pso.main.mover;

import java.lang.reflect.Field;
import java.util.Map;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;

import org.mockito.Mockito;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;

/**
 * Creates the movers for the tests, also of other packages, configured as {@code init} reads them
 *   from a valid configuration.
 */
public final class Movers {
    private Movers() {
    }

    /**
     * @param name The name of a literal of the DL enumeration {@code 'boundary-handling'}.
     * @return The literal.
     */
    public static EEnumLiteral boundaryHandling(final String name) {
        final EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
        literal.setName(name);

        return literal;
    }

    /**
     * @param configuration The configuration that the helper reads.
     * @param values The values of the attributes of the configuration, by name.
     * @return A helper that reads the values from the configuration.
     */
    public static AttributeHelper helper(final EObject configuration, final Map<String, Object> values) {
        final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
        values.forEach((name, value) -> Mockito.<Object>when(helper.lookup(configuration, name)).thenReturn(value));

        return helper;
    }

    /**
     * @return A basic mover with the boundary handling, the inertia from {@code inertiaStart} to
     *   {@code inertiaEnd} within {@code inertiaIterations} iterations and the coefficients.
     */
    public static BasicMover basicMover(final FeatureBoundaries boundaries,
                                        final Space searchSpace,
                                        final String boundaryHandling,
                                        final double inertiaStart,
                                        final double inertiaEnd,
                                        final int inertiaIterations,
                                        final double c1,
                                        final double c2) {
        final EObject configuration = Mockito.mock(EObject.class);
        final Map<String, Object> values = Map.of("boundary-handling", boundaryHandling(boundaryHandling));
        final AttributeHelper helper = helper(configuration, values);

        final BasicMover mover = new BasicMover(boundaries, searchSpace, helper);
        inject(mover, "wstart", inertiaStart);
        inject(mover, "wend", inertiaEnd);
        inject(mover, "inertiaIterations", inertiaIterations);
        inject(mover, "c1", c1);
        inject(mover, "c2", c2);
        mover.init(configuration);

        return mover;
    }

    /**
     * Sets a value that the mover still injects with {@code @ConfigurationValue}.
     */
    private static void inject(final Object target, final String name, final Object value) {
        try {
            final Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch(final ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
