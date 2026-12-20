package de.evoal.optimisation.ea;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.BoundaryExtractor;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.models.DataReferenceMarks;
import de.evoal.optimisation.api.models.DataReferences;

/**
 * Formulas of {@code references.dl} that compare signals of a problem ({@code @OneOf}) with numbers within
 *   the boundaries of these signals ({@code @WithinBoundariesOf}).
 */
public final class Signals {
    /**
     * The DL module of the formulas.
     */
    public static final String REFERENCES = "de/evoal/optimisation/ea/test/models/references.dl";

    /**
     * The DL module of the data of the problem, which the annotations of the formulas name.
     */
    private static final String SIGNALS = "de/evoal/optimisation/ea/test/models/signals.dl";

    private Signals() {
    }

    /**
     * @return The comparisons of a formula.
     */
    public static List<EObject> comparisonsOf(final EObject root) {
        return ModelTrees.objects(root)
                         .stream()
                         .filter(Signals::isComparison)
                         .toList();
    }

    /**
     * @return Real data with inclusive boundaries.
     */
    public static EAttribute data(final String name, final double lower, final double upper) {
        final EAttribute data = EcoreFactory.eINSTANCE.createEAttribute();
        data.setName(name);
        data.setEType(EcorePackage.Literals.EDOUBLE);
        final BoundaryExtractor.Bound lowerBound = new BoundaryExtractor.Bound(lower, true);
        final BoundaryExtractor.Bound upperBound = new BoundaryExtractor.Bound(upper, true);
        final BoundaryExtractor.Extracted both = new BoundaryExtractor.Extracted(Optional.of(lowerBound),
                                                                                 Optional.of(upperBound));
        FeatureBoundaries.annotate(data, both);

        return data;
    }

    /**
     * @return The value of the feature of the object.
     */
    public static Object get(final EObject object, final String name) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(name);

        return object.eGet(feature);
    }

    private static boolean isComparison(final EObject object) {
        final String type = object.eClass()
                                  .getName();

        return "comparison".equals(type);
    }

    /**
     * @return The threshold, the level and the samples of a comparison, all of which keep the boundaries of its
     *   signal.
     */
    public static List<Double> numbersOf(final EObject comparison) {
        final double threshold = (Double) get(comparison, "threshold");
        final double level = (Integer) get(comparison, "level");
        final List<Double> numbers = new ArrayList<>(List.of(threshold, level));
        final List<?> samples = (List<?>) get(comparison, "samples");
        samples.forEach(sample -> numbers.add((Double) sample));

        return numbers;
    }

    /**
     * @return The references of a problem whose data gives the signals.
     */
    public static DataReferences referencesTo(final EAttribute... signals) {
        final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();
        dynamicClasses.registerPackage(CorePackage.eINSTANCE);
        final DefinitionModule module = LanguageHelper.loadFromClasspath(SIGNALS);
        final ClassDefinition problemType = module.getTypes()
                                                  .getFirst();
        final EClass dataType = dynamicClasses.toEClass(problemType);
        final Configuration data = (Configuration) EcoreUtil.create(dataType);
        final EStructuralFeature list = dataType.getEStructuralFeature("signals");
        data.eSet(list, List.of(signals));

        final Problem problem = ModelFactory.eINSTANCE.createProblem();
        problem.setName("formulas");
        problem.setProblemData(data);

        return new DataReferences(problem, new DataReferenceMarks(), new FeatureBoundaries());
    }

    /**
     * Sets the value of the feature of the object.
     */
    public static void set(final EObject object, final String name, final Object value) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(name);
        object.eSet(feature, value);
    }

    /**
     * @return The signals of the comparisons of a formula.
     */
    public static List<Object> signalsOf(final EObject root) {
        return comparisonsOf(root).stream()
                                  .map(comparison -> get(comparison, "signal"))
                                  .toList();
    }
}
