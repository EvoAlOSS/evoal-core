package de.evoal.pipeline.api.model;

import java.util.Iterator;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.TypedEObject;

/**
 * A component that delivers rows from a file or a folder, e.g. {@code reader}. As the first step of a
 *   pipeline it is the source ({@link #toStream()}), later in a pipeline it fills the written data
 *   of each row ({@link #apply(TypedEObject)}). It is a {@link FiniteComponent}: the pipeline ends
 *   when there are no more rows.
 * <p>
 * A subclass sets the rows in its {@code init}.
 */
@Slf4j
public abstract class RowSource extends PipelineComponentImpl implements PipelineSource, FiniteComponent {
    /**
     * What the rows are read from, e.g. {@code file 'data.csv'}.
     */
    private String origin;

    private Iterator<TypedEObject> rows;

    /**
     * The number of rows read so far.
     */
    private long rowsRead;

    /**
     * @throws IllegalStateException if there are no more rows.
     */
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        if(!rows.hasNext()) {
            throw new IllegalStateException("The " + origin + " has no more rows after " + rowsRead + ".");
        }

        final TypedEObject row = rows.next();
        ++rowsRead;
        copy(row, object);

        return object;
    }

    /**
     * Copies the written data of the row to the object. Data without a value in the row has none
     *   in the object either.
     */
    private void copy(final TypedEObject row, final TypedEObject object) {
        for(final EStructuralFeature feature : getWrites()) {
            if(row.eIsSet(feature)) {
                final Object value = row.eGet(feature);
                object.eSet(feature, value);
            } else {
                object.eUnset(feature);
            }
        }
    }

    @Override
    public String describe() {
        return "the " + origin + " (" + rowsRead + (rowsRead == 1 ? " row)" : " rows)");
    }

    @Override
    public boolean hasMoreRows() {
        return rows.hasNext();
    }

    /**
     * @param origin What the rows are read from, for messages, e.g. {@code file 'data.csv'}.
     * @param rows The rows with the written data of the step. A row is used only once.
     */
    protected void setRows(final @NonNull String origin, final @NonNull Iterator<TypedEObject> rows) {
        this.origin = origin;
        this.rows = rows;
    }

    private TypedEObject toPipelineRow(final TypedEObject row) {
        ++rowsRead;
        final TypedEObject object = getPipelineSpace().newEObject();
        copy(row, object);

        return object;
    }

    @Override
    public @NonNull Stream<@NonNull TypedEObject> toStream() {
        log.info("Generating data stream for space {}.", getPipelineSpace());
        final Spliterator<TypedEObject> spliterator = Spliterators.spliteratorUnknownSize(rows, Spliterator.ORDERED);

        return StreamSupport.stream(spliterator, false)
                            .map(this::toPipelineRow);
    }
}
