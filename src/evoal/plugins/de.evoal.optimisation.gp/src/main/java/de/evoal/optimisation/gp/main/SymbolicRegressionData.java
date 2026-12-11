package de.evoal.optimisation.gp.main;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.cdi.RunScoped;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.validation.constraints.ConfiguredChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.api.validation.constraints.RuntimeChecker;
import de.evoal.core.api.validation.constraints.Severity;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.model.AbstractProblemDataProvider;

/**
 * The provider of the problem data {@code 'symbolic-regression'}: it reads the fitness cases at
 *   the start of every run and checks them. The inputs are the attributes of the type of the
 *   structured data {@code inputs} (e.g. {@code data 'inputs' of instance 'regression-inputs'}),
 *   in their order, and the table has a column per input and a column of the {@code 'target'},
 *   named like them.
 * <p>
 * Every row is checked against the annotations of the type of the inputs, as
 *   {@code 'constraint-validation'} checks structured data: the annotations of each attribute on
 *   its value (e.g. the boundaries) and the annotations of the type and its supertypes on an
 *   object of the type with the values of the row (e.g. a {@code @MultiVariateConstraint}). The
 *   checkers are created at the start ({@link ConstraintCheckers#forRuntime}), so an annotation
 *   that cannot be checked at run time stops the run before the first row. The severity of a
 *   violated annotation decides: {@code error} stops the run with the file, the row and the
 *   annotation in the message, {@code warning} keeps the row. After the check, one warning per
 *   violated annotation names the number of kept rows, the first of them and the first
 *   violation. Two annotations of the same name, e.g. on the type and on a supertype, give two
 *   warnings. An {@code error} logs the warnings of the rows before it first. The fitness cases
 *   are part of the problem, so no row is dropped. A type of an Ecore metamodel has no
 *   annotations to check.
 * <p>
 * The prepared data does not change after {@link #prepare}, so the threads of a run can share
 *   it. {@link SymbolicRegressionFitness} reads its arrays without copying them.
 */
@RunScoped
@Named("de.evoal.optimisation.gp.genetic-programming.symbolic-regression")
@Slf4j
public class SymbolicRegressionData extends AbstractProblemDataProvider {
    /**
     * The most rows that a warning about kept rows lists.
     */
    private static final int LISTED_ROWS = 5;

    /**
     * The name of the DL type for messages.
     */
    private static final String NAME = "'symbolic-regression'";

    /**
     * Creates the checkers of the annotations of the inputs.
     */
    @Inject
    private ConstraintCheckers checkers;

    /**
     * The names of the inputs with their positions in a row of {@link #inputs}.
     */
    private Map<String, Integer> columns;

    /**
     * The file of the fitness cases.
     */
    private File file;

    @Inject
    private AttributeHelper helper;

    /**
     * The fitness cases.
     */
    private ReferenceTable table;

    /**
     * The warnings about the kept rows of the last {@link #prepare}, one per violated annotation.
     */
    private List<String> warnings = List.of();

    /**
     * Creates the provider, which CDI initialises.
     */
    public SymbolicRegressionData() {
    }

    /**
     * Creates a provider without CDI, e.g., for tests.
     *
     * @param helper Reads the configuration.
     * @param checkers Creates the checkers of the annotations of the inputs.
     */
    public SymbolicRegressionData(final AttributeHelper helper, final ConstraintCheckers checkers) {
        this.helper = helper;
        this.checkers = checkers;
    }

    /**
     * Checks a value of a row against an annotation: stops at a violation of severity
     *   {@code error} and counts one of severity {@code warning}.
     *
     * @param kept The kept rows by the violated annotation.
     * @throws InitializationException if the value violates the annotation with severity
     *   {@code error} or cannot be checked against it.
     */
    private void check(final AnnotationCheck check,
                       final Object value,
                       final int rowNumber,
                       final Map<Instance, KeptRows> kept) throws InitializationException {
        final ConstraintCheck result;
        try {
            result = check.checker()
                          .checker()
                          .checkRuntimeValue(value);
        } catch(final IllegalArgumentException e) {
            throw new InitializationException("Row " + rowNumber + " of the fitness cases '" + file + "' cannot be "
                                              + "checked against " + check.annotation() + " of " + check.subject()
                                              + ": " + e.getMessage(), e);
        }

        if(!(result instanceof ConstraintCheck.Violated violated)) {
            return;
        }

        final String violation = "has " + check.subject() + " that " + violated.message();
        if(check.checker().severity() == Severity.WARNING) {
            final String label = check.annotation() + " of " + check.subject();
            final Instance annotation = check.instance();
            kept.computeIfAbsent(annotation, ignored -> new KeptRows(label, violation))
                .add(rowNumber);

            return;
        }

        throw new InitializationException("Row " + rowNumber + " of the fitness cases '" + file + "' " + violation
                                          + " (" + check.annotation() + ").");
    }

