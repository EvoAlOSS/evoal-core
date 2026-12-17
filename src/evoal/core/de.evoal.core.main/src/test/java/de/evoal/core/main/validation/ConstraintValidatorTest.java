package de.evoal.core.main.validation;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.event.Event;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import de.evoal.core.api.validation.constraints.ConfigurationChecker;
import de.evoal.core.api.validation.constraints.ConfiguredChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.api.validation.constraints.Severity;
import de.evoal.core.api.validation.context.EObjectContext;
import de.evoal.core.api.validation.context.ResourceContext;
import de.evoal.core.api.validation.model.Diagnostics;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.exceptions.InitializationException;

/**
 * The {@link ConstraintValidator} checks the annotations of an attribute against the value that a run uses.
 */
public class ConstraintValidatorTest {
    @Nested
    @DisplayName("given an attribute of type int whose value divides integers")
    public class GivenADivisionOfIntegers {
        /**
         * The values that the checker of the annotation is given.
         */
        private final List<Object> checked = new ArrayList<>();

        @SuppressWarnings("unchecked")
        private ConstraintValidator validator() throws ReflectiveOperationException, InitializationException {
            final ConfigurationChecker checker = value -> {
                checked.add(value);
                return ConstraintCheck.satisfied();
            };
            final ConstraintCheckers checkers = Mockito.mock(ConstraintCheckers.class);
            Mockito.when(checkers.forConfiguration(ArgumentMatchers.any()))
                   .thenReturn(Optional.of(new ConfiguredChecker<>(checker, Severity.ERROR)));

            final ConstraintValidator validator = new ConstraintValidator();
            set(validator, "checkerFactory", checkers);
            set(validator, "events", Mockito.mock(Event.class));

            return validator;
        }

        private static void set(final Object object, final String name, final Object value)
                throws ReflectiveOperationException {
            final Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(object, value);
        }

        @Test
        public void theAnnotationIsCheckedAgainstTheCutValue() throws ReflectiveOperationException,
                                                                      InitializationException {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        type 't' {
                            @UpperBoundary { boundary := 2; }
                            'n' : int;
                            @UpperBoundary { boundary := 2; }
                            'r' : real;
                        }

                        const instance 't' 'i' := 't' { 'n' := 5 / 2; 'r' := 5 / 2; };
                    }
                    """);
            final Instance instance = (Instance) module.getConstants().getFirst().getValue();
            final EObjectContext context = new EObjectContext(new ResourceContext(instance.eResource()), "i", instance);

            // when
            validator().validate(context, instance);

            // then
            Assertions.assertEquals(List.of(2, 2.5), checked);
        }
    }
}
