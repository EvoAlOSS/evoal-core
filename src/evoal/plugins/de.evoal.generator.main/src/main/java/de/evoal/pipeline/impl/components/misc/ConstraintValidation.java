package de.evoal.pipeline.impl.components.misc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.TreeSet;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.languages.ExpressionText;
import de.evoal.core.api.validation.constraints.ConfiguredChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.api.validation.constraints.RuntimeChecker;
import de.evoal.core.api.validation.constraints.Severity;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDataDescription;
import de.evoal.languages.v202704.base.definitions.StructuredDataDescription;
import de.evoal.languages.v202704.base.definitions.TypedBaseDataDescription;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.ClassDefinitionReference;
import de.evoal.languages.v202704.base.types.Type;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.builder.ModelFeatures;
import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.ConstraintKind;
import de.evoal.optimisation.main.constraints.ConstraintCompiler;

import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineFilterImpl;

/**
 * Passes on the rows whose read data satisfy the constraints of their data description
 *   language (DDL) (DL type {@code 'constraint-validation'}):
 * <ul>
 *   <li>the annotations of the read data and of their data types that have a checker, e.g.
 *     {@code @LowerBoundary} and {@code @UpperBoundary}. For structured data
 *     ({@code data 'p' of instance T}), these are also the annotations of T and its super types,
 *     checked on the object of the row, and the annotations of the attributes of T, checked on
 *     the attribute values of the object. The objects that an attribute of declared type
 *     {@code instance U} or {@code array instance U} contains are checked in the same way by U,
 *     and so on down. An object is checked by the declared type, not by a subtype that it may
 *     have. A row or an attribute without an object passes the checks of its type. An
 *     attribute without a value is not checked. The attributes of DL types are not unsettable,
 *     so an attribute that the object does not set has its default, which is checked: the DL
 *     default, otherwise 0, {@code false} or the first literal of its enum. The values of an
 *     array of arrays are checked as nested lists.</li>
 *   <li>the declarations {@code constraint(comparison, "group")} of the DDL modules that
 *     declare the read data, compiled by the {@link ConstraintCompiler} of the optimisation:
 *     a row passes if g >= 0 (g > 0 for {@code <} and {@code >}).</li>
 * </ul>
 * The annotations are checked by the {@link RuntimeChecker}s of {@link ConstraintCheckers}. A
 *   violated annotation leads to the reaction to its {@code severity}
 *   ({@code 'error-reaction'}, {@code 'warning-reaction'}). A violated declaration has no
 *   severity and leads to the reaction to errors. The reactions are
 * <ul>
 *   <li>{@code drop}: the row is dropped.</li>
 *   <li>{@code keep}: the row is passed on, and at the end of the stream the step logs how
 *     many passed rows violated the constraint.</li>
 *   <li>{@code stop}: the run stops with the row and the violated constraint.</li>
 * </ul>
 * The step stops at start-up if an annotation cannot be checked at run time (e.g.
 *   {@code @Requires}, or a {@code @MultiVariateConstraint} with a path expression), if a
 *   constraint compares data that it does not read or if a constraint is an equality.
 */
@Slf4j
@Dependent
@Named("de.evoal.pipeline.misc.constraint-validation")
public class ConstraintValidation extends PipelineFilterImpl {
    /**
     * The DDL function that declares a constraint.
     */
    private static final String CONSTRAINT = "constraint";

    @Inject
    private ConstraintCheckers checkers;

    @Inject
    private ConstraintCompiler compiler;

    /**
     * The constraints of the DDL modules of the read data.
     */
    private List<Constraint> constraints = List.of();

    /**
     * The annotation checks of the read data.
     */
    private final List<DataChecks> dataChecks = new ArrayList<>();

    /**
     * The reaction to a violated annotation with severity error and to a violated declaration.
     */
    private RowReaction errorReaction = RowReaction.DROP;

    @Inject
    private EAnnotationHelper helper;

