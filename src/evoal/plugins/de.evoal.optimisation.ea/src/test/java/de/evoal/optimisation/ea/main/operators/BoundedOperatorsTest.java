package de.evoal.optimisation.ea.main.operators;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.optimisation.ea.api.genotype.RealGenes;

/**
 * Golden values of simulated binary crossover and polynomial mutation, computed with the formulas of
 *   {@code realcross} and {@code real_mutate_ind} of the NSGA-II reference implementation, revision 1.1.6
 *   (Deb, Pratap, Agarwal and Meyarivan 2002), and checked with Python, Java's {@code StrictMath} and the C
 *   code with identical bits. The values are compared exactly.
 * <p>
 * SBX of the parents y1 &lt; y2 within [l, h] with the distribution index eta_c and the draw u:
 *   beta = 1 + 2 (y1 - l) / (y2 - y1) for the first child and 1 + 2 (h - y2) / (y2 - y1) for the second,
 *   alpha = 2 - beta^-(eta_c + 1), beta_q = (u alpha)^(1 / (eta_c + 1)) if u &lt;= 1 / alpha, else
 *   (1 / (2 - u alpha))^(1 / (eta_c + 1)), and the children are 0.5 ((y1 + y2) -/+ beta_q (y2 - y1)).
 *   The draws per gene: one of at most 0.5 crosses, then u, then one above 0.5 keeps the order of the
 *   children.
 * <p>
 * Polynomial mutation of y within [l, h] with the distribution index eta_m and the draw u: for u &lt;= 0.5,
 *   delta_q = (2 u + (1 - 2 u) (1 - (y - l) / (h - l))^(eta_m + 1))^(1 / (eta_m + 1)) - 1, else
 *   delta_q = 1 - (2 (1 - u) + 2 (u - 0.5) (1 - (h - y) / (h - l))^(eta_m + 1))^(1 / (eta_m + 1)), and the
 *   result is y + delta_q (h - l). The draws per gene: one of at most the gene probability mutates, then u.
 */
class BoundedOperatorsTest {
    /**
     * @return A generator that returns the draws in their order.
     */
    private static RandomGenerator draws(final double... values) {
        final Iterator<Double> iterator = Arrays.stream(values)
                                                .boxed()
                                                .iterator();

        return new RandomGenerator() {
            @Override
            public double nextDouble() {
                return iterator.next();
            }

            @Override
            public long nextLong() {
                throw new UnsupportedOperationException("The operators draw doubles only.");
            }
        };
    }

    @Nested
    @DisplayName("given simulated binary crossover with eta_c 20 within [0, 1]")
    class SimulatedBinaryCrossover {
        private final SbxCrossover crossover = new SbxCrossover(1.0, 20.0);

        private final double[] lower = {0.0};

        private final double[] upper = {1.0};

        /**
         * @return The two children of the parents for the draw u.
         */
        private double[] children(final double first, final double second, final double u) {
            final RealGenes a = new RealGenes(new double[] {first}, lower, upper);
            final RealGenes b = new RealGenes(new double[] {second}, lower, upper);
            final RandomGenerator random = draws(0.25, u, 0.75);

            crossover.recombine(a, b, random);

            return new double[] {a.get(0), b.get(0)};
        }

        @Test
        @DisplayName("the parents 0.2 and 0.7 give the golden children for u 0.3 and u 0.8")
        void innerParents() {
            // given
            final double first = 0.2;
            final double second = 0.7;

            // when
            final double[] low = children(first, second, 0.3);
            final double[] high = children(first, second, 0.8);

            // then
            Assertions.assertEquals(0.20600791544968614, low[0]);
            Assertions.assertEquals(0.69399210949252677, low[1]);
            Assertions.assertEquals(0.18885040740999548, high[0]);
            Assertions.assertEquals(0.71114969937402162, high[1]);
        }

        @Test
        @DisplayName("the parents at the boundaries give the golden children for u 0.5")
        void parentsAtTheBoundaries() {
            // given
            final double first = 0.0;
            final double second = 1.0;

            // when
            final double[] children = children(first, second, 0.5);

            // then
            Assertions.assertEquals(0.016234110738054197, children[0]);
            Assertions.assertEquals(0.98376588926194586, children[1]);
        }

        @Test
        @DisplayName("a draw of exactly 0.5 crosses and exchanges the children, as in realcross")
        void drawOfOneHalf() {
            // given
            final RealGenes a = new RealGenes(new double[] {0.2}, lower, upper);
            final RealGenes b = new RealGenes(new double[] {0.7}, lower, upper);
            final RandomGenerator random = draws(0.5, 0.3, 0.5);

            // when
            crossover.recombine(a, b, random);

            // then
            Assertions.assertEquals(0.69399210949252677, a.get(0));
            Assertions.assertEquals(0.20600791544968614, b.get(0));
        }
    }

    @Nested
    @DisplayName("given polynomial mutation with eta_m 20 within [-5, 5]")
    class PolynomialMutationValues {
        private final PolynomialMutation mutation = new PolynomialMutation(1.0, 1.0, 20.0);

        /**
         * @return The mutated value of y for the draw u, with the gene probability 0.5 and the draw of the
         *   gene.
         */
        private double mutated(final double y, final double u, final double geneDraw) {
            final RealGenes genes = new RealGenes(new double[] {y}, new double[] {-5.0}, new double[] {5.0});
            final RandomGenerator random = draws(geneDraw, u);

            mutation.mutate(genes, 0.5, random);

            return genes.get(0);
        }

        @Test
        @DisplayName("y 1 gives the golden values for u 0.1, 0.5 and 0.9")
        void innerValue() {
            // given
            final double y = 1.0;

            // when
            final List<Double> values = List.of(mutated(y, 0.1, 0.25), mutated(y, 0.5, 0.25), mutated(y, 0.9, 0.25));

            // then: delta_q is 0 for u 0.5 in both branches
            Assertions.assertEquals(List.of(0.26223326808486513, 1.0, 1.7377280393573105), values);
        }

        @Test
        @DisplayName("y at the lower boundary stays there for u 0.25")
        void valueAtTheBoundary() {
            // given
            final double y = -5.0;

            // when
            final double value = mutated(y, 0.25, 0.25);

            // then
            Assertions.assertEquals(-5.0, value);
        }

        @Test
        @DisplayName("a draw of exactly the gene probability mutates the gene, as in real_mutate_ind")
        void drawOfTheGeneProbability() {
            // given
            final double y = 1.0;

            // when
            final double value = mutated(y, 0.1, 0.5);

            // then
            Assertions.assertEquals(0.26223326808486513, value);
        }
    }

    @Test
    @DisplayName("the DL gives 'sbx-crossover' the distribution index 20 of Deb et al. 2002, section IV-A")
    void theDlStatesTheDistributionIndexOfThePaper() {
        // given
        final DefinitionModule module = LanguageHelper.loadFromClasspath("de/evoal/optimisation/ea/optimisation.dl");

        // when
        final ClassDefinition type = module.getTypes()
                                           .stream()
                                           .filter(definition -> "sbx-crossover".equals(definition.getName()))
                                           .findFirst()
                                           .orElseThrow();
        final AttributeDefinition index = type.findAttribute("distribution-index");
        final Expression initialisation = index.getInitialisation();

        // then
        Assertions.assertEquals(20.0, new ConstantEvaluator().doSwitch(initialisation));
    }
}
