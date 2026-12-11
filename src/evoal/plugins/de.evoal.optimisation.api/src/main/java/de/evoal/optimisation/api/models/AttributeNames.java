package de.evoal.optimisation.api.models;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.builder.AttributeNameSource;
import de.evoal.optimisation.api.builder.ModelFeatures;

/**
 * The names that a marked string attribute of a model can take in a run ({@code @AttributeName},
 *   read by {@link AttributeNameMarks}): the names of the attributes of the type of the
 *   structured data that the marking names in the data of the problem ({@code given}). E.g.
 *   with {@code @AttributeName { 'problem-data' := "inputs"; }}, {@code given
 *   'my-regression' { inputs := data 'inputs'; }} and {@code data 'inputs' of instance
 *   'regression-inputs'}, the names are the attributes of {@code 'regression-inputs'}
 *   ({@code getEAllAttributes()}, in their order). A DL type and a class of an Ecore metamodel
 *   give their names the same way.
 * <p>
 * The problem of the run is read from the runtime model of the configuration
 *   ({@link OptimisationBlackboardEntries#OPTIMISATION_CONFIGURATION}) only when a marked attribute
 *   is met, so a run without marked attributes and without problem data neither reads it nor
 *   logs anything. The names are computed once per attribute of the problem data. An instance
 *   belongs to the component that created it, which every run creates anew, and it is safe for
 *   several threads. It is the {@link AttributeNameSource} from which the
 *   {@link de.evoal.optimisation.api.builder.ValueDrawer} of a run draws the names.
 */
@Dependent
public class AttributeNames implements AttributeNameSource {
    /**
     * The runtime model of the configuration, {@code null} for a test instance.
     */
    @Inject
    private Blackboard board;

    /**
     * Reads the markings.
     */
    @Inject
    private AttributeNameMarks marks;

    /**
     * The names or the reason why there are none, per attribute of the problem data.
     */
    private final Map<String, Names> namesByProblemData = new ConcurrentHashMap<>();

    /**
     * The problem of the run, read when it is first needed.
     */
    private Problem problem;

    /**
     * Whether {@link #problem} has been read.
     */
    private boolean problemRead;

    /**
     * Creates the bean.
     */
    public AttributeNames() {
    }

    /**
     * Creates the names of a problem without CDI, e.g., for tests.
     *
     * @param problem The problem of the run, {@code null} if there is none.
     * @param marks Reads the markings.
     */
    public AttributeNames(final Problem problem, final @NonNull AttributeNameMarks marks) {
        this.problem = problem;
        this.problemRead = true;
        this.marks = marks;
    }

    /**
     * @return The names of the attributes of the type, in their order.
     */
    private static List<String> attributeNamesOf(final EClass type) {
        return type.getEAllAttributes()
                   .stream()
                   .map(EAttribute::getName)
                   .toList();
    }

    /**
     * @return The names or why there are none for the attribute of the problem data.
     */
    private Names computeNames(final String problemData) {
        final Problem current = problem();
        if(current == null) {
            return Names.missing("the run has no problem");
        }

        final String problemName = current.getName();
        final EObject data = current.getProblemData();
        if(data == null) {
            return Names.missing("problem '" + problemName + "' gives no data ('given')");
        }

        final EClass dataClass = data.eClass();
        final String dataType = typeNameOf(dataClass);
        final EStructuralFeature feature = dataClass.getEStructuralFeature(problemData);
        if(feature == null) {
            return Names.missing("the data of problem '" + problemName + "' (type '" + dataType
                                 + "') has no attribute '" + problemData + "'");
        }

        final Object value = data.eGet(feature);
        if(value == null) {
            return Names.missing("'" + problemData + "' of the data of problem '" + problemName + "' has no value");
        }

        if(!(value instanceof EReference structured)) {
            return Names.missing("'" + problemData + "' of the data of problem '" + problemName
                                 + "' is no structured data (data '…' of instance T)");
        }

        final EClass type = structured.getEReferenceType();
        final List<String> names = attributeNamesOf(type);
        if(names.isEmpty()) {
            final String typeName = typeNameOf(type);
            return Names.missing("the type '" + typeName + "' of '" + problemData + "' of the data of problem '"
                                 + problemName + "' has no attributes");
        }

        final String source = "'" + problemData + "' of the data of problem '" + problemName + "'";

        return Names.of(names, source);
    }

