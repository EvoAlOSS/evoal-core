package de.evoal.optimisation.main.constraints;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.languages.ExpressionText;
import de.evoal.core.api.languages.base.CallSwitch;
import de.evoal.core.api.languages.base.DataReferenceSwitch;
import de.evoal.core.api.languages.base.NumberSwitch;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.BaseDataDescription;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.correlations.BuildingBlock;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.CorrelationRange;
import de.evoal.optimisation.api.correlations.Correlations;
import de.evoal.optimisation.api.correlations.LinkageGroup;

/**
 * Reads the correlations and the building blocks of an optimisation problem from the
 *   {@code constraints} sections of the DDL modules that declare its features and of the DDL
 *   modules imported by the OL module of the problem (the same modules as the
 *   {@link ConstraintCompiler}):
 * <ul>
 *   <li>{@code correlation(data f, data g, rho)} declares a correlation of two search
 *     features,</li>
 *   <li>{@code 'ranged-correlation'(data f, range(l, u), data g, range(l, u), rho)} declares a
 *     correlation that applies only while both features lie in their ranges,</li>
 *   <li>{@code 'building-block'([data f, data g, …])} declares a building block, a group of
 *     search features that interact.</li>
 * </ul>
 * A correlation with an objective, of a feature with itself, with a coefficient outside
 *   [-1, 1] or with an empty range is rejected, and so is a building block whose parameter is
 *   no array of data, with a feature that is not searched, with fewer than two features or
 *   with a feature twice. The kind of a correlation follows from the scales of its features
 *   ({@link CorrelationKind}). The correlations are numbered from 1 in the order of the DDL,
 *   and so are the building blocks.
 */
@ApplicationScoped
@Slf4j
public class CorrelationCompiler {
    /**
     * The name of the DDL function that declares a building block.
     */
    private static final String BUILDING_BLOCK = "building-block";

    /**
     * The name of the DDL function that declares a correlation.
     */
    private static final String CORRELATION = "correlation";

    /**
     * The name of the DDL function that declares a range.
     */
    private static final String RANGE = "range";

    /**
     * The name of the DDL function that declares a ranged correlation.
     */
    private static final String RANGED_CORRELATION = "ranged-correlation";

    @Inject
    private EAnnotationHelper annotations;

    @Inject
    private ConstraintCompiler calls;

    /**
     * Creates a compiler whose parts are injected.
     */
    public CorrelationCompiler() {
    }

    /**
     * @param annotations Finds the data description of a feature.
     */
    public CorrelationCompiler(final EAnnotationHelper annotations) {
        this(annotations, List.of());
    }

    /**
     * @param annotations Finds the data description of a feature.
     * @param importedModules The DDL modules that the OL module of the problem imports.
     */
    public CorrelationCompiler(final EAnnotationHelper annotations,
                               final List<DataDescriptionModule> importedModules) {
        this.annotations = annotations;
        this.calls = new ConstraintCompiler(annotations, importedModules);
    }

    /**
     * @return The building block of the call.
     * @throws IllegalArgumentException if the building block cannot be used, with the call in
     *   the message.
     */
    private BuildingBlock buildingBlockOf(final int number,
                                          final Call call,
                                          final Map<DataDescription, EStructuralFeature> searchByData) {
        try {
            return toBuildingBlock(number, call, searchByData);
        } catch(final IllegalArgumentException e) {
            final String text = ExpressionText.of(call);
            final String reason = e.getMessage();

            throw new IllegalArgumentException("The building block '" + text + "' cannot be used: " + reason, e);
        }
    }

    /**
     * @param problem The optimisation problem.
     * @return The correlations and the building blocks of the problem.
     * @throws IllegalArgumentException if a correlation or a building block cannot be used.
     */
    public Correlations compile(final Problem problem) {
        final List<EStructuralFeature> searchFeatures = problem.getSearchSpace().getEAllStructuralFeatures();
        final List<EStructuralFeature> objectives = problem.getOptimisationSpace().getEAllStructuralFeatures();

        return compile(searchFeatures, objectives);
    }

