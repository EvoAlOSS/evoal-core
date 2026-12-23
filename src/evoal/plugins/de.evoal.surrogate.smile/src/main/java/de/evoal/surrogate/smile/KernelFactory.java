package de.evoal.surrogate.smile;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import smile.math.kernel.GaussianKernel;
import smile.math.kernel.HyperbolicTangentKernel;
import smile.math.kernel.LaplacianKernel;
import smile.math.kernel.LinearKernel;
import smile.math.kernel.MercerKernel;
import smile.math.kernel.SumKernel;

import de.evoal.core.api.dynamic.DynamicEClassProvider;

/**
 * Builds the kernels of the SVR and the Gaussian process. A kernel is described by its kernel configuration, the
 *   map that {@link #toKernelConfiguration(EObject)} creates from the configured kernel and that the model files
 *   store: the DL type under {@value #TYPE_PARAMETER} and the attributes of the kernel under their names, a nested
 *   kernel of a {@code 'sum'} or {@code 'product'} as a nested map.
 */
@Slf4j
public final class KernelFactory {
    private static final String DEGREE_PARAMETER = "degree";

    /**
     * The DL type of the Hellinger kernel.
     */
    public static final String HELLINGER_TYPE = "de.evoal.surrogate.smile.ml.hellinger";

    /**
     * The attribute of the first kernel of a {@code 'sum'} or {@code 'product'}.
     */
    public static final String KERNEL_1_PARAMETER = "kernel-1";

    /**
     * The attribute of the second kernel of a {@code 'sum'} or {@code 'product'}.
     */
    public static final String KERNEL_2_PARAMETER = "kernel-2";

    /**
     * The attribute of the SVR and the Gaussian process that holds the kernel, also the key of the kernel
     *   configuration in the parameters of their model files.
     */
    public static final String KERNEL_PARAMETER = "kernel";

    private static final String NU_PARAMETER = "ν";

    private static final String OFFSET_PARAMETER = "offset";

    private static final String OMEGA_PARAMETER = "ω";

    private static final String SCALE_PARAMETER = "scale";

    /**
     * The attribute of the length scale σ of a kernel.
     */
    public static final String SIGMA_PARAMETER = "σ";

    /**
     * The key of the DL type in a kernel configuration.
     */
    public static final String TYPE_PARAMETER = "_type";

    private KernelFactory() {
    }

    @SuppressWarnings("unchecked")
    private static boolean isHellingerConfiguration(final Object nested) {
        return nested instanceof Map<?, ?> map && usesHellingerKernel((Map<String, Object>) map);
    }

    private static MercerKernel<double[]> toGaussianKernel(final Map<String, Object> parameters) {
        final double sigma = (double) parameters.get(SIGMA_PARAMETER);
        log.info("    parameter σ={}.", sigma);

        return new GaussianKernel(sigma);
    }

    /**
     * @param parameters The configuration of a {@code 'hellinger'} kernel, which has no parameters.
     * @return EvoAl's Hellinger kernel, which keeps itself when Smile sets its hyperparameters
     *   ({@link HellingerKernel}).
     */
    private static MercerKernel<double[]> toHellingerKernel(final Map<String, Object> parameters) {
        return new HellingerKernel();
    }

    /**
     * @param parameters The configuration of a {@code 'hyperbolic-tangent'} kernel: scale γ and offset λ of
     *   tanh(γ uᵀv + λ).
     * @return The hyperbolic tangent kernel.
     */
    private static MercerKernel<double[]> toHyperbolicTangentKernel(final Map<String, Object> parameters) {
        final double scale = (double) parameters.get(SCALE_PARAMETER);
        final double offset = (double) parameters.get(OFFSET_PARAMETER);

        log.info("    parameter scale is {} and offset is {}.", scale, offset);

        return new HyperbolicTangentKernel(scale, offset);
    }

