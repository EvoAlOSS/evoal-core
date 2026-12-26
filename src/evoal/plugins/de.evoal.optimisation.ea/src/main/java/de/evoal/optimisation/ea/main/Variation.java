package de.evoal.optimisation.ea.main;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.random.RandomService;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.ea.api.genotype.BoundaryHandling;
import de.evoal.optimisation.ea.api.genotype.Chromosome;
import de.evoal.optimisation.ea.api.genotype.Genes;
import de.evoal.optimisation.ea.api.genotype.Genome;
import de.evoal.optimisation.ea.api.genotype.Genotype;
import de.evoal.optimisation.ea.api.operators.MutationOperator;
import de.evoal.optimisation.ea.api.operators.RecombinationOperator;
import de.evoal.optimisation.ea.main.operators.CorrelationAwareMutation;
import de.evoal.optimisation.ea.main.operators.LinkageCrossover;
import de.evoal.optimisation.ea.main.statistics.LinkageStatistics;

/**
 * Recombines and mutates the genomes of one run, following the probability rules of the
 *   EA:
 * <ul>
 *   <li>a recombination is applied to a pair with its probability, one draw per pair and
 *     use, and then changes the chromosome of the use,</li>
 *   <li>a mutation is applied to a child with its probability, one draw per child and use,
 *     and then changes every gene of the chromosome of the use with the gene probability
 *     (default 1 / n, n the number of genes of the chromosome, for a model the number of
 *     attribute values the mutation applies to, see {@link MutationOperator#geneCount}),</li>
 *   <li>the uses are applied in the order of the {@link OperatorPlan}. After every use, the
 *     boundary handling brings the genes back into their boundaries.</li>
 *   <li>before the first use, the boundary handling also brings the genes of both parents into
 *     their boundaries, so that every operator gets genes within them, also from a given
 *     candidate outside them. No operator is noted for this step.</li>
 * </ul>
 * Every use draws from its own named stream of the {@link RandomService}, so the variation
 *   does not depend on the number of threads.
 * <p>
 * A child becomes a candidate with the properties {@code operators} (the operators that
 *   changed its genome) and {@code changed-features} (the features whose genes differ from
 *   the parent whose place it takes). A child that was recombined refers to both parents and
 *   its sibling, a child that was only mutated to its parent, and a child without changes is
 *   a copy of its parent and keeps the evaluation.
 * <p>
 * A mutation that fires first chooses the mutation to apply
 *   ({@link MutationOperator#choose}). The property {@code operators} names the chosen one.
 * <p>
 * A {@link CorrelationAwareMutation} propagates its change to correlated features after the
 *   use (properties {@code primary-features} and {@code propagated-features}). A
 *   {@link LinkageCrossover} keeps the features of building blocks and correlated pairs of both
 *   children together after the use (property {@code linked-features}).
 * <p>
 * The linkage step and the statistics compare the children with the parents as the genotype
 *   represents them (encoded and decoded again), since a real feature of a bit or Gray
 *   chromosome is rounded to its grid and the initial population is not created by the
 *   genotype.
 * <p>
 * If the run records {@link LinkageStatistics}, every kept child of a recombination that fired
 *   is counted with its state before the first linkage step of the pair and after the
 *   recombinations (decoded only then), not the dropped second child of the last pair of an
 *   odd lambda. The statistics draw no random numbers.
 */
final class Variation {
    /**
     * The name of the property with the operators.
     */
    static final String OPERATORS = "operators";

    /**
     * The name of the property with the changed features.
     */
    static final String CHANGED_FEATURES = "changed-features";

    /**
     * The name of the property with the features that a correlation-aware mutation changed
     *   itself.
     */
    static final String PRIMARY_FEATURES = "primary-features";

    /**
     * The name of the property with the changes that a correlation-aware mutation propagated.
     */
    static final String PROPAGATED_FEATURES = "propagated-features";

    /**
     * The name of the property with the features that a linkage crossover set.
     */
    static final String LINKED_FEATURES = "linked-features";

    private final BoundaryHandling boundaryHandling;

    private final Genotype genotype;

    private final List<OperatorUse<MutationOperator>> mutations;
    private final List<RandomGenerator> mutationRandom = new ArrayList<>();

    private final List<OperatorUse<RecombinationOperator>> recombinations;
    private final List<RandomGenerator> recombinationRandom = new ArrayList<>();

    /**
     * Counts how often the recombinations preserve building blocks and correlated pairs,
     *   {@code null} if nothing is counted.
     */
    private final LinkageStatistics statistics;