    /**
     * @param searchFeatures The search features of the problem.
     * @param objectives The objectives of the problem.
     * @return The correlations and the building blocks of the problem.
     * @throws IllegalArgumentException if a correlation or a building block cannot be used.
     */
    public Correlations compile(final Collection<EStructuralFeature> searchFeatures,
                               final Collection<EStructuralFeature> objectives) {
        final ConstraintCompiler.DdlCalls ddl = calls.readCalls(searchFeatures, objectives);
        final Map<DataDescription, EStructuralFeature> searchByData = ddl.searchByData();
        final List<LinkageGroup> groups = new ArrayList<>();
        int correlations = 0;
        int blocks = 0;

        for(final Call call : ddl.calls()) {
            final String function = call.getFunction()
                                        .getName();
            final boolean ranged = RANGED_CORRELATION.equals(function);

            if(ranged || CORRELATION.equals(function)) {
                correlations += 1;
                final Correlation correlation = correlationOf(correlations, call, ranged, searchByData);
                groups.add(correlation);
            } else if(BUILDING_BLOCK.equals(function)) {
                blocks += 1;
                final BuildingBlock block = buildingBlockOf(blocks, call, searchByData);
                groups.add(block);
            }
        }

        final Correlations result = new Correlations(groups);
        if(!result.isEmpty()) {
            log.info("Read {} correlations and {} building blocks.", correlations, blocks);
        }

        return result;
    }

    /**
     * @return The correlation of the call.
     * @throws IllegalArgumentException if the correlation cannot be used, with the call in the
     *   message.
     */
    private Correlation correlationOf(final int number,
                                      final Call call,
                                      final boolean ranged,
                                      final Map<DataDescription, EStructuralFeature> searchByData) {
        try {
            return toCorrelation(number, call, ranged, searchByData);
        } catch(final IllegalArgumentException e) {
            final String text = ExpressionText.of(call);
            final String reason = e.getMessage();

            throw new IllegalArgumentException("The correlation '" + text + "' cannot be used: " + reason, e);
        }
    }

    /**
     * @return The data description the parameter refers to, {@code null} if it is no data
     *   reference.
     */
    private static DataDescription dataOf(final Expression parameter) {
        try {
            return new DataReferenceSwitch().doSwitch(parameter);
        } catch(final IllegalStateException e) {
            // the switch rejects literals with an exception
            return null;
        }
    }

    private EStructuralFeature featureOf(final Expression parameter,
                                         final Map<DataDescription, EStructuralFeature> searchByData,
                                         final String declarations) {
        final DataDescription description = dataOf(parameter);
        if(description == null) {
            final String text = ExpressionText.of(parameter);

            throw new IllegalArgumentException("'" + text + "' is no data.");
        }

        return searchFeatureOf(description, searchByData, declarations);
    }

    /**
     * @return Whether the call is {@code range(lower, upper)}, {@code false} for no call.
     */
    private static boolean isRange(final Call call) {
        if(call == null) {
            return false;
        }

        final String function = call.getFunction()
                                    .getName();

        return RANGE.equals(function);
    }

    /**
     * @return The kind of a correlation of the two features by their scales.
     */
    private CorrelationKind kindOf(final EStructuralFeature first, final EStructuralFeature second) {
        final ScaleType firstScale = scaleOf(first);
        final ScaleType secondScale = scaleOf(second);

        return CorrelationKind.of(firstScale, secondScale);
    }

    private static double numberOf(final Expression parameter) {
        final Number number = new NumberSwitch().doSwitch(parameter);
        if(number == null) {
            final String text = ExpressionText.of(parameter);

            throw new IllegalArgumentException("'" + text + "' is no number.");
        }

        return number.doubleValue();
    }

