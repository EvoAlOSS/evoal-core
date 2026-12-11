package de.evoal.optimisation.gp.main;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.builder.ModelFeatures;
import de.evoal.optimisation.api.checks.AbstractCandidateCheck;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.models.AttributeNames;
import de.evoal.optimisation.api.run.Candidate;

/**
 * Fails a new candidate whose expression uses fewer than the configured number of different
 *   inputs (DL type {@code 'uses-variable'}), e.g. a constant expression. The inputs of an
 *   expression are the distinct values of its attributes marked with {@code @AttributeName}, the
 *   {@code 'input'} of its variables ({@link AttributeNames#valuesIn}). A {@code count} above the
 *   number of inputs of the problem stops the run at its start, since no expression could pass.
 */
@Dependent
@Named("de.evoal.optimisation.gp.genetic-programming.uses-variable")
public class UsesVariableCheck extends AbstractCandidateCheck {
    /**
     * The smallest number of different inputs.
     */
    private int count;

    @Inject
    private DynamicEClassProvider dynamicClasses;

    @Inject
    private AttributeHelper helper;

    /**
     * The search data with the expression.
     */
    private EReference model;

    /**
     * The names of the inputs of the run.
     */
    @Inject
    private AttributeNames names;

    @Inject @Named("search-space")
    private Space searchSpace;

    /**
     * Creates a check that is configured by {@link #init(EObject)}.
     */
    public UsesVariableCheck() {
    }

    /**
     * Creates a configured check, e.g., for tests.
     *
     * @param reaction The reaction to a failed candidate.
     * @param model The search data with the expression.
     * @param count The smallest number of different inputs.
     * @param names The names of the inputs of the run.
     */
    public UsesVariableCheck(final CheckReaction reaction, final EReference model, final int count,
                             final AttributeNames names) {
        super(reaction);
        this.model = model;
        this.count = count;
        this.names = names;
    }

    @Override
    public CheckPoint checkPoint() {
        return CheckPoint.NEW_CANDIDATES;
    }

    @Override
    protected void configure(final EObject configuration) throws InitializationException {
        final EStructuralFeature data = helper.lookup(configuration, "model");
        final EStructuralFeature found = searchSpace.find(data.getName()).orElse(null);
        if(!(found instanceof EReference reference)) {
            throw new InitializationException("The 'model' of 'uses-variable' has to be structured search data, but '"
                                              + data.getName() + "' is not.");
        }

        model = reference;
        count = helper.<Integer>lookup(configuration, "count");
        requireReachableCount(dynamicClasses);
    }

    /**
     * @return The distinct names that the marked attributes of the classes of the expressions can
     *   take, the inputs of the problem.
     * @throws InitializationException if a marked attribute cannot take a name.
     */
    Set<String> inputsOf(final DynamicEClassProvider classes) throws InitializationException {
        final Set<String> inputs = new LinkedHashSet<>();
        for(final EClass eClass : typesOf(classes)) {
            for(final EAttribute attribute : ModelFeatures.attributesOf(eClass)) {
                if(!names.isMarked(attribute)) {
                    continue;
                }

                final Optional<String> problem = names.problemOf(attribute);
                if(problem.isPresent()) {
                    throw new InitializationException("The inputs of the expressions of '" + model.getName()
                                                      + "' are unknown: " + problem.get() + ".");
                }

                inputs.addAll(names.namesOf(attribute));
            }
        }

        return inputs;
    }

    @Override
    public String name() {
        return "uses-variable";
    }

    /**
     * @return The number of different inputs that the tree uses.
     */
    int numberOfInputs(final EObject root) {
        return names.valuesIn(root).size();
    }

    /**
     * Checks that the expressions can use {@code count} different inputs.
     *
     * @param classes Gives the classes of the expressions.
     * @throws InitializationException if {@code count} is above the number of inputs of the
     *   problem, or the inputs are unknown.
     */
    void requireReachableCount(final DynamicEClassProvider classes) throws InitializationException {
        final Set<String> inputs = inputsOf(classes);
        if(count <= inputs.size()) {
            return;
        }

        final String listed = inputs.isEmpty() ? "none" : String.join(", ", inputs);
        throw new InitializationException("The 'count' of 'uses-variable' is " + count + ", but the expressions of '"
                                          + model.getName() + "' have only " + inputs.size() + " inputs (" + listed
                                          + "), so no expression could pass the check.");
    }

    @Override
    public Set<CheckReaction> supportedReactions() {
        return EnumSet.of(CheckReaction.WARN, CheckReaction.REPLACE, CheckReaction.RESAMPLE);
    }

    @Override
    public Optional<String> test(final Candidate candidate) {
        final EObject root = (EObject) candidate.input().eGet(model);
        final int used = root == null ? 0 : numberOfInputs(root);
        if(used >= count) {
            return Optional.empty();
        }

        return Optional.of("the expression '" + model.getName() + "' uses " + used + " different inputs, at least "
                           + count + " are required");
    }

    /**
     * @return The concrete classes that the expressions can contain: those of the type of the
     *   model and, transitively, of the types of their containments.
     */
    private Set<EClass> typesOf(final DynamicEClassProvider classes) {
        final Set<EClass> types = new LinkedHashSet<>();
        final Set<EClass> declaredTypes = new HashSet<>();
        final Deque<EClass> open = new ArrayDeque<>();
        open.add(model.getEReferenceType());

        while(!open.isEmpty()) {
            final EClass declared = open.removeFirst();
            if(!declaredTypes.add(declared)) {
                continue;
            }

            for(final EClass concrete : classes.concreteSubclassesOf(declared)) {
                if(types.add(concrete)) {
                    for(final EReference containment : ModelFeatures.containmentsOf(concrete)) {
                        open.addLast(containment.getEReferenceType());
                    }
                }
            }
        }

        return types;
    }
}
