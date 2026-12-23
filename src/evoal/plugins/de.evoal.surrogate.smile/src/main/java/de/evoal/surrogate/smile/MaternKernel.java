package de.evoal.surrogate.smile;

import java.io.Serial;
import java.util.Locale;

import smile.math.MathEx;
import smile.math.kernel.MercerKernel;

import de.evoal.core.api.math.EvoalMath;

/**
 * The Matérn kernel of smoothness ν = 0.5, 1.5 or 2.5 with the length scale σ (Rasmussen and Williams 2006,
 *   section 4.2.1), with d = ‖u − v‖:
 * <ul>
 *   <li>ν = 0.5: k = exp(−d / σ),</li>
 *   <li>ν = 1.5: k = (1 + r) exp(−r) with r = √3 d / σ,</li>
 *   <li>ν = 2.5: k = (1 + r + r² / 3) exp(−r) with r = √5 d / σ.</li>
 * </ul>
 * It computes the same kernel values as Smile's {@code MaternKernel}, but the correct derivative ∂k/∂σ for
 *   ν = 1.5 and 2.5, which the fit of the hyperparameters of a Gaussian process needs: r² exp(−r) / σ and
 *   r² (1 + r) exp(−r) / (3σ). Smile 5.0.1 computes (2 + r) r exp(−r) / σ and (2 + 5r/3 + r²/3) r exp(−r) / σ.
 *   The fit keeps σ in [1e-5, 1e5] and does not fit ν.
 */
public final class MaternKernel implements MercerKernel<double[]> {
    /**
     * The lower bound of σ in the fit of the hyperparameters, as Smile's. The DL type {@code 'matérn'} in
     *   smile/ml.dl names it and warns about a starting value outside it.
     */
    private static final double LOWER_BOUND = 1e-5;

    @Serial
    private static final long serialVersionUID = 1L;

    private static final double SQRT3 = Math.sqrt(3.0);

    private static final double SQRT5 = Math.sqrt(5.0);

    /**
     * The upper bound of σ in the fit of the hyperparameters, as Smile's. The DL type {@code 'matérn'} in
     *   smile/ml.dl names it and warns about a starting value outside it.
     */
    private static final double UPPER_BOUND = 1e5;

    /**
     * The smoothness ν.
     */
    private final double nu;

    /**
     * The length scale σ.
     */
    private final double sigma;

    /**
     * Creates the kernel. The DL type {@code 'matérn'} in smile/ml.dl guarantees the preconditions σ > 0 and
     *   ν ∈ {0.5, 1.5, 2.5} for a configured kernel, and the fit of the hyperparameters keeps σ within its positive
     *   bounds.
     *
     * @param sigma The length scale σ > 0.
     * @param nu The smoothness ν: 0.5, 1.5 or 2.5.
     */
    public MaternKernel(final double sigma, final double nu) {
        this.sigma = sigma;
        this.nu = nu;
    }

    @Override
    public double[] hi() {
        return new double[] {UPPER_BOUND};
    }

    @Override
    public double[] hyperparameters() {
        return new double[] {sigma};
    }

    @Override
    public double k(final double[] u, final double[] v) {
        final double distance = MathEx.distance(u, v);

        return kg(distance)[0];
    }

    /**
     * @return The kernel value and ∂k/∂σ.
     */
    @Override
    public double[] kg(final double[] u, final double[] v) {
        final double distance = MathEx.distance(u, v);

        return kg(distance);
    }

    private double[] kg(final double distance) {
        final double d = distance / sigma;

        if(nu == 0.5) {
            final double k = EvoalMath.exp(-d);
            return new double[] {k, k * d / sigma};
        }

        if(nu == 1.5) {
            final double r = SQRT3 * d;
            final double e = EvoalMath.exp(-r);
            return new double[] {(1.0 + r) * e, r * r * e / sigma};
        }

        final double r = SQRT5 * d;
        final double e = EvoalMath.exp(-r);
        return new double[] {(1.0 + r + r * r / 3.0) * e, r * r * (1.0 + r) * e / (3.0 * sigma)};
    }

    @Override
    public double[] lo() {
        return new double[] {LOWER_BOUND};
    }

    /**
     * @param params The length scale σ.
     * @return The kernel with the length scale and the same smoothness.
     */
    @Override
    public MaternKernel of(final double[] params) {
        return new MaternKernel(params[0], nu);
    }

    /**
     * @return The length scale σ.
     */
    public double scale() {
        return sigma;
    }

    /**
     * @return The smoothness ν.
     */
    public double smoothness() {
        return nu;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "MaternKernel(%.4f, %.1f)", sigma, nu);
    }
}
