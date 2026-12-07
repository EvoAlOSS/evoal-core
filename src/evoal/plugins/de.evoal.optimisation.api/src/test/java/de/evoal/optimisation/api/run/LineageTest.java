package de.evoal.optimisation.api.run;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;

import de.evoal.optimisation.api.execution.ExecutionRecorder;

/**
 * The properties and influences of a lineage ({@link Lineage}) and the definition of the influence role in the
 *   recorder of an execution.
 */
public class LineageTest {
    private Lineage mutation;

    private final Candidate target = Mockito.mock(Candidate.class);

    @BeforeEach
    public void setUp() {
        final Candidate predecessor = Mockito.mock(Candidate.class);
        mutation = Lineage.mutation(predecessor);
    }

    @Nested
    @DisplayName("given a mutation without properties")
    class Properties {
        @Test
        public void withPropertiesKeepsTheEarlierPropertiesAndTheOrder() {
            // given
            final Map<String, Object> added = new LinkedHashMap<>();
            added.put("b", 2L);
            added.put("a", 1L);

            // when
            final Lineage lineage = mutation.withProperty("c", 3L)
                                            .withProperties(added);

            // then
            final Map<String, Object> properties = lineage.properties();
            final Set<String> keys = properties.keySet();
            final List<String> names = List.copyOf(keys);
            final Collection<Object> propertyValues = properties.values();
            final List<Object> values = List.copyOf(propertyValues);
            final List<String> expectedNames = List.of("c", "b", "a");
            final List<Long> expectedValues = List.of(3L, 2L, 1L);

            Assertions.assertEquals(expectedNames, names);
            Assertions.assertEquals(expectedValues, values);
        }

        @Test
        public void withPropertiesLeavesTheOriginalUnchanged() {
            // given
            final Map<String, Object> added = Map.of("a", 1L);

            // when
            mutation.withProperties(added);

            // then
            final Map<String, Object> properties = mutation.properties();
            final Map<String, Object> noProperties = Map.of();

            Assertions.assertEquals(noProperties, properties);
        }

        @Test
        public void withPropertiesReplacesAPropertyWithTheSameName() {
            // given
            final Map<String, Object> added = Map.of("a", 2L);

            // when
            final Lineage lineage = mutation.withProperty("a", 1L)
                                            .withProperties(added);

            // then
            final Map<String, Object> properties = lineage.properties();

            Assertions.assertEquals(added, properties);
        }
    }

    @Nested
    @DisplayName("given a mutation without influences")
    class Influences {
        private List<Candidate> targets;

        @Test
        public void aLineageWithoutPredecessorsHasNoInfluences() {
            // given
            final Map<String, Object> noProperties = Map.of();
            final Lineage.Influence influence = new Lineage.Influence("personal-best", targets, noProperties);
            final List<Lineage.Influence> influences = List.of(influence);
            final List<Candidate> noPredecessors = List.of();

            // when
            final Executable creation = () -> new Lineage(Lineage.Kind.NONE, noPredecessors, noProperties, null,
                                                          influences);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void anInfluenceNeedsARoleAndTargets() {
            // given
            final Map<String, Object> noProperties = Map.of();
            final List<Candidate> noTargets = List.of();

            // when
            final Executable withoutRole = () -> new Lineage.Influence(" ", targets, noProperties);
            final Executable withoutTargets = () -> new Lineage.Influence("personal-best", noTargets, noProperties);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, withoutRole);
            Assertions.assertThrows(IllegalArgumentException.class, withoutTargets);
        }

        @BeforeEach
        public void setUp() {
            targets = List.of(target);
        }

        @Test
        public void thePropertyRoleOfAnInfluenceIsItsRole() {
            // given
            final Map<String, Object> properties = Map.of(Lineage.INFLUENCE_ROLE, "x");

            // when
            final Executable creation = () -> new Lineage.Influence("personal-best", targets, properties);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void withInfluenceAddsTheInfluencesInOrder() {
            // when
            final Lineage lineage = mutation.withInfluence("personal-best", targets)
                                            .withInfluence("neighbourhood-best", targets);

            // then
            final List<String> roles = lineage.influences()
                                              .stream()
                                              .map(Lineage.Influence::role)
                                              .toList();
            final List<String> expectedRoles = List.of("personal-best", "neighbourhood-best");

            Assertions.assertEquals(expectedRoles, roles);
        }

        @Test
        public void withInfluenceLeavesTheOriginalUnchanged() {
            // when
            mutation.withInfluence("personal-best", targets);

            // then
            final List<Lineage.Influence> influences = mutation.influences();
            final List<Lineage.Influence> noInfluences = List.of();

            Assertions.assertEquals(noInfluences, influences);
        }

        @Test
        public void withPropertiesKeepsTheInfluences() {
            // given
            final Lineage influenced = mutation.withInfluence("personal-best", targets);

            // when
            final Lineage lineage = influenced.withProperty("a", 1L);

            // then
            final List<Lineage.Influence> expected = influenced.influences();
            final List<Lineage.Influence> actual = lineage.influences();

            Assertions.assertEquals(expected, actual);
        }
    }

    @Nested
    @DisplayName("given the recorder of an execution")
    class InfluenceRole {
        private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

        @Test
        public void anExistingDefinitionOfAnotherTypeIsRejected() {
            // given
            existingDefinition(PropertyValueType.INTEGER, false);

            // when
            final Executable definition = () -> Lineage.defineInfluenceRole(recorder);

            // then
            Assertions.assertThrows(IllegalStateException.class, definition);
        }

        @Test
        public void anExistingDefinitionOfTheSameTypeIsKept() {
            // given
            existingDefinition(PropertyValueType.TEXT, false);

            // when
            Lineage.defineInfluenceRole(recorder);

            // then
            Mockito.verify(recorder, Mockito.never())
                   .defineProperty(Mockito.anyString(), Mockito.any(), Mockito.any(), Mockito.anyBoolean(),
                                   Mockito.anyString());
        }

        private void existingDefinition(final PropertyValueType type, final boolean list) {
            final PropertyDefinition definition = Mockito.mock(PropertyDefinition.class);
            final Optional<PropertyDefinition> found = Optional.of(definition);
            Mockito.when(definition.getValueType()).thenReturn(type);
            Mockito.when(definition.isList()).thenReturn(list);
            Mockito.when(recorder.findPropertyDefinition(Lineage.INFLUENCE_ROLE, PropertyScope.RELATIONSHIP))
                   .thenReturn(found);
        }

        @Test
        public void theInfluenceRoleIsDefinedIfItIsMissing() {
            // given
            final Optional<PropertyDefinition> notFound = Optional.empty();
            Mockito.when(recorder.findPropertyDefinition(Lineage.INFLUENCE_ROLE, PropertyScope.RELATIONSHIP))
                   .thenReturn(notFound);

            // when
            Lineage.defineInfluenceRole(recorder);

            // then
            Mockito.verify(recorder)
                   .defineProperty(Mockito.eq(Lineage.INFLUENCE_ROLE), Mockito.eq(PropertyScope.RELATIONSHIP),
                                   Mockito.eq(PropertyValueType.TEXT), Mockito.eq(false), Mockito.anyString());
        }
    }
}
