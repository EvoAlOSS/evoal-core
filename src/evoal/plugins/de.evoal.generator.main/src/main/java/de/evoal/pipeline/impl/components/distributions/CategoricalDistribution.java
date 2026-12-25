package de.evoal.pipeline.impl.components.distributions;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;

/**
 * Categorical distribution: the i-th of the {@code values} with the i-th of the
 *   {@code probabilities}. The values are whole numbers or literals of one enum, for which the
 *   samples contain their positions in the enum. The quantile follows the order of the list, not
 *   the order of the values: it is the first value whose cumulative probability reaches p.
 */
@Named(CategoricalDistribution.NAME)
@Dependent
public class CategoricalDistribution extends DiscreteDistribution {
    /**
     * The message for values of other types or of several enums.
     */
    private static final String INVALID_VALUES = "The values of the categorical distribution have to be whole numbers "
                                                 + "or literals of one enum.";

    /**
     * The CDI name of the distribution.
     */
    static final String NAME = "de.evoal.pipeline.distributions.categorical-distribution";

    /**
     * How far the sum of the probabilities may differ from 1.
     */
    static final double SUM_TOLERANCE = 1e-9;

    /**
     * The cumulative probabilities in the order of the list. The last one is 1.
     */
    private double [] cumulative;

    /**
     * The enum of the values, {@code null} if they are numbers.
     */
    private EnumDefinition enumDefinition;

    /**
     * The values, for literals their positions in the enum.
     */
    private int [] values;

    /**
     * Creates a distribution that is configured by {@link #init(EObject)}.
     */
    public CategoricalDistribution() {
    }

    /**
     * Creates a configured distribution, e.g., for tests.
     *
     * @throws IllegalArgumentException if the numbers of values and probabilities differ, the values
     *   are neither whole numbers nor literals of one enum, a probability is negative, or the
     *   probabilities do not sum to 1.
     */
    CategoricalDistribution(final List<?> values, final double [] probabilities, final RandomGenerator randomness) {
        super(randomness);
        configure(values, probabilities);
    }

    @Override
    protected void configure(final EObject configuration) {
        final List<?> values = lookup(configuration, "values");
        final List<Number> numbers = lookup(configuration, "probabilities");
        final double [] probabilities = numbers.stream().mapToDouble(Number::doubleValue).toArray();

        configure(values, probabilities);
    }

    private void configure(final List<?> values, final double [] probabilities) {
        Requirements.requireTrue(values.size() == probabilities.length,
                () -> "The categorical distribution has " + values.size() + " values and " + probabilities.length
                + " probabilities, but it needs one probability per value.");
        Requirements.requireTrue(!values.isEmpty(), "The categorical distribution needs at least one value.");
        Requirements.requireTrue(Arrays.stream(probabilities).allMatch(p -> p >= 0.0),
                () -> "The probabilities of the categorical distribution have to be non-negative, but are "
                + Arrays.toString(probabilities) + ".");

        final double sum = Arrays.stream(probabilities).sum();
        Requirements.requireTrue(Math.abs(sum - 1.0) <= SUM_TOLERANCE,
                () -> "The probabilities of the categorical distribution have to sum to 1, but sum to " + sum + ".");

        enumDefinition = enumOf(values).orElse(null);
        this.values = values.stream().mapToInt(CategoricalDistribution::toNumber).toArray();
        cumulative = new double[probabilities.length];
        double running = 0.0;
        for(int i = 0; i < probabilities.length; ++i) {
            running += probabilities[i];
            cumulative[i] = running / sum;
        }
        cumulative[cumulative.length - 1] = 1.0;
    }

    private static EnumDefinition enumOf(final EnumLiteralDefinition literal) {
        return (EnumDefinition) literal.eContainer();
    }

    @Override
    public Optional<EnumDefinition> enumOf(final int index) {
        return Optional.ofNullable(enumDefinition);
    }

    /**
     * @return The enum of the values, empty if no value is a literal.
     * @throws IllegalArgumentException if only some values are literals or the literals belong to
     *   several enums.
     */
    private static Optional<EnumDefinition> enumOf(final List<?> values) {
        final List<EnumDefinition> enums = values.stream()
                                                 .filter(EnumLiteralDefinition.class::isInstance)
                                                 .map(EnumLiteralDefinition.class::cast)
                                                 .map(CategoricalDistribution::enumOf)
                                                 .toList();

        final boolean haveOneEnum = enums.size() == values.size() && enums.stream().distinct().count() == 1;
        Requirements.requireTrue(enums.isEmpty() || haveOneEnum, INVALID_VALUES);

        return enums.stream().findFirst();
    }

    /**
     * @return The number, or the position of the literal in its enum.
     * @throws IllegalArgumentException if the value is neither a whole number nor a literal.
     */
    private static int toNumber(final Object value) {
        if(value instanceof EnumLiteralDefinition literal) {
            return enumOf(literal).getLiterals().indexOf(literal);
        }

        try {
            return NumericConversions.toInteger(value);
        } catch(final IllegalArgumentException e) {
            throw new IllegalArgumentException(INVALID_VALUES, e);
        }
    }

    @Override
    protected String name() {
        return NAME;
    }

    /**
     * @return true, the values name categories.
     */
    @Override
    public boolean isCategorical(final int index) {
        return true;
    }

    @Override
    public double quantile(final double p) {
        for(int i = 0; i < cumulative.length; ++i) {
            if(cumulative[i] >= p) {
                return values[i];
            }
        }

        return values[values.length - 1];
    }
}
