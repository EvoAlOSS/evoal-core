package de.evoal.surrogate.smile;

import java.io.Serial;
import java.util.List;

import org.eclipse.emf.ecore.EStructuralFeature;

import smile.math.kernel.MercerKernel;

import de.evoal.models.core.ecore.Space;

/**
 * The Hellinger kernel k(u, v) = Σ √(u_i v_i) on non-negative vectors (Vedaldi and Zisserman
 *   2012, also called the Bhattacharyya kernel). It replaces Smile's {@code HellingerKernel},
 *   whose {@code of(double[])} returns a linear kernel, so that a Gaussian process with this
 *   kernel would become a linear one when Smile fits its hyperparameters or when the model is
 *   loaded. The kernel has no hyperparameters, so {@link #of(double[])} returns the kernel
 *   itself.
 * <p>
 * The kernel is only defined on non-negative vectors. A negative product u_i v_i is an error
 *   ({@link NegativeInputException}) instead of the NaN of its square root. The SVR and the
 *   Gaussian process check their prepared training inputs, so at prediction time the error comes
 *   from a prepared input outside the training range, e.g. from a search space whose bounds the
 *   preparation steps map below 0.
 */
public final class HellingerKernel implements MercerKernel<double[]> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * A negative product u_i v_i, which the kernel is not defined for. The model that uses the
     *   kernel names the input feature of the component.
     */
    public static final class NegativeInputException extends IllegalArgumentException {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * The index of the component with the negative product.
         */
        private final int component;

        /**
         * @param component The index of the component with the negative product.
         * @param u The value of the first vector.
         * @param v The value of the second vector.
         */
        public NegativeInputException(final int component, final double u, final double v) {
            super("The Hellinger kernel needs non-negative inputs, but component " + component
                  + " has the values " + u + " and " + v + ".");
            this.component = component;
        }

        /**
         * @return The index of the component with the negative product.
         */
        public int getComponent() {
            return component;
        }

        /**
         * @param model The model that uses the kernel, e.g. {@code the SVR}.
         * @param inputs The input features of the model, in the order of the components.
         * @param point The prepared input of the prediction.
         * @return The error for the prediction, naming the input feature of the component and its value.
         */
        public IllegalArgumentException toPredictionError(final String model, final Space inputs,
                                                          final double[] point) {
            final List<EStructuralFeature> features = List.copyOf(inputs);
            final String name = features.get(component)
                                        .getName();
            final double value = point[component];

            return new IllegalArgumentException("The Hellinger kernel of " + model + " needs non-negative inputs, but "
                                                + "the input '" + name + "' is " + value + " after the preparation "
                                                + "steps. The search space must keep the prepared inputs "
                                                + "non-negative.", this);
        }
    }

    /**
     * Creates the kernel, which has no parameters.
     */
    public HellingerKernel() {
    }

    /**
     * @return Σ √(u_i v_i).
     * @throws IllegalArgumentException if the vectors differ in length.
     * @throws NegativeInputException if a product u_i v_i is negative.
     */
    @Override
    public double k(final double[] u, final double[] v) {
        if(u.length != v.length) {
            throw new IllegalArgumentException("The Hellinger kernel needs vectors of the same length, but they have "
                                               + u.length + " and " + v.length + " components.");
        }

        double sum = 0.0;
        for(int i = 0; i < u.length; ++i) {
            final double product = u[i] * v[i];
            if(product < 0.0) {
                throw new NegativeInputException(i, u[i], v[i]);
            }
            sum += Math.sqrt(product);
        }

        return sum;
    }

    /**
     * @return The kernel value only, since the kernel has no hyperparameters.
     */
    @Override
    public double[] kg(final double[] u, final double[] v) {
        return new double[] {k(u, v)};
    }

    /**
     * @param params The hyperparameters, none for this kernel.
     * @return This kernel.
     */
    @Override
    public HellingerKernel of(final double[] params) {
        return this;
    }

    @Override
    public double[] hyperparameters() {
        return new double[0];
    }

    @Override
    public double[] lo() {
        return new double[0];
    }

    @Override
    public double[] hi() {
        return new double[0];
    }

    @Override
    public String toString() {
        return "HellingerKernel()";
    }
}
