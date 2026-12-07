package de.evoal.optimisation.api.statistics.io;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

/**
 * The write helpers ({@link WriterHelper}): an output that fails is stopped once and not written or flushed any
 *   more.
 */
public class WriterHelperTest {
    private static final Object[] FIRST_RECORD = {0, 1.5};

    private static final Object[] SECOND_RECORD = {1, 2.5};

    /**
     * Whether the output is stopped.
     */
    private final AtomicBoolean stopped = new AtomicBoolean();

    private final WriterStrategy strategy = Mockito.mock(WriterStrategy.class);

    /**
     * An output that remembers whether it is stopped, like the CSV writer.
     */
    private final Writer writer = Mockito.mock(Writer.class);

    /**
     * Answers {@link Writer#stop()}.
     */
    private Object markStopped(final InvocationOnMock invocation) {
        stopped.set(true);

        return null;
    }

    @BeforeEach
    public void rememberTheStop() {
        Mockito.when(writer.isStopped())
               .thenAnswer(invocation -> stopped.get());
        Mockito.doAnswer(this::markStopped)
               .when(writer)
               .stop();
    }

    @Nested
    @DisplayName("given an output that works")
    class WorkingOutput {
        @Test
        public void theRecordsAreWrittenInOrderAndFlushed() throws Exception {
            // given
            final List<Object[]> records = List.of(FIRST_RECORD, SECOND_RECORD);

            // when
            WriterHelper.addRecords(writer, records);

            // then
            final InOrder order = Mockito.inOrder(writer);
            order.verify(writer).addRecord(FIRST_RECORD);
            order.verify(writer).addRecord(SECOND_RECORD);
            order.verify(writer).flush();
            Mockito.verify(writer, Mockito.never()).stop();
        }
    }

    @Nested
    @DisplayName("given an output that fails to write")
    class FailingOutput {
        @Test
        public void aLaterRecordIsNotWritten() throws Exception {
            // given
            WriterHelper.addRecord(writer, FIRST_RECORD);

            // when
            WriterHelper.addRecord(writer, SECOND_RECORD);

            // then
            Mockito.verify(writer, Mockito.never()).addRecord(SECOND_RECORD);
        }

        @BeforeEach
        public void setUp() throws Exception {
            final WriterException failure = new WriterException("The disk is full.", null);

            Mockito.doThrow(failure)
                   .when(writer)
                   .addRecord(ArgumentMatchers.any());
        }

        @Test
        public void theOutputIsStoppedOnce() throws Exception {
            // when
            WriterHelper.addRecord(writer, FIRST_RECORD);
            WriterHelper.addRecord(writer, SECOND_RECORD);
            WriterHelper.flush(strategy, writer);

            // then
            Mockito.verify(writer, Mockito.times(1)).stop();
        }

        @Test
        public void theStoppedOutputIsNotFlushedAtTheEndOfTheRun() throws Exception {
            // given
            WriterHelper.addRecord(writer, FIRST_RECORD);

            // when
            WriterHelper.flush(strategy, writer);

            // then
            Mockito.verify(strategy, Mockito.never()).flush(writer);
        }
    }

    @Nested
    @DisplayName("given an output that fails to flush at the end of the run")
    class FailingFlush {
        @Test
        public void theOutputIsStopped() throws Exception {
            // given
            final WriterException failure = new WriterException("The disk is full.", null);
            Mockito.doThrow(failure)
                   .when(strategy)
                   .flush(writer);

            // when
            WriterHelper.flush(strategy, writer);

            // then
            final boolean stopped = writer.isStopped();
            Assertions.assertTrue(stopped);
        }
    }
}
