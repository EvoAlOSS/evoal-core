package de.evoal.surrogate.main.multi;

/**
 * The keys of the parts in the state of a multi-model file. The state holds the list
 *   {@value #PARTS}, one dictionary per part with
 * <ul>
 *   <li>{@value #MODEL}: the model name of the part, which selects its reader,</li>
 *   <li>{@value #INPUTS} and {@value #OUTPUTS}: the names of its features,</li>
 *   <li>{@value #FORMAT}: {@code pson} or {@code onnx},</li>
 *   <li>{@value #STATE} (PSON): the state of the part, by name, or {@value #CONTENT} (ONNX): the
 *     ONNX model in Base64.</li>
 * </ul>
 */
final class MultiModelParts {
    static final String PARTS = "parts";
    static final String MODEL = "model";
    static final String INPUTS = "inputs";
    static final String OUTPUTS = "outputs";
    static final String FORMAT = "format";
    static final String STATE = "state";
    static final String CONTENT = "content";

    private MultiModelParts() {
    }
}
