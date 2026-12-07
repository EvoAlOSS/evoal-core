package de.evoal.surrogate.smile;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Kernel configurations as {@link KernelFactory#toKernelConfiguration} creates them, one for
 *   every kernel type of {@code ml.dl}.
 */
public final class KernelConfigurations {
    /**
     * One configuration per kernel type of {@code ml.dl}, by the name of the type.
     */
    public static final Map<String, Map<String, Object>> EVERY_KERNEL = everyKernel();

    private KernelConfigurations() {
    }

    private static Map<String, Map<String, Object>> everyKernel() {
        final Map<String, Map<String, Object>> kernels = new LinkedHashMap<>();
        kernels.put("linear", kernel("linear"));
        kernels.put("polynomial", kernel("polynomial", "degree", 2, "scale", 0.5, "offset", 1.0));
        kernels.put("gaussian", kernel("gaussian", "σ", 0.2));
        kernels.put("matérn", kernel("matérn", "σ", 0.2, "ν", 2.5));
        kernels.put("laplacian", kernel("laplacian", "σ", 0.2));
        kernels.put("hyperbolic-tangent", kernel("hyperbolic-tangent", "scale", 0.5, "offset", 1.0));
        kernels.put("pearson", kernel("pearson", "σ", 0.2, "ω", 1.0));
        kernels.put("hellinger", kernel("hellinger"));
        kernels.put("sum", kernel("sum", "kernel-1", kernel("hellinger"), "kernel-2", kernel("gaussian", "σ", 0.2)));
        kernels.put("product", kernel("product", "kernel-1", kernel("hellinger"),
                                      "kernel-2", kernel("gaussian", "σ", 0.2)));

        return kernels;
    }

    /**
     * @return The names of the kernel types that {@code ml.dl} defines, the subtypes of
     *   {@code kernel} that are not abstract.
     */
    public static List<String> kernelTypesOfTheDl() {
        final DefinitionModule module = LanguageHelper.loadFromClasspath("de/evoal/surrogate/smile/ml.dl");

        return module.getTypes()
                     .stream()
                     .filter(type -> !type.isAbstract())
                     .filter(KernelConfigurations::isKernel)
                     .map(ClassDefinition::getName)
                     .toList();
    }

    private static boolean isKernel(final ClassDefinition type) {
        for(ClassDefinition current = type.getSuperType(); current != null; current = current.getSuperType()) {
            if("kernel".equals(current.getName())) {
                return true;
            }
        }

        return false;
    }

    /**
     * @param type The name of the DL kernel type, e.g. {@code gaussian}.
     * @param namesAndValues The parameters, alternating name and value.
     * @return The kernel configuration as {@link KernelFactory#toKernelConfiguration} creates it.
     */
    public static Map<String, Object> kernel(final String type, final Object... namesAndValues) {
        final Map<String, Object> result = new HashMap<>();
        result.put(KernelFactory.TYPE_PARAMETER, "de.evoal.surrogate.smile.ml." + type);

        for(int i = 0; i < namesAndValues.length; i += 2) {
            result.put((String) namesAndValues[i], namesAndValues[i + 1]);
        }

        return result;
    }
}
