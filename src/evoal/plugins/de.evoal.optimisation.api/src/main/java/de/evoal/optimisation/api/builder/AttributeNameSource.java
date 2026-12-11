package de.evoal.optimisation.api.builder;

import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;

/**
 * What the random builder needs to know about the string attributes of a model that take the
 *   names of attributes ({@code @AttributeName}): whether an attribute is marked, the names that
 *   a marked attribute can take in the run and why it cannot take any. {@link ValueDrawer} draws
 *   the values of the marked attributes from it. The DL front-end answers it from the marking
 *   and the data of the problem of the run ({@code AttributeNames} in {@code api.models}). Other
 *   front-ends can answer it from their own sources.
 */
public interface AttributeNameSource {
    /**
     * @param attribute An attribute of a model class.
     * @return {@code true} if the attribute is marked.
     * @throws IllegalStateException if the marking is invalid.
     */
    boolean isMarked(EAttribute attribute);

    /**
     * @param attribute A marked attribute that passes {@link #problemOf}.
     * @return The names the attribute can take, in their order.
     * @throws IllegalStateException with the reason of {@link #problemOf} if there are no names.
     */
    List<String> namesOf(EAttribute attribute);

    /**
     * @param attribute An attribute of a model class.
     * @return Why the marked attribute cannot take a name, e.g. it is no string or the run gives
     *   no names for it, with the attribute named by its quoted name, e.g. {@code 'input'}. Empty
     *   for a marked attribute that can take a name and for an attribute that is not marked.
     */
    default Optional<String> problemOf(final EAttribute attribute) {
        final String name = attribute.getName();
        final String subject = "'" + name + "'";

        return problemOf(attribute, subject);
    }

    /**
     * @param attribute An attribute of a model class.
     * @param subject The attribute as the message names it, e.g. {@code 'variable.input'}.
     * @return Why the marked attribute cannot take a name, e.g. it is no string or the run gives
     *   no names for it. Empty for a marked attribute that can take a name and for an attribute
     *   that is not marked.
     */
    Optional<String> problemOf(EAttribute attribute, String subject);
}