    /**
     * Creates a variation without linkage statistics, e.g., for tests.
     *
     * @param genotype The genotype.
     * @param plan The operators.
     * @param boundaryHandling Brings the genes back into their boundaries.
     * @param random Gives the random streams of the current run.
     */
    Variation(final Genotype genotype, final OperatorPlan plan, final BoundaryHandling boundaryHandling,
              final RandomService random) {
        this(genotype, plan, boundaryHandling, random, null);
    }

    /**
     * @param genotype The genotype.
     * @param plan The operators.
     * @param boundaryHandling Brings the genes back into their boundaries.
     * @param random Gives the random streams of the current run.
     * @param statistics Counts how often the recombinations preserve building blocks and
     *   correlated pairs, {@code null} or not recording if nothing is counted.
     */
    Variation(final Genotype genotype, final OperatorPlan plan, final BoundaryHandling boundaryHandling,
              final RandomService random, final LinkageStatistics statistics) {
        this.statistics = statistics != null && statistics.isRecording() ? statistics : null;
        this.genotype = genotype;
        this.boundaryHandling = boundaryHandling;
        this.recombinations = plan.recombinations();
        this.mutations = plan.mutations();

        recombinations.forEach(use -> recombinationRandom.add(random.random(use.stream())));
        mutations.forEach(use -> mutationRandom.add(random.random(use.stream())));
    }

    /**
     * Recombines a pair of parents into two children.
     */
    List<Offspring> recombine(final Candidate first, final Candidate second) {
        return recombine(first, second, true);
    }

    /**
     * Recombines a pair of parents into two children.
     *
     * @param countSibling Whether the linkage statistics count the second child, which is not
     *   used when a child is varied again or when it is the dropped child of the last pair of an
     *   odd lambda.
     */
    List<Offspring> recombine(final Candidate first, final Candidate second, final boolean countSibling) {
        final Object pair = new Object();
        final Genome genomeA = encoded(first);
        final Genome genomeB = encoded(second);
        final Offspring offspringA = new Offspring(genomeA, List.of(first, second), pair);
        final Offspring offspringB = new Offspring(genomeB, List.of(second, first), pair);

        boolean fired = false;
        TypedEObject unlinkedA = null;
        TypedEObject unlinkedB = null;

        // the parents as the genotype represents them, e.g. rounded to the precision of a bit chromosome,
        // created when needed
        TypedEObject parentA = null;
        TypedEObject parentB = null;

        for(int index = 0; index < recombinations.size(); ++index) {
            final OperatorUse<RecombinationOperator> use = recombinations.get(index);
            final RandomGenerator random = recombinationRandom.get(index);

            if(random.nextDouble() >= use.operator().probability()) {
                continue;
            }
            fired = true;

            final Genome beforeA = offspringA.genome.copy();
            final Genome beforeB = offspringB.genome.copy();
            final int chromosome = use.chromosome();
            final Genes genesA = offspringA.genome.chromosomes().get(chromosome);
            final Genes genesB = offspringB.genome.chromosomes().get(chromosome);
            use.operator().recombine(genesA, genesB, random);
            genotype.chromosomes().get(chromosome).handleBoundaries(genesA, boundaryHandling);
            genotype.chromosomes().get(chromosome).handleBoundaries(genesB, boundaryHandling);

            if(use.operator() instanceof LinkageCrossover crossover) {
                if(parentA == null) {
                    parentA = represented(first);
                    parentB = represented(second);
                }
                if(statistics != null && unlinkedA == null) {
                    unlinkedA = genotype.decode(offspringA.genome);
                    unlinkedB = genotype.decode(offspringB.genome);
                }
                link(crossover, offspringA, offspringB, parentA, parentB);
            }

            final String name = use.operator()
                                   .name();
            noteChange(offspringA, beforeA, name, true);
            noteChange(offspringB, beforeB, name, true);
        }

        if(statistics != null && fired) {
            if(parentA == null) {
                parentA = represented(first);
                parentB = represented(second);
            }

            final TypedEObject childA = genotype.decode(offspringA.genome);
            statistics.count(parentA, parentB, unlinkedA == null ? childA : unlinkedA, childA);

            if(countSibling) {
                final TypedEObject childB = genotype.decode(offspringB.genome);
                statistics.count(parentA, parentB, unlinkedB == null ? childB : unlinkedB, childB);
            }
        }

        return List.of(offspringA, offspringB);
    }