    /**
     * Checks the rows against the annotations of the type of the inputs.
     *
     * @param kept Collects the kept rows by the violated annotation.
     * @throws InitializationException at the first violation of an annotation of severity
     *   {@code error}, or if a value cannot be checked.
     */
    private void checkEachRow(final List<TypedEObject> rows,
                              final Space space,
                              final EClass inputType,
                              final InputChecks checks,
                              final Map<Instance, KeptRows> kept) throws InitializationException {
        for(int i = 0; i < rows.size(); ++i) {
            final TypedEObject row = rows.get(i);
            final int rowNumber = i + 1;

            for(final Map.Entry<String, List<AnnotationCheck>> attribute : checks.attributes().entrySet()) {
                final String name = attribute.getKey();
                final EStructuralFeature column = space.find(name)
                                                       .orElseThrow();
                final Object value = row.eGet(column);
                for(final AnnotationCheck check : attribute.getValue()) {
                    check(check, value, rowNumber, kept);
                }
            }

            if(!checks.type().isEmpty()) {
                final EObject inputs = inputsOf(row, space, inputType);
                for(final AnnotationCheck check : checks.type()) {
                    check(check, inputs, rowNumber, kept);
                }
            }
        }
    }

    /**
     * Checks the rows against the annotations of the type of the inputs.
     *
     * @return The warnings about the kept rows, one per violated annotation of severity
     *   {@code warning}.
     * @throws InitializationException at the first violation of an annotation of severity
     *   {@code error}, or if a value cannot be checked, after logging the warnings about the rows
     *   before it.
     */
    private List<String> checkRows(final List<TypedEObject> rows,
                                   final Space space,
                                   final EClass inputType,
                                   final InputChecks checks) throws InitializationException {
        if(checks.isEmpty()) {
            return List.of();
        }

        final Map<Instance, KeptRows> kept = new LinkedHashMap<>();
        try {
            checkEachRow(rows, space, inputType, checks, kept);
        } catch(final InitializationException e) {
            final List<String> warningsBefore = warningsOf(kept);
            warningsBefore.forEach(warning -> log.warn("{}", warning));

            throw e;
        }

        return warningsOf(kept);
    }

    /**
     * Creates the checks of the annotations of the type of the inputs.
     *
     * @throws InitializationException if an annotation cannot be checked at run time.
     */
    private InputChecks checksOf(final EClass inputType, final String inputsName) throws InitializationException {
        final Optional<ClassDefinition> definition = DynamicEClassProvider.toClassDefinition(inputType);
        if(definition.isEmpty()) {
            return new InputChecks(List.of(), Map.of());
        }

        final ClassDefinition type = definition.get();
        final List<Instance> typeAnnotations = typeAnnotationsOf(type);
        final List<AnnotationCheck> typeChecks = checksOf(typeAnnotations, inputsName);

        final Map<String, List<AnnotationCheck>> attributeChecks = new LinkedHashMap<>();
        // getAllAttributes returns the attributes of the most specific type first
        for(final AttributeDefinition attribute : type.getAllAttributes()) {
            final String name = attribute.getName();
            if(!attributeChecks.containsKey(name)) {
                final String subject = inputsName + ".'" + name + "'";
                final List<Instance> annotations = attribute.getConstraints();
                final List<AnnotationCheck> checks = checksOf(annotations, subject);
                attributeChecks.put(name, checks);
            }
        }

        return new InputChecks(typeChecks, attributeChecks);
    }

    /**
     * @return The checks of the annotations that have a checker.
     * @throws InitializationException if an annotation cannot be checked at run time.
     */
    private List<AnnotationCheck> checksOf(final List<Instance> annotations, final String subject)
            throws InitializationException {
        final List<AnnotationCheck> result = new ArrayList<>();
        for(final Instance annotation : annotations) {
            final String label = "@" + annotation.getDefinition().getName();
            final Optional<ConfiguredChecker<RuntimeChecker>> checker;
            try {
                checker = checkers.forRuntime(annotation);
            } catch(final InitializationException e) {
                throw new InitializationException("The fitness cases of " + NAME + " cannot be checked against "
                                                  + label + " of " + subject + ": " + e.getMessage(), e);
            }

            checker.ifPresent(configured -> result.add(new AnnotationCheck(label, annotation, subject, configured)));
        }

        return result;
    }

