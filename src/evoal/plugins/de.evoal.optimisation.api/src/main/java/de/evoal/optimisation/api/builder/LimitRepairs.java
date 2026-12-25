package de.evoal.optimisation.api.builder;

import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

/**
 * The minimal-subtree repair of a model that exceeds a depth, size or nesting limit (the reaction
 *   {@code repair} of {@code 'maximum-depth'}, {@code 'maximum-size'} and
 *   {@code 'maximum-nesting'}). It replaces the parts that exceed the limit by minimal subtrees of the
 *   {@link ModelBuilder#minimal minimal builder} and keeps the rest of the model. The repair is EvoAl's
 *   own: the literature on size and depth limits returns a parent, gives the offspring the worst fitness
 *   or retries the operation (Poli, Langdon and McPhee 2008, sec. 11.3.2), and no source repairs a
 *   nesting limit. Apart from the new objects, which the builder draws, the repair is deterministic:
 *   the class of a minimal subtree is drawn by the default weights among the smallest classes of its
 *   place that fit the depth limit (those of the smallest minimal depth if none fits it), and its
 *   attribute values are drawn.
 */
public final class LimitRepairs {
    /**
     * The depth limit of the minimal subtrees of the size and the nesting repair: their depth is not
     *   limited.
     */
    private static final int NO_DEPTH_LIMIT = Integer.MAX_VALUE / 2;

    private LimitRepairs() {
    }

    /**
     * @return The change to apply, {@code null} if there is none.
     */
    private static Change chooseChange(final EObject root, final long excess, final ModelTypes types) {
        Change smallestSufficient = null;
        Change largest = null;

        for(final EObject object : ModelTrees.objects(root)) {
            if(object == root) {
                continue;
            }

            final long subtreeSize = ModelTrees.size(object);
            final EClass place = ModelTrees.typeOfPlace(object);
            final boolean removable = isRemovable(object, types);
            final long minimalSubtreeSize = types.minimumSizeOfType(place);
            final Change[] changes = {
                    removable ? new Change(object, true, subtreeSize) : null,
                    new Change(object, false, subtreeSize - minimalSubtreeSize)
            };

            for(final Change change : changes) {
                if(change == null || change.saving() <= 0) {
                    continue;
                }

                final boolean sufficient = change.saving() >= excess;
                final boolean smallerSaving = smallestSufficient == null
                                              || change.saving() < smallestSufficient.saving();
                if(sufficient && smallerSaving) {
                    smallestSufficient = change;
                }
                if(largest == null || change.saving() > largest.saving()) {
                    largest = change;
                }
            }
        }

        return smallestSufficient != null ? smallestSufficient : largest;
    }

    /**
     * @return Whether the object is the value of an optional single-valued containment.
     */
    private static boolean isOptional(final EObject object, final ModelTypes types) {
        final EReference containment = object.eContainmentFeature();

        return !containment.isMany() && types.isOptional(containment);
    }

    /**
     * @return Whether the object is an element of a multi-valued containment above its minimal
     *   count.
     */
    private static boolean isRemovable(final EObject object, final ModelTypes types) {
        final EReference containment = object.eContainmentFeature();
        if(!containment.isMany()) {
            return false;
        }

        final EObject container = object.eContainer();
        final int count = ((List<?>) container.eGet(containment)).size();

        return count > types.minimumCount(containment);
    }

    private static void remove(final EObject object) {
        final EReference containment = object.eContainmentFeature();
        final EObject container = object.eContainer();
        if(!containment.isMany()) {
            container.eUnset(containment);

            return;
        }

        final List<?> elements = (List<?>) container.eGet(containment);
        elements.remove(object);
    }

    /**
     * Repairs a model deeper than the limit, in place. In pre-order, an object whose subtree is
     *   too deep stays if a tree of its class fits the limit, and its contents are repaired.
     *   Otherwise it is replaced by a minimal subtree that fits the limit. A replacement keeps
     *   the place and so the element counts. A content of a kept object whose place cannot fit
     *   at all is removed: an optional object or an array element above the minimal count.
     *
     * @param root The root of the model, whose tree is changed.
     * @param limit The largest depth of an object.
     * @param types The tables of the classes.
     * @param minimal Builds the minimal subtrees.
     * @return Whether the model fits the limit afterwards, {@code false} if the class of the root
     *   or the type of a place cannot fit.
     */
    public static boolean repairDepth(final @NonNull EObject root, final int limit, final @NonNull ModelTypes types,
                                      final @NonNull ModelBuilder minimal) {
        final EClass rootClass = root.eClass();
        if(!types.fitsDepth(rootClass, 0, limit)) {
            return false;
        }

        return repairDepth(root, 0, limit, types, minimal);
    }

