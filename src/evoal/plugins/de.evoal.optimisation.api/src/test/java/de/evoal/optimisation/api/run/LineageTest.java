package de.evoal.optimisation.api.run;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;

import de.evoal.optimisation.api.execution.ExecutionRecorder;

public class LineageTest {
    private final Lineage mutation = Lineage.mutation(Mockito.mock(Candidate.class));

    private final Candidate target = Mockito.mock(Candidate.class);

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
            final Lineage lineage = mutation.withProperty("c", 3L).withProperties(added);

            // then
            Assertions.assertEquals(List.of("c", "b", "a"), List.copyOf(lineage.properties().keySet()));
            Assertions.assertEquals(List.of(3L, 2L, 1L), List.copyOf(lineage.properties().values()));
        }

        @Test
        public void withPropertiesReplacesAPropertyWithTheSameName() {
            // when
            final Lineage lineage = mutation.withProperty("a", 1L).withProperties(Map.of("a", 2L));

            // then
            Assertions.assertEquals(Map.of("a", 2L), lineage.properties());
        }

        @Test
        public void withPropertiesLeavesTheOriginalUnchanged() {
            // when
            mutation.withProperties(Map.of("a", 1L));

            // then
            Assertions.assertEquals(Map.of(), mutation.properties());
        }
    }

    @Nested
    @DisplayName("given a mutation without influences")
    class Influences {
        @Test
        public void withInfluenceAddsTheInfluencesInOrder() {
            // when
            final Lineage lineage = mutation.withInfluence("personal-best", List.of(target))
                                            .withInfluence("neighbourhood-best", List.of(target));

            // then
            final List<String> roles = lineage.influences().stream().map(Lineage.Influence::role).toList();
            Assertions.assertEquals(List.of("personal-best", "neighbourhood-best"), roles);
        }

        @Test
        public void withInfluenceLeavesTheOriginalUnchanged() {
            // when
            mutation.withInfluence("personal-best", List.of(target));

            // then
            Assertions.assertEquals(List.of(), mutation.influences());
        }

        @Test
        public void withPropertiesKeepsTheInfluences() {
            // given
            final Lineage influenced = mutation.withInfluence("personal-best", List.of(target));

            // when
            final Lineage lineage = influenced.withProperty("a", 1L);

            // then
            Assertions.assertEquals(influenced.influences(), lineage.influences());
        }

        @Test
        public void aLineageWithoutPredecessorsHasNoInfluences() {
            // given
            final Lineage.Influence influence = new Lineage.Influence("personal-best", List.of(target), Map.of());
            final List<Lineage.Influence> influences = List.of(influence);

            // when, then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> new Lineage(Lineage.Kind.NONE, List.of(), Map.of(), null, influences));
        }

        @Test
        public void anInfluenceNeedsARoleAndTargets() {
            // when, then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> new Lineage.Influence(" ", List.of(target), Map.of()));
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> new Lineage.Influence("personal-best", List.of(), Map.of()));
        }

        @Test
        public void thePropertyRoleOfAnInfluenceIsItsRole() {
            // given
            final Map<String, Object> properties = Map.of(Lineage.INFLUENCE_ROLE, "x");

            // when, then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> new Lineage.Influence("personal-best", List.of(target), properties));
        }
    }

    @Nested
    @DisplayName("given the recorder of an execution")
    class InfluenceRole {
        private final ExecutionRecorder recorder = Mockito.mock(ExecutionRecorder.class);

        private void existingDefinition(final PropertyValueType type, final boolean list) {
            final PropertyDefinition definition = Mockito.mock(PropertyDefinition.class);
            Mockito.when(definition.getValueType()).thenReturn(type);
            Mockito.when(definition.isList()).thenReturn(list);
            Mockito.when(recorder.findPropertyDefinition(Lineage.INFLUENCE_ROLE, PropertyScope.RELATIONSHIP))
                   .thenReturn(Optional.of(definition));
        }

        @Test
        public void theInfluenceRoleIsDefinedIfItIsMissing() {
            // given
            Mockito.when(recorder.findPropertyDefinition(Lineage.INFLUENCE_ROLE, PropertyScope.RELATIONSHIP))
                   .thenReturn(Optional.empty());

            // when
            Lineage.defineInfluenceRole(recorder);

            // then
            Mockito.verify(recorder)
                   .defineProperty(Mockito.eq(Lineage.INFLUENCE_ROLE), Mockito.eq(PropertyScope.RELATIONSHIP),
                                   Mockito.eq(PropertyValueType.TEXT), Mockito.eq(false), Mockito.anyString());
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

        @Test
        public void anExistingDefinitionOfAnotherTypeIsRejected() {
            // given
            existingDefinition(PropertyValueType.INTEGER, false);

            // when, then
            Assertions.assertThrows(IllegalStateException.class, () -> Lineage.defineInfluenceRole(recorder));
        }
    }
}
