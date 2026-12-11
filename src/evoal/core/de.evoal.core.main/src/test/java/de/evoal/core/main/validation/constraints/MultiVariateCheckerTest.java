package de.evoal.core.main.validation.constraints;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.impl.DynamicEObjectImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.ComparisonOperator;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.PathExpression;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.validation.constraints.ConstraintCheck;

import static de.evoal.core.main.validation.constraints.Expressions.comparison;
import static de.evoal.core.main.validation.constraints.Expressions.real;
import static de.evoal.core.main.validation.constraints.Expressions.sum;
import static de.evoal.core.main.validation.constraints.Expressions.xor;

/**
 * Tests the {@code @MultiVariateConstraint} with the expression {@code self.'c1' + self.'c2' >= 4.0}
 *   of the type {@code 'mover'}, whose real attributes {@code 'c1'} and {@code 'c2'} default to
 *   2.05, on parsed instances of the configuration and on objects of a run.
 */
public class MultiVariateCheckerTest {
    private final ClassDefinition mover = DefinitionsFactory.eINSTANCE.createClassDefinition();

    private final AttributeDefinition c1 = attribute("c1");

    private final AttributeDefinition c2 = attribute("c2");

    private final MultiVariateChecker checker = new MultiVariateChecker(
            comparison(sum(reference(c1), AddOrSubtractOperator.ADD, reference(c2)),
                       ComparisonOperator.GREATER_EQUAL,
                       real(4.0)));

    private AttributeDefinition attribute(final String name) {
        final AttributeDefinition attribute = DefinitionsFactory.eINSTANCE.createAttributeDefinition();
        attribute.setName(name);
        attribute.setInitialisation(real(2.05));
        mover.getAttributes().add(attribute);

        return attribute;
    }

    private Instance instance(final Double c1Value, final Double c2Value) {
        final Instance instance = ExpressionsFactory.eINSTANCE.createInstance();
        instance.setDefinition(mover);
        set(instance, c1, c1Value);
        set(instance, c2, c2Value);

        return instance;
    }

    private static AttributeReference reference(final AttributeDefinition attribute) {
        final AttributeReference reference = ExpressionsFactory.eINSTANCE.createAttributeReference();
        reference.setAttribute(attribute);

        return reference;
    }

    private static void set(final Instance instance, final AttributeDefinition definition, final Double value) {
        if(value == null) {
            return;
        }

        final Attribute attribute = ExpressionsFactory.eINSTANCE.createAttribute();
        attribute.setDefinition(definition);
        attribute.setValue(real(value));
        instance.getAttributes().add(attribute);
    }

