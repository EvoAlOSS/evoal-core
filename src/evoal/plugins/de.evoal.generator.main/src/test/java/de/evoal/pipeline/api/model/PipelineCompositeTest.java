package de.evoal.pipeline.api.model;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.pipeline.impl.components.misc.Limit;

/**
 * The {@link PipelineComposite}, the inner node of the tree of pipeline components.
 */
public class PipelineCompositeTest {
    @Nested
    @DisplayName("given a composite of components")
    class CompositeOfComponents {
        private final PipelineComposite composite = PipelineComposite.of(List.of(new Limit(1), new Limit(2)));

        @Test
        public void itHasNoSpaceOfItsOwn() {
            // when
            final UnsupportedOperationException e =
                    Assertions.assertThrows(UnsupportedOperationException.class, composite::getPipelineSpace);

            // then
            Assertions.assertEquals("A composite of pipeline components has no space of its own.", e.getMessage());
        }
    }
}
