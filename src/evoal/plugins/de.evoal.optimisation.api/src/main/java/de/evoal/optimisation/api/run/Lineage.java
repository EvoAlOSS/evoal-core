package de.evoal.optimisation.api.run;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;

import de.evoal.optimisation.api.execution.ExecutionRecorder;

/**
 * How a candidate came from other candidates, its predecessors.
 *
 * @param kind The kind of the relationship.
 * @param predecessors The predecessors.
 * @param properties Further details of the relationship, e.g., the reason of a replacement,
 *   by property name, in insertion order. The kernel records them on the relationship of the
 *   memory model. Every name has to be defined with the scope {@code RELATIONSHIP}
 *   ({@link de.evoal.optimisation.api.execution.ExecutionRecorder#defineProperty}).
 * @param pair For a recombination: an object shared by the lineages of the children of the
 *   same recombination, so the kernel can link them as siblings, {@code null} otherwise.
 * @param influences The candidates of earlier iterations that influenced how the candidate was
 *   created without being its predecessors, e.g., the positions that attract a particle. The
 *   kernel records each as an {@code Influence} relationship.
 */
public record Lineage(Kind kind,
                      List<Candidate> predecessors,
                      Map<String, Object> properties,
                      Object pair,
                      List<Influence> influences) {
    /**
     * The relationship property that names the role of the targets of an influence
     *   ({@link Influence#role()}).
     */
    public static final String INFLUENCE_ROLE = "role";

    /**
     * A candidate without predecessors, e.g., an initial or sampled candidate.
     */
    public static final Lineage NONE = new Lineage(Kind.NONE, List.of());

    /**
     * The lineage of a candidate whose iteration is recorded: it forgot its predecessors
     *   ({@link Candidate#forgetPredecessors()}).
     */
    public static final Lineage RECORDED = new Lineage(Kind.RECORDED, List.of());

    /**
     * @throws IllegalArgumentException if the number of predecessors does not fit the kind.
     */
    public Lineage {
        predecessors.forEach(Objects::requireNonNull);
        predecessors = List.copyOf(predecessors);
        properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
        influences = List.copyOf(influences);

        final boolean fits = switch(kind) {
            case NONE, RECORDED -> predecessors.isEmpty();
            case IDENTITY, MUTATION, REPLACEMENT -> predecessors.size() == 1;
            case RECOMBINATION -> !predecessors.isEmpty();
        };

        if(!fits) {
            final int numberOfPredecessors = predecessors.size();
            throw new IllegalArgumentException("A lineage of kind " + kind + " cannot have "
                                               + numberOfPredecessors + " predecessors.");
        }

        if(pair != null && kind != Kind.RECOMBINATION) {
            throw new IllegalArgumentException("Only a recombination has siblings, not a lineage of kind " + kind
                                               + ".");
        }

        final boolean withoutPredecessors = kind == Kind.NONE || kind == Kind.RECORDED;
        if(withoutPredecessors && !properties.isEmpty()) {
            throw new IllegalArgumentException("A lineage without predecessors has no relationship for the properties "
                                               + properties.keySet() + ".");
        }

        if(withoutPredecessors && !influences.isEmpty()) {
            throw new IllegalArgumentException("A lineage without predecessors has no influences.");
        }
    }

    /**
     * Creates a lineage without influences.
     *
     * @param kind The kind of the relationship.
     * @param predecessors The predecessors.
     * @param properties Further details of the relationship.
     * @param pair For a recombination: an object shared by the lineages of the children of the
     *   same recombination, {@code null} otherwise.
     */
    public Lineage(final Kind kind,
                   final List<Candidate> predecessors,
                   final Map<String, Object> properties,
                   final Object pair) {
        this(kind, predecessors, properties, pair, List.of());
    }

    /**
     * Creates a lineage without properties.
     *
     * @param kind The kind of the relationship.
     * @param predecessors The predecessors.
     */
    public Lineage(final Kind kind, final List<Candidate> predecessors) {
        this(kind, predecessors, Map.of(), null);
    }

    /**
     * Creates a lineage without siblings.
     *
     * @param kind The kind of the relationship.
     * @param predecessors The predecessors.
     * @param properties Further details of the relationship.
     */
    public Lineage(final Kind kind, final List<Candidate> predecessors,
                   final Map<String, Object> properties) {
        this(kind, predecessors, properties, null);
    }

    /**
     * Defines the relationship property {@link #INFLUENCE_ROLE} unless it is already defined.
     *   Every algorithm that records influences calls it while it is created, so several of them
     *   can share one execution.
     *
     * @param recorder The recorder of the execution.
     * @throws IllegalStateException if the property is already defined with another value type
     *   or as a list.
     */
    public static void defineInfluenceRole(final ExecutionRecorder recorder) {
        final Optional<PropertyDefinition> existing = recorder.findPropertyDefinition(INFLUENCE_ROLE,
                                                                                      PropertyScope.RELATIONSHIP);
        if(existing.isEmpty()) {
            recorder.defineProperty(INFLUENCE_ROLE, PropertyScope.RELATIONSHIP, PropertyValueType.TEXT, false,
                                    "The role of the targets of an influence, e.g., personal-best.");
            return;
        }

        final PropertyDefinition definition = existing.get();
        if(definition.getValueType() != PropertyValueType.TEXT || definition.isList()) {
            throw new IllegalStateException("The relationship property '" + INFLUENCE_ROLE + "' is already defined "
                                            + "with another type, so influences cannot be recorded.");
        }
    }

    /**
     * @param predecessor The unchanged candidate.
     * @return The lineage of a candidate that is the same as its predecessor.
     */
    public static Lineage identity(final Candidate predecessor) {
        final List<Candidate> predecessors = List.of(predecessor);

        return new Lineage(Kind.IDENTITY, predecessors);
    }

    /**
     * @param predecessor The mutated candidate.
     * @return The lineage of a candidate that is a changed version of its predecessor.
     */
    public static Lineage mutation(final Candidate predecessor) {
        final List<Candidate> predecessors = List.of(predecessor);

        return new Lineage(Kind.MUTATION, predecessors);
    }

    /**
     * @return The only predecessor of an identity, mutation or replacement.
     * @throws IllegalStateException if the lineage has not exactly one predecessor.
     */
    public Candidate predecessor() {
        requireNotRecorded();
        final int numberOfPredecessors = predecessors.size();
        if(numberOfPredecessors != 1) {
            throw new IllegalStateException("A lineage of kind " + kind + " has " + numberOfPredecessors
                                            + " predecessors.");
        }

        return predecessors.getFirst();
    }

    /**
     * @return The predecessors.
     * @throws IllegalStateException if the candidate forgot its predecessors
     *   ({@link Kind#RECORDED}).
     */
    @Override
    public List<Candidate> predecessors() {
        requireNotRecorded();
        return predecessors;
    }

    /**
     * @param predecessors The parents.
     * @return The lineage of a candidate that combines its predecessors.
     */
    public static Lineage recombination(final List<Candidate> predecessors) {
        return new Lineage(Kind.RECOMBINATION, predecessors);
    }

    /**
     * @param predecessors The parents.
     * @param pair An object shared by the lineages of both children of the recombination.
     * @return The lineage of a child that combines its predecessors and has a sibling.
     */
    public static Lineage recombination(final List<Candidate> predecessors, final Object pair) {
        final Map<String, Object> noProperties = Map.of();

        return new Lineage(Kind.RECOMBINATION, predecessors, noProperties, pair);
    }

    /**
     * @param replaced The candidate that failed a check.
     * @return The lineage of a candidate that took the place of the replaced one, but is not
     *   derived from it.
     */
    public static Lineage replacement(final Candidate replaced) {
        final List<Candidate> predecessors = List.of(replaced);

        return new Lineage(Kind.REPLACEMENT, predecessors);
    }

    private void requireNotRecorded() {
        if(kind == Kind.RECORDED) {
            throw new IllegalStateException("The candidate was recorded in an earlier iteration and forgot its "
                                            + "predecessors.");
        }
    }

    /**
     * @param role The role of the targets, e.g., {@code personal-best}.
     * @param targets The candidates of earlier iterations that influenced the candidate.
     * @return The same lineage with one more influence.
     */
    public Lineage withInfluence(final String role, final List<Candidate> targets) {
        final Map<String, Object> noProperties = Map.of();

        return withInfluence(new Influence(role, targets, noProperties));
    }

    /**
     * @param influence The influence to add.
     * @return The same lineage with one more influence, recorded after the existing ones.
     */
    public Lineage withInfluence(final Influence influence) {
        final List<Influence> extended = new ArrayList<>(influences);
        extended.add(influence);

        return new Lineage(kind, predecessors, properties, pair, extended);
    }

    /**
     * Sets several properties with one copy of the properties. A lineage that gets several
     *   properties should use it instead of {@link #withProperty} per property.
     *
     * @param added The properties to set, in the order in which they are recorded.
     * @return The same lineage with the properties set.
     */
    public Lineage withProperties(final Map<String, Object> added) {
        final Map<String, Object> extended = new LinkedHashMap<>(properties);
        extended.putAll(added);

        return new Lineage(kind, predecessors, extended, pair, influences);
    }

    /**
     * @param name The name of the property.
     * @param value The value of the property.
     * @return The same lineage with the property set.
     */
    public Lineage withProperty(final String name, final Object value) {
        final Map<String, Object> added = Collections.singletonMap(name, value);

        return withProperties(added);
    }

    /**
     * Candidates of earlier iterations that influenced how a candidate was created without being
     *   its predecessors.
     *
     * @param role The role of the targets, recorded as the property {@link #INFLUENCE_ROLE}, e.g.,
     *   {@code personal-best}.
     * @param targets The influencing candidates, at least one.
     * @param properties Further details of the influence, by property name, in insertion order.
     *   Every name has to be defined with the scope {@code RELATIONSHIP}.
     */
    public record Influence(String role, List<Candidate> targets, Map<String, Object> properties) {
        /**
         * @throws IllegalArgumentException if the role is blank, there are no targets or a
         *   property is named {@link #INFLUENCE_ROLE}.
         */
        public Influence {
            Objects.requireNonNull(role);
            if(role.isBlank()) {
                throw new IllegalArgumentException("An influence needs a role.");
            }

            targets.forEach(Objects::requireNonNull);
            targets = List.copyOf(targets);
            if(targets.isEmpty()) {
                throw new IllegalArgumentException("The influence '" + role + "' has no targets.");
            }

            if(properties.containsKey(INFLUENCE_ROLE)) {
                throw new IllegalArgumentException("The property '" + INFLUENCE_ROLE
                                                   + "' of an influence is its role.");
            }
            properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
        }
    }

    /**
     * The kinds of relationships, see the relationships of the memory model.
     */
    public enum Kind {
        /**
         * No predecessor.
         */
        NONE,

        /**
         * The same candidate as the predecessor.
         */
        IDENTITY,

        /**
         * A changed version of the predecessor.
         */
        MUTATION,

        /**
         * A combination of the predecessors.
         */
        RECOMBINATION,

        /**
         * A candidate that took the place of its predecessor, e.g., because the predecessor
         *   failed a check.
         */
        REPLACEMENT,

        /**
         * The candidate belongs to an iteration that is recorded and forgot its predecessors
         *   ({@link Candidate#forgetPredecessors()}), so that it does not keep earlier
         *   candidates in memory. It has no relationship, and recording it again is an error.
         */
        RECORDED
    }
}
