package de.evoal.optimisation.main.fitness;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;
import de.evoal.optimisation.api.evaluation.WrappingFunction;

/**
 * An optimisation function whose parts compute different outputs of the same candidate,
 *   each with its own function (DL type {@code 'mixed-function'}), e.g. one objective from a
 *   surrogate model and one from a benchmark.
 * <p>
 * The parts run in their order on the candidate, in the task of the evaluation, so a part
 *   with noise draws from the task stream in a fixed order. The function copies the outputs
 *   that each part writes into one result. It is thread-safe iff all parts are, and it reports
 *   the sources of all parts: a call counts once for every source (see
 *   {@link EvaluationSourceProvider}).
 * <p>
 * The writes of the parts do not overlap and together cover every output of the optimisation
 *   space, and a part is no mixed function itself. Both are checked when the function is
 *   created, before the first evaluation.
 */
@Dependent
@Named("de.evoal.optimisation.core.mixed-function")
public class MixedFunction extends OptimisationFunctionImpl implements EvaluationSourceProvider, WrappingFunction {
    @Inject
    private AttributeHelper helper;

    @Inject
    @Named("optimisation-space")
    private Space optimisationSpace;

    /**
     * The parts, in the order in which they run.
     */
    private List<Part> parts = List.of();

    /**
     * Creates the function without configuration. CDI uses it before {@link #init(EObject)}.
     */
    public MixedFunction() {
    }

    /**
     * @param optimisationSpace The optimisation space whose outputs the parts deliver.
     * @param parts The parts, in the order in which they run.
     * @throws IllegalArgumentException if a part is a mixed function, writes an output that is
     *   not part of the optimisation space or that another part writes too, or if an output is
     *   written by no part.
     */
    public MixedFunction(final Space optimisationSpace, final List<Part> parts) {
        this.optimisationSpace = optimisationSpace;
        this.parts = requireValid(optimisationSpace, parts);
    }

    /**
     * @return The part of a {@code parts} entry of the configuration.
     */
    private Part createPart(final EObject configuration) {
        final EObject functionConfiguration = helper.lookup(configuration, "function");
        final OptimisationFunction function = BeanFactory.createComponent(OptimisationFunction.class,
                                                                          functionConfiguration);
        final List<EStructuralFeature> writes = helper.lookup(configuration, "writes");
        final List<String> names = writes.stream()
                                         .map(EStructuralFeature::getName)
                                         .toList();

        final EStructuralFeature countedAs = configuration.eClass().getEStructuralFeature("counted-as");
        if(!configuration.eIsSet(countedAs)) {
            return new Part(function, names);
        }

        final String source = helper.<EEnumLiteral>lookup(configuration, "counted-as")
                                    .getName();
        final Set<EvaluationSource> sources = toSources(source);

        return new Part(function, names, sources);
    }

    /**
     * @return The functions of the parts, in the order in which they run.
     */
    @Override
    public List<OptimisationFunction> delegates() {
        return parts.stream()
                    .map(Part::function)
                    .toList();
    }

    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        final TypedEObject result = optimisationSpace.newEObject();

        for(final Part part : parts) {
            final TypedEObject output = part.function().evaluate(candidate);

            for(final String name : part.writes()) {
                final EStructuralFeature source = output.eClass().getEStructuralFeature(name);
                final EStructuralFeature target = result.eClass().getEStructuralFeature(name);

                final Object value = output.eGet(source);
                result.eSet(target, value);
            }
        }