    /**
     * @param configuration A kernel configuration (see {@link #toKernelConfiguration}).
     * @return The kernel.
     * @throws IllegalArgumentException if the kernel type is not supported or Smile rejects a parameter.
     */
    public static MercerKernel<double[]> toKernel(final Map<String, Object> configuration) {
        final String kernelType = (String) configuration.get(TYPE_PARAMETER);
        log.info("  Using kernel '{}'", kernelType);
        log.info("    parameters {}", configuration);

        return switch(kernelType) {
            case "de.evoal.surrogate.smile.ml.gaussian" -> toGaussianKernel(configuration);
            case HELLINGER_TYPE -> toHellingerKernel(configuration);
            case "de.evoal.surrogate.smile.ml.hyperbolic-tangent" -> toHyperbolicTangentKernel(configuration);
            case "de.evoal.surrogate.smile.ml.laplacian" -> toLaplacianKernel(configuration);
            case "de.evoal.surrogate.smile.ml.matérn" -> toMaternKernel(configuration);
            case "de.evoal.surrogate.smile.ml.linear" -> toLinearKernel(configuration);
            case "de.evoal.surrogate.smile.ml.pearson" -> toPearsonKernel(configuration);
            case "de.evoal.surrogate.smile.ml.polynomial" -> toPolynomialKernel(configuration);
            case "de.evoal.surrogate.smile.ml.sum" -> toSumKernel(configuration);
            case "de.evoal.surrogate.smile.ml.product" -> toProductKernel(configuration);
            default -> throw new IllegalArgumentException("The kernel " + kernelType + " is not supported.");
        };
    }

    /**
     * Converts a configured kernel into the kernel configuration that {@link #toKernel(Map)} builds the Smile kernel
     *   from and that the model file stores.
     *
     * @param kernel The configured kernel, an instance of a DL kernel type.
     * @return The kernel configuration: the DL type and the set attributes, a nested kernel as a nested map.
     */
    public static Map<String, Object> toKernelConfiguration(final EObject kernel) {
        final Map<String, Object> result = new HashMap<>();
        final String type = DynamicEClassProvider.dlTypeOf(kernel);
        result.put(TYPE_PARAMETER, type);

        for(final EStructuralFeature feature : kernel.eClass().getEAllStructuralFeatures()) {
            if(!kernel.eIsSet(feature)) {
                continue;
            }

            Object value = kernel.eGet(feature);
            if(value instanceof EObject nested) {
                value = toKernelConfiguration(nested);
            }

            result.put(feature.getName(), value);
        }

        return result;
    }

    /**
     * @param configuration A kernel configuration (see {@link #toKernelConfiguration}).
     * @return The name of the kernel for messages: its DL type in quotes, e.g. {@code 'gaussian'}, with the names of
     *   the kernels of a {@code 'sum'} or {@code 'product'} in parentheses, e.g. {@code 'sum'('linear', 'gaussian')}.
     */
    @SuppressWarnings("unchecked")
    public static String toKernelName(final Map<String, Object> configuration) {
        final String type = (String) configuration.get(TYPE_PARAMETER);
        final String name = "'" + type.substring(type.lastIndexOf('.') + 1) + "'";
        final Object first = configuration.get(KERNEL_1_PARAMETER);
        final Object second = configuration.get(KERNEL_2_PARAMETER);
        if(!(first instanceof Map<?, ?> firstMap) || !(second instanceof Map<?, ?> secondMap)) {
            return name;
        }

        final String firstName = toKernelName((Map<String, Object>) firstMap);
        final String secondName = toKernelName((Map<String, Object>) secondMap);

        return name + "(" + firstName + ", " + secondName + ")";
    }

    private static MercerKernel<double[]> toLaplacianKernel(final Map<String, Object> parameters) {
        final double sigma = (double) parameters.get(SIGMA_PARAMETER);

        log.info("    parameter σ is {}.", sigma);

        return new LaplacianKernel(sigma);
    }

