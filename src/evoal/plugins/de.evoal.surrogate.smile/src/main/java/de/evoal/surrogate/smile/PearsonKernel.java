package de.evoal.surrogate.smile;

import java.io.Serial;
import java.util.Locale;

import smile.math.MathEx;
import smile.math.kernel.MercerKernel;

import de.evoal.core.api.math.EvoalMath;

/**
 * The Pearson VII universal kernel (Üstün, Melssen and Buydens 2006) with the width σ and the tailing factor ω:
 *   k(u, v) = (1 + C ‖u − v‖²)^(−ω) with C = 4 (2^(1/ω) − 1) / σ².
 * <p>
 * It computes the same kernel values as Smile's {@code PearsonKernel}, but the correct derivative
 *   ∂k/∂σ = 2 ω C ‖u − v‖² (1 + C ‖u − v‖²)^(−ω − 1) / σ, which the fit of the hyperparameters of a Gaussian process
 *   needs. Smile 5.0.1 computes it with the opposite sign and without ω. The fit keeps σ in [1e-5, 1e5] and does
 *   not fit ω.
 */
public final class PearsonKernel implements MercerKernel<double[]> {
    /**
     * The lower bound of σ in the fit of the hyperparameters, as Smile's. The DL type {@code 'pearson'} in
     *   smile/ml.dl names it and warns about a starting value outside it.
     */
    private static final double LOWER_BOUND = 1e-5;

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The upper bound of σ in the fit of the hyperparameters, as Smile's. The DL type {@code 'pearson'} in
     *   smile/ml.dl names it and warns about a starting value outside it.
     */
    private static final double UPPER_BOUND = 1e5;

    /**
     * The factor C = 4 (2^(1/ω) − 1) / σ².
     */
    private final double c;

    /**
     * The tailing factor ω.
     */
    private final double omega;

    /**
     * The width σ.
     */
    private final double sigma;

    /**
     * Creates the kernel.
     *
     * @param sigma The width σ.
     * @param omega The tailing factor ω.
     */
    public PearsonKernel(final double sigma, final double omega) {
        this.sigma = sigma;
        this.omega = omega;
        this.c = 4.0 * (EvoalMath.pow(2.0, 1.0 / omega) - 1.0) / (sigma * sigma);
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
        final double d = MathEx.squaredDistance(u, v);

        return EvoalMath.pow(1.0 + c * d, -omega);
    }

    /**
     * @return The kernel value and ∂k/∂σ.
     */
    @Override
    public double[] kg(final double[] u, final double[] v) {
        final double d = MathEx.squaredDistance(u, v);
        final double k = EvoalMath.pow(1.0 + c * d, -omega);
        final double dk = 2.0 * omega * c * d * EvoalMath.pow(1.0 + c * d, -omega - 1.0) / sigma;

        return new double[] {k, dk};
    }

    @Override
    public double[] lo() {
        return new double[] {LOWER_BOUND};
    }

    /**
     * @param params The width σ.
     * @return The kernel with the width and the same tailing factor.
     */
    @Override
    public PearsonKernel of(final double[] params) {
        return new PearsonKernel(params[0], omega);
    }

    /**
     * @return The tailing factor ω.
     */
    public double omega() {
        return omega;
    }

    /**
     * @return The width σ.
     */
    public double sigma() {
        return sigma;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "PearsonKernel(%.4f, %.4f)", sigma, omega);
    }
}
