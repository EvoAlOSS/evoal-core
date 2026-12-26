package de.evoal.optimisation.ea.main.operators;

import java.util.List;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.ProblemCorrelations;
import de.evoal.optimisation.ea.api.genotype.Chromosome;
import de.evoal.optimisation.ea.api.genotype.Genes;
import de.evoal.optimisation.ea.api.operators.GeneExchange;
import de.evoal.optimisation.ea.api.operators.RecombinationOperator;
import de.evoal.optimisation.ea.main.correlation.CorrelationTransfer;
import de.evoal.optimisation.ea.main.correlation.Linkage;

/**
 * Linkage crossover (DL type {@code 'linkage-crossover'}, specific to EvoAl): the wrapped
 *   {@code crossover} exchanges the genes, and its probability and applicability are used.
 *   Afterwards, the features of every building block and of every correlated pair of the DDL
 *   are inherited from the same parent, regardless of their chromosome and representation
 *   ({@link Linkage#link}). The linkage of a group of genes is the probability that the
 *   crossover conserves it (G. R. Harik, D. E. Goldberg: Learning linkage. Foundations of
 *   Genetic Algorithms 4, 1997, pp. 247-262, section 2). The operator conserves every group
 *   whose anchor comes from one parent. Correlations are used if their absolute coefficient
 *   is at least {@code 'minimum-correlation'} (see {@link CorrelationTransfer} for the other
 *   conditions). Building blocks are always used. Only recombinations that exchange genes
 *   ({@link GeneExchange}) can be wrapped. The DL states it with the attribute type
 *   {@code instance 'gene-exchange'}, which is checked when the configuration is loaded.
 *   The wrapped crossover's check is applied, and model chromosomes are rejected by the DL
 *   ({@code @Requires} of the type).
 */
@Dependent
@Named("de.evoal.optimisation.ea.optimisation.linkage-crossover")
@Slf4j
public class LinkageCrossover implements RecombinationOperator {
    @Inject
    private FeatureBoundaries boundaries;

    @Inject
    private ProblemCorrelations correlations;

    /**
     * The recombination that exchanges the genes.
     */
    private RecombinationOperator crossover;

    @Inject
    private AttributeEvaluator evaluator;

    @Inject
    private AttributeHelper helper;

    /**
     * Keeps the features of building blocks and correlated pairs together.
     */
    private Linkage linkage;

    /**
     * Creates a crossover that is configured by {@link #init(EObject)}.
     */
    public LinkageCrossover() {
    }

    /**
     * Creates a configured crossover, e.g., for tests.
     *
     * @param crossover The recombination that exchanges the genes.
     * @param linkage Keeps the features of building blocks and correlated pairs together.
     * @param <C> The type of the recombination.
     */
    public <C extends RecombinationOperator & GeneExchange> LinkageCrossover(final C crossover, final Linkage linkage) {
        this.crossover = crossover;
        this.linkage = linkage;
    }

    /**
     * Checks the wrapped crossover against the chromosome.
     */
    @Override
    public void check(final Chromosome chromosome) throws InitializationException {
        crossover.check(chromosome);
    }

    @Override
    public RecombinationOperator init(final EObject configuration) throws InitializationException {
        crossover = BeanFactory.createComponent(RecombinationOperator.class, helper.lookup(configuration, "crossover"));

        final double minimum = evaluator.attributeToDouble(configuration, "minimum-correlation");
        final List<Correlation> all = correlations.correlations()
                                                  .all();
        final CorrelationTransfer transfer = new CorrelationTransfer(all, minimum, boundaries, "linkage-crossover");
        linkage = Linkage.of(correlations.correlations(), transfer);
        if(linkage.groups().isEmpty()) {
            log.warn("The 'linkage-crossover' around '{}' uses no correlation and no building block of the DDL; it "
                     + "only applies the wrapped crossover.", crossover.name());
        }

        return this;
    }

    /**
     * Keeps the features of building blocks and correlated pairs of two children together.
     *
     * @param parentA The parent whose place the first child takes.
     * @param parentB The other parent.
     * @param childA The first child after the crossover, whose values are changed.
     * @param childB The second child after the crossover, whose values are changed.
     * @return The set features with their anchor, e.g. {@code x:2 with x:1} or
     *   {@code x:7, x:12 with x:0}.
     */
    public List<String> link(final TypedEObject parentA, final TypedEObject parentB, final TypedEObject childA,
                             final TypedEObject childB) {
        return linkage.link(parentA, parentB, childA, childB);
    }

    /**
     * @return Keeps the features of building blocks and correlated pairs together.
     */
    public Linkage linkage() {
        return linkage;
    }

    @Override
    public String name() {
        return "linkage-crossover(" + crossover.name() + ")";
    }

    @Override
    public double probability() {
        return crossover.probability();
    }

    @Override
    public void recombine(final Genes first, final Genes second, final RandomGenerator random) {
        crossover.recombine(first, second, random);
    }
}
