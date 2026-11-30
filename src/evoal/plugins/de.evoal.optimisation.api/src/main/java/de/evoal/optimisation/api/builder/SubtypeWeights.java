package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;

import de.evoal.core.api.ecore.models.EcoreModels;

/**
 * The weights of the classes of the models when the builder chooses the concrete class of an
 *   abstract-typed place ({@code 'subtype-weights'} of a {@code 'tree-method'}). A weight names a
 *   class or one of its supertypes as the memory model names it ({@link EcoreModels#typeNameOf}:
 *   the qualified DL name, {@code <nsURI>#//<class>} for a class of an {@code .ecore} file). The
 *   weight of a class is the weight of the nearest named type among the class and its
 *   supertypes, 1 if none is named. A class of weight 0 is excluded: the builder never creates it.
 *
 * @param weights The weight per name, in the order of the configuration.
 * @param duplicates The names that the configuration gives more than once.
 */
public record SubtypeWeights(@NonNull Map<String, Double> weights, @NonNull List<String> duplicates) {
    /**
     * No weights: every class has the weight 1.
     */
    public static final SubtypeWeights NONE = new SubtypeWeights(Map.of(), List.of());

    /**
     * The weight of a class whose types are not named.
     */
    private static final double DEFAULT_WEIGHT = 1.0;

    public SubtypeWeights {
        weights = Collections.unmodifiableMap(new LinkedHashMap<>(weights));
        duplicates = List.copyOf(duplicates);
    }

    /**
     * @param names The configured names, in their order.
     * @param weights The configured weights, one per name.
     * @return The weights; a name given more than once keeps its first weight and is reported by
     *   {@link #problems}.
     */
    public static SubtypeWeights of(final @NonNull List<String> names, final @NonNull List<Double> weights) {
        if(names.size() != weights.size()) {
            throw new IllegalArgumentException("Every subtype needs one weight.");
        }

        final Map<String, Double> byName = new LinkedHashMap<>();
        final Set<String> duplicates = new LinkedHashSet<>();
        for(int i = 0; i < names.size(); i++) {
            if(byName.putIfAbsent(names.get(i), weights.get(i)) != null) {
                duplicates.add(names.get(i));
            }
        }

        return new SubtypeWeights(byName, new ArrayList<>(duplicates));
    }

    /**
     * @return {@code true} if no weight is configured, i.e. the builder draws uniformly.
     */
    public boolean isEmpty() {
        return weights.isEmpty();
    }

    /**
     * @param eClass A concrete class of a model.
     * @return {@code true} if the class has the weight 0.
     */
    public boolean excludes(final @NonNull EClass eClass) {
        return weightOf(eClass) == 0.0;
    }

    /**
     * @param eClass A concrete class of a model.
     * @return The weight of the nearest named type among the class and its supertypes, 1 if none
     *   is named.
     * @throws IllegalStateException if two named supertypes at the same distance have different
     *   weights ({@link #problems} reports it when the configuration is loaded).
     */
    public double weightOf(final @NonNull EClass eClass) {
        if(isEmpty()) {
            return DEFAULT_WEIGHT;
        }

        final Set<Double> nearest = nearestWeights(eClass);
        if(nearest.size() > 1) {
            throw new IllegalStateException("The supertypes of " + EcoreModels.typeNameOf(eClass) + " have different weights.");
        }

        return nearest.isEmpty() ? DEFAULT_WEIGHT : nearest.iterator().next();
    }

    /**
     * @param types The tables of the models without weights.
     * @return The problems of the weights for the models: a name that is no class or supertype of
     *   a class of the models, a name given more than once, a class whose nearest named supertypes
     *   have different weights.
     */
    public List<String> problems(final @NonNull ModelTypes types) {
        final List<String> problems = new ArrayList<>();
        if(isEmpty()) {
            return problems;
        }

        final Set<String> known = new LinkedHashSet<>();
        for(final EClass eClass : types.classes()) {
            known.add(EcoreModels.typeNameOf(eClass));
            eClass.getEAllSuperTypes()
                  .forEach(supertype -> known.add(EcoreModels.typeNameOf(supertype)));

            if(nearestWeights(eClass).size() > 1) {
                problems.add("the nearest supertypes of " + EcoreModels.typeNameOf(eClass) + " named in 'subtype-weights' have different weights");
            }
        }

        weights.keySet()
               .stream()
               .filter(name -> !known.contains(name))
               .map(name -> "'subtype-weights' names '" + name + "', which is no class of the models and no supertype of one")
               .forEach(problems::add);
        duplicates.stream()
                  .map(name -> "'subtype-weights' names '" + name + "' more than once")
                  .forEach(problems::add);

        return problems;
    }

    /**
     * @return The weights of the named types at the smallest distance from the class (the class
     *   itself has distance 0, its direct supertypes 1, ...); empty if no type is named.
     */
    private Set<Double> nearestWeights(final EClass eClass) {
        List<EClass> level = List.of(eClass);
        final Set<EClass> visited = new LinkedHashSet<>(level);

        while(!level.isEmpty()) {
            final Set<Double> found = new LinkedHashSet<>();
            for(final EClass type : level) {
                final Double weight = weights.get(EcoreModels.typeNameOf(type));
                if(weight != null) {
                    found.add(weight);
                }
            }

            if(!found.isEmpty()) {
                return found;
            }

            final List<EClass> next = new ArrayList<>();
            for(final EClass type : level) {
                type.getESuperTypes()
                    .stream()
                    .filter(visited::add)
                    .forEach(next::add);
            }
            level = next;
        }

        return Set.of();
    }
}
