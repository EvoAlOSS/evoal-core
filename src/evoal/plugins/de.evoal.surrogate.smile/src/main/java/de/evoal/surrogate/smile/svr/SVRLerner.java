package de.evoal.surrogate.smile.svr;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.smile.KernelFactory;
import de.evoal.surrogate.smile.api.KernelBasedSVRFunction;
import de.evoal.surrogate.smile.utils.Converter;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.apache.commons.math3.stat.descriptive.moment.Mean;
import org.apache.commons.math3.stat.descriptive.moment.StandardDeviation;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import smile.base.svm.SVR;
import smile.regression.KernelMachine;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.surrogate.api.training.AbstractModelLearner;
import de.evoal.surrogate.api.training.ModelLearner;

@Dependent
@Named("de.evoal.surrogate.smile.ml.epsilon-svr-learner")
@Slf4j
public class SVRLerner extends AbstractModelLearner {
	/**
	 * The training data to use.
	 */
	private final List<TypedEObject> trainingData = new ArrayList<>();

	@Inject
	private AttributeHelper helper;
	private double epsilon;
	/**
	 * The soft margin C.
	 */
    protected double softMargin;
	private double tolerance;
    protected KernelMachine<double[]> regression;
	protected double[] sourceMeans;
    protected double[] sourceSD;
    protected double[] targetMean;
    protected double[] targetSD;
    protected final Map<String, Object> configuration = new HashMap<>();

	/**
	 * Creates the learner, which {@link #init(EObject)} configures.
	 */
	public SVRLerner() {
	}

	/**
	 * Creates a configured learner, e.g. for tests.
	 *
	 * @param epsilon The width ε of the ε-tube.
	 * @param softMargin The soft margin C.
	 * @param tolerance The tolerance of the solver.
	 * @param kernel The kernel configuration as {@link KernelFactory#toKernelConfiguration} gives it.
	 */
	SVRLerner(final double epsilon, final double softMargin, final double tolerance, final Map<String, Object> kernel) {
		this.epsilon = epsilon;
		this.softMargin = softMargin;
		this.tolerance = tolerance;

		this.configuration.put(KernelFactory.MLL_EPSILON_PARAMETER, epsilon);
		this.configuration.put(KernelFactory.MLL_SOFT_MARGIN_PARAMETER, softMargin);
		this.configuration.put(KernelFactory.MLL_TOLERANCE_PARAMETER, tolerance);
		this.configuration.put(KernelFactory.KERNEL_PARAMETER, kernel);
	}

	@Override
	public void add(final TypedEObject features) {
		final TypedEObject copy = features.copy();

		trainingData.add(copy);
	}

	@Override
	public ModelLearner init(final EObject configuration) throws InitializationException {
		super.init(configuration);

		// extract and copy algorithm parameters
		epsilon = helper.lookup(configuration, KernelFactory.MLL_EPSILON_PARAMETER);
		softMargin = helper.lookup(configuration, KernelFactory.MLL_SOFT_MARGIN_PARAMETER);
		tolerance = helper.lookup(configuration, KernelFactory.MLL_TOLERANCE_PARAMETER);

		this.configuration.put(KernelFactory.MLL_EPSILON_PARAMETER, epsilon);
		this.configuration.put(KernelFactory.MLL_SOFT_MARGIN_PARAMETER, softMargin);
		this.configuration.put(KernelFactory.MLL_TOLERANCE_PARAMETER, tolerance);

		// copy kernel configuration
		final EObject kernel = helper.lookup(configuration, KernelFactory.MLL_KERNEL_PARAMETER);
		this.configuration.put(KernelFactory.KERNEL_PARAMETER, KernelFactory.toKernelConfiguration(kernel));

		return this;
	}

