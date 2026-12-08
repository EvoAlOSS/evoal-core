package de.evoal.core.api.languages;

import java.util.List;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.main.interpreter.LiteralSwitch;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;

/**
 * Tests the references with {@code self} in constraints (#398): {@code self.'x'} is an attribute
 *   of the annotated type, also an inherited one, {@code self.'a'.'b'} is the attribute
 *   {@code 'b'} of the object in {@code 'a'}, and {@code self} is only known in annotations on a
 *   type.
 */
public class AttributeReferenceTest {
    /**
     * Types with a sampler that has a range, and a sampler {@code checked}. The first placeholder
     *   is the condition of the constraint on samplers, the second the attributes that
     *   {@code checked} sets.
     */
    private static final String MODULE = """
            import "definitions" from 'de.evoal.core.constraints';

            module test {
                const real 'samples' := 1000.0;

                type 'interval' {
                    'lower' : real := 0.0;
                }

                type 'range' extends 'interval' {
                    'upper' : real := 1.0;
                    'step' : optional real;
                }

                type 'shifted-range' extends 'range' {
                    'lower' : real := 0.5;
                    'shift' : real := 0.1;
                }

                type 'component' {
                    'seed' : real := 42.0;
                }

                type 'stranger' {
                    'seed' : real := 7.0;
                    'secret' : real := 3.0;
                }

                @MultiVariateConstraint { 'expression' := %s; }
                type 'sampler' extends 'component' {
                    'samples' : real := 10.0;
                    'range' : instance 'range';
                    'ranges' : optional array instance 'range';
                }

                type 'special-sampler' extends 'sampler' {
                    'samples' : real := 20.0;
                }

                const instance 'sampler' 'checked' := %s;
            }
            """;

    /**
     * @return The result of the constraint on samplers for the checked sampler.
     */
    private static ConstraintCheck check(final String condition, final String sampler) {
        final String text = MODULE.formatted(condition, sampler);
        final DefinitionModule module = LanguageHelper.parse("test.dl", text);
        final MultiVariateChecker checker = new MultiVariateChecker(conditionOf(module));

        final ConstantDefinition constant = module.getConstants()
                                                  .stream()
                                                  .filter(definition -> "checked".equals(definition.getName()))
                                                  .findFirst()
                                                  .orElseThrow();
        final Object checked = new ConstantEvaluator().doSwitch(constant.getValue());

        return checker.check(checked);
    }

    private static Expression conditionOf(final DefinitionModule module) {
        final ClassDefinition sampler = module.getTypes()
                                              .stream()
                                              .filter(type -> "sampler".equals(type.getName()))
                                              .findFirst()
                                              .orElseThrow();
        final Instance annotation = sampler.getConstraints()
                                           .getFirst();

        return annotation.findAttribute("expression")
                         .getValue();
    }

    private static List<String> errorsOf(final String text) {
        return errorsOf("test.dl", text);
    }

    private static List<String> errorsOf(final String fileName, final String text) {
        final EObject module = LanguageHelper.parseAllowingErrors(fileName, text);

        return module.eResource()
                     .getErrors()
                     .stream()
                     .map(Resource.Diagnostic::getMessage)
                     .toList();
    }

    private static List<String> errorsOfCondition(final String condition) {
        final String text = MODULE.formatted(condition, "'sampler' { 'range' := 'range' {}; }");

        return errorsOf(text);
    }

    @Nested
    @DisplayName("given a condition on the attributes of the checked object")
    public class GivenOneName {
        @Test
        public void anAttributeHidesAConstantWithTheSameName() {
            // when
            final ConstraintCheck check = check("self.'samples' = 10.0", "'sampler' {}");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void anInheritedAttributeIsFound() {
            // when
            final ConstraintCheck byDefault = check("self.'seed' = 42.0", "'sampler' {}");
            final ConstraintCheck set = check("self.'seed' = 5.0", "'sampler' { 'seed' := 5.0; }");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, byDefault);
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, set);
        }

