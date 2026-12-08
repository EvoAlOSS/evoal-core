package de.evoal.languages.utils.scoping;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.Scopes;

import de.evoal.languages.v202704.execution.ExecutionPackage;
import de.evoal.languages.v202704.execution.ForStatement;
import de.evoal.languages.v202704.execution.NamedVariable;

/**
 * The loop variables that an expression can name: those of the loops whose body contains the
 *   expression. The variable of an inner loop hides a variable of the same name of an outer loop
 *   and other values of that name. A loop variable is unknown outside its loop and in the range of
 *   its own loop.
 */
final class LoopVariableScopes {
    private LoopVariableScopes() {
    }

    /**
     * @param context An element that contains the reference, or the reference.
     * @param outer The values that are known around the element.
     * @return The values that are known in the element: if it is the body of a loop, also the
     *   variable of the loop.
     */
    static IScope in(final EObject context, final IScope outer) {
        final boolean isBody = context.eContainmentFeature() == ExecutionPackage.Literals.FOR_STATEMENT__BODY;
        if(!isBody || !(context.eContainer() instanceof ForStatement loop) || loop.getVar() == null) {
            return outer;
        }

        final NamedVariable variable = loop.getVar();

        return Scopes.scopeFor(List.of(variable), outer);
    }
}
