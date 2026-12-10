package de.evoal.optimisation.api.statistics.writer;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.cdi.ConfiguredBy;
import de.evoal.models.core.cdi.EvoalComponent;

/**
 * A model-to-text transformation: turns the model of one structured search data into a
 *   readable text, e.g. a GP expression into a formula (OMG MOF Model to Text Transformation
 *   Language 1.0, 2008, sec. 7, Czarnecki and Helsen 2006, doi:10.1147/sj.453.0621). The text
 *   is only read by people and not read back, unlike a serialisation such as the JSON tree of
 *   the memory model or XMI.
 * <p>
 * The memory model writer ({@code 'memory-model'}) creates the transformations of its
 *   attribute {@code texts} when it is created, and writes the text of every model of their data
 *   as {@code texts} of the individual. A transformation is a bean that is named after the
 *   fully-qualified name of its DL type, {@code @Named("<module>.<type>")}, whose type extends
 *   {@value #CONFIGURING_TYPE}. {@link #init} reads the configuration, so that a broken
 *   configuration stops the run at its start. One writer uses the transformation, in the thread
 *   of the algorithm.
 * <p>
 * {@code TextTemplate} ({@code 'text-template'}) runs a FreeMarker template on the model.
 */
@ConfiguredBy(ModelToText.CONFIGURING_TYPE)
public interface ModelToText extends EvoalComponent<ModelToText> {
    /**
     * The fully-qualified name of the DL type that all model-to-text transformations extend.
     */
    String CONFIGURING_TYPE = "de.evoal.optimisation.core.model-to-text";

    /**
     * @param model The root object of the model, which the transformation only reads.
     * @return The readable text of the model.
     * @throws ModelToTextException if the model cannot be turned into a text. The memory model
     *   then writes no text for this model and the run goes on.
     */
    String transform(EObject model) throws ModelToTextException;
}
