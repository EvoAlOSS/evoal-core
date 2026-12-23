package de.evoal.surrogate.smile;

import java.io.Serial;
import java.util.Locale;

import smile.math.MathEx;
import smile.math.kernel.MercerKernel;

import de.evoal.core.api.math.EvoalMath;

/**
 * The polynomial kernel k(u, v) = (γ uᵀv + λ)^d with the degree d, the scale γ and the offset λ.
 * <p>
 * It computes the same kernel values as Smile's {@code PolynomialKernel}, but the correct derivatives
 *   ∂k/∂γ = d uᵀv (γ uᵀv + λ)^(d − 1) and ∂k/∂λ = d (γ uᵀv + λ)^(d − 1), which the fit of the hyperparameters of a
 *   Gaussian process needs. Smile 5.0.1 leaves out the factor d. The fit keeps γ in [0.01, 100] and λ in
 *   [1e-5, 1e5] and does not fit d.
 */
public final class PolynomialKernel implements MercerKernel<double[]> {
    /**
     * The lower bounds of γ and λ in the fit of the hyperparameters, as Smile's. The DL type {@code polynomial} in
     *   smile/ml.dl names them and warns about starting values outside them.
     */
    private static final double[] LOWER_BOUND = {1e-2, 1e-5};

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The upper bounds of γ and λ in the fit of the hyperparameters, as Smile's. The DL type {@code polynomial} in
     *   smile/ml.dl names them and warns about starting values outside them.
     */
    private static final double[] UPPER_BOUND = {1e2, 1e5};

    /**
     * The degree d.
     */
    private final int degree;

    /**
     * The offset λ.
     */
    private final double offset;

    /**
     * The scale γ.
     */
    private final double scale;

    /**
     * Creates the kernel. The DL type {@code polynomial} in smile/ml.dl guarantees the preconditions d ≥ 1, γ > 0 and
     *   λ ≥ 0 for a configured kernel, and the fit of the hyperparameters keeps γ and λ within its positive bounds.
     *
     * @param degree The degree d ≥ 1.
     * @param scale The scale γ > 0.
     * @param offset The offset λ ≥ 0.
     */
    public PolynomialKernel(final int degree, final double scale, final double offset) {
        this.degree = degree;
        this.scale = scale;
        this.offset = offset;
    }

    /**
     * @return The degree d.
     */
    public int degree() {
        return degree;
    }

    @Override
    public double[] hi() {
        return UPPER_BOUND.clone();
    }

    @Override
    public double[] hyperparameters() {
        return new double[] {scale, offset};
    }

    @Override
    public double k(final double[] u, final double[] v) {
        final double dot = MathEx.dot(u, v);

        return EvoalMath.pow(scale * dot + offset, degree);
    }

    /**
     * @return The kernel value, ∂k/∂γ and ∂k/∂λ.
     */
    @Override
    public double[] kg(final double[] u, final double[] v) {
        final double dot = MathEx.dot(u, v);
        final double base = scale * dot + offset;
        final double derivative = degree * EvoalMath.pow(base, degree - 1);

        return new double[] {EvoalMath.pow(base, degree), dot * derivative, derivative};
    }

    @Override
    public double[] lo() {
        return LOWER_BOUND.clone();
    }

    /**
     * @param params The scale γ and the offset λ.
     * @return The kernel with the scale, the offset and the same degree.
     */
    @Override
    public PolynomialKernel of(final double[] params) {
        return new PolynomialKernel(degree, params[0], params[1]);
    }

    /**
     * @return The offset λ.
     */
    public double offset() {
        return offset;
    }

    /**
     * @return The scale γ.
     */
    public double scale() {
        return scale;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "PolynomialKernel(%d, %.4f, %.4f)", degree, scale, offset);
    }
}