    @Nested
    @DisplayName("given a constraint that compares an enum literal with a string")
    public class GivenAWrongComparison {
        @Test
        public void theConstraintIsViolated() {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    module test {
                        nominal enum 'colour' ( red, green );
                        const boolean 'condition' := 'colour.red' = "red";
                    }
                    """);
            final ConstantDefinition condition = EcoreUtil2.eAllOfType(module, ConstantDefinition.class).getFirst();
            final MultiVariateChecker wrong = new MultiVariateChecker(condition.getValue());
            final Instance instance = instance(null, null);

            // when
            final ConstraintCheck check = wrong.check(instance);

            // then
            final ConstraintCheck.Violated violated =
                    Assertions.assertInstanceOf(ConstraintCheck.Violated.class, check);
            final String expected =
                    "Cannot compare 'colour.red' with \"red\": both have to be literals of the same enum.";
            Assertions.assertTrue(violated.message().endsWith(expected), violated.message());
        }
    }

    @Nested
    @DisplayName("given the constraint c1 + c2 >= 4.0 on movers")
    public class GivenTheSumConstraint {
        @Test
        public void anAttributeWithoutValueAndDefaultCannotBeChecked() {
            // given
            c2.setInitialisation(null);
            final Instance instance = instance(2.05, null);

            // when
            final ConstraintCheck check = checker.check(instance);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.NotCheckable.class, check);
        }

        @Test
        public void aValueThatIsNoInstanceCannotBeChecked() {
            // given
            final Expression notAnInstance = real(1.0);

            // when
            final ConstraintCheck check = checker.check(notAnInstance);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.NotCheckable.class, check);
        }

        @Test
        public void satisfyingValuesPassTheCheck() {
            // given
            final Instance instance = instance(2.05, 2.05);

            // when
            final ConstraintCheck check = checker.check(instance);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void unsetAttributesHaveTheirDefault() {
            // given
            final Instance defaults = instance(null, null);
            final Instance firstSet = instance(1.0, null);

            // when
            final ConstraintCheck defaultsCheck = checker.check(defaults);
            final ConstraintCheck firstSetCheck = checker.check(firstSet);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, defaultsCheck);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, firstSetCheck);
        }

        @Test
        public void violatingValuesAreReported() {
            // given
            final Instance instance = instance(1.0, 2.0);

            // when
            final ConstraintCheck check = checker.check(instance);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, check);
        }
    }

    @Nested
    @DisplayName("given a condition that is only a path")
    public class GivenAPath {
        @Test
        public void anInvalidPathIsReportedForTheAnnotation() {
            // given
            final EObject annotation = annotation("../[");
            final MultiVariateChecker configured = new MultiVariateChecker();

            // when and then
            Assertions.assertThrows(InitializationException.class, () -> configured.init(annotation));
        }

        /**
         * @return The annotation with the path as its expression.
         */
        private EObject annotation(final String path) {
            final EReference feature = EcoreFactory.eINSTANCE.createEReference();
            feature.setName("expression");
            feature.setEType(ExpressionsPackage.Literals.EXPRESSION);
            final EClass type = EcoreFactory.eINSTANCE.createEClass();
            type.getEStructuralFeatures().add(feature);
            final EPackage types = EcoreFactory.eINSTANCE.createEPackage();
            types.getEClassifiers().add(type);

            final PathExpression condition = ExpressionsFactory.eINSTANCE.createPathExpression();
            condition.setPath(path);
            final EObject annotation = new DynamicEObjectImpl(type);
            annotation.eSet(feature, condition);

            return annotation;
        }

        @Test
        public void aValidPathIsAccepted() {
            // given
            final EObject annotation = annotation("../mover");
            final MultiVariateChecker configured = new MultiVariateChecker();

            // when and then
            Assertions.assertDoesNotThrow(() -> configured.init(annotation));
        }

        @Test
        public void thePathCannotBeCheckedAtRunTime() throws InitializationException {
            // given
            final MultiVariateChecker configured = new MultiVariateChecker();
            configured.init(annotation("../mover"));

            // when
            final Optional<String> problem = configured.runtimeProblem();

            // then
            Assertions.assertTrue(problem.orElseThrow().contains("path \"../mover\""), problem.get());
        }
    }

    @Nested
    @DisplayName("given an exclusive or of two conditions")
    public class GivenAnExclusiveOr {
        @Test
        public void aNonBooleanOperandMakesTheConstraintInvalid() {
            // given
            final MultiVariateChecker invalid = new MultiVariateChecker(
                    xor(reference(c1),
                        comparison(reference(c2), ComparisonOperator.GREATER_EQUAL, real(2.0))));

            // when
            final ConstraintCheck check = invalid.check(instance(2.05, 2.05));

            // then
            final ConstraintCheck.Violated violated = Assertions.assertInstanceOf(ConstraintCheck.Violated.class,
                                                                                  check);
            Assertions.assertTrue(violated.message().contains("invalid constraint"), violated.message());
        }

        @Test
        public void theExclusiveOrHoldsIfExactlyOneConditionHolds() {
            // given
            final MultiVariateChecker exclusive = new MultiVariateChecker(
                    xor(comparison(reference(c1), ComparisonOperator.GREATER_EQUAL, real(2.0)),
                        comparison(reference(c2), ComparisonOperator.GREATER_EQUAL, real(2.0))));

            // when
            final ConstraintCheck onlyFirst = exclusive.check(instance(2.05, 1.0));
            final ConstraintCheck onlySecond = exclusive.check(instance(1.0, 2.05));
            final ConstraintCheck both = exclusive.check(instance(2.05, 2.05));
            final ConstraintCheck neither = exclusive.check(instance(1.0, 1.0));

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, onlyFirst);
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, onlySecond);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, both);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, neither);
        }
    }

    @Nested
    @DisplayName("given the constraint c1 + c2 >= 4.0 on objects of a run")
    public class GivenTheSumConstraintAtRunTime {
        /**
         * A class of the run with the real attributes 'c1' and 'c2'.
         */
        private final EClass moverClass = moverClass(true);

        @Test
        public void anObjectWithoutAnAttributeOfTheConditionCannotBeChecked() {
            // given
            final EObject withoutSecond = object(moverClass(false), 2.05, 0.0);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> checker.checkRuntimeValue(withoutSecond));

            // then
            Assertions.assertTrue(e.getMessage().contains("'c2' is no attribute of 'mover'"), e.getMessage());
        }

        @Test
        public void aValueThatIsNoObjectIsRejected() {
            // when and then
            Assertions.assertThrows(IllegalArgumentException.class, () -> checker.checkRuntimeValue(4.1));
        }

        /**
         * @return A class with the real attribute 'c1', and 'c2' if wanted.
         */
        private static EClass moverClass(final boolean withSecond) {
            final EClass type = EcoreFactory.eINSTANCE.createEClass();
            type.setName("mover");
            type.getEStructuralFeatures().add(realAttribute("c1"));
            if(withSecond) {
                type.getEStructuralFeatures().add(realAttribute("c2"));
            }

            final EPackage types = EcoreFactory.eINSTANCE.createEPackage();
            types.getEClassifiers().add(type);

            return type;
        }

        private static EObject object(final EClass type, final double c1Value, final double c2Value) {
            final EObject object = EcoreUtil.create(type);
            object.eSet(type.getEStructuralFeature("c1"), c1Value);
            final EStructuralFeature second = type.getEStructuralFeature("c2");
            if(second != null) {
                object.eSet(second, c2Value);
            }

            return object;
        }

        private static EAttribute realAttribute(final String name) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);

            return attribute;
        }

        @Test
        public void satisfyingValuesPassTheCheck() {
            // given
            final EObject object = object(moverClass, 2.05, 2.05);

            // when
            final ConstraintCheck check = checker.checkRuntimeValue(object);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void theConditionCanBeCheckedAtRunTime() {
            // when
            final Optional<String> problem = checker.runtimeProblem();

            // then
            Assertions.assertTrue(problem.isEmpty());
        }

        @Test
        public void violatingValuesAreReported() {
            // given
            final EObject object = object(moverClass, 1.0, 2.0);

            // when
            final ConstraintCheck check = checker.checkRuntimeValue(object);

            // then
            final ConstraintCheck.Violated violated = Assertions.assertInstanceOf(ConstraintCheck.Violated.class,
                                                                                  check);
            Assertions.assertTrue(violated.message().startsWith("violates '"), violated.message());
        }
    }

    @Nested
    @DisplayName("given constraints on an enum attribute, on an instance in an attribute and on an array of arrays, "
                 + "on objects of a run")
    public class GivenObjectsOfDlTypes {
        private final DynamicEClassProvider classes = new DynamicEClassProvider();

        private final DefinitionModule module = LanguageHelper.parse("test.dl", """
                import "definitions" from 'de.evoal.core.constraints';

                module test {
                    nominal enum 'colour' ( red, green );

                    @MultiVariateConstraint { 'expression' := self.'colour' = 'colour.red'; }
                    type 'part' {
                        'colour' : enum 'colour';
                    }

                    type 'sized-part' extends 'part' {
                        'size' : real := 1.0;
                    }

                    @MultiVariateConstraint { 'expression' := self.'part'.'size' > 0.0; }
                    type 'machine' {
                        'part' : instance 'sized-part';
                    }

                    @MultiVariateConstraint { 'expression' := self.'cells' = [[1.0, 2.0], [3.0]]; }
                    type 'grid' {
                        'cells' : array array real;
                    }
                }
                """);

        @Test
        public void anArrayOfArraysIsReadAsNestedLists() {
            // given
            final MultiVariateChecker gridChecker = checkerOf("grid");
            final EObject equal = grid(new double[] {1.0, 2.0}, new double[] {3.0});
            final EObject unequal = grid(new double[] {1.0, 2.0}, new double[] {4.0});

            // when
            final ConstraintCheck equalCheck = gridChecker.checkRuntimeValue(equal);
            final ConstraintCheck unequalCheck = gridChecker.checkRuntimeValue(unequal);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, equalCheck);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, unequalCheck);
        }

        @Test
        public void anAttributeOfAnInstanceInAnAttributeIsRead() {
            // given
            final MultiVariateChecker machineChecker = checkerOf("machine");
            final EClass machineClass = classes.toEClass(typeNamed("machine"));
            final EObject machine = EcoreUtil.create(machineClass);
            final EObject part = part("sized-part", "red");
            part.eSet(part.eClass().getEStructuralFeature("size"), -1.0);
            machine.eSet(machineClass.getEStructuralFeature("part"), part);

            // when
            final ConstraintCheck check = machineChecker.checkRuntimeValue(machine);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, check);
        }

        @Test
        public void anEnumAttributeThatTheObjectDoesNotSetHasTheFirstLiteral() {
            // given: the attributes of DL types are not unsettable, so EMF gives the first literal
            final MultiVariateChecker partChecker = checkerOf("part");
            final ClassDefinition partType = typeNamed("part");
            final EClass partClass = classes.toEClass(partType);
            final EObject part = EcoreUtil.create(partClass);

            // when
            final ConstraintCheck check = partChecker.checkRuntimeValue(part);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void anEnumValueIsComparedWithTheLiteralOfTheDlEnum() {
            // given
            final MultiVariateChecker partChecker = checkerOf("part");

            // when
            final ConstraintCheck red = partChecker.checkRuntimeValue(part("part", "red"));
            final ConstraintCheck green = partChecker.checkRuntimeValue(part("part", "green"));

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, red);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, green);
        }

        private MultiVariateChecker checkerOf(final String type) {
            final Instance annotation = typeNamed(type).getConstraints()
                                                       .getFirst();
            final Expression condition = annotation.findAttribute("expression")
                                                   .getValue();

            return new MultiVariateChecker(condition);
        }

        /**
         * @return A grid with the given rows of cells, each row an array object.
         */
        private EObject grid(final double[]... rows) {
            final ClassDefinition gridType = typeNamed("grid");
            final EClass gridClass = classes.toEClass(gridType);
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

            final EObject grid = EcoreUtil.create(gridClass);
            grid.eSet(cells, arrays);

            return grid;
        }

        private EObject part(final String type, final String colour) {
            final EClass partClass = classes.toEClass(typeNamed(type));
            final EObject part = EcoreUtil.create(partClass);
            final EStructuralFeature colourFeature = partClass.getEStructuralFeature("colour");
            final EEnum colours = (EEnum) colourFeature.getEType();
            part.eSet(colourFeature, colours.getEEnumLiteral(colour));

            return part;
        }

        private ClassDefinition typeNamed(final String name) {
            return module.getTypes()
                         .stream()
                         .filter(type -> name.equals(type.getName()))
                         .findFirst()
                         .orElseThrow();
        }
    }
}
