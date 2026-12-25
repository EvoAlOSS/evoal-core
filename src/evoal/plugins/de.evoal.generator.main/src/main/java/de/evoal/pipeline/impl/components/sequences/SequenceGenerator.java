package de.evoal.pipeline.impl.components.sequences;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.sequence.Sequence;
import de.evoal.pipeline.api.sequence.SequenceFactory;

/**
 * The step {@code 'sequence-generator'}: writes the next value of each of its sequences into the data of the
 *   sequence, one value per row. The sequences advance in the order of the configuration, so a sequence sees the new
 *   values of the sequences before it and the old values of those after it. The first row gets the initial values.
 *   Every written data has exactly one sequence, and every sequence writes a written data. evoal-lang checks this
 *   before the run, {@link #init(EObject)} again for the Java API.
 */
@Named("de.evoal.pipeline.sequences.sequence-generator")
@Dependent
@Slf4j
public class SequenceGenerator extends CalculatingComponent {
    private static final String COMPONENT = "'sequence-generator'";

    @Inject
    private SequenceFactory factory;

    @Inject
    private EAnnotationHelper helper;

    /**
     * The sequences in the order of the configuration.
     */
    private final List<Sequence> sequences = new ArrayList<>();

    /**
     * A symbol table for the evaluation (current value of each generated feature).
     */
    private final Map<EStructuralFeature, Object> symbolToValueMapping = new HashMap<>();

    /**
     * Writes the next value of each sequence into its data, in the order of the configuration.
     */
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        for(final Sequence sequence : sequences) {
            final EStructuralFeature feature = sequence.getVariable();
            object.eSet(feature, NumericConversions.toType(sequence.next(), feature.getEType()));
        }

        return object;
    }

    /**
     * @throws InitializationException if two sequences write the same data, a sequence writes data that the step does
     *   not write or a written data has no sequence.
     */
    @Override
    public SequenceGenerator init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final List<Sequence> configured = factory.readSequence(configuration, "sequences");
        requireOneSequencePerWrittenData(configured);

        for(final Sequence sequence : configured) {
            final EStructuralFeature variable = sequence.getVariable();

            sequence.setSymbolTable(symbolToValueMapping, helper.featuresOf(variable.getEContainingClass()));
            sequences.add(sequence);
            symbolToValueMapping.put(variable, sequence.getInitialValue());
        }

        return this;
    }

    private void requireOneSequencePerWrittenData(final List<Sequence> configured) throws InitializationException {
        final Map<EStructuralFeature, Integer> numbers = new HashMap<>();
        for(int i = 0; i < configured.size(); ++i) {
            final EStructuralFeature variable = configured.get(i)
                                                          .getVariable();
            final String name = variable.getName();
            final Integer previous = numbers.putIfAbsent(variable, i + 1);
            if(previous != null) {
                throw new InitializationException("Sequence " + previous + " and sequence " + (i + 1) + " of "
                                                  + COMPONENT + " name the same data '" + name + "'.");
            }

            if(!getWrites().contains(variable)) {
                throw new InitializationException("The data '" + name + "' of sequence " + (i + 1) + " is not "
                                                  + "written by the step " + COMPONENT + ". Add it to its writes.");
            }
        }

        for(final EStructuralFeature written : getWrites()) {
            if(!numbers.containsKey(written)) {
                throw new InitializationException("The written data '" + written.getName() + "' has no sequence in "
                                                  + COMPONENT + ". Add a sequence whose 'variable' is '"
                                                  + written.getName() + "'.");
            }
        }
    }
}
