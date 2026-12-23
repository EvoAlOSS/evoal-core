package de.evoal.surrogate.smile;

import java.io.Serial;
import java.util.Arrays;
import java.util.stream.DoubleStream;

import smile.math.kernel.MercerKernel;

/**
 * The product kernel k(u, v) = k1(u, v) · k2(u, v) of two kernels, whose hyperparameters are those of k1 followed by
 *   those of k2.
 * <p>
 * It computes the same kernel values as Smile's {@code ProductKernel}, but the correct first entry k1 · k2 of
 *   {@link #kg}, which the fit of the hyperparameters of a Gaussian process takes as its kernel matrix. Smile 5.0.1
 *   puts k1 + k2 there, so its fit maximises the likelihood of the sum kernel.
 */
public final class ProductKernel implements MercerKernel<double[]> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The first kernel.
     */
    private final MercerKernel<double[]> k1;

    /**
     * The second kernel.
     */
    private final MercerKernel<double[]> k2;

    /**
     * Creates the kernel.
     *
     * @param k1 The first kernel.
     * @param k2 The second kernel.
     */
    public ProductKernel(final MercerKernel<double[]> k1, final MercerKernel<double[]> k2) {
        this.k1 = k1;
        this.k2 = k2;
    }

    private static double[] concat(final double[] first, final double[] second) {
        final DoubleStream head = Arrays.stream(first);
        final DoubleStream tail = Arrays.stream(second);

        return DoubleStream.concat(head, tail)
                           .toArray();
    }

    @Override
    public double[] hi() {
        return concat(k1.hi(), k2.hi());
    }

    @Override
    public double[] hyperparameters() {
        return concat(k1.hyperparameters(), k2.hyperparameters());
    }

    @Override
    public double k(final double[] u, final double[] v) {
        final double first = k1.k(u, v);
        final double second = k2.k(u, v);

        return first * second;
    }

    /**
     * @return k1 · k2, the derivatives of k1 times k2 and the derivatives of k2 times k1.
     */
    @Override
    public double[] kg(final double[] u, final double[] v) {
        final double[] first = k1.kg(u, v);
        final double[] second = k2.kg(u, v);
        final double[] result = new double[first.length + second.length - 1];

        result[0] = first[0] * second[0];
        for(int i = 1; i < first.length; ++i) {
            result[i] = first[i] * second[0];
        }
        for(int i = 1; i < second.length; ++i) {
            result[first.length + i - 1] = second[i] * first[0];
        }

        return result;
    }

    @Override
    public double[] lo() {
        return concat(k1.lo(), k2.lo());
    }

    /**
     * @param params The hyperparameters of k1 followed by those of k2.
     * @return The product of both kernels with their hyperparameters.
     */
    @Override
    public ProductKernel of(final double[] params) {
        final int split = k1.lo().length;
        final double[] second = Arrays.copyOfRange(params, split, params.length);
        final MercerKernel<double[]> first = k1.of(params);
        final MercerKernel<double[]> other = k2.of(second);

        return new ProductKernel(first, other);
    }

    @Override
    public String toString() {
        return "ProductKernel(" + k1 + ", " + k2 + ")";
    }
}