    /**
     * The passed rows that violated a constraint, by the violated constraint, in the order of
     *   their first violation.
     */
    private final Map<ViolatedConstraint, KeptViolations> kept = new LinkedHashMap<>();

    /**
     * The number of passed rows that had a read number without a value.
     */
    private long rowsWithUnsetNumbers;

    /**
     * The reaction to a violated annotation with severity warning.
     */
    private RowReaction warningReaction = RowReaction.KEEP;

    /**
     * Creates a filter that is configured by {@link #init(EObject)}.
     */
    public ConstraintValidation() {
    }

    /**
     * Creates a configured filter, e.g., for tests.
     *
     * @param maximumConsecutiveRejections The number of rows in a row that the filter may drop.
     * @param errorReaction The reaction to violated errors and declarations.
     * @param warningReaction The reaction to violated warnings.
     * @param checkers Creates the checkers of the annotations.
     * @param pipeline The space of the pipeline.
     * @param reads The data the step reads.
     * @throws InitializationException if a constraint cannot be checked.
     */
    ConstraintValidation(final int maximumConsecutiveRejections,
                         final RowReaction errorReaction,
                         final RowReaction warningReaction,
                         final ConstraintCheckers checkers,
                         final Space pipeline,
                         final Space reads) throws InitializationException {
        super("constraint-validation", maximumConsecutiveRejections);
        this.errorReaction = errorReaction;
        this.warningReaction = warningReaction;
        this.helper = new EAnnotationHelper();
        this.checkers = checkers;
        this.compiler = new ConstraintCompiler(helper);
        setFeatures(pipeline, reads, pipeline.subSpace(List.of()));
        configure();
    }

    /**
     * Checks the objects of an attribute value against the checks of their declared type.
     *
     * @param checks The checks of the declared type of the objects.
     * @param dimensions The number of array dimensions around the objects, 0 for a single object.
     * @param value The attribute value, an object or an array of objects.
     * @param subject The value for the messages, e.g. {@code 'r'.'shapes'}.
     * @param label The value for the labels of the violations, which has no array indices.
     * @param violations Collects the violations.
     */
    private void checkContained(final TypeChecks checks,
                                final int dimensions,
                                final Object value,
                                final String subject,
                                final String label,
                                final List<Violation> violations) {
        if(dimensions == 0) {
            if(value instanceof EObject object) {
                checkObject(checks, object, subject, label, violations);
            }

            return;
        }

        final List<?> elements;
        if(value instanceof EObject array && DynamicArrays.isArray(array)) {
            elements = DynamicArrays.valuesOf(array);
        } else if(value instanceof List<?> list) {
            elements = list;
        } else {
            return;
        }

        for(int index = 0; index < elements.size(); ++index) {
            checkContained(checks, dimensions - 1, elements.get(index), subject + "[" + index + "]", label,
                           violations);
        }
    }

    /**
     * Checks an object and the objects it contains against the checks of their declared types.
     *
     * @param checks The checks of the declared type of the object.
     * @param object The object.
     * @param subject The object for the messages, e.g. {@code 'r'.'shapes'[1]}.
     * @param label The object for the labels of the violations, e.g. {@code 'r'.'shapes'}.
     * @param violations Collects the violations.
     * @throws IllegalStateException if the object has no attribute of a checked name or a value
     *   cannot be checked.
     */
    private void checkObject(final TypeChecks checks,
                             final EObject object,
                             final String subject,
                             final String label,
                             final List<Violation> violations) {
        for(final AnnotationCheck check : checks.checks()) {
            violationOf(check, object, subject, label).ifPresent(violations::add);
        }

        for(final AttributeChecks attribute : checks.attributes()) {
            final EStructuralFeature feature = object.eClass().getEStructuralFeature(attribute.name());
            final String attributeSubject = subject + ".'" + attribute.name() + "'";
            final String attributeLabel = label + ".'" + attribute.name() + "'";
            if(feature == null) {
                throw new IllegalStateException("The data " + attributeSubject + " does not exist in the object of "
                                                + subject + ".");
            }

            final Object value = object.eGet(feature);
            if(value == null) {
                continue;
            }

            // an array of arrays holds array objects, which the checkers do not know
            final Object checkedValue = DynamicArrays.toJava(value);
            for(final AnnotationCheck check : attribute.checks()) {
                violationOf(check, checkedValue, attributeSubject, attributeLabel).ifPresent(violations::add);
            }

            if(attribute.type() != null) {
                checkContained(attribute.type(), attribute.dimensions(), value, attributeSubject, attributeLabel,
                               violations);
            }
        }
    }

