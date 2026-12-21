package de.evoal.surrogate.main.resampling;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * The values of the attributes of a resampling scheme that {@link ResampleFunction} evaluates during the run.
 */
public class ResampleFunctionTest {
    @Nested
    @DisplayName("given an attribute of type integer whose value divides integers")
    public class GivenADivisionOfIntegers {
        private final Instance instance = (Instance) LanguageHelper.<DefinitionModule>parse("test.dl", """
                module test {
                    type 'scheme' {
                        'k' : integer;
                        'share' : real;
                    }

                    const instance 'scheme' 'i' := 'scheme' { 'k' := 11 / 2; 'share' := 11 / 2; };
                }
                """).getConstants().getFirst().getValue();

        @Test
        public void aRealKeepsItsFraction() {
            // when
            final Object share = ResampleFunction.value(new InterpreterState(), instance, "share");

            // then
            Assertions.assertEquals(5.5, share);
        }

        @Test
        public void theFractionOfAnIntIsCut() {
            // when
            final Object k = ResampleFunction.value(new InterpreterState(), instance, "k");

            // then
            Assertions.assertEquals(5, k);
        }
    }
}
