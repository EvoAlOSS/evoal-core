package de.evoal.pipeline.api.model;

import java.util.ArrayList;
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

    @Nested
    @DisplayName("given a composite whose children throw when they are closed")
    class FailingChildren {
        private final List<String> closed = new ArrayList<>();

        @Test
        public void everyChildIsClosedAndTheFirstExceptionCarriesTheLaterOnes() {
            // given
            final PipelineComposite composite = PipelineComposite.of(List.of(new Closing("first", true),
                                                                             new Closing("second", false),
                                                                             new Closing("third", true)));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, composite::close);

            // then
            Assertions.assertEquals(List.of("first", "second", "third"), closed);
            Assertions.assertEquals("first", e.getMessage());
            Assertions.assertEquals(1, e.getSuppressed().length);
            Assertions.assertEquals("third", e.getSuppressed()[0].getMessage());
        }

        /**
         * A child that notes its close and may throw then.
         */
        private final class Closing extends Limit {
            private final boolean fails;

            private final String name;

            private Closing(final String name, final boolean fails) {
                super(1);

                this.name = name;
                this.fails = fails;
            }

            @Override
            public void close() {
                closed.add(name);
                if(fails) {
                    throw new IllegalStateException(name);
                }
            }
        }
    }
}
