package de.evoal.optimisation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelTypeSource;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.NestingLimits;
import de.evoal.optimisation.api.builder.SubtypeWeights;
import de.evoal.optimisation.api.builder.ValueDrawer;

/**
 * The types of a DL module for the tests of the nesting limits, by default the formulas with temporal
 *   operators of {@code formulas.dl}: their classes and tables, models built by hand or by the random
 *   builder, and a count of the nesting that does not use the classes under test.
 */
public final class FormulaTypes {
    private static final String FOLDER = "de/evoal/optimisation/test/models/";

    private static final String MODULES = "de.evoal.optimisation.test.models.";

    private final Map<String, EClass> classes = new HashMap<>();

    private final String module;

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    private final ValueDrawer values = new ValueDrawer(new FeatureBoundaries());

    /**
     * The formulas.
     */
    public FormulaTypes() {
        this("formulas");
    }

    /**
     * @param module The last segment of the name of the DL module.
     */
    public FormulaTypes(final String module) {
        this.module = module;

        final DefinitionModule definitions = LanguageHelper.loadFromClasspath(FOLDER + module + ".dl");
        for(final ClassDefinition type : definitions.getTypes()) {
            final EClass eClass = provider.toEClass(type);
            final String name = type.getName();
            classes.put(name, eClass);
        }
    }

    /**
     * @return The models of the first indexes, built with the settings from the seed.
     */
    public List<EObject> build(final String root, final BuildSettings settings, final int count, final long seed) {
        final ModelTypes types = types(root);
        final RandomGenerator random = random(seed);
        final ModelBuilder builder = new ModelBuilder(types, values, settings, random);
        final EClass rootType = eClass(root);

        final List<EObject> models = new ArrayList<>();
        for(int i = 0; i < count; i++) {
            final EObject model = builder.build(rootType, i);
            models.add(model);
        }

        return models;
    }

    /**
     * @return The class of the type.
     */
    public EClass eClass(final String type) {
        return classes.get(type);
    }

    /**
     * @param namesAndLimits The names of types of the module and their limits in turn.
     * @return The limits.
     */
    public NestingLimits limits(final Object... namesAndLimits) {
        final List<String> names = new ArrayList<>();
        final List<Integer> limits = new ArrayList<>();
        for(int i = 0; i < namesAndLimits.length; i += 2) {
            final String name = name((String) namesAndLimits[i]);
            names.add(name);
            limits.add((Integer) namesAndLimits[i + 1]);
        }

        return NestingLimits.of(names, limits);
    }

    /**
     * @return The qualified name of the type, as the memory model writes it.
     */
    public String name(final String type) {
        return MODULES + module + "." + type;
    }

    /**
     * Counts the nesting on its own, by the names of the classes and their supertypes.
     *
     * @param type The qualified name of a type.
     * @return The largest number of objects of the type on a path of the model.
     */
    public static int nestingOf(final EObject object, final String type) {
        final EClass eClass = object.eClass();
        final String className = EcoreModels.typeNameOf(eClass);
        final boolean counts = type.equals(className) || eClass.getEAllSuperTypes()
                                                               .stream()
                                                               .map(EcoreModels::typeNameOf)
                                                               .anyMatch(type::equals);
        final int own = counts ? 1 : 0;

        return own + object.eContents()
                           .stream()
                           .mapToInt(child -> nestingOf(child, type))
                           .max()
                           .orElse(0);
    }

    /**
     * Creates an object whose containments hold the children in the order of the class. An array takes
     *   all remaining children.
     */
    public EObject object(final String type, final EObject... children) {
        final EClass eClass = eClass(type);
        final EObject object = EcoreUtil.create(eClass);
        int next = 0;
        for(final EStructuralFeature containment : eClass.getEAllContainments()) {
            if(containment.isMany()) {
                @SuppressWarnings("unchecked")
                final List<EObject> elements = (List<EObject>) object.eGet(containment);
                while(next < children.length) {
                    elements.add(children[next]);
                    next++;
                }
            } else if(next < children.length) {
                object.eSet(containment, children[next]);
                next++;
            }
        }

        return object;
    }

    /**
     * @return The provider of the classes.
     */
    public DynamicEClassProvider provider() {
        return provider;
    }

    /**
     * @return A random generator for the seed.
     */
    public static RandomGenerator random(final long seed) {
        final RandomService service = RandomService.withSeed(seed);

        return service.random("de.evoal.optimisation.test.formulas");
    }

    /**
     * @return The structure of the tree, e.g. {@code negation(atom)}.
     */
    public static String structureOf(final EObject object) {
        final String name = object.eClass().getName();
        final List<String> children = object.eContents()
                                            .stream()
                                            .map(FormulaTypes::structureOf)
                                            .toList();

        return children.isEmpty() ? name : name + "(" + String.join(", ", children) + ")";
    }

    /**
     * @return New tables of the models with a root of the type.
     */
    public ModelTypes types(final String root) {
        final ModelTypeSource source = new ModelTypeSource() {
            @Override
            public List<EClass> concreteSubtypesOf(final EClass type) {
                return provider.concreteSubclassesOf(type);
            }

            @Override
            public boolean isOptional(final EStructuralFeature feature) {
                return DynamicEClassProvider.isOptional(feature);
            }
        };
        final EClass rootType = eClass(root);
        final List<EClass> roots = List.of(rootType);

        return new ModelTypes(source, values, roots);
    }

    /**
     * @return Draws the values of the attributes.
     */
    public ValueDrawer values() {
        return values;
    }

    /**
     * @param namesAndWeights The names of types of the module and their weights in turn.
     * @return The weights.
     */
    public SubtypeWeights weights(final Object... namesAndWeights) {
        final List<String> names = new ArrayList<>();
        final List<Double> weights = new ArrayList<>();
        for(int i = 0; i < namesAndWeights.length; i += 2) {
            final String name = name((String) namesAndWeights[i]);
            names.add(name);
            weights.add((Double) namesAndWeights[i + 1]);
        }

        return SubtypeWeights.of(names, weights);
    }
}