    /**
     * Creates the checks of annotations.
     *
     * @return The checks of the annotations that have a checker.
     * @throws InitializationException if an annotation cannot be checked at run time.
     */
    private List<AnnotationCheck> checksOf(final List<Instance> annotations) throws InitializationException {
        final List<AnnotationCheck> result = new ArrayList<>();
        for(final Instance annotation : annotations) {
            final Optional<ConfiguredChecker<RuntimeChecker>> checker = checkers.forRuntime(annotation);
            if(checker.isPresent()) {
                final String name = annotation.getDefinition()
                                              .getName();
                final ConfiguredChecker<RuntimeChecker> configured = checker.get();
                result.add(new AnnotationCheck("@" + name, annotation, configured));
            }
        }

        return result;
    }

    private void configure() throws InitializationException {
        final Map<DataDescription, EStructuralFeature> features = readData(helper);
        final Map<ClassDefinition, TypeChecks> types = new HashMap<>();

        for(final Map.Entry<DataDescription, EStructuralFeature> entry : features.entrySet()) {
            readAnnotations(entry.getKey(), entry.getValue(), types);
        }

        readConstraints(features);
    }

    /**
     * @return The read data of the row, e.g. {@code {'a' = 1.2, 'r' = 'rectangle' {'width' = 1.0,
     *   'height' = 2.0}}}. A missing enum value is not shown as the first literal, which is its
     *   default.
     */
    private String describe(final TypedEObject row) {
        final StringJoiner values = new StringJoiner(", ", "{", "}");
        for(final EStructuralFeature feature : getReads()) {
            final boolean isMissingEnum = feature.getEType() instanceof EEnum && !row.eIsSet(feature);
            final Object value = row.eGet(feature);
            final String text = isMissingEnum ? "no value" : textOf(value);
            values.add("'" + feature.getName() + "' = " + text);
        }

        return values.toString();
    }

    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);
        errorReaction = reactionOf(configuration, "error-reaction");
        warningReaction = reactionOf(configuration, "warning-reaction");
        configure();

        return this;
    }

    /**
     * @return Whether the feature is a number that the row does not set. A row from a file leaves a missing value
     *   unset, and {@code eGet} would give 0 for it.
     */
    private static boolean isUnsetNumber(final TypedEObject row, final EStructuralFeature feature) {
        final boolean isNumber = EClassifierHelper.isNumeric(feature.getEType());

        return isNumber && !row.eIsSet(feature);
    }

    /**
     * @param label The violated constraint, e.g. {@code 'a' (@UpperBoundary)} or the text of a
     *   declaration in quotes.
     * @return The numbers of passed rows that violated the constraints with the label, one per
     *   constraint (two annotations of the same name on the same data have the same label), in
     *   the order of their first violation.
     */
    List<Long> keptViolations(final String label) {
        return kept.entrySet()
                   .stream()
                   .filter(entry -> entry.getKey().label().equals(label))
                   .map(entry -> entry.getValue().rows)
                   .toList();
    }

    /**
     * @return The warnings that the step logs at the end of the stream, one per violated
     *   constraint whose rows were passed on, e.g. {@code "'constraint-validation' kept 2 rows that
     *   violate 'a' (@UpperBoundary), the first row has 'a' that is 1.2, but must be <= 1.0
     *   (@UpperBoundary)."}.
     */
    List<String> keptWarnings() {
        return kept.entrySet()
                   .stream()
                   .map(entry -> warningOf(entry.getKey(), entry.getValue()))
                   .toList();
    }

    /**
     * Applies the reactions to the violations of a row: a stop stops the run, a drop drops the
     *   row, and only if neither occurs, the kept violations are counted once per row and
     *   violated constraint.
     *
     * @return Why the row is dropped, or empty if it is passed on.
     */
    private Optional<String> react(final TypedEObject row, final List<Violation> violations) {
        for(final Violation violation : violations) {
            if(violation.reaction() == RowReaction.STOP) {
                final String values = describe(row);

                throw new IllegalStateException("'constraint-validation' stops the run: the row " + values + " "
                                                + violation.message() + ".");
            }
        }

        for(final Violation violation : violations) {
            if(violation.reaction() == RowReaction.DROP) {
                return Optional.of(violation.message());
            }
        }

        // a row with several violations of one constraint, e.g. in elements of a list, counts once
        final Set<ViolatedConstraint> counted = new HashSet<>();
        for(final Violation violation : violations) {
            final ViolatedConstraint constraint = violation.constraint();
            if(!counted.add(constraint)) {
                continue;
            }

            final KeptViolations counter = kept.computeIfAbsent(constraint, ignored -> new KeptViolations());
            if(counter.rows == 0) {
                counter.first = violation.message();
            }

            ++counter.rows;
        }

        return Optional.empty();
    }

    private static RowReaction reactionOf(final EObject configuration, final String attribute)
            throws InitializationException {
        final EStructuralFeature feature = configuration.eClass().getEStructuralFeature(attribute);
        if(feature == null) {
            throw new InitializationException("'constraint-validation' has no attribute '" + attribute + "'.");
        }

        try {
            return RowReaction.of(configuration.eGet(feature));
        } catch(final IllegalArgumentException e) {
            throw new InitializationException("'" + attribute + "' of 'constraint-validation': " + e.getMessage(), e);
        }
    }

    /**
     * Creates the checks of the annotations of a read data: the annotations of the data and of
     *   its data type, and for structured data the checks of its declared type.
     *
     * @param types The checks of the declared types visited so far.
     * @throws InitializationException if an annotation cannot be checked at run time.
     */
    private void readAnnotations(final DataDescription description,
                                 final EStructuralFeature feature,
                                 final Map<ClassDefinition, TypeChecks> types) throws InitializationException {
        final List<Instance> annotations = new ArrayList<>(description.getConstraints());
        switch(description) {
            case TypedBaseDataDescription typed -> annotations.addAll(typed.getType().getConstraints());
            case EnumDataDescription enumData -> annotations.addAll(enumData.getType().getConstraints());
            default -> {}
        }

        final TypeChecks type = description instanceof StructuredDataDescription structured
                                ? typeChecksOf(structured.getType(), types)
                                : null;
        dataChecks.add(new DataChecks(feature, checksOf(annotations), type));
    }

    private void readConstraints(final Map<DataDescription, EStructuralFeature> features)
            throws InitializationException {
        for(final Call call : compiler.declarations(getReads())) {
            if(!CONSTRAINT.equals(call.getFunction().getName())) {
                continue;
            }

            final Set<String> unread = new TreeSet<>();
            call.eAllContents()
                .forEachRemaining(element -> element.eCrossReferences()
                                                    .stream()
                                                    .filter(DataDescription.class::isInstance)
                                                    .map(DataDescription.class::cast)
                                                    .filter(description -> !features.containsKey(description))
                                                    .forEach(description -> unread.add("'" + description.getName()
                                                                                       + "'")));

            if(!unread.isEmpty()) {
                final String text = ExpressionText.of(call);

                throw new InitializationException("The constraint '" + text + "' compares the data " + unread
                                                  + ", which the step does not read.");
            }
        }

        try {
            constraints = compiler.compile(getReads(), List.of()).all();
        } catch(final IllegalArgumentException e) {
            throw new InitializationException(e.getMessage(), e);
        }

        for(final Constraint constraint : constraints) {
            if(constraint.kind() == ConstraintKind.EQUALITY) {
                throw new InitializationException("The constraint '" + constraint.text() + "' is an equality, "
                                                  + "which generated data almost never satisfies exactly. Compute "
                                                  + "the dependent data in a step instead.");
            }
        }
    }

    @Override
    public void streamEnded() {
        super.streamEnded();

        keptWarnings().forEach(warning -> log.warn("{}", warning));
        unsetWarning().ifPresent(warning -> log.warn("{}", warning));
    }

    /**
     * @return The value as a reader of a message expects it: an object as its type name and the
     *   values of its attributes and contained objects, e.g. {@code 'rectangle' {'width' = 1.0,
     *   'height' = 2.0}}, an array of arrays as nested lists, an enum literal as its name, and data of
     *   the problem that a model refers to as the name of the data. An attribute without a value is left
     *   out.
     */
    private static String textOf(final Object value) {
        final Object converted = DynamicArrays.toJava(value);
        if(converted instanceof Enumerator literal) {
            return literal.getName();
        }

        if(converted instanceof List<?> elements) {
            final StringJoiner texts = new StringJoiner(", ", "[", "]");
            elements.stream()
                    .map(ConstraintValidation::textOf)
                    .forEach(texts::add);

            return texts.toString();
        }

        // a feature is an object of EMF itself, but a value of a reference to data
        if(converted instanceof EStructuralFeature data) {
            return data.getName();
        }

        if(!(converted instanceof EObject object)) {
            return String.valueOf(converted);
        }

        final EClass type = object.eClass();
        final String typeName = type.getName();
        final StringJoiner attributes = new StringJoiner(", ", "'" + typeName + "' {", "}");
        for(final EStructuralFeature feature : type.getEAllStructuralFeatures()) {
            final boolean isCrossReference = feature instanceof EReference reference
                                             && !reference.isContainment()
                                             && !ModelFeatures.isData(feature);
            final Object attributeValue = isCrossReference ? null : object.eGet(feature);
            if(attributeValue != null) {
                final String text = textOf(attributeValue);
                attributes.add("'" + feature.getName() + "' = " + text);
            }
        }

        return attributes.toString();
    }

    /**
     * @return The annotations of the type and of its super types.
     */
    private static List<Instance> typeAnnotationsOf(final ClassDefinition type) {
        final List<Instance> annotations = new ArrayList<>();
        for(ClassDefinition current = type; current != null; current = current.getSuperType()) {
            annotations.addAll(current.getConstraints());
        }

        return annotations;
    }

    /**
     * Creates the checks of a declared type once: the annotations of the type and of its super
     *   types on the object, the annotations of its attributes on their values and the checks of
     *   the declared types of the attributes that contain objects. An attribute that the type
     *   declares again has the annotations of its most specific declaration. A type that contains
     *   itself, directly or indirectly, refers to its own checks.
     *
     * @param types The checks of the declared types visited so far.
     * @throws InitializationException if an annotation cannot be checked at run time.
     */
    private TypeChecks typeChecksOf(final ClassDefinition type, final Map<ClassDefinition, TypeChecks> types)
            throws InitializationException {
        final TypeChecks visited = types.get(type);
        if(visited != null) {
            return visited;
        }

        final List<Instance> typeAnnotations = typeAnnotationsOf(type);
        final List<AnnotationCheck> typeChecks = checksOf(typeAnnotations);
        final TypeChecks result = new TypeChecks(typeChecks, new ArrayList<>());
        types.put(type, result);

        final Set<String> handled = new HashSet<>();
        // getAllAttributes returns the attributes of the most specific type first
        for(final AttributeDefinition attribute : type.getAllAttributes()) {
            if(!handled.add(attribute.getName())) {
                continue;
            }

            int dimensions = 0;
            Type elements = attribute.getType();
            while(elements instanceof ArrayType array) {
                ++dimensions;
                elements = array.getElements();
            }

            final TypeChecks contained = elements instanceof ClassDefinitionReference reference
                                         ? typeChecksOf(reference.getDefinition(), types)
                                         : null;
            final String name = attribute.getName();
            final List<Instance> annotations = attribute.getConstraints();
            final List<AnnotationCheck> attributeChecks = checksOf(annotations);
            final AttributeChecks checks = new AttributeChecks(name, attributeChecks, dimensions, contained);
            result.attributes()
                  .add(checks);
        }

        return result;
    }

    /**
     * @return The warning about the rows that had a read number without a value, empty if there was none.
     */
    Optional<String> unsetWarning() {
        if(rowsWithUnsetNumbers == 0) {
            return Optional.empty();
        }

        return Optional.of("'constraint-validation' passed " + rowsWithUnsetNumbers + " rows with read numbers "
                           + "without a value. Their annotations and the constraints that use them were not checked.");
    }

    /**
     * Checks the row. A read number without a value passes its annotations and every constraint that uses it, as a
     *   row without an object passes the checks of its type. Such a row is counted for the warning at the end if it
     *   passes.
     */
    @Override
    protected Optional<String> violation(final @NonNull TypedEObject row) {
        final List<Violation> violations = new ArrayList<>();
        for(final DataChecks data : dataChecks) {
            if(isUnsetNumber(row, data.feature())) {
                continue;
            }

            final Object value = row.eGet(data.feature());
            final String subject = "'" + data.feature().getName() + "'";
            if(data.type() != null && value == null) {
                continue;
            }

            for(final AnnotationCheck check : data.checks()) {
                violationOf(check, value, subject, subject).ifPresent(violations::add);
            }

            if(data.type() != null) {
                checkObject(data.type(), (EObject) value, subject, subject, violations);
            }
        }

        for(final Constraint constraint : constraints) {
            final boolean usesUnsetNumber = constraint.searchFeatures()
                                                      .stream()
                                                      .anyMatch(feature -> isUnsetNumber(row, feature));
            if(usesUnsetNumber) {
                continue;
            }

            final double g = constraint.valueOf(feature -> ((Number) row.eGet(feature)).doubleValue());
            final boolean satisfied = constraint.isStrict() ? g > 0.0 : g >= 0.0;

            if(!satisfied) {
                final String label = "'" + constraint.text() + "'";
                final ViolatedConstraint violated = new ViolatedConstraint(label, null);

                violations.add(new Violation(violated, "violates " + label, errorReaction));
            }
        }

        final Optional<String> reason = react(row, violations);
        final boolean hasUnsetNumber = getReads().stream()
                                                 .anyMatch(feature -> isUnsetNumber(row, feature));
        if(reason.isEmpty() && hasUnsetNumber) {
            ++rowsWithUnsetNumbers;
        }

        return reason;
    }

    /**
     * Checks a value against an annotation.
     *
     * @param subject The value for the messages, e.g. {@code 'r'.'shapes'[1].'width'}.
     * @param label The value for the label of the violation, e.g. {@code 'r'.'shapes'.'width'}.
     * @return The violation, empty if the value satisfies the annotation.
     * @throws IllegalStateException if the value cannot be checked against the annotation.
     */
    private Optional<Violation> violationOf(final AnnotationCheck check,
                                            final Object value,
                                            final String subject,
                                            final String label) {
        final ConstraintCheck result;
        try {
            result = check.checker()
                          .checker()
                          .checkRuntimeValue(value);
        } catch(final IllegalArgumentException e) {
            throw new IllegalStateException("The data " + subject + " cannot be checked against "
                                            + check.annotation() + ": " + e.getMessage(), e);
        }

        if(!(result instanceof ConstraintCheck.Violated violated)) {
            return Optional.empty();
        }

        final String message = "has " + subject + " that " + violated.message() + " (" + check.annotation() + ")";
        final boolean isWarning = check.checker().severity() == Severity.WARNING;
        final RowReaction reaction = isWarning ? warningReaction : errorReaction;

        final String constraintLabel = label + " (" + check.annotation() + ")";
        final ViolatedConstraint constraint = new ViolatedConstraint(constraintLabel, check.instance());

        return Optional.of(new Violation(constraint, message, reaction));
    }

    /**
     * @return The warning about the passed rows that violated the constraint.
     */
    private static String warningOf(final ViolatedConstraint constraint, final KeptViolations counter) {
        return "'constraint-validation' kept " + counter.rows + " rows that violate " + constraint.label()
               + ", the first row " + counter.first + ".";
    }

    /**
     * The reaction to a row that violates a constraint (DL enumeration {@code 'row-reaction'}).
     */
    enum RowReaction {
        /**
         * The row is dropped.
         */
        DROP,

        /**
         * The row is passed on, and the violation is counted.
         */
        KEEP,

        /**
         * The run stops.
         */
        STOP;

        /**
         * @param value A literal of the DL enumeration {@code 'row-reaction'} or its name.
         * @return The corresponding reaction.
         */
        static RowReaction of(final Object value) {
            final String name = value instanceof Enumerator literal ? literal.getName() : String.valueOf(value);
            for(final RowReaction reaction : values()) {
                if(reaction.name().toLowerCase(Locale.ROOT).equals(name)) {
                    return reaction;
                }
            }

            throw new IllegalArgumentException("Unknown row reaction '" + name + "'.");
        }
    }

    /**
     * An annotation with its checker.
     *
     * @param annotation The name of the annotation, e.g. {@code @LowerBoundary}.
     * @param instance The annotation in the DL or DDL file, which tells apart two annotations of
     *   the same name.
     * @param checker The configured checker with the annotation's severity.
     */
    private record AnnotationCheck(String annotation, Instance instance, ConfiguredChecker<RuntimeChecker> checker) {}

    /**
     * The checks of an attribute of a declared type.
     *
     * @param name The name of the attribute.
     * @param checks The checks of the annotations of the attribute on its value.
     * @param dimensions The number of array dimensions around the contained objects.
     * @param type The checks of the declared type of the contained objects, or {@code null} if the
     *   attribute contains no objects.
     */
    private record AttributeChecks(String name, List<AnnotationCheck> checks, int dimensions, TypeChecks type) {}

    /**
     * The checks of a read data.
     *
     * @param feature The read data.
     * @param checks The checks of the annotations of the data and of its data type on its value.
     * @param type The checks of the declared type of structured data, or {@code null} for other
     *   data. A row without an object for structured data passes all checks of the data.
     */
    private record DataChecks(EStructuralFeature feature, List<AnnotationCheck> checks, TypeChecks type) {}

    /**
     * The passed rows that violated one constraint.
     */
    private static final class KeptViolations {
        /**
         * The number of passed rows that violated the constraint.
         */
        private long rows;

        /**
         * The violation of the first such row, e.g. "has 'a' that is 1.2, but must be <= 1.0".
         */
        private String first;
    }

    /**
     * A violation of a row.
     *
     * @param constraint The violated constraint.
     * @param message Describes the violation.
     * @param reaction The reaction to it.
     */
    private record Violation(ViolatedConstraint constraint, String message, RowReaction reaction) {}

    /**
     * A violated constraint, by which the passed rows are counted.
     *
     * @param label The violated constraint for the messages, e.g. {@code 'a' (@UpperBoundary)}.
     * @param annotation The violated annotation, which tells apart two annotations of the same
     *   name on the same data, e.g. two {@code @MultiVariateConstraint}s of a type and its super
     *   type. {@code null} for a declaration, which its label names.
     */
    private record ViolatedConstraint(String label, Instance annotation) {}

    /**
     * The checks of a declared type, created once per type.
     *
     * @param checks The checks of the annotations of the type and its super types on the object.
     * @param attributes The checks of the attributes of the type.
     */
    private record TypeChecks(List<AnnotationCheck> checks, List<AttributeChecks> attributes) {}
}