	@Override
	public void learn() {
		log.info("Calculate SVR surrogate from {} to {}.", inputFeatures, outputFeatures);

		Requirements.requireSizeGreaterThan(inputFeatures, 0);
		Requirements.requireSize(outputFeatures, 1);

		// do sanity checks and log information for the user
		final Function<TypedEObject, double []> sourceConverter = Converter.create(inputFeatures);
		final Function<TypedEObject, double []> targetConverter = Converter.create(outputFeatures);

		final List<double []> sources = new ArrayList<>();
		final List<Double> targets = new ArrayList<>();

		trainingData
				.forEach(p -> {
					sources.add(sourceConverter.apply(p));
					targets.add(targetConverter.apply(p)[0]);
				});

		log.info("Using {} points for regression.", sources.size());

		double [][] sourceArray = sources.toArray(new double [][] {});
		double [] targetArray = targets.stream().mapToDouble(Double.class::cast).toArray();

		sourceMeans = new double [inputFeatures.size()];
		sourceSD = new double [inputFeatures.size()];

		targetMean = new double [1];
		targetSD = new double [1];

		final Iterator<EStructuralFeature> inputNames = inputFeatures.iterator();
		for(int featureIndex = 0; featureIndex < inputFeatures.size(); ++featureIndex) {
			double [] values = new double [sourceArray.length];
			for(int individualIndex = 0; individualIndex < sourceArray.length; ++individualIndex) {
				values[individualIndex] = sourceArray[individualIndex][featureIndex];
			}

			final String inputName = inputNames.next().getName();
			calculateStatisticalInformation(values, featureIndex, sourceMeans, sourceSD, inputName);
		}
		final String outputName = outputFeatures.iterator().next().getName();
		calculateStatisticalInformation(targetArray, 0, targetMean, targetSD, outputName);


		// start scaling of trainings data
		for(int individualIndex = 0; individualIndex < sourceArray.length; ++individualIndex) {
			for (int propertyIndex = 0; propertyIndex < inputFeatures.size(); ++propertyIndex) {
				sourceArray[individualIndex][propertyIndex] = (sourceArray[individualIndex][propertyIndex] - sourceMeans[propertyIndex]) / sourceSD[propertyIndex];

			}
			targetArray[individualIndex] = (targetArray[individualIndex] - targetMean[0]) / targetSD[0];
		}

		constantModelWarning(epsilon, targetArray, outputFeatures.iterator().next().getName()).ifPresent(log::warn);

		final Map<String, Object> kernelMap = (Map<String, Object>)configuration.get("kernel");
		final SVR<double []> svr = new SVR<>(KernelFactory.toKernel(kernelMap), epsilon, softMargin, tolerance);
		regression = svr.fit(sourceArray, targetArray);
	}

	@Override
	public @NonNull ModelFunction toFunction() {
		return new KernelBasedSVRFunction(
				inputFeatures,
				outputFeatures,
				configuration,
				regression,
				softMargin,
				sourceMeans,
				sourceSD,
				targetMean,
				targetSD);
	}

	/**
	 * Checks ε against the standardised training output: if ε is at least half its range, the
	 *   flat function f = (min + max) / 2 keeps every training point in the ε-tube, so both
	 *   terms of ½‖w‖² + C Σ max(0, |y − f(x)| − ε) are 0 and the model is constant.
	 *
	 * @param epsilon The width of the ε-tube.
	 * @param standardised The standardised training output (mean 0, standard deviation 1).
	 * @param output The name of the output feature.
	 * @return A warning if the model is constant.
	 */
	static Optional<String> constantModelWarning(final double epsilon, final double[] standardised, final String output) {
		if(standardised.length == 0) {
			return Optional.empty();
		}

		final double min = Arrays.stream(standardised).min().getAsDouble();
		final double max = Arrays.stream(standardised).max().getAsDouble();
		final double halfRange = (max - min) / 2.0;

		if(!(epsilon >= halfRange)) {
			return Optional.empty();
		}

		return Optional.of(String.format(Locale.ROOT,
				"ε = %s is at least half the range of the standardised training output '%s' (%.4g, values in [%.4g, %.4g] standard deviations); "
				+ "every training point lies in the ε-tube, so the SVR model is constant.",
				epsilon, output, halfRange, min, max));
	}

	/**
	 * A warning for a feature whose training values have a standard deviation of 0, a constant
	 *   feature or a single training row: the SVR takes the standard deviation as 1, so it
	 *   only shifts the feature, as {@code 'z-score-normalisation'} does.
	 *
	 * @param feature The name of the feature.
	 * @param mean The mean of its training values.
	 * @param standardDeviation The standard deviation of its training values.
	 * @return A warning if the standard deviation is 0.
	 */
	static Optional<String> constantFeatureWarning(final String feature, final double mean,
	                                               final double standardDeviation) {
		if(standardDeviation != 0.0) {
			return Optional.empty();
		}

		return Optional.of(String.format(Locale.ROOT,
				"'%s' is constant (%s) in the training data of the SVR, or there is a single training row. "
				+ "Its standard deviation 0 is taken as 1, so the SVR only shifts it.",
				feature, mean));
	}

	private void calculateStatisticalInformation(final double[] values, final int index, final double[] means,
	                                             final double[] sds, final String feature) {
		means[index] = new Mean().evaluate(values, 0, values.length);

		final double standardDeviation = new StandardDeviation().evaluate(values);
		constantFeatureWarning(feature, means[index], standardDeviation).ifPresent(log::warn);
		sds[index] = KernelBasedSVRFunction.standardDeviationOrOne(standardDeviation);
	}
}