    /**
     * @return The range of the parameter at the index.
     */
    private static CorrelationRange rangeAt(final List<Expression> parameters, final int index) {
        final Expression parameter = parameters.get(index);

        return rangeOf(parameter);
    }

    private static CorrelationRange rangeOf(final Expression parameter) {
        final Call call = new CallSwitch().doSwitch(parameter);
        if(!isRange(call)) {
            final String text = ExpressionText.of(parameter);

            throw new IllegalArgumentException("'" + text + "' is no range(lower, upper).");
        }

        ConstraintCompiler.requireParameters(call, 2);

        final List<Expression> bounds = call.getParameters();
        final Expression lowerParameter = bounds.get(0);
        final Expression upperParameter = bounds.get(1);
        final double lower = numberOf(lowerParameter);
        final double upper = numberOf(upperParameter);

        return new CorrelationRange(lower, upper);
    }

    private ScaleType scaleOf(final EStructuralFeature feature) {
        return annotations.dataDescriptionOf(feature)
                          .filter(BaseDataDescription.class::isInstance)
                          .map(BaseDataDescription.class::cast)
                          .map(BaseDataDescription::getScale)
                          .orElse(ScaleType.UNKNOWN);
    }

    private static EStructuralFeature searchFeatureOf(final DataDescription description,
                                                      final Map<DataDescription, EStructuralFeature> searchByData,
                                                      final String declarations) {
        final EStructuralFeature feature = searchByData.get(description);
        if(feature == null) {
            final String name = description.getName();

            throw new IllegalArgumentException("'" + name + "' is not searched for, but " + declarations
                                               + " are only declared between search features.");
        }

        return feature;
    }

    private BuildingBlock toBuildingBlock(final int number,
                                          final Call call,
                                          final Map<DataDescription, EStructuralFeature> searchByData) {
        ConstraintCompiler.requireParameters(call, 1);

        final Expression parameter = call.getParameters()
                                         .getFirst();
        final String text = ExpressionText.of(parameter);
        final String rejection = "'" + text + "' is no array of data, e.g. [data 'x:0', data 'x:1'].";

        // the interpreter evaluates an array to a list and a data reference to its description
        final Object value;
        try {
            value = new ConstantEvaluator().doSwitch(parameter);
        } catch(final IllegalStateException e) {
            // the interpreter rejects expressions it cannot evaluate with an exception
            throw new IllegalArgumentException(rejection, e);
        }
        if(!(value instanceof List<?> elements)) {
            throw new IllegalArgumentException(rejection);
        }

        final List<EStructuralFeature> features = new ArrayList<>();
        for(final Object element : elements) {
            if(!(element instanceof DataDescription description)) {
                throw new IllegalArgumentException(rejection);
            }

            final EStructuralFeature feature = searchFeatureOf(description, searchByData, "building blocks");
            features.add(feature);
        }

        return new BuildingBlock(number, features);
    }

    private Correlation toCorrelation(final int number,
                                      final Call call,
                                      final boolean ranged,
                                      final Map<DataDescription, EStructuralFeature> searchByData) {
        ConstraintCompiler.requireParameters(call, ranged ? 5 : 3);

        final List<Expression> parameters = call.getParameters();
        final Expression firstParameter = parameters.get(0);
        final Expression secondParameter = parameters.get(ranged ? 2 : 1);
        final Expression coefficientParameter = parameters.get(ranged ? 4 : 2);

        final EStructuralFeature first = featureOf(firstParameter, searchByData, "correlations");
        final CorrelationRange firstRange = ranged ? rangeAt(parameters, 1) : null;
        final EStructuralFeature second = featureOf(secondParameter, searchByData, "correlations");
        final CorrelationRange secondRange = ranged ? rangeAt(parameters, 3) : null;
        final double coefficient = numberOf(coefficientParameter);
        final CorrelationKind kind = kindOf(first, second);

        return new Correlation(number, first, second, coefficient, firstRange, secondRange, kind);
    }
}