    /**
     * @return The genome of the input of the candidate, with the boundary handling applied to every
     *   chromosome, so that the operators get genes within the boundaries also from a given candidate
     *   outside them. The step belongs to no operator, the properties of a child do not name it.
     */
    private Genome encoded(final Candidate candidate) {
        final TypedEObject input = candidate.input();
        final Genome genome = genotype.encode(input);
        final List<Genes> genes = genome.chromosomes();
        final List<Chromosome> chromosomes = genotype.chromosomes();
        for(int index = 0; index < genes.size(); ++index) {
            final Genes chromosomeGenes = genes.get(index);
            chromosomes.get(index)
                       .handleBoundaries(chromosomeGenes, boundaryHandling);
        }

        return genome;
    }

    /**
     * @return The input of the candidate as the genotype represents it: encoded with the boundary
     *   handling ({@link #encoded}) and decoded again, so a real feature of a bit or Gray chromosome
     *   lies on its grid and every feature within its boundaries, like the decoded children. The
     *   initial population is not created by the genotype.
     */
    private TypedEObject represented(final Candidate candidate) {
        final Genome genome = encoded(candidate);

        return genotype.decode(genome);
    }

    /**
     * Redoes the variation of a child: recombines its parents again and keeps the child in
     *   the place of the same parent, then mutates it. The draws continue the streams.
     *
     * @return The new child. Its sibling is not recreated.
     */
    Offspring revary(final Offspring child) {
        final Offspring again = recombine(child.parents.get(0), child.parents.get(1), false).getFirst();
        mutate(again);

        return again;
    }

    /**
     * Mutates a child.
     */
    void mutate(final Offspring child) {
        for(int u = 0; u < mutations.size(); ++u) {
            final OperatorUse<MutationOperator> use = mutations.get(u);
            final RandomGenerator random = mutationRandom.get(u);

            if(random.nextDouble() >= use.operator().probability()) {
                continue;
            }

            final MutationOperator mutation = use.operator().choose(random);

            final int chromosomeIndex = use.chromosome();
            final Genes chromosomeGenes = child.genome.chromosomes().get(chromosomeIndex);
            final int genesOfMutation = mutation.geneCount(chromosomeGenes);
            final int geneCount = Math.max(1, genesOfMutation);
            final double geneProbability = mutation.geneProbability()
                                                   .orElse(1.0 / geneCount);

            final Genome before = child.genome.copy();
            mutation.mutate(chromosomeGenes, geneProbability, random);
            genotype.chromosomes().get(chromosomeIndex).handleBoundaries(chromosomeGenes, boundaryHandling);

            if(mutation instanceof CorrelationAwareMutation correlationAware) {
                propagate(correlationAware, child, before);
            }

            noteChange(child, before, mutation.name(), false);
        }
    }

    /**
     * Keeps the features of building blocks and correlated pairs of the children together and
     *   notes the set features.
     *
     * @param parentA The first parent as the genotype represents it.
     * @param parentB The second parent as the genotype represents it.
     */
    private void link(final LinkageCrossover crossover, final Offspring offspringA,
                      final Offspring offspringB, final TypedEObject parentA, final TypedEObject parentB) {
        final TypedEObject childA = genotype.decode(offspringA.genome);
        final TypedEObject childB = genotype.decode(offspringB.genome);
        final List<String> linked = crossover.link(parentA, parentB, childA, childB);
        if(linked.isEmpty()) {
            return;
        }

        final Set<EStructuralFeature> linkedFeatures = crossover.linkage()
                                                                .features();
        genotype.write(offspringA.genome, childA, linkedFeatures);
        genotype.write(offspringB.genome, childB, linkedFeatures);
        offspringA.linkedFeatures.addAll(linked);
        offspringB.linkedFeatures.addAll(linked);
    }

    /**
     * Propagates the changes of a correlation-aware mutation and notes the primary and the
     *   propagated changes. A mutation without a usable correlation notes nothing: the
     *   properties are only defined if the DDL declares correlations, and the primary features
     *   would only repeat the changed features.
     */
    private void propagate(final CorrelationAwareMutation mutation, final Offspring child, final Genome before) {
        if(mutation.transfer().correlations().isEmpty()) {
            return;
        }

        final List<String> primary = genotype.changedFeatures(before, child.genome);
        if(primary.isEmpty()) {
            return;
        }

        final TypedEObject after = genotype.decode(child.genome);
        final List<String> propagated = mutation.propagate(genotype.decode(before), after);
        child.primaryFeatures.addAll(primary);
        if(propagated.isEmpty()) {
            return;
        }

        genotype.write(child.genome, after, mutation.transfer().features());
        child.propagatedFeatures.addAll(propagated);
    }

