package de.evoal.core.api.languages;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.main.interpreter.LiteralSwitch;

/**
 * Tests the references to attributes (#398): {@code self.'x'} in an annotation on a type is an
 *   attribute of the type, also an inherited one, a name outside of such an annotation is a
 *   constant, and an evaluator that checks no constraint rejects both. {@code evoal-lang} checks
 *   which names link, and the run-time checks evaluate the conditions.
 */
public class AttributeReferenceTest {
    @Nested
    @DisplayName("given a condition on the attributes of the checked object")
    public class GivenOneName {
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
    @DisplayName("given a condition on an attribute without self")
    public class GivenNoSelf {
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