        return result;
    }

    @Override
    public Set<EvaluationSource> getEvaluationSources() {
        final Set<EvaluationSource> sources = EnumSet.noneOf(EvaluationSource.class);

        for(final Part part : parts) {
            final Set<EvaluationSource> partSources = part.sources();
            sources.addAll(partSources);
        }

        return sources;
    }

    @Override
    public MixedFunction init(final EObject configuration) {
        final List<EObject> configuredParts = helper.lookup(configuration, "parts");
        final List<Part> created = new ArrayList<>(configuredParts.size());

        for(final EObject partConfiguration : configuredParts) {
            final Part part = createPart(partConfiguration);
            created.add(part);
        }

        parts = requireValid(optimisationSpace, created);

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The parts run one after another in the task of the evaluation, so the function is
     *   thread-safe iff all parts are.
     */
    @Override
    public boolean isThreadSafe() {
        return parts.stream()
                    .allMatch(part -> part.function().isThreadSafe());
    }

    /**
     * @return The parts, in the order in which they run.
     */
    public List<Part> parts() {
        return parts;
    }

    private static List<Part> requireValid(final Space optimisationSpace, final List<Part> parts) {
        final Map<String, Integer> writer = new LinkedHashMap<>();
        final List<String> problems = new ArrayList<>();

        for(int index = 0; index < parts.size(); ++index) {
            final Part part = parts.get(index);
            final int number = index + 1;

            if(part.function() instanceof MixedFunction) {
                problems.add("part " + number + " is a 'mixed-function' itself, list its parts in the outer one "
                             + "instead");
            }

            for(final String name : part.writes()) {
                if(optimisationSpace.find(name).isEmpty()) {
                    problems.add("part " + number + " writes '" + name + "', which is no output of the optimisation "
                                 + "space");
                    continue;
                }

                final Integer previous = writer.putIfAbsent(name, number);
                if(previous != null) {
                    problems.add("'" + name + "' is written by part " + previous + " and part " + number);
                }
            }
        }

        final List<String> unwritten = new ArrayList<>();
        for(final EStructuralFeature output : optimisationSpace) {
            final String name = output.getName();
            if(!writer.containsKey(name)) {
                unwritten.add("'" + name + "'");
            }
        }
        if(!unwritten.isEmpty()) {
            final String outputs = String.join(", ", unwritten);
            problems.add("no part writes " + outputs);
        }

        if(!problems.isEmpty()) {
            final List<String> sentences = problems.stream()
                                                   .map(MixedFunction::toSentence)
                                                   .toList();
            final String text = String.join(" ", sentences);

            throw new IllegalArgumentException("The parts of the 'mixed-function' do not fit the optimisation space. "
                                               + text);
        }

        return List.copyOf(parts);
    }

    /**
     * @return The problem as a sentence: with an upper-case first letter and a full stop.
     */
    private static String toSentence(final String problem) {
        final char first = problem.charAt(0);
        final char upperCaseFirst = Character.toUpperCase(first);
        final String rest = problem.substring(1);

        return upperCaseFirst + rest + ".";
    }

    /**
     * @param name The name of a literal of the DL enum {@code 'evaluation-source'}.
     * @return The sources the literal stands for, empty for {@code none}.
     */
    static Set<EvaluationSource> toSources(final String name) {
        return switch(name) {
            case "real" -> Set.of(EvaluationSource.REAL);
            case "surrogate" -> Set.of(EvaluationSource.SURROGATE);
            case "none" -> Set.of();
            default -> throw new IllegalArgumentException("Unknown evaluation source '" + name + "'.");
        };
    }

    @Override
    public String toString() {
        return "mixed-function " + parts.stream()
                                         .map(part -> part.writes() + " " + part.sources())
                                         .toList();
    }

    /**
     * A part of the function.
     *
     * @param function The function that computes the outputs of the part.
     * @param writes The names of the outputs the part delivers.
     * @param sources The sources the part counts as, empty if it is not counted.
     */
    public record Part(OptimisationFunction function, List<String> writes, Set<EvaluationSource> sources) {
        /**
         * Creates a part that counts as the sources its function reports.
         */
        public Part(final OptimisationFunction function, final List<String> writes) {
            this(function, writes, EvaluationSource.of(function));
        }

        /**
         * Copies the outputs and the sources, so that the part cannot change.
         */
        public Part {
            writes = List.copyOf(writes);
            sources = Set.copyOf(sources);
        }
    }
}