    /**
     * The properties of a step of the child: the operators and the changed features, and those of
     *   the correlation-aware mutations and the linkage crossovers that are not empty.
     *
     * @param child The child.
     * @param operators The operators of the step.
     * @param changedFeatures The features that the step changed.
     * @param withLinkage Whether the step includes the recombination, so that the linked features
     *   belong to it.
     * @return The properties in their order.
     */
    private static Map<String, Object> properties(final Offspring child, final List<String> operators,
                                                  final List<String> changedFeatures, final boolean withLinkage) {
        final Map<String, Object> properties = new LinkedHashMap<>();
        final List<String> operatorNames = List.copyOf(operators);
        properties.put(OPERATORS, operatorNames);
        properties.put(CHANGED_FEATURES, changedFeatures);
        if(!child.primaryFeatures.isEmpty()) {
            final List<String> primaryFeatures = List.copyOf(child.primaryFeatures);
            properties.put(PRIMARY_FEATURES, primaryFeatures);
        }
        if(!child.propagatedFeatures.isEmpty()) {
            final List<String> propagatedFeatures = List.copyOf(child.propagatedFeatures);
            properties.put(PROPAGATED_FEATURES, propagatedFeatures);
        }
        if(withLinkage && !child.linkedFeatures.isEmpty()) {
            final List<String> linkedFeatures = List.copyOf(child.linkedFeatures);
            properties.put(LINKED_FEATURES, linkedFeatures);
        }

        return properties;
    }

    /**
     * Notes the operator for the child if it changed the genome of the child, and whether it was
     *   a recombination.
     *
     * @param before The genome of the child before the operator.
     */
    private void noteChange(final Offspring child, final Genome before, final String operator,
                            final boolean recombination) {
        if(!genotype.isUnchanged(before, child.genome)) {
            child.operators.add(operator);
            child.recombined |= recombination;
        }
    }

    /**
     * @return The candidate of the child, related to its parents: an unchanged copy of the first
     *   parent, a recombination of the parents or a mutation of the first parent, with the
     *   operators that changed the child and the changed features.
     */
    Candidate toCandidate(final Offspring child) {
        final Candidate parent = child.parents.getFirst();
        if(genotype.isUnchanged(child.parentGenome, child.genome)) {
            return parent.copy();
        }

        final Lineage origin = child.recombined
                ? Lineage.recombination(child.parents, child.pair)
                : Lineage.mutation(parent);
        final List<String> changedFeatures = genotype.changedFeatures(child.parentGenome, child.genome);
        final Map<String, Object> properties = properties(child, child.operators, changedFeatures, true);

        return new Candidate(genotype.decode(child.genome), origin.withProperties(properties));
    }

    /**
     * The candidate of a child after its mutation ({@link #mutate}). Its lineage relates it to
     *   the parents as {@link #toCandidate}. If the mutation changed it, its step lineage is the
     *   mutation of the recombined child, with the operators and changed features of the
     *   mutation. A child that the mutation left unchanged is the recombined child itself, and a
     *   child equal to its first parent is an unchanged copy of it, as in {@link #toCandidate}.
     *
     * @param child The mutated child.
     * @param recombined The candidate of the child after the recombination ({@link #toCandidate}).
     * @param beforeMutation The genome of the child before the mutation.
     * @param operatorsBefore The number of operators that changed the child before the mutation.
     * @return The candidate of the child.
     */
    Candidate toMutatedCandidate(final Offspring child, final Candidate recombined, final Genome beforeMutation,
                                 final int operatorsBefore) {
        if(genotype.isUnchanged(beforeMutation, child.genome)) {
            return recombined;
        }

        final Candidate candidate = toCandidate(child);
        if(candidate.lineage().kind() == Lineage.Kind.IDENTITY) {
            // equal to the first parent: the copy keeps its evaluation
            return candidate;
        }

        final List<String> mutationOperators = child.operators.subList(operatorsBefore, child.operators.size());
        final List<String> changedFeatures = genotype.changedFeatures(beforeMutation, child.genome);
        final Map<String, Object> properties = properties(child, mutationOperators, changedFeatures, false);
        final Lineage step = Lineage.mutation(recombined)
                                    .withProperties(properties);

        return new Candidate(candidate.input(), candidate.lineage(), step);
    }
}
