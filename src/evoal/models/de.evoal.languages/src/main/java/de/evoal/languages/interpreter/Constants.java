package de.evoal.languages.interpreter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import org.eclipse.emf.ecore.EObject;

import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;

/**
 * Follows the references to constants where a component needs the expression of a value and not the value.
 *   {@link #writtenValueOf} does the same as the function of that name of the Langium packages
 *   ({@code language/src/interpreter/attribute-values.ts}).
 */
public final class Constants {
    private Constants() {
    }

    private static void addContents(final EObject element,
                                    final Predicate<EObject> isLeftOut,
                                    final List<EObject> contents) {
        if(isLeftOut.test(element)) {
            return;
        }

        contents.add(element);
        element.eContents()
               .forEach(child -> addContents(child, isLeftOut, contents));
        if(element instanceof ValueDefinitionReference reference
                && reference.getDefinition() instanceof ConstantDefinition constant) {
            final Expression value = constant.getValue();
            addContents(value, isLeftOut, contents);
        }
    }

    /**
     * Finds what a part of a file uses, e.g. the data that it names. It walks into the value of each constant that
     *   the elements refer to, also through other constants, since the value is used as if it was written there.
     *
     * @param elements Elements of a parsed file. evoal-lang rejects a constant that uses itself.
     * @param isLeftOut Whether an element and its contents are left out.
     * @return The elements and their contents in the order of the file, each reference to a constant followed by the
     *   value of the constant and its contents. A constant that is used twice occurs twice.
     */
    public static List<EObject> contentsOf(final Collection<? extends EObject> elements,
                                           final Predicate<EObject> isLeftOut) {
        final List<EObject> contents = new ArrayList<>();
        elements.forEach(element -> addContents(element, isLeftOut, contents));

        return contents;
    }

    /**
     * @param expression An expression, e.g. the value of an attribute. evoal-lang rejects a constant that uses itself.
     * @return The expression that is written for the value: that of the constant that a reference leads to, also
     *   through other constants, or the expression itself.
     */
    public static Expression writtenValueOf(final Expression expression) {
        Expression current = expression;
        while(current instanceof ValueDefinitionReference reference
                && reference.getDefinition() instanceof ConstantDefinition constant) {
            current = constant.getValue();
        }

        return current;
    }
}
