package de.evoal.pipeline.impl.components.misc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.validation.constraints.ConfiguredChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.api.validation.constraints.RuntimeChecker;
import de.evoal.core.api.validation.constraints.Severity;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;
import de.evoal.core.main.validation.constraints.RequiresChecker;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.types.ExpressionType;
import de.evoal.languages.v202704.base.types.PathType;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.generator.ConcreteStep;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.EnumSpace;
import de.evoal.pipeline.impl.components.misc.ConstraintValidation.RowReaction;

/**
 * The filters 'constraint-validation' ({@link ConstraintValidation}), 'condition-filter'
 *   ({@link ConditionFilter}) and 'rejection-sampling' ({@link RejectionSampling}).
 */
public class FiltersTest {
    /**
     * Creates the checkers of the annotations without CDI: a test checker of
     *   {@code @LowerBoundary} and {@code @UpperBoundary} and the checkers of core for
     *   {@code @MultiVariateConstraint} and {@code @Requires}. The annotations are converted by
     *   {@link #configurationOf(Instance)}.
     */
    private static final ConstraintCheckers CHECKERS = new ConstraintCheckers() {
        @Override
        protected Optional<ConstraintCheckerComponent> componentNamed(final @NonNull String name) {
            return switch(name) {
                case "de.evoal.core.constraints.LowerBoundary" -> Optional.of(new TestBoundary(true));
                case "de.evoal.core.constraints.UpperBoundary" -> Optional.of(new TestBoundary(false));
                case "de.evoal.core.constraints.MultiVariateConstraint" -> Optional.of(new MultiVariateChecker());
                case "de.evoal.core.constraints.Requires" -> Optional.of(new RequiresChecker());
                default -> Optional.empty();
            };
        }

        @Override
        protected EObject configurationOf(final @NonNull Instance annotation) {
            return FiltersTest.configurationOf(annotation);
        }
    };

    /**
     * @return The value of an attribute of the first step of a pipeline of the module.
     */
    private static Expression attributeOfStep(final GeneratorModule module,
                                              final int pipeline,
                                              final String attribute) {
        final ConcreteStep step = (ConcreteStep) module.getPipelines()
                                                       .get(pipeline)
                                                       .getSteps()
                                                       .getFirst();

        return step.getInstance()
                   .findAttribute(attribute)
                   .getValue();
    }

    /**
     * Converts an annotation into a configuration as a run does for the checkers used here: an
     *   object with one feature per attribute of the annotation type that has a value or a
     *   default. Expressions and paths stay unevaluated, an enum literal becomes its name.
     */
    private static EObject configurationOf(final Instance annotation) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName(annotation.getDefinition().getName());
        final EPackage types = EcoreFactory.eINSTANCE.createEPackage();
        types.getEClassifiers().add(type);

        final Map<EStructuralFeature, Object> values = new LinkedHashMap<>();
        for(final AttributeDefinition attribute : annotation.getDefinition().getAllAttributes()) {
            final Attribute assigned = annotation.findAttribute(attribute.getName());
            final Expression expression = assigned != null ? assigned.getValue() : attribute.getInitialisation();
            final boolean isHandled = type.getEStructuralFeature(attribute.getName()) != null;
            if(expression == null || isHandled) {
                continue;
            }

            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(attribute.getName());
            feature.setEType(EcorePackage.Literals.EJAVA_OBJECT);
            type.getEStructuralFeatures().add(feature);
            values.put(feature, valueOf(attribute, expression));
        }

        final EObject configuration = EcoreUtil.create(type);
        values.forEach(configuration::eSet);

