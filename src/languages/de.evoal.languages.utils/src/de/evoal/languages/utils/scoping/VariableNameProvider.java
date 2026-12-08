package de.evoal.languages.utils.scoping;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.naming.DefaultDeclarativeQualifiedNameProvider;
import org.eclipse.xtext.naming.QualifiedName;

import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.generator.PipelineDefinition;

/**
 * The qualified names of the languages with variables. Of the variables, only a pipeline has a
 *   qualified name, so only pipelines are known in the whole module. A loop variable is found
 *   with {@link LoopVariableScopes}, and the learning task of a machine-learning module has no
 *   value that an expression could use.
 */
public class VariableNameProvider extends DefaultDeclarativeQualifiedNameProvider {
    @Override
    public QualifiedName getFullyQualifiedName(final EObject element) {
        if(element instanceof NamedVariable && !(element instanceof PipelineDefinition)) {
            return null;
        }

        return super.getFullyQualifiedName(element);
    }
}