    /**
     * @return {@code true} if the attribute is marked.
     * @throws IllegalStateException if the marking is invalid.
     */
    @Override
    public boolean isMarked(final @NonNull EAttribute attribute) {
        return marks.isMarked(attribute);
    }

    /**
     * @return {@code true} if the single-valued attribute may stay without value, as the random
     *   builder answers it ({@link ModelCandidates#types()}), which leaves it unset with a
     *   probability: an {@code optional} attribute of a DL type, or an attribute of an Ecore class
     *   with lower bound 0 and {@code unsettable} ({@link EcoreModelTypes#isOptionalFeature}).
     */
    private static boolean isOptional(final EAttribute attribute) {
        final EClass containingClass = attribute.getEContainingClass();
        final boolean isDlClass = DynamicEClassProvider.toClassDefinition(containingClass)
                                                       .isPresent();
        if(isDlClass) {
            return DynamicEClassProvider.isOptional(attribute);
        }

        return EcoreModelTypes.isOptionalFeature(attribute);
    }

    private static String nameOf(final EObject object, final EAttribute attribute) {
        final EClass eClass = object.eClass();

        return "'" + eClass.getName() + "." + attribute.getName() + "'";
    }

    /**
     * @return The names or why there are none for the marked attribute.
     */
    private Names namesFor(final EAttribute attribute) {
        final String problemData = marks.problemDataOf(attribute)
                                        .orElseThrow();

        return namesByProblemData.computeIfAbsent(problemData, this::computeNames);
    }

    /**
     * @param attribute A marked attribute that passes {@link #problemOf}.
     * @return The names the attribute can take, in their order.
     * @throws IllegalStateException with the reason of {@link #problemOf} if there are no names.
     */
    @Override
    public List<String> namesOf(final @NonNull EAttribute attribute) {
        final Optional<String> problem = problemOf(attribute);
        if(problem.isPresent()) {
            throw new IllegalStateException(problem.get() + ".");
        }

        return namesFor(attribute).names();
    }

    /**
     * @return The object and its contents in pre-order.
     */
    private static List<EObject> objectsOf(final EObject root) {
        final List<EObject> objects = new ArrayList<>();
        objects.add(root);
        root.eAllContents()
            .forEachRemaining(objects::add);

        return objects;
    }

    /**
     * @return The problem of the run, read from the runtime model when it is first needed.
     */
    private synchronized Problem problem() {
        if(!problemRead) {
            final Object configuration = board.getOrNull(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION);
            problem = configuration instanceof OptimisationModule module ? module.getProblem() : null;
            problemRead = true;
        }

        return problem;
    }

    /**
     * @param attribute An attribute of a model class.
     * @param subject The attribute as the message names it, e.g. {@code 'variable.input'}.
     * @return Why the marked attribute cannot take a name, e.g. {@code "'input' names attributes
     *   of 'inputs' of the problem data, but problem 'p' gives no data ('given')"}: it is no
     *   string, the problem gives no data, the data has no such attribute, the attribute holds
     *   no structured data or its type has no attributes. Empty for a marked attribute that can
     *   take a name and for an attribute that is not marked.
     */
    @Override
    public Optional<String> problemOf(final @NonNull EAttribute attribute, final @NonNull String subject) {
        final Optional<String> problemData = marks.problemDataOf(attribute);
        if(problemData.isEmpty()) {
            return Optional.empty();
        }

        final String start = subject + " names attributes of '" + problemData.get() + "' of the problem data, but ";
        final EClassifier type = attribute.getEType();
        if(!EClassifierHelper.isString(type)) {
            final String typeName = type.getName();

            return Optional.of(start + "has the type " + typeName + " instead of string");
        }

        return namesFor(attribute).problem()
                                  .map(problem -> start + problem);
    }