    private static boolean repairDepth(final EObject object, final int depth, final int limit, final ModelTypes types,
                                       final ModelBuilder minimal) {
        if(depth + ModelTrees.height(object) <= limit) {
            return true;
        }

        final EClass objectClass = object.eClass();
        if(object.eContainer() != null && !types.fitsDepth(objectClass, depth, limit)) {
            final EClass place = ModelTrees.typeOfPlace(object);
            final EObject replacement = minimal.buildMinimal(place, depth, limit);
            ModelTrees.replace(object, replacement);

            return depth + ModelTrees.height(replacement) <= limit;
        }

        boolean fits = true;
        final List<EObject> contents = object.eContents();
        final List<EObject> children = List.copyOf(contents);
        for(final EObject child : children) {
            final EClass place = ModelTrees.typeOfPlace(child);
            final boolean placeCanFit = types.fitsDepthOfType(place, depth + 1, limit);
            if(placeCanFit) {
                fits &= repairDepth(child, depth + 1, limit, types, minimal);
            } else if(isRemovable(child, types) || isOptional(child, types)) {
                remove(child);
            } else {
                fits = false;
            }
        }

        return fits;
    }

    /**
     * Repairs a model that exceeds nesting limits, in place. In pre-order, an object stays if a tree
     *   of its class can keep the limits at its place, and its contents are repaired. Otherwise it is
     *   replaced by a minimal subtree that keeps the limits. This also replaces an object that does not
     *   count for a limit, but needs an object that the limits no longer allow. An object whose place
     *   allows no tree is removed: it is an optional object or an array element above the minimal
     *   count, since the object that contains it can keep the limits. A subtree that keeps the limits
     *   stays unchanged.
     *
     * @param root The root of the model, whose tree is changed.
     * @param limits The limits.
     * @param types The tables of the classes, without nesting limits.
     * @param minimal Builds the minimal subtrees.
     * @return Whether the model keeps the limits afterwards, {@code false} if the class of the root
     *   cannot keep them. Then the model stays unchanged.
     */
    public static boolean repairNesting(final @NonNull EObject root, final @NonNull NestingLimits limits,
                                        final @NonNull ModelTypes types, final @NonNull ModelBuilder minimal) {
        final List<Integer> left = limits.limits();
        if(limits.isKeptBy(root, left)) {
            return true;
        }

        final ModelTypes limited = types.withNestingLimits(limits);
        final EClass rootClass = root.eClass();
        if(!limited.canBuild(rootClass)) {
            return false;
        }

        return repairNestingOfContents(root, root, limits, limited, minimal);
    }

    private static boolean repairNesting(final EObject object, final EObject root, final NestingLimits limits,
                                         final ModelTypes limited, final ModelBuilder minimal) {
        final EObject container = object.eContainer();
        final List<Integer> left = limits.leftBelow(container, root);
        if(limits.isKeptBy(object, left)) {
            return true;
        }

        final EClass objectClass = object.eClass();
        final EClass typeOfPlace = ModelTrees.typeOfPlace(object);
        final ModelTypes place = limited.below(container, root);
        if(place.canBuild(objectClass)) {
            return repairNestingOfContents(object, root, limits, limited, minimal);
        }

        if(place.canBuildType(typeOfPlace)) {
            final int depth = ModelTrees.depthOf(object, root);
            final EObject replacement = minimal.buildMinimal(place, typeOfPlace, depth, NO_DEPTH_LIMIT);
            ModelTrees.replace(object, replacement);

            return true;
        }

        if(isRemovable(object, limited) || isOptional(object, limited)) {
            remove(object);

            return true;
        }

        return false;
    }

    private static boolean repairNestingOfContents(final EObject object, final EObject root, final NestingLimits limits,
                                                   final ModelTypes limited, final ModelBuilder minimal) {
        boolean keepsLimits = true;
        final List<EObject> contents = object.eContents();
        final List<EObject> children = List.copyOf(contents);
        for(final EObject child : children) {
            keepsLimits &= repairNesting(child, root, limits, limited, minimal);
        }

        return keepsLimits;
    }

    /**
     * Repairs a model larger than the limit, in place. As long as the model is too large, one
     *   change is applied: the removal of an element of a multi-valued containment above its
     *   minimal count, or the replacement of a subtree by a minimal subtree of its place. If a
     *   change saves at least the excess, the one that saves the least is applied, otherwise the
     *   one that saves the most. Ties are decided by the pre-order of the objects, a removal
     *   before a replacement of the same object.
     *
     * @param root The root of the model, whose tree is changed.
     * @param limit The largest number of objects.
     * @param types The tables of the classes.
     * @param minimal Builds the minimal subtrees.
     * @return Whether the model fits the limit afterwards, {@code false} if no change is left.
     */
    public static boolean repairSize(final @NonNull EObject root, final long limit, final @NonNull ModelTypes types,
                                     final @NonNull ModelBuilder minimal) {
        long size = ModelTrees.size(root);

        while(size > limit) {
            final long excess = size - limit;
            final Change change = chooseChange(root, excess, types);
            if(change == null) {
                return false;
            }

            final EObject changed = change.object();
            if(change.removal()) {
                remove(changed);
            } else {
                final int depth = ModelTrees.depthOf(changed, root);
                final EClass place = ModelTrees.typeOfPlace(changed);
                final EObject replacement = minimal.buildMinimal(place, depth, NO_DEPTH_LIMIT);
                ModelTrees.replace(changed, replacement);
            }

            size = ModelTrees.size(root);
        }

        return true;
    }

    /**
     * A change of the size repair.
     *
     * @param object The object that is removed or whose subtree is replaced.
     * @param removal Whether the object is removed. Otherwise its subtree is replaced.
     * @param saving The number of objects the change saves.
     */
    private record Change(EObject object, boolean removal, long saving) {
    }
}
