package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * The attribute values of a model candidate in a fixed order, the "genes" of a model for the value
 *   mutations: the objects in pre-order ({@link ModelTrees#objects}), per object its references to data
 *   of the problem and then its other attributes ({@link ModelFeatures#valuesOf}), one slot per element
 *   of a multi-valued attribute. An optional attribute without value is no slot, since giving it a
 *   value changes the structure of the model.
 */
public final class AttributeSlots {
    private AttributeSlots() {
    }

    /**
     * @param root The root of the model.
     * @param isOptional Whether a single-valued attribute may stay without value, e.g.
     *   {@link ModelTypes#isOptional}.
     * @return The slots of the model in their fixed order.
     */
    public static List<Slot> of(final @NonNull EObject root,
                                final @NonNull Predicate<EStructuralFeature> isOptional) {
        final List<Slot> slots = new ArrayList<>();

        for(final EObject object : ModelTrees.objects(root)) {
            final EClass objectClass = object.eClass();
            for(final EStructuralFeature attribute : ModelFeatures.valuesOf(objectClass)) {
                if(attribute.isMany()) {
                    final int count = ((List<?>) object.eGet(attribute)).size();
                    for(int index = 0; index < count; ++index) {
                        slots.add(new Slot(object, attribute, index));
                    }
                } else if(!isOptional.test(attribute) || object.eIsSet(attribute)) {
                    slots.add(new Slot(object, attribute, -1));
                }
            }
        }

        return slots;
    }

    /**
     * One attribute value of a model.
     *
     * @param object The object that holds the value.
     * @param attribute The attribute. A reference to data of the problem is an attribute in a class of a
     *   DL type and a reference in a class of an Ecore metamodel.
     * @param index The position in a multi-valued attribute, -1 for a single-valued one.
     */
    public record Slot(@NonNull EObject object, @NonNull EStructuralFeature attribute, int index) {
        /**
         * @return The value.
         */
        public Object get() {
            if(index < 0) {
                return object.eGet(attribute);
            }

            return values().get(index);
        }

        /**
         * @param value A value of the attribute.
         * @return Whether the slot is an element of a unique array and another element of the array holds
         *   the value.
         */
        public boolean isHeldByAnother(final Object value) {
            if(index < 0 || !attribute.isUnique()) {
                return false;
            }

            final List<Object> elements = values();
            for(int other = 0; other < elements.size(); ++other) {
                final Object element = elements.get(other);
                final boolean holdsValue = Objects.equals(element, value);
                if(other != index && holdsValue) {
                    return true;
                }
            }

            return false;
        }

        /**
         * Replaces the value. In a unique array (only in a class of an Ecore metamodel) the element stays
         *   unchanged if another element holds the value already ({@link #isHeldByAnother}), so a value
         *   mutation onto such a value has no effect.
         */
        public void set(final Object value) {
            if(index < 0) {
                object.eSet(attribute, value);
                return;
            }

            if(isHeldByAnother(value)) {
                return;
            }

            values().set(index, value);
        }

        @SuppressWarnings("unchecked")
        private List<Object> values() {
            return (List<Object>) object.eGet(attribute);
        }
    }
}