    /**
     * Checks the values of the marked attributes of a model that EvoAl did not draw, e.g. of an
     *   initial candidate given in the configuration or a file.
     *
     * @param root The root of the model, or a candidate that contains models.
     * @return The problems in the order of the objects (pre-order), each once: a value that names
     *   no attribute, e.g. {@code "'variable.input' has the value \"x9\", which names no attribute
     *   of 'inputs' of the data of problem 'p' (x0, x1)"}, a required single-valued marked
     *   attribute without a value, which names no attribute either, or a marked attribute without
     *   names (see {@link #problemOf}). An optional marked attribute may stay without value, as
     *   the random builder leaves it.
     */
    public List<String> problemsOf(final @NonNull EObject root) {
        final Set<String> problems = new LinkedHashSet<>();

        for(final EObject object : objectsOf(root)) {
            final EClass eClass = object.eClass();
            for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
                if(!(feature instanceof EAttribute attribute) || !isMarked(attribute)) {
                    continue;
                }

                final String name = nameOf(object, attribute);
                final Optional<String> problem = problemOf(attribute, name);
                if(problem.isPresent()) {
                    final String reason = problem.get();
                    problems.add(reason);
                    continue;
                }

                final Names names = namesFor(attribute);
                final List<String> known = names.names();
                final String listed = String.join(", ", known);
                final String source = names.source();
                final List<Object> values = valuesOf(object, attribute);
                final boolean isRequired = !attribute.isMany() && !isOptional(attribute);
                final boolean lacksRequiredValue = isRequired && values.isEmpty();
                if(lacksRequiredValue) {
                    problems.add(name + " has no value, so it names no attribute of " + source + " (" + listed + ")");
                }

                for(final Object value : values) {
                    if(!known.contains(value)) {
                        problems.add(name + " has the value \"" + value + "\", which names no attribute of "
                                     + source + " (" + listed + ")");
                    }
                }
            }
        }

        return new ArrayList<>(problems);
    }

    private static String typeNameOf(final EClass eClass) {
        return DynamicEClassProvider.toClassDefinition(eClass).isPresent() ? DynamicEClassProvider.dlTypeOf(eClass)
                                                                            : eClass.getName();
    }

    /**
     * Reads only the markings, never the problem data.
     *
     * @param root The root of a model.
     * @return The distinct values of the marked attributes of the model, in the order of the
     *   objects (pre-order), e.g. the inputs that an expression of genetic programming uses.
     */
    public Set<String> valuesIn(final @NonNull EObject root) {
        final Set<String> values = new LinkedHashSet<>();

        for(final EObject object : objectsOf(root)) {
            final EClass eClass = object.eClass();
            for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
                if(feature instanceof EAttribute attribute && isMarked(attribute)) {
                    valuesOf(object, attribute).stream()
                                               .map(String::valueOf)
                                               .forEach(values::add);
                }
            }
        }

        return values;
    }

    /**
     * @return The values of the attribute of the object, none if a single-valued one has no value.
     *   A value equal to the default of the attribute counts, since EMF cannot tell it from an
     *   unset one.
     */
    private static List<Object> valuesOf(final EObject object, final EAttribute attribute) {
        if(attribute.isMany()) {
            final List<?> values = (List<?>) object.eGet(attribute);

            return new ArrayList<>(values);
        }

        final Object value = object.eGet(attribute);

        return value == null ? List.of() : List.of(value);
    }

    /**
     * The names of an attribute of the problem data, or why there are none.
     *
     * @param names The names, empty if there are none.
     * @param source The attribute of the problem data that gives the names, for messages.
     * @param reason Why there are no names, {@code null} if there are.
     */
    private record Names(List<String> names, String source, String reason) {
        private static Names missing(final String reason) {
            return new Names(List.of(), null, reason);
        }

        private static Names of(final List<String> names, final String source) {
            return new Names(List.copyOf(names), source, null);
        }

        private Optional<String> problem() {
            return Optional.ofNullable(reason);
        }
    }
}