        return configuration;
    }

    private static Space pipelineOf(final GeneratorModule module) {
        return new Space(new EClassProvider().eClassFor(module));
    }

    private static Space reads(final Space pipeline, final String... names) {
        return pipeline.subSpace(Arrays.stream(names)
                                       .map(name -> pipeline.find(name).orElseThrow()));
    }

    private static TypedEObject row(final Space pipeline, final Object... namesAndValues) {
        final TypedEObject row = pipeline.newEObject();
        for(int i = 0; i < namesAndValues.length; i += 2) {
            final EStructuralFeature feature = pipeline.find((String) namesAndValues[i]).orElseThrow();
            row.eSet(feature, namesAndValues[i + 1]);
        }

        return row;
    }

    /**
     * @return The value of an attribute of an annotation: the expression itself for an
     *   expression or a path, the name of an enum literal, otherwise the computed value.
     */
    private static Object valueOf(final AttributeDefinition attribute, final Expression expression) {
        final boolean isUnevaluated = attribute.getType() instanceof ExpressionType
                                      || attribute.getType() instanceof PathType;
        if(isUnevaluated) {
            return expression;
        }

        final Object value = new ConstantEvaluator().doSwitch(expression);

        return value instanceof EnumLiteralDefinition literal ? literal.getName() : value;
    }

    /**
     * A checker of {@code @LowerBoundary} and {@code @UpperBoundary} on numbers and on the elements
     *   of (nested) lists, which needs no CDI.
     */
    private static final class TestBoundary implements RuntimeChecker {
        private double boundary;

        private final boolean isLower;

        private TestBoundary(final boolean isLower) {
            this.isLower = isLower;
        }

        @Override
        public ConstraintCheck checkRuntimeValue(final Object value) {
            if(value instanceof Collection<?> elements) {
                for(final Object element : elements) {
                    final ConstraintCheck check = checkRuntimeValue(element);
                    if(check instanceof ConstraintCheck.Violated) {
                        return check;
                    }
                }

                return ConstraintCheck.satisfied();
            }

            if(!(value instanceof Number number)) {
                throw new IllegalArgumentException("A boundary checks numbers, but the value is " + value + ".");
            }

            final double actual = number.doubleValue();
            final boolean violates = isLower ? actual < boundary : actual > boundary;
            if(violates) {
                final String operator = isLower ? ">=" : "<=";

                return ConstraintCheck.violated("is " + value + ", but must be " + operator + " " + boundary);
            }

            return ConstraintCheck.satisfied();
        }

        @Override
        public ConstraintCheckerComponent init(final EObject configuration) {
            final EStructuralFeature feature = configuration.eClass().getEStructuralFeature("boundary");
            boundary = ((Number) configuration.eGet(feature)).doubleValue();

            return this;
        }
    }

    @Nested
    @DisplayName("given the data of constrained.ddl: 'a' at most 1, 'd' at least 0 as a warning, and a + b < 1.5")
    public class GivenConstrainedData {
        private final Space pipeline = dataOf("constrained.ddl");

        @Test
        public void aRowPassesIfItSatisfiesTheAnnotationsAndTheConstraints() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b");

            // when
            final boolean passes = validation.test(row(pipeline, "a", 0.5, "b", 0.5));

            // then
            Assertions.assertTrue(passes);
        }

        @Test
        public void aRowThatAlsoViolatesAnErrorIsDroppedAndNotCountedAsKept() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b", "d");

            // when
            final boolean passes = validation.test(row(pipeline, "a", 1.2, "b", 0.0, "d", -1.0));

            // then
            Assertions.assertFalse(passes);
            Assertions.assertEquals(List.of(), validation.keptViolations("'d' (@LowerBoundary)"));
        }

        @Test
        public void aRowThatViolatesAConstraintIsDropped() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b");

            // when
            final boolean passes = validation.test(row(pipeline, "a", 0.9, "b", 0.7));

            // then
            Assertions.assertFalse(passes);
        }

        @Test
        public void aRowThatViolatesAnAnnotationIsDropped() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b");

            // when
            final boolean passes = validation.test(row(pipeline, "a", 1.2, "b", 0.0));

            // then
            Assertions.assertFalse(passes);
        }

        @Test
        public void aRowThatViolatesAWarningIsKeptAndCounted() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b", "d");

            // when
            final boolean first = validation.test(row(pipeline, "a", 0.5, "b", 0.5, "d", -1.0));
            final boolean second = validation.test(row(pipeline, "a", 0.5, "b", 0.5, "d", -2.0));
            final boolean third = validation.test(row(pipeline, "a", 0.5, "b", 0.5, "d", 1.0));

            // then
            Assertions.assertTrue(first);
            Assertions.assertTrue(second);
            Assertions.assertTrue(third);
            Assertions.assertEquals(List.of(2L), validation.keptViolations("'d' (@LowerBoundary)"));
        }

        @Test
        public void aRowWithANumberWithoutAValuePassesItsAnnotationsAndTheConstraintsThatUseIt()
                throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b");

            // when
            final boolean passes = validation.test(row(pipeline, "b", 1.6));

            // then
            Assertions.assertTrue(passes);
        }

        @Test
        public void aRowWithANumberWithoutAValueIsStillDroppedForAnotherViolation() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b", "d");

            // when
            final boolean passes = validation.test(row(pipeline, "a", 1.2, "d", 0.0));

            // then
            Assertions.assertFalse(passes);
            Assertions.assertEquals(Optional.empty(), validation.unsetWarning());
        }

        @Test
        public void aStrictConstraintDropsTheBoundary() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b");

            // when
            final boolean passes = validation.test(row(pipeline, "a", 0.75, "b", 0.75));

            // then
            Assertions.assertFalse(passes);
        }

        private static Space dataOf(final String file) {
            final DataDescriptionModule module = LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/" + file);

            final EcoreModels ecoreModels = new EcoreModels(List.of());
            final EClassProvider classes = new EClassProvider(new DynamicEClassProvider(), ecoreModels);

            return new Space(classes.eClassFor(module));
        }

        @Test
        public void errorsMayBeKept() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(pipeline, 10, RowReaction.KEEP, RowReaction.KEEP,
                                                               "a", "b");

            // when
            final boolean first = validation.test(row(pipeline, "a", 1.2, "b", 0.0));
            final boolean second = validation.test(row(pipeline, "a", 0.9, "b", 0.7));

            // then
            Assertions.assertTrue(first);
            Assertions.assertTrue(second);
            Assertions.assertEquals(List.of(1L), validation.keptViolations("'a' (@UpperBoundary)"));
            Assertions.assertEquals(List.of(1L), validation.keptViolations("'data 'a' + data 'b' < 1.5'"));
        }

        @Test
        public void stopEndsTheRunWithTheRowAndTheConstraint() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(pipeline, 10, RowReaction.STOP, RowReaction.KEEP,
                                                               "a", "b");
            final TypedEObject row = row(pipeline, "a", 1.2, "b", 0.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("'a' = 1.2"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("@UpperBoundary"), e.getMessage());
        }

        @Test
        public void stopTakesPrecedenceOverDrop() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(pipeline, 10, RowReaction.DROP, RowReaction.STOP,
                                                               "a", "b", "d");
            final TypedEObject row = row(pipeline, "a", 1.2, "b", 0.0, "d", -1.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("@LowerBoundary"), e.getMessage());
        }

        @Test
        public void theAnnotationsOfAnEnumAreChecked() throws InitializationException {
            // given
            final Space data = dataOf("constrained-enum.ddl");
            final EEnum colour = (EEnum) data.find("c").orElseThrow().getEType();
            final EEnumLiteral red = colour.getEEnumLiteral("red");
            final RuntimeChecker rejectsAll = value -> ConstraintCheck.violated("is " + value);
            final ConstraintCheckers checkers = new ConstraintCheckers() {
                @Override
                public Optional<ConfiguredChecker<RuntimeChecker>> forRuntime(final @NonNull Instance annotation) {
                    return Optional.of(new ConfiguredChecker<>(rejectsAll, Severity.ERROR));
                }
            };
            final ConstraintValidation validation = new ConstraintValidation(10, RowReaction.STOP, RowReaction.KEEP,
                                                                             checkers, data, reads(data, "c"));
            final TypedEObject row = row(data, "c", red);

            // when
            final Exception e = Assertions.assertThrows(IllegalStateException.class, () -> validation.test(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("has 'c' that is red (@Literature)"), e.getMessage());
        }

        @Test
        public void theMessageDoesNotShowTheFirstLiteralForAMissingValue() throws InitializationException {
            // given
            final Space data = dataOf("constrained-enum.ddl");
            final ConstraintValidation validation = validation(data, 10, RowReaction.STOP, RowReaction.KEEP, "c", "a");
            final TypedEObject row = row(data, "a", 1.2);

            // when
            final Exception e = Assertions.assertThrows(IllegalStateException.class, () -> validation.test(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("{'c' = no value, 'a' = 1.2}"), e.getMessage());
        }

        @Test
        public void theRowsWithANumberWithoutAValueAreCountedForTheWarning() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b");

            // when
            validation.test(row(pipeline, "a", 0.5, "b", 0.5));
            validation.test(row(pipeline, "b", 0.5));
            validation.test(row(pipeline, "a", 0.5));

            // then
            Assertions.assertEquals(Optional.of("'constraint-validation' passed 2 rows with read numbers without a "
                                                + "value. Their annotations and the constraints that use them were "
                                                + "not checked."),
                                    validation.unsetWarning());
        }

        @Test
        public void theWarningIsEmptyIfEveryReadNumberHasAValue() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(10, "a", "b");

            // when
            validation.test(row(pipeline, "a", 0.5, "b", 0.5));

            // then
            Assertions.assertEquals(Optional.empty(), validation.unsetWarning());
        }

        @Test
        public void tooManyRejectionsInARowStopTheRun() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(2, "a", "b");
            final boolean first = validation.test(row(pipeline, "a", 1.2, "b", 0.0));
            final boolean second = validation.test(row(pipeline, "a", 0.5, "b", 0.0));
            final boolean third = validation.test(row(pipeline, "a", 1.2, "b", 0.0));
            final TypedEObject fourth = row(pipeline, "a", 1.3, "b", 0.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(fourth));

            // then
            Assertions.assertFalse(first);
            Assertions.assertTrue(second);
            Assertions.assertFalse(third);
            Assertions.assertTrue(e.getMessage().contains("2 rows in a row"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("@UpperBoundary"), e.getMessage());
        }

        private ConstraintValidation validation(final int maximum, final String... reads)
                throws InitializationException {
            return validation(pipeline, maximum, reads);
        }

        private static ConstraintValidation validation(final Space data, final int maximum, final String... reads)
                throws InitializationException {
            return validation(data, maximum, RowReaction.DROP, RowReaction.KEEP, reads);
        }

        private static ConstraintValidation validation(final Space data,
                                                       final int maximum,
                                                       final RowReaction errors,
                                                       final RowReaction warnings,
                                                       final String... reads) throws InitializationException {
            final Space read = reads(data, reads);

            return new ConstraintValidation(maximum, errors, warnings, CHECKERS, data, read);
        }

        @Test
        public void warningsMayDropRows() throws InitializationException {
            // given
            final ConstraintValidation validation = validation(pipeline, 10, RowReaction.DROP, RowReaction.DROP,
                                                               "a", "b", "d");

            // when
            final boolean passes = validation.test(row(pipeline, "a", 0.5, "b", 0.5, "d", -1.0));

            // then
            Assertions.assertFalse(passes);
        }
    }

    /**
     * The structured data of {@code constrained-structured.ddl}: 'r' is a 'rectangle' of
     *   {@code shapes.dl}, whose 'width' is at least 0, whose 'height' is at most 10 as a warning
     *   and whose width is at most its height. 'f' is a 'frame' that contains a rectangle 'shape'
     *   and a list of rectangles 'shapes', 'n' is a tree of 'node's whose 'weight' is at least 0,
     *   'g' is a 'grid' whose 'cells', an array of arrays, are at least 0, and 'b' is a
     *   'small-box' whose type and super type each have a condition of severity warning.
     */
    @Nested
    @DisplayName("given structured data of a DL type with annotations on the type and its attributes")
    public class GivenStructuredData {
        private final Space data = GivenConstrainedData.dataOf("constrained-structured.ddl");

        @Test
        public void aConditionOnTheConfigurationTreeStopsAtStartUp() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> GivenConstrainedData.validation(data, 10, "s"));

            // then
            Assertions.assertTrue(e.getMessage().contains("@MultiVariateConstraint cannot be checked at run time"),
                                  e.getMessage());
        }

        @Test
        public void aFrameWithoutItsShapePassesTheChecksOfTheShape() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "f");

            // when
            final boolean passes = validation.test(row(data, "f", objectOf(typeOf("f"))));

            // then
            Assertions.assertTrue(passes);
        }

        @Test
        public void aListOfNestedObjectsNamesTheViolatingElement() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.STOP,
                                                                                    RowReaction.KEEP, "f");
            final TypedEObject row = frame("shapes", List.of(rectangle(1.0, 2.0), rectangle(-1.0, 2.0)));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("has 'f'.'shapes'[1].'width' that is -1.0, but must be "
                                                          + ">= 0.0 (@LowerBoundary)"), e.getMessage());
        }

        @Test
        public void anAnnotationThatOnlyTheConfigurationChecksStopsAtStartUp() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> GivenConstrainedData.validation(data, 10, "q"));

            // then
            Assertions.assertTrue(e.getMessage().contains("@Requires cannot be checked at run time"),
                                  e.getMessage());
        }

        @Test
        public void anArrayOfArraysIsCheckedElementByElement() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.KEEP,
                                                                                    RowReaction.KEEP, "g");
            final EObject withinBoundary = grid(new double[] {1.0, 2.0}, new double[] {0.0});
            final EObject belowBoundary = grid(new double[] {1.0, 2.0}, new double[] {-1.0});

            // when
            final boolean withinPasses = validation.test(row(data, "g", withinBoundary));
            final boolean belowPasses = validation.test(row(data, "g", belowBoundary));

            // then
            Assertions.assertTrue(withinPasses);
            Assertions.assertTrue(belowPasses);
            Assertions.assertEquals(List.of(1L), validation.keptViolations("'g'.'cells' (@LowerBoundary)"));
        }

        @Test
        public void anAttributeAboveAWarningBoundaryIsKeptAndCounted() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "r");

            // when
            final boolean passes = validation.test(row(data, "r", rectangle(1.0, 11.0)));

            // then
            Assertions.assertTrue(passes);
            Assertions.assertEquals(List.of(1L), validation.keptViolations("'r'.'height' (@UpperBoundary)"));
        }

        @Test
        public void anAttributeBelowItsBoundaryStopsTheRunWithTheAttribute() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.STOP,
                                                                                    RowReaction.KEEP, "r");
            final TypedEObject row = row(data, "r", rectangle(-1.0, 2.0));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("has 'r'.'width' that is -1.0, but must be >= 0.0 "
                                                          + "(@LowerBoundary)"), e.getMessage());
        }

        @Test
        public void aNestedAttributeBelowItsBoundaryDropsTheRow() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "f");

            // when
            final boolean passes = validation.test(frame("shape", rectangle(-1.0, 2.0)));

            // then
            Assertions.assertFalse(passes);
        }

        @Test
        public void aNestedAttributeBelowItsBoundaryStopsTheRunWithItsPath() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.STOP,
                                                                                    RowReaction.KEEP, "f");
            final TypedEObject row = frame("shape", rectangle(-1.0, 2.0));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("has 'f'.'shape'.'width' that is -1.0, but must be >= 0.0 "
                                                          + "(@LowerBoundary)"), e.getMessage());
        }

        @Test
        public void aNestedTypeWithAnAnnotationThatOnlyTheConfigurationChecksStopsAtStartUp() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> GivenConstrainedData.validation(data, 10, "h"));

            // then
            Assertions.assertTrue(e.getMessage().contains("@Requires cannot be checked at run time"),
                                  e.getMessage());
        }

        @Test
        public void aRecursiveTypeDoesNotLoopAtStartUp() {
            // when
            final ConstraintValidation validation = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(10),
                    () -> GivenConstrainedData.validation(data, 10, "n"));

            // then
            Assertions.assertNotNull(validation);
        }

        @Test
        public void aRowWithinTheAnnotationsOfTheTypePasses() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "r");

            // when
            final boolean passes = validation.test(row(data, "r", rectangle(1.0, 2.0)));

            // then
            Assertions.assertTrue(passes);
        }

        @Test
        public void aRowWithoutAnObjectPassesTheChecksOfTheType() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "r");

            // when
            final boolean passes = validation.test(row(data));

            // then
            Assertions.assertTrue(passes);
        }

        @Test
        public void aViolatedConditionOfANestedTypeDropsTheRow() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "f");

            // when
            final boolean passes = validation.test(frame("shape", rectangle(3.0, 2.0)));

            // then
            Assertions.assertFalse(passes);
        }

        @Test
        public void aViolatedConditionOfANestedTypeIsCountedWithItsPath() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.KEEP,
                                                                                    RowReaction.KEEP, "f");

            // when
            final boolean passes = validation.test(frame("shape", rectangle(3.0, 2.0)));

            // then
            Assertions.assertTrue(passes);
            Assertions.assertEquals(List.of(1L), validation.keptViolations("'f'.'shape' (@MultiVariateConstraint)"));
        }

        @Test
        public void aViolatedConditionOfTheTypeDropsTheRow() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "r");

            // when
            final boolean passes = validation.test(row(data, "r", rectangle(3.0, 2.0)));

            // then
            Assertions.assertFalse(passes);
        }

        @Test
        public void aViolatedConditionOfTheTypeIsCountedIfErrorsAreKept() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.KEEP,
                                                                                    RowReaction.KEEP, "r");

            // when
            final boolean passes = validation.test(row(data, "r", rectangle(3.0, 2.0)));

            // then
            Assertions.assertTrue(passes);
            Assertions.assertEquals(List.of(1L), validation.keptViolations("'r' (@MultiVariateConstraint)"));
        }

        @Test
        public void aViolationDeepInARecursiveTreeIsFound() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.KEEP,
                                                                                    RowReaction.KEEP, "n");
            final EClass nodeClass = typeOf("n");
            final EClass linkClass = (EClass) nodeClass.getEStructuralFeature("link").getEType();
            final EObject leaf = objectOf(nodeClass, "weight", -1.0);
            final EObject child = objectOf(nodeClass, "weight", 1.0, "children", List.of(leaf));
            final EObject link = objectOf(linkClass, "target", objectOf(nodeClass, "weight", -2.0));
            final EObject root = objectOf(nodeClass, "weight", 1.0, "children", List.of(child), "link", link);

            // when
            final boolean passes = validation.test(row(data, "n", root));

            // then
            Assertions.assertTrue(passes);
            final List<Long> keptInChildren = validation.keptViolations("'n'.'children'.'children'.'weight' "
                                                                        + "(@LowerBoundary)");
            final List<Long> keptInLink = validation.keptViolations("'n'.'link'.'target'.'weight' (@LowerBoundary)");
            Assertions.assertEquals(List.of(1L), keptInChildren);
            Assertions.assertEquals(List.of(1L), keptInLink);
        }

        /**
         * @return A row whose 'f' is a frame with the given attribute value.
         */
        private TypedEObject frame(final String attribute, final Object value) {
            return row(data, "f", objectOf(typeOf("f"), attribute, value));
        }

        /**
         * @return A grid with the given rows of cells, each row an array object.
         */
        private EObject grid(final double[]... rows) {
            final EClass gridClass = typeOf("g");
            final EReference cells = (EReference) gridClass.getEStructuralFeature("cells");
            final EClass rowClass = cells.getEReferenceType();
            final List<EObject> arrays = new ArrayList<>();
            for(final double[] values : rows) {
                final EObject array = EcoreUtil.create(rowClass);
                final List<Object> elements = DynamicArrays.valuesOf(array);
                Arrays.stream(values)
                      .forEach(elements::add);
                arrays.add(array);
            }

            return objectOf(gridClass, "cells", arrays);
        }

        /**
         * @return An object of the type with the given attribute values.
         */
        private static EObject objectOf(final EClass type, final Object... namesAndValues) {
            final EObject result = EcoreUtil.create(type);
            for(int i = 0; i < namesAndValues.length; i += 2) {
                result.eSet(type.getEStructuralFeature((String) namesAndValues[i]), namesAndValues[i + 1]);
            }

            return result;
        }

        /**
         * @return A rectangle of the given size.
         */
        private EObject rectangle(final double width, final double height) {
            final EClass rectangleClass = typeOf("r");

            return objectOf(rectangleClass, "width", width, "height", height);
        }

        @Test
        public void theElementsOfAListOfNestedObjectsAreCountedUnderOneLabel() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.KEEP,
                                                                                    RowReaction.KEEP, "f");
            final TypedEObject row = frame("shapes", List.of(rectangle(-1.0, 2.0), rectangle(-2.0, 2.0)));

            // when
            final boolean passes = validation.test(row);

            // then
            Assertions.assertTrue(passes);
            Assertions.assertEquals(List.of(1L), validation.keptViolations("'f'.'shapes'.'width' (@LowerBoundary)"));
        }

        @Test
        public void theMessageShowsTheValuesOfTheObject() throws InitializationException {
            // given
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.STOP,
                                                                                    RowReaction.KEEP, "r", "g");
            final EObject cells = grid(new double[] {1.0, 2.0}, new double[] {3.0});
            final TypedEObject row = row(data, "r", rectangle(-1.0, 2.0), "g", cells);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(row));

            // then
            final String message = e.getMessage();
            Assertions.assertTrue(message.contains("the row {'r' = 'rectangle' {'width' = -1.0, 'height' = 2.0}, "
                                                   + "'g' = 'grid' {'cells' = [[1.0, 2.0], [3.0]]}} has"), message);
        }

        @Test
        public void twoConditionsOfTheSameNameGiveTwoWarnings() throws InitializationException {
            // given: the conditions of 'small-box' and of its super type 'box', each violated by one row
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, "b");
            final EClass boxClass = typeOf("b");
            final EObject wideBox = objectOf(boxClass, "width", 6.0, "height", 1.0);
            final EObject highBox = objectOf(boxClass, "width", 1.0, "height", 6.0);
            final TypedEObject wideRow = row(data, "b", wideBox);
            final TypedEObject highRow = row(data, "b", highBox);

            // when
            final boolean widePasses = validation.test(wideRow);
            final boolean highPasses = validation.test(highRow);

            // then
            final List<Long> kept = validation.keptViolations("'b' (@MultiVariateConstraint)");
            final List<String> warnings = validation.keptWarnings();
            Assertions.assertTrue(widePasses);
            Assertions.assertTrue(highPasses);
            Assertions.assertEquals(List.of(1L, 1L), kept);
            Assertions.assertEquals(2, warnings.size(), warnings.toString());
            final String widthWarning = warnings.get(0);
            final String heightWarning = warnings.get(1);
            Assertions.assertTrue(widthWarning.contains("the first row has 'b' that violates 'self.'width'"),
                                  widthWarning);
            Assertions.assertTrue(heightWarning.contains("the first row has 'b' that violates 'self.'height'"),
                                  heightWarning);
        }

        /**
         * @return The class of the objects of the structured data.
         */
        private EClass typeOf(final String name) {
            return (EClass) data.find(name)
                                .orElseThrow()
                                .getEType();
        }
    }

    /**
     * The model 'g' refers to the signal 'speed', which the messages show by its name.
     */
    @Nested
    @DisplayName("given a model that refers to data of the problem")
    public class GivenAReferenceToData {
        @Test
        public void theMessageShowsTheNameOfTheDataForADlType() throws InitializationException {
            // when
            final String message = messageFor("reference-data.ddl", "threshold", 2.5);

            // then
            final String expected = "the row {'g' = 'comparison' {'signal' = speed, 'threshold' = 2.5}, "
                                    + "'speed' = -1.0} has";
            Assertions.assertTrue(message.contains(expected), message);
        }

        @Test
        public void theMessageShowsTheNameOfTheDataForAClassOfAMetamodel() throws InitializationException {
            // when: the model refers to itself with 'successor', which the message leaves out
            final String message = messageFor("ecore-reference-data.ddl", "successor", null);

            // then
            final String expected = "the row {'g' = 'Comparison' {'signal' = speed}, 'speed' = -1.0} has";
            Assertions.assertTrue(message.contains(expected), message);
        }

        /**
         * @param file The DDL file of the model and of the signal.
         * @param name The name of a further feature of the model.
         * @param value Its value, {@code null} for the model itself.
         * @return The message for a row whose signal is below its boundary.
         */
        private static String messageFor(final String file, final String name, final Object value)
                throws InitializationException {
            final Space data = GivenConstrainedData.dataOf(file);
            final ConstraintValidation validation = GivenConstrainedData.validation(data, 10, RowReaction.STOP,
                                                                                    RowReaction.KEEP, "g", "speed");
            final EStructuralFeature speed = data.find("speed")
                                                 .orElseThrow();
            final EClass type = (EClass) data.find("g")
                                             .orElseThrow()
                                             .getEType();
            final EObject model = EcoreUtil.create(type);
            final EStructuralFeature signal = type.getEStructuralFeature("signal");
            final EStructuralFeature further = type.getEStructuralFeature(name);
            final Object furtherValue = value == null ? model : value;
            model.eSet(signal, speed);
            model.eSet(further, furtherValue);
            final TypedEObject row = row(data, "g", model, "speed", -1.0);
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> validation.test(row));

            return e.getMessage();
        }
    }

    @Nested
    @DisplayName("given the condition data 'a' < 0.25 OR data 'a' > 0.75")
    public class GivenACondition {
        private final GeneratorModule module =
                LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/filters.generator");

        /**
         * The condition of the step of 'gap': data 'a' < 0.25 OR data 'a' > 0.75.
         */
        private final Expression condition = attributeOfStep(module, 0, "condition");

        private final Space pipeline = pipelineOf(module);

        @Test
        public void aConditionOnUnreadDataStopsAtStartUp() {
            // given
            final Space unread = reads(pipeline, "b");

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> new ConditionFilter(10, condition, pipeline, unread));

            // then
            Assertions.assertTrue(e.getMessage().contains("'a'"), e.getMessage());
        }

        @Test
        public void theRowsThatSatisfyTheConditionPass() throws InitializationException {
            // given
            final ConditionFilter filter = new ConditionFilter(10, condition, pipeline, reads(pipeline, "a"));

            // when
            final boolean low = filter.test(row(pipeline, "a", 0.1));
            final boolean middle = filter.test(row(pipeline, "a", 0.5));
            final boolean high = filter.test(row(pipeline, "a", 0.9));

            // then
            Assertions.assertTrue(low);
            Assertions.assertFalse(middle);
            Assertions.assertTrue(high);
        }
    }

    @Nested
    @DisplayName("given conditions on enum data")
    public class GivenEnumConditions {
        private final EnumSpace data = new EnumSpace();

        @Test
        public void aMissingValueDoesNotKeepTheOneOfTheRowBefore() throws InitializationException {
            // given
            final ConditionFilter filter = filter("red");

            // when
            final boolean red = filter.test(data.row("red", "red", "small"));
            final boolean missing = filter.test(data.row(null, "red", "small"));

            // then
            Assertions.assertTrue(red);
            Assertions.assertFalse(missing);
        }

        @Test
        public void aMissingValueHasNoOrder() throws InitializationException {
            // given
            final ConditionFilter filter = filter("at-least-medium");
            final TypedEObject missing = data.row("red", "red", null);

            // when
            final Exception e = Assertions.assertThrows(IllegalStateException.class, () -> filter.test(missing));

            // then
            Assertions.assertEquals("The condition 'data 's' >= 'size.medium'' cannot be evaluated: Cannot compare "
                                    + "data 's' with 'size.medium': the data 's' has no value.", e.getMessage());
        }

        @Test
        public void aMissingValueIsUnequalToEveryLiteral() throws InitializationException {
            // given
            final TypedEObject missing = data.row(null, "red", "small");

            // when
            final boolean red = filter("red").test(missing);
            final boolean notRed = filter("not-red").test(missing);
            final boolean same = filter("same").test(missing);

            // then
            Assertions.assertFalse(red);
            Assertions.assertTrue(notRed);
            Assertions.assertFalse(same);
        }

        private ConditionFilter filter(final String pipeline) throws InitializationException {
            final ConcreteStep step = data.module.getPipelines()
                                                 .stream()
                                                 .filter(candidate -> pipeline.equals(candidate.getName()))
                                                 .map(candidate -> (ConcreteStep) candidate.getSteps().getFirst())
                                                 .findFirst()
                                                 .orElseThrow();
            final Expression condition = step.getInstance()
                                             .findAttribute("condition")
                                             .getValue();
            final Space read = reads(data.space, "c", "d", "s");

            return new ConditionFilter(10, condition, data.space, read);
        }

        @Test
        public void theLiteralsOfANominalEnumAreEqualOrNot() throws InitializationException {
            // given
            final TypedEObject red = data.row("red", "blue", "small");
            final TypedEObject blue = data.row("blue", "blue", "small");

            // when
            final boolean redIsRed = filter("red").test(red);
            final boolean blueIsRed = filter("red").test(blue);
            final boolean redIsNotRed = filter("not-red").test(red);
            final boolean blueIsNotRed = filter("not-red").test(blue);
            final boolean redIsSame = filter("same").test(red);
            final boolean blueIsSame = filter("same").test(blue);

            // then
            Assertions.assertTrue(redIsRed);
            Assertions.assertFalse(blueIsRed);
            Assertions.assertFalse(redIsNotRed);
            Assertions.assertTrue(blueIsNotRed);
            Assertions.assertFalse(redIsSame);
            Assertions.assertTrue(blueIsSame);
        }

        @Test
        public void theLiteralsOfAnOrdinalEnumHaveAnOrder() throws InitializationException {
            // given
            final ConditionFilter filter = filter("at-least-medium");

            // when
            final boolean small = filter.test(data.row("red", "red", "small"));
            final boolean medium = filter.test(data.row("red", "red", "medium"));
            final boolean large = filter.test(data.row("red", "red", "large"));

            // then
            Assertions.assertFalse(small);
            Assertions.assertTrue(medium);
            Assertions.assertTrue(large);
        }

        @Test
        public void twoMissingValuesAreUnequal() throws InitializationException {
            // given
            final TypedEObject missing = data.row(null, null, "small");

            // when
            final boolean same = filter("same").test(missing);

            // then
            Assertions.assertFalse(same);
        }
    }

    @Nested
    @DisplayName("given a condition in a constant that names data 'a' by another constant")
    public class GivenAConstantCondition {
        private final GeneratorModule module =
                LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/filters.generator");

        /**
         * The condition of the step of 'low': the constant 'is-low', data 'a' < 0.25.
         */
        private final Expression condition = attributeOfStep(module, 3, "condition");

        private final Space pipeline = pipelineOf(module);

        @Test
        public void aConditionOnUnreadDataStopsAtStartUp() {
            // given
            final Space unread = reads(pipeline, "b");

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> new ConditionFilter(10, condition, pipeline, unread));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The condition ''is-low'' uses the data ['a'], which the step does not read.",
                                    message);
        }

        @Test
        public void theConditionIsEvaluatedForEachRow() throws InitializationException {
            // given
            final Space read = reads(pipeline, "a");
            final ConditionFilter filter = new ConditionFilter(10, condition, pipeline, read);
            final TypedEObject low = row(pipeline, "a", 0.1);
            final TypedEObject high = row(pipeline, "a", 0.9);

            // when
            final boolean lowPasses = filter.test(low);
            final boolean highPasses = filter.test(high);
            final boolean lowPassesAgain = filter.test(low);

            // then
            Assertions.assertTrue(lowPasses);
            Assertions.assertFalse(highPasses);
            Assertions.assertTrue(lowPassesAgain);
        }
    }

    @Nested
    @DisplayName("given the acceptance probability data 'a'")
    public class GivenAnAcceptanceProbability {
        private final GeneratorModule module =
                LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/filters.generator");

        private final Space pipeline = pipelineOf(module);

        /**
         * The acceptance probability of the pipeline 'more-where-a-is-large': data 'a'.
         */
        private final Expression probability = attributeOfStep(module, 2, "acceptance-probability");

        @Test
        public void aProbabilityOnUnreadDataStopsAtStartUp() {
            // given
            final Space unread = reads(pipeline, "b");

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> new RejectionSampling(10, probability, pipeline, unread, numbers()));

            // then
            Assertions.assertTrue(e.getMessage().contains("'a'"), e.getMessage());
        }

        @Test
        public void aProbabilityOutsideTheUnitIntervalStopsTheRun() throws InitializationException {
            // given
            final RejectionSampling sampling = sampling(10, 0.5, 0.5);
            final TypedEObject above = row(pipeline, "a", 1.5);
            final TypedEObject below = row(pipeline, "a", -0.1);
            final TypedEObject notANumber = row(pipeline, "a", Double.NaN);

            // when
            final IllegalStateException aboveError = Assertions.assertThrows(IllegalStateException.class,
                                                                             () -> sampling.test(above));
            final IllegalStateException belowError = Assertions.assertThrows(IllegalStateException.class,
                                                                             () -> sampling.test(below));
            final IllegalStateException notANumberError = Assertions.assertThrows(IllegalStateException.class,
                                                                                  () -> sampling.test(notANumber));

            // then
            Assertions.assertTrue(aboveError.getMessage().contains("1.5"), aboveError.getMessage());
            Assertions.assertNotNull(belowError);
            Assertions.assertNotNull(notANumberError);
        }

        @Test
        public void aRowIsKeptIfTheRandomNumberIsBelowTheProbability() throws InitializationException {
            // given
            final RejectionSampling sampling = sampling(10, 0.3, 0.3, 0.0, 0.99);

            // when
            final boolean half = sampling.test(row(pipeline, "a", 0.5));
            final boolean equal = sampling.test(row(pipeline, "a", 0.3));
            final boolean zero = sampling.test(row(pipeline, "a", 0.0));
            final boolean one = sampling.test(row(pipeline, "a", 1.0));

            // then
            Assertions.assertTrue(half);
            Assertions.assertFalse(equal);
            Assertions.assertFalse(zero);
            Assertions.assertTrue(one);
        }

        /**
         * Returns the given numbers as nextDouble(), in order.
         */
        private static RandomGenerator numbers(final double... values) {
            final Iterator<Double> iterator = Arrays.stream(values).iterator();

            return new RandomGenerator() {
                @Override
                public long nextLong() {
                    throw new UnsupportedOperationException();
                }

                @Override
                public double nextDouble() {
                    return iterator.next();
                }
            };
        }

        private RejectionSampling sampling(final int maximum, final double... numbers) throws InitializationException {
            final Space read = reads(pipeline, "a");
            final RandomGenerator random = numbers(numbers);

            return new RejectionSampling(maximum, probability, pipeline, read, random);
        }

        @Test
        public void tooManyRejectionsInARowStopTheRun() throws InitializationException {
            // given
            final RejectionSampling sampling = sampling(2, 0.5, 0.5);
            final boolean first = sampling.test(row(pipeline, "a", 0.0));
            final TypedEObject second = row(pipeline, "a", 0.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> sampling.test(second));

            // then
            Assertions.assertFalse(first);
            Assertions.assertTrue(e.getMessage().contains("acceptance probability 0.0"), e.getMessage());
        }
    }
}
