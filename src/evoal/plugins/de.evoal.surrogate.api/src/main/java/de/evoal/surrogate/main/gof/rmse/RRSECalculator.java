package de.evoal.surrogate.main.gof.rmse;

import java.util.Arrays;
import java.util.OptionalDouble;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;

import de.evoal.surrogate.api.training.PredictedValues;
import de.evoal.surrogate.main.gof.GoodnessOfFitMeasure;

/**
 * Calculates the root relative squared error ({@link RootRelativeSquaredError}) of every
 *   output feature on the assessed data set, with the mean that the argument of
 *   {@code rrse(enum 'reference-mean' mean)} names. The values of each mean have a key of their
 *   own, e.g. {@code de.evoal.surrogate.ml.rrse(training)}, so one {@code specify gof} can
 *   calculate both.
 */
@Dependent
@Named(RRSECalculator.NAME)
public class RRSECalculator extends GoodnessOfFitMeasure {
    /**
     * The name of the enum of the parameter.
     */
    private static final String ENUM = "reference-mean";

    static final String NAME = "de.evoal.surrogate.ml.rrse";

    /**
     * The mean that the predictions are compared with, known once the arguments are read.
     */
    private ReferenceMean mean;

    /**
     * @return The mean that the predictions are compared with.
     * @throws IllegalStateException before the arguments are read.
     */
    ReferenceMean mean() {
        if(mean == null) {
            throw new IllegalStateException("The arguments of rrse have not been read.");
        }

        return mean;
    }

    @Override
    protected OptionalDouble measure(final PredictedValues values) {
        return switch(mean()) {
            case ASSESSMENT -> RootRelativeSquaredError.of(values.actual(), values.predicted());
            case TRAINING -> {
                final double[] trainingMeans = values.trainingMeans()
                                                     .orElseThrow(RRSECalculator::missingTrainingMeans);
                yield RootRelativeSquaredError.of(values.actual(), values.predicted(), trainingMeans);
            }
        };
    }

    private static IllegalStateException missingTrainingMeans() {
        return new IllegalStateException("rrse('reference-mean.training') needs the mean of the rows that the model "
                                         + "learned from, but the model has none: a model that is loaded from a file "
                                         + "does not store it. Use rrse('reference-mean.assessment'), which compares "
                                         + "with the mean of the assessed values.");
    }

    @Override
    protected String qualifiedName() {
        final String literal = mean().literal();

        return NAME + "(" + literal + ")";
    }

    @Override
    protected void readArguments(final Object[] arguments) {
        final boolean isLiteral = arguments.length == 1 && arguments[0] instanceof EnumLiteralDefinition;
        if(!isLiteral) {
            throw new IllegalArgumentException("rrse needs the mean it compares with, "
                                               + "rrse('reference-mean.assessment') "
                                               + "or rrse('reference-mean.training'), but got "
                                               + Arrays.toString(arguments) + ".");
        }

        final EnumLiteralDefinition literal = (EnumLiteralDefinition) arguments[0];
        final boolean isReferenceMean = literal.eContainer() instanceof EnumDefinition definition
                                        && ENUM.equals(definition.getName());
        if(!isReferenceMean) {
            throw new IllegalArgumentException("rrse needs a literal of '" + ENUM + "', but got '"
                                               + literal.getName() + "'.");
        }

        mean = ReferenceMean.of(literal.getName());
    }

    @Override
    public String toString() {
        return mean == null ? "rrse" : "rrse(" + mean.literal() + ")";
    }

    @Override
    protected String whyUndefined() {
        return switch(mean()) {
            case ASSESSMENT -> "all its values are equal";
            case TRAINING -> "every value equals the mean of the rows that the model learned from";
        };
    }

    /**
     * The literals of the enum {@code 'reference-mean'}.
     */
    enum ReferenceMean {
        /**
         * The mean of the assessed values.
         */
        ASSESSMENT("assessment"),

        /**
         * The mean of the rows that the model learned from, in the original unit.
         */
        TRAINING("training");

        private final String literal;

        ReferenceMean(final String literal) {
            this.literal = literal;
        }

        /**
         * @return The name of the literal in {@code ml.dl}, e.g. {@code training}.
         */
        String literal() {
            return literal;
        }

        /**
         * @param literal The name of a literal of {@code 'reference-mean'}.
         * @return The mean of the literal.
         * @throws IllegalArgumentException if the enum has no such literal.
         */
        static ReferenceMean of(final String literal) {
            return Arrays.stream(values())
                         .filter(mean -> mean.literal.equals(literal))
                         .findFirst()
                         .orElseThrow(() -> new IllegalArgumentException("'" + ENUM + "' has no literal '"
                                                                         + literal + "'."));
        }
    }
}