    /**
     * @return The names of the inputs with the positions of their values in a row of
     *   {@link #inputs()}, in the order of the attributes of the type of the inputs.
     */
    public Map<String, Integer> columns() {
        requireInitialised();

        return columns;
    }

    /**
     * @return The file of the fitness cases.
     */
    public File file() {
        requireInitialised();

        return file;
    }

    /**
     * @return The attributes of the type of the inputs, each a single numeric value.
     * @throws InitializationException if the type has no attributes or a feature that is no
     *   single numeric attribute.
     */
    private static List<EAttribute> inputAttributesOf(final EClass inputType, final String inputsName)
            throws InitializationException {
        final List<EAttribute> attributes = new ArrayList<>();
        for(final EStructuralFeature feature : inputType.getEAllStructuralFeatures()) {
            final boolean isNumber = feature instanceof EAttribute
                                     && !feature.isMany()
                                     && EClassifierHelper.isNumeric(feature.getEType());
            if(!isNumber) {
                throw new InitializationException("The inputs of " + NAME + " have to be single numeric values, but '"
                                                  + feature.getName() + "' of the type of " + inputsName + " is not.");
            }

            attributes.add((EAttribute) feature);
        }

        if(attributes.isEmpty()) {
            throw new InitializationException("The type of " + inputsName + " of " + NAME
                                              + " has no attributes, so the problem has no inputs.");
        }

        return attributes;
    }

    /**
     * @return The values of the inputs of every fitness case, by the positions of
     *   {@link #columns()}. The arrays must not be changed.
     */
    public double[][] inputs() {
        requireInitialised();

        return table.inputs();
    }

    /**
     * @return An object of the type of the inputs with the values of the row.
     */
    private static EObject inputsOf(final TypedEObject row, final Space space, final EClass inputType) {
        final EObject inputs = EcoreUtil.create(inputType);
        for(final EAttribute attribute : inputType.getEAllAttributes()) {
            final String name = attribute.getName();
            final EStructuralFeature column = space.find(name)
                                                   .orElseThrow();
            final Object value = row.eGet(column);
            inputs.eSet(attribute, value);
        }

        return inputs;
    }

    /**
     * Reads the configuration, the fitness cases and checks them.
     *
     * @param configuration The data of the problem, of the type {@code 'symbolic-regression'}.
     * @throws InitializationException if the configuration cannot be used, the fitness cases
     *   cannot be read or a row violates an annotation of the inputs with severity
     *   {@code error}.
     */
    @Override
    protected void prepare(final EObject configuration) throws InitializationException {
        final EStructuralFeature inputsData = helper.lookup(configuration, "inputs");
        if(!(inputsData instanceof EReference structured)) {
            throw new InitializationException("The 'inputs' of " + NAME + " have to be structured data (data '…' of "
                                              + "instance T), but '" + inputsData.getName() + "' is not.");
        }

        final String inputsName = "'" + structured.getName() + "'";
        final EClass inputType = structured.getEReferenceType();
        final List<EAttribute> inputAttributes = inputAttributesOf(inputType, inputsName);

        final EStructuralFeature target = helper.lookup(configuration, "target");
        final boolean isNumericTarget = target instanceof EAttribute
                                        && !target.isMany()
                                        && EClassifierHelper.isNumeric(target.getEType());
        if(!isNumericTarget) {
            throw new InitializationException("The 'target' of " + NAME + " has to be numeric data, but '"
                                              + target.getName() + "' is not.");
        }

        final Map<String, Integer> positions = new LinkedHashMap<>();
        for(final EAttribute attribute : inputAttributes) {
            final String name = attribute.getName();
            final int position = positions.size();
            positions.put(name, position);
        }

        final String targetName = target.getName();
        if(positions.containsKey(targetName)) {
            throw new InitializationException("The 'target' '" + targetName + "' of " + NAME + " has the name of an "
                                              + "input of " + inputsName + ", but the fitness cases need a column of "
                                              + "each.");
        }

        final String fileName = helper.lookup(configuration, "fitness-cases");
        file = new File(fileName);

        final InputChecks checks = checksOf(inputType, inputsName);
        final Space space = ReferenceTable.columnsOf(inputAttributes, target);
        try {
            final List<TypedEObject> rows = rowsOf(file, space);
            table = ReferenceTable.of(file, space, rows);
            warnings = checkRows(rows, space, inputType, checks);
        } catch(final IllegalArgumentException e) {
            throw new InitializationException(e.getMessage(), e);
        }

        warnings.forEach(warning -> log.warn("{}", warning));

        columns = Collections.unmodifiableMap(positions);
        log.info("Read the {} fitness cases of '{}' with the inputs {} and the target '{}'.", table.size(), file,
                 positions.keySet(), targetName);
    }