        @Test
        public void anInheritedAttributeOfAnImportedTypeIsFound() {
            // when
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        @MultiVariateConstraint { 'expression' := self.'boundary' > 0.0; }
                        type 'Positive' extends 'LowerBoundary' {
                        }
                    }
                    """);

            // then
            final TreeIterator<EObject> contents = conditionOfFirstType(module).eAllContents();
            AttributeReference reference = null;
            while(contents.hasNext()) {
                if(contents.next() instanceof AttributeReference found) {
                    reference = found;
                }
            }
            Assertions.assertNotNull(reference);
            Assertions.assertEquals("boundary", reference.getAttribute().getName());
            Assertions.assertNull(reference.getTarget());
        }

        @Test
        public void anAttributeThatASubtypeDeclaresAgainHasTheDefaultOfTheSubtype() {
            // when
            final ConstraintCheck byDefault = check("self.'samples' = 20.0", "'special-sampler' {}");
            final ConstraintCheck set = check("self.'samples' = 5.0", "'special-sampler' { 'samples' := 5.0; }");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, byDefault);
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, set);
        }

        private static Expression conditionOfFirstType(final DefinitionModule module) {
            final ClassDefinition type = module.getTypes()
                                               .getFirst();
            final Instance annotation = type.getConstraints()
                                            .getFirst();

            return annotation.findAttribute("expression")
                             .getValue();
        }
    }

    @Nested
    @DisplayName("given a condition on the attributes of an object in an attribute")
    public class GivenTwoNames {
        @Test
        public void aSetAttributeHasItsValue() {
            // given
            final String sampler = "'sampler' { 'range' := 'range' { 'upper' := 5.0; }; }";

            // when
            final ConstraintCheck equal = check("self.'range'.'upper' = 5.0", sampler);
            final ConstraintCheck different = check("self.'range'.'upper' = 1.0", sampler);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, equal);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, different);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"self.'range'.'upper' = 1.0", "self.'range'.'lower' = 0.0"})
        public void anUnsetAttributeHasItsDefault(final String condition) {
            // when
            final ConstraintCheck check = check(condition, "'sampler' { 'range' := 'range' {}; }");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void anObjectOfASubtypeHasTheDefaultsOfTheSubtype() {
            // when
            final ConstraintCheck check = check("self.'range'.'lower' = 0.5",
                                                "'sampler' { 'range' := 'shifted-range' {}; }");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @ParameterizedTest(name = "{0} of {1}")
        @CsvSource(quoteCharacter = '"', value = {
                "self.'range'.'step' > 0.0, 'sampler' { 'range' := 'range' {}; }",
                "self.'range'.'upper' > 0.0, 'sampler' {}"
        })
        public void anAttributeWithoutAValueCannotBeChecked(final String condition, final String sampler) {
            // when
            final ConstraintCheck check = check(condition, sampler);

            // then
            final ConstraintCheck.NotCheckable notCheckable =
                    Assertions.assertInstanceOf(ConstraintCheck.NotCheckable.class, check);
            Assertions.assertTrue(notCheckable.reason().contains("is not set"), notCheckable.reason());
        }
    }

    @Nested
    @DisplayName("given a name that is no attribute of the type before it")
    public class GivenAnUnknownName {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "self.'secret' > 0.0",
                "self.'stranger'.'secret' > 0.0",
                "self.'stranger.secret' > 0.0",
                "self.'range.upper' > 0.0",
                "self.'component'.'seed' > 0.0",
                "self.'range'.'secret' > 0.0",
                "self.'range'.'shift' > 0.0",
                "self.'range'.'samples' > 0.0",
                "self.'ranges'.'upper' > 0.0",
                "self.'samples'.'upper' > 0.0"
        })
        public void theReferenceIsALinkingError(final String condition) {
            // when
            final List<String> errors = errorsOfCondition(condition);

            // then
            Assertions.assertFalse(errors.isEmpty());
            Assertions.assertTrue(errors.stream().allMatch(error -> error.contains("AttributeDefinition")),
                                  errors::toString);
        }
    }

    @Nested
    @DisplayName("given self outside of an annotation on a type")
    public class GivenAnotherPlace {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "type 't' { 'x' : real; @LowerBoundary { boundary := self.'x'; } 'y' : real; }",
                "type 't' { 'x' : real; 'y' : real := self.'x'; }",
                "type 't' { 'x' : real; } const real 'c' := self.'x';",
                "type 't' { 'x' : real; } def void f(@LowerBoundary { boundary := self.'x'; } real 'p');",
                "@MultiVariateConstraint { 'expression' := self.'x' > 0; } nominal enum 'x' ( 'y' );"
        })
        public void theReferenceIsALinkingError(final String definitions) {
            // given
            final String text = """
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        %s
                    }
                    """.formatted(definitions);

            // when
            final List<String> errors = errorsOf(text);

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("AttributeDefinition 'x'"), errors::toString);
        }

        @Test
        public void theReferenceInADataDescriptionIsALinkingError() {
            // when
            final List<String> errors = errorsOf("test.ddl", """
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        data:
                            @LowerBoundary { boundary := self.'x'; }
                            quotient real data 'x';
                    }
                    """);

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("AttributeDefinition 'x'"), errors::toString);
        }
    }

    @Nested
    @DisplayName("given a condition on an attribute without self")
    public class GivenNoSelf {
        @Test
        public void anAttributeOfTheCheckedObjectIsRead() {
            // when
            final ConstraintCheck check = check("'samples' = 5.0", "'sampler' { 'samples' := 5.0; }");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void anAttributeHidesAConstantWithTheSameName() {
            // when
            final ConstraintCheck check = check("'samples' = 10.0", "'sampler' {}");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void anInheritedAttributeIsFound() {
            // when
            final ConstraintCheck byDefault = check("'seed' = 42.0", "'sampler' {}");
            final ConstraintCheck set = check("'seed' = 5.0", "'sampler' { 'seed' := 5.0; }");

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, byDefault);
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, set);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "'secret' = 3.0",
                "'stranger'.'secret' = 3.0",
                "'stranger'.'seed' = 7.0",
                "'sampler'.'samples' = 10.0",
                "'range'.'upper' = 1.0",
                "'test'.'sampler'.'samples' = 10.0"
        })
        public void anyOtherNameOfAnAttributeIsALinkingError(final String condition) {
            // when
            final List<String> errors = errorsOfCondition(condition);

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("ValueDefinition"), errors::toString);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "type 't' { 'x' : real; @LowerBoundary { boundary := 'x'; } 'y' : real; }",
                "type 't' { 'x' : real; 'y' : real := 'x'; }",
                "type 't' { 'x' : real; } const real 'c' := 't'.'x';"
        })
        public void anAttributeOutsideOfAnAnnotationOnATypeIsALinkingError(final String definitions) {
            // given
            final String text = """
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        %s
                    }
                    """.formatted(definitions);

            // when
            final List<String> errors = errorsOf(text);

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("ValueDefinition"), errors::toString);
        }

        @Test
        public void aConstantWithTheNameOfAnAttributeIsFoundOutsideOfAnAnnotationOnAType() {
            // when
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        const real 'x' := 2.0;

                        type 't' {
                            'x' : real;
                            @LowerBoundary { boundary := 'x'; }
                            'y' : real := 'x';
                        }
                    }
                    """);

            // then
            final AttributeDefinition attribute = module.getTypes()
                                                        .getFirst()
                                                        .findAttribute("y");
            final Instance annotation = attribute.getConstraints()
                                                 .getFirst();
            final Expression boundary = annotation.findAttribute("boundary")
                                                  .getValue();
            Assertions.assertEquals(2.0, new ConstantEvaluator().doSwitch(attribute.getInitialisation()));
            Assertions.assertEquals(2.0, new ConstantEvaluator().doSwitch(boundary));
        }

        @Test
        public void valueIsAnUnknownName() {
            // when
            final List<String> errors = errorsOfCondition("value > 0.0");

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("'value'"), errors::toString);
        }
    }

    @Nested
    @DisplayName("given an evaluator that checks no constraint")
    public class GivenAnotherEvaluator {
        @Test
        public void selfIsRejectedWithAMessage() {
            // given
            final AttributeReference reference = ExpressionsFactory.eINSTANCE.createAttributeReference();
            final ConstantEvaluator interpreter = new ConstantEvaluator();
            final ValueConverter converter = new ValueConverter();

            // when
            final IllegalArgumentException interpreted = Assertions.assertThrows(IllegalArgumentException.class,
                                                                                 () -> interpreter.doSwitch(reference));
            final IllegalArgumentException converted = Assertions.assertThrows(IllegalArgumentException.class,
                                                                               () -> converter.doSwitch(reference));

            // then
            Assertions.assertEquals("'self' can only be part of a constraint expression.", interpreted.getMessage());
            Assertions.assertEquals(interpreted.getMessage(), converted.getMessage());
        }

        @Test
        public void anAttributeWithoutSelfIsRejectedWithAMessage() {
            // given
            final AttributeDefinition attribute = DefinitionsFactory.eINSTANCE.createAttributeDefinition();
            attribute.setName("x");
            final ValueDefinitionReference reference = ExpressionsFactory.eINSTANCE.createValueDefinitionReference();
            reference.setDefinition(attribute);
            final LiteralSwitch interpreter = new LiteralSwitch(new InterpreterState());

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> interpreter.doSwitch(reference));

            // then
            Assertions.assertEquals("The attribute 'x' can only be part of a constraint expression.",
                                    error.getMessage());
        }
    }
}