    private static MercerKernel<double[]> toLinearKernel(final Map<String, Object> parameters) {
        return new LinearKernel();
    }

    /**
     * @param parameters The configuration of a {@code 'matérn'} kernel: length scale σ and smoothness ν.
     * @return EvoAl's Matérn kernel ({@link MaternKernel}), which rejects a ν other than 0.5, 1.5 and 2.5.
     */
    private static MercerKernel<double[]> toMaternKernel(final Map<String, Object> parameters) {
        final double sigma = (double) parameters.get(SIGMA_PARAMETER);
        final double nu = (double) parameters.get(NU_PARAMETER);
        log.info("    parameter σ={} and ν={}.", sigma, nu);

        return new MaternKernel(sigma, nu);
    }

    /**
     * @param parameters The configuration of a {@code 'pearson'} kernel: width σ and tailing factor ω.
     * @return EvoAl's Pearson VII universal kernel ({@link PearsonKernel}).
     */
    private static MercerKernel<double[]> toPearsonKernel(final Map<String, Object> parameters) {
        final double sigma = (double) parameters.get(SIGMA_PARAMETER);
        final double omega = (double) parameters.get(OMEGA_PARAMETER);
        log.info("    parameter σ={} and ω={}.", sigma, omega);

        return new PearsonKernel(sigma, omega);
    }

    /**
     * @param parameters The configuration of a {@code 'polynomial'} kernel: degree d, scale γ and offset λ of
     *   (γ uᵀv + λ)^d.
     * @return EvoAl's polynomial kernel ({@link PolynomialKernel}), which rejects a degree below 1 and a negative
     *   offset.
     */
    private static MercerKernel<double[]> toPolynomialKernel(final Map<String, Object> parameters) {
        final int degree = (int) parameters.get(DEGREE_PARAMETER);
        final double scale = (double) parameters.get(SCALE_PARAMETER);
        final double offset = (double) parameters.get(OFFSET_PARAMETER);

        log.info("    parameter degree is {}, scale is {}, and offset is {}.", degree, scale, offset);

        return new PolynomialKernel(degree, scale, offset);
    }

    @SuppressWarnings("unchecked")
    private static MercerKernel<double[]> toProductKernel(final Map<String, Object> parameters) {
        final Map<String, Object> k1Parameters = (Map<String, Object>) parameters.get(KERNEL_1_PARAMETER);
        final Map<String, Object> k2Parameters = (Map<String, Object>) parameters.get(KERNEL_2_PARAMETER);
        final MercerKernel<double[]> k1 = toKernel(k1Parameters);
        final MercerKernel<double[]> k2 = toKernel(k2Parameters);

        return new ProductKernel(k1, k2);
    }

    @SuppressWarnings("unchecked")
    private static MercerKernel<double[]> toSumKernel(final Map<String, Object> parameters) {
        final Map<String, Object> k1Parameters = (Map<String, Object>) parameters.get(KERNEL_1_PARAMETER);
        final Map<String, Object> k2Parameters = (Map<String, Object>) parameters.get(KERNEL_2_PARAMETER);
        final MercerKernel<double[]> k1 = toKernel(k1Parameters);
        final MercerKernel<double[]> k2 = toKernel(k2Parameters);

        return new SumKernel<>(k1, k2);
    }

    /**
     * @param configuration A kernel configuration (see {@link #toKernelConfiguration}).
     * @return Whether the kernel is a {@code 'hellinger'} kernel or combines one in a {@code 'sum'} or
     *   {@code 'product'}.
     */
    public static boolean usesHellingerKernel(final Map<String, Object> configuration) {
        if(HELLINGER_TYPE.equals(configuration.get(TYPE_PARAMETER))) {
            return true;
        }

        return Stream.of(KERNEL_1_PARAMETER, KERNEL_2_PARAMETER)
                     .map(configuration::get)
                     .anyMatch(KernelFactory::isHellingerConfiguration);
    }
}
