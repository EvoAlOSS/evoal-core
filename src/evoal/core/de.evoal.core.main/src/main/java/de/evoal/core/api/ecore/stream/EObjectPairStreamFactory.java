package de.evoal.core.api.ecore.stream;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.utils.Requirements;

/**
 * Factory for creating the perfect EObjectPair stream.
 *
 * Working with two EObjects is tricky as the EStructuralFeatures of these
 *   EStructuralFeatures are not equal (what we want).
 * <p>
 * A row without a value for a feature of either space (an unset feature, e.g. a missing value
 *   of an ARFF file) is left out, and a supplier reports the left-out rows once, when it is used
 *   first. A value equal to the default (0, 0.0, false) is a value, since the data attributes
 *   are unsettable (#355). If the spaces have different classes, each row is projected to both
 *   spaces by the names of the features, and a feature that the row lacks is an error.
 */
@Slf4j
public class EObjectPairStreamFactory {
    public static EObjectPairStreamSupplier createFromList(final @NonNull Space first,
                                                           final @NonNull Space second,
                                                           final @NonNull EObjectStreamSupplier base) {
        log.debug("Creating supplier for {} and {}.", first, second);

        if(first.getEClass() == second.getEClass()) {
            final List<EStructuralFeature> features = featuresOf(first, second);
            final AtomicBoolean reported = new AtomicBoolean();

            return () -> {
                if(!reported.getAndSet(true)) {
                    MissingValues.report(base, obj -> MissingValues.missing(obj, features));
                }

                return base.get()
                           .filter(obj -> MissingValues.complete(obj, features))
                           .map(obj -> new EObjectPair(obj, obj));
            };
        }

        final AtomicBoolean reported = new AtomicBoolean();

        return () -> {
            final List<EObjectPair> pairs = base.get()
                                                .map(point -> projectToBoth(point, first, second))
                                                .toList();
            if(!reported.getAndSet(true)) {
                MissingValues.report(pairs::stream, pair -> missing(pair, first, second));
            }

            return pairs.stream()
                        .filter(pair -> complete(pair, first, second));
        };
    }

    public static EObjectPairStreamSupplier createFromList(final @NonNull Space first,
                                                           final @NonNull Space second,
                                                           final @NonNull EObjectPairStreamSupplier base) {
        log.debug("Creating supplier for {} and {}.", first, second);

        if(first.getEClass() == second.getEClass()) {
            final AtomicBoolean reported = new AtomicBoolean();

            return () -> {
                if(!reported.getAndSet(true)) {
                    MissingValues.report(base, pair -> missing(pair, first, second));
                }

                return base.get()
                           .filter(pair -> complete(pair, first, second));
            };
        }
        throw new UnsupportedOperationException();
    }

    public static EObjectPairStreamSupplier createFromList(final @NonNull Space first,
                                                           final @NonNull Space second,
                                                           final @NonNull List<EObjectPair> base) {
        log.debug("Creating supplier for {} and {}.", first, second);

        if(first.getEClass() == second.getEClass()) {
            final AtomicBoolean reported = new AtomicBoolean();

            return () -> {
                if(!reported.getAndSet(true)) {
                    MissingValues.report(base::stream, pair -> missing(pair, first, second));
                }

                return base.stream()
                           .filter(pair -> complete(pair, first, second));
            };
        }

        throw new UnsupportedOperationException();
    }

    /**
     * @return The features of both spaces, each once, in the order of the spaces.
     */
    private static List<EStructuralFeature> featuresOf(final Space first, final Space second) {
        final List<EStructuralFeature> features = new ArrayList<>(first);
        second.stream()
              .filter(feature -> !features.contains(feature))
              .forEach(features::add);

        return features;
    }

    /**
     * @return {@code true} if the first object of the pair has a value for every feature of the
     *   first space and the second object for every feature of the second space.
     */
    private static boolean complete(final EObjectPair pair, final Space first, final Space second) {
        return MissingValues.complete(pair.getFirst(), first) && MissingValues.complete(pair.getSecond(), second);
    }

    /**
     * @return The features of the pair without a value, those of the first object first.
     */
    private static List<EStructuralFeature> missing(final EObjectPair pair, final Space first, final Space second) {
        final List<EStructuralFeature> missing = new ArrayList<>(MissingValues.missing(pair.getFirst(), first));
        MissingValues.missing(pair.getSecond(), second)
                     .stream()
                     .filter(feature -> !missing.contains(feature))
                     .forEach(missing::add);

        return missing;
    }

    /**
     * @param point An object whose class contains the features of the space by name (e.g.
     *   an object of a merged space).
     * @param space The space to project to.
     * @return A new object of the space with the values of the point. A feature without a value
     *   in the point stays unset.
     * @throws IllegalArgumentException if the point has no feature of a name of the space.
     */
    private static TypedEObject project(final EObject point, final Space space) {
        final TypedEObject projection = space.newEObject();
        final EClass pointClass = point.eClass();

        for(final EStructuralFeature feature : space) {
            final String name = feature.getName();
            final EStructuralFeature pointFeature = pointClass.getEStructuralFeature(name);

            if(pointFeature == null) {
                final String className = pointClass.getName();
                throw new IllegalArgumentException("The data have no feature '" + name + "' of the space " + space
                                                   + " (their class is '" + className + "').");
            }

            if(point.eIsSet(pointFeature)) {
                final Object value = point.eGet(pointFeature);
                projection.eSet(feature, value);
            }
        }

        return projection;
    }

    /**
     * @return The pair of the point's projections to the first and the second space.
     */
    private static EObjectPair projectToBoth(final EObject point, final Space first, final Space second) {
        final TypedEObject firstProjection = project(point, first);
        final TypedEObject secondProjection = project(point, second);

        return new EObjectPair(firstProjection, secondProjection);
    }
}