    /**
     * Reads the rows of the fitness cases with the reader of the file extension. Tests override
     *   it to read without CDI.
     *
     * @param file The file of the fitness cases.
     * @param columns The columns, the inputs and the target.
     * @return The rows.
     * @throws IllegalArgumentException if the file cannot be read with the columns.
     */
    protected List<TypedEObject> rowsOf(final File file, final Space columns) {
        return ReferenceTable.readRows(file, columns);
    }

    /**
     * @return The target of every fitness case. The array must not be changed.
     */
    public double[] targets() {
        requireInitialised();

        return table.targets();
    }

    /**
     * @return The annotations of the type and of its supertypes.
     */
    private static List<Instance> typeAnnotationsOf(final ClassDefinition type) {
        final List<Instance> annotations = new ArrayList<>();
        for(ClassDefinition current = type; current != null; current = current.getSuperType()) {
            annotations.addAll(current.getConstraints());
        }

        return annotations;
    }

    /**
     * @return The warnings about the kept rows of the last {@link #prepare}, e.g. {@code "The
     *   fitness cases 'cases.csv' keep 2 rows that violate @UpperBoundary of 'inputs'.'x1', the
     *   rows 1, 3. Row 1 has 'inputs'.'x1' that is 11.0, but must be <= 10.0."}.
     */
    List<String> warnings() {
        return warnings;
    }

    /**
     * @return The warnings about the kept rows, one per violated annotation, in the order of
     *   their first violation.
     */
    private List<String> warningsOf(final Map<Instance, KeptRows> kept) {
        return kept.values()
                   .stream()
                   .map(keptRows -> keptRows.warning(file))
                   .toList();
    }

    /**
     * The check of an annotation.
     *
     * @param annotation The annotation for messages, e.g. {@code @LowerBoundary}.
     * @param instance The annotation in the DL type, which tells apart two annotations of the
     *   same name.
     * @param subject The checked value for messages, e.g. {@code 'inputs'.'x0'}.
     * @param checker The configured checker.
     */
    private record AnnotationCheck(String annotation,
                                   Instance instance,
                                   String subject,
                                   ConfiguredChecker<RuntimeChecker> checker) {
    }

    /**
     * The checks of the type of the inputs.
     *
     * @param type The checks of the annotations of the type and its supertypes.
     * @param attributes The checks of the annotations of each attribute, by its name.
     */
    private record InputChecks(List<AnnotationCheck> type, Map<String, List<AnnotationCheck>> attributes) {
        private boolean isEmpty() {
            return type.isEmpty() && attributes.values().stream().allMatch(List::isEmpty);
        }
    }

    /**
     * The kept rows that violate one annotation.
     */
    private static final class KeptRows {
        /**
         * The first kept rows, at most {@link #LISTED_ROWS}.
         */
        private final List<Integer> first = new ArrayList<>();

        /**
         * The violation of the first kept row, e.g. {@code has 'inputs'.'x1' that is 11.0, but must
         *   be <= 10.0}.
         */
        private final String firstViolation;

        /**
         * The violated annotation, e.g. {@code @UpperBoundary of 'inputs'.'x1'}.
         */
        private final String label;

        /**
         * The number of kept rows.
         */
        private int rows;

        private KeptRows(final String label, final String firstViolation) {
            this.label = label;
            this.firstViolation = firstViolation;
        }

        /**
         * Counts a kept row. Each row is checked once against the annotation.
         */
        private void add(final int rowNumber) {
            ++rows;
            if(first.size() < LISTED_ROWS) {
                first.add(rowNumber);
            }
        }

        /**
         * @param file The file of the fitness cases.
         * @return The warning about the kept rows, e.g. {@code "The fitness cases 'cases.csv' keep
         *   1 row that violates @UpperBoundary of 'inputs'.'x1'. Row 3 has …"}, with
         *   {@code "keep 2 rows that violate …, the rows 1, 3."} for up to {@link #LISTED_ROWS}
         *   rows and {@code "keep 7 rows that violate …, the first rows 1, 2, 3, 4, 5."} for more.
         */
        private String warning(final File file) {
            final int firstRow = first.getFirst();
            final String start = "The fitness cases '" + file + "' keep ";
            final String end = " Row " + firstRow + " " + firstViolation + ".";
            if(rows == 1) {
                return start + "1 row that violates " + label + "." + end;
            }

            final String listed = first.stream()
                                       .map(String::valueOf)
                                       .collect(Collectors.joining(", "));
            final String rowsName = rows > LISTED_ROWS ? "the first rows " : "the rows ";

            return start + rows + " rows that violate " + label + ", " + rowsName + listed + "." + end;
        }
    }
}
