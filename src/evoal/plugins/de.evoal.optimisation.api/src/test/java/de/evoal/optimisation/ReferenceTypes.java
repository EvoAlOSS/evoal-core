package de.evoal.optimisation;

import java.net.URISyntaxException;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.BoundaryExtractor;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.ValueDrawer;
import de.evoal.optimisation.api.models.ClassModelTypes;
import de.evoal.optimisation.api.models.DataReferenceMarks;
import de.evoal.optimisation.api.models.DataReferences;

/**
 * The types of models that refer to data of the problem ({@code @OneOf}, {@code @WithinBoundariesOf}) on
 *   both routes, the DL types of {@code references.dl} and the classes of {@code references.ecore}, and
 *   problems with {@code given 'signal-problem' { signals := [ … ]; time := …; }}.
 */
public final class ReferenceTypes {
    private static final String FOLDER = "de/evoal/optimisation/test/references/";

    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    private final EcoreModels ecoreModels = new EcoreModels(List.of());

    private final DataReferenceMarks marks = new DataReferenceMarks();

    private final Route route;

    private final DefinitionModule types;

    /**
     * @param route Where the classes come from.
     */
    public ReferenceTypes(final Route route) {
        this.route = route;
        dynamicClasses.registerPackage(CorePackage.eINSTANCE);
        types = LanguageHelper.loadFromClasspath(FOLDER + "references.dl");
    }

    /**
     * @return The attribute of the class.
     */
    public EAttribute attributeOf(final String type, final String name) {
        return (EAttribute) featureOf(type, name);
    }

    /**
     * @return The class of the DL type or of the metamodel.
     */
    public EClass classOf(final String name) {
        return switch(route) {
            case DL -> dlClassOf(name);
            case ECORE -> {
                final URI base = folderUri();

                yield ecoreModels.classOf(List.of("references.ecore"), "references.ecore#//" + name, base, "the test");
            }
        };
    }

    /**
     * @return An object of the class with the values, pairs of the name of a feature and its value.
     */
    public EObject create(final String type, final Object... values) {
        final EClass eClass = classOf(type);
        final EObject object = EcoreUtil.create(eClass);
        for(int i = 0; i + 1 < values.length; i += 2) {
            final String name = (String) values[i];
            final EStructuralFeature feature = eClass.getEStructuralFeature(name);
            object.eSet(feature, values[i + 1]);
        }

        return object;
    }

    private static EAttribute data(final String name, final EDataType type) {
        final EAttribute data = EcoreFactory.eINSTANCE.createEAttribute();
        data.setName(name);
        data.setEType(type);

        return data;
    }

    /**
     * @return Integer data with inclusive boundaries.
     */
    public static EAttribute integerData(final String name, final int lower, final int upper) {
        final EAttribute data = data(name, EcorePackage.Literals.EINT);

        return within(data, lower, true, upper, true);
    }

    /**
     * @return Real data with inclusive boundaries.
     */
    public static EAttribute realData(final String name, final double lower, final double upper) {
        return realData(name, lower, true, upper, true);
    }

    /**
     * @return Real data with boundaries.
     */
    public static EAttribute realData(final String name, final double lower, final boolean lowerInclusive,
                                      final double upper, final boolean upperInclusive) {
        final EAttribute data = data(name, EcorePackage.Literals.EDOUBLE);

        return within(data, lower, lowerInclusive, upper, upperInclusive);
    }

    /**
     * @return Real data without boundaries.
     */
    public static EAttribute unboundedData(final String name) {
        return data(name, EcorePackage.Literals.EDOUBLE);
    }

    private EClass dlClassOf(final String name) {
        return types.getTypes()
                    .stream()
                    .filter(type -> hasName(type, name))
                    .findFirst()
                    .map(dynamicClasses::toEClass)
                    .orElseThrow();
    }

    /**
     * @return The feature of the class.
     */
    public EStructuralFeature featureOf(final String type, final String name) {
        final EClass eClass = classOf(type);

        return eClass.getEStructuralFeature(name);
    }

    private static URI folderUri() {
        final URL url = ReferenceTypes.class.getResource("/" + FOLDER + "references.ecore");
        try {
            final String location = url.toURI()
                                       .toString();

            return URI.createURI(location);
        } catch(final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * @return The value of the feature of the object.
     */
    public static Object get(final EObject object, final String name) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(name);

        return object.eGet(feature);
    }

    private static boolean hasName(final ClassDefinition type, final String name) {
        final String typeName = type.getName();

        return name.equals(typeName);
    }

    /**
     * @return The loaded metamodels.
     */
    public EcoreModels ecoreModels() {
        return ecoreModels;
    }

    /**
     * @return The problem with the signals and the time, {@code null} for no time.
     */
    public Problem problem(final List<? extends EStructuralFeature> signals, final EStructuralFeature time) {
        final EClass dataType = dlClassOf("signal-problem");
        final Configuration data = (Configuration) EcoreUtil.create(dataType);
        final EStructuralFeature listOfSignals = dataType.getEStructuralFeature("signals");
        data.eSet(listOfSignals, signals);
        if(time != null) {
            final EStructuralFeature timeOfProblem = dataType.getEStructuralFeature("time");
            data.eSet(timeOfProblem, time);
        }

        return MarkedTypes.problem(data);
    }

    /**
     * @return A source of random numbers.
     */
    public static RandomGenerator random(final long seed) {
        return RandomService.withSeed(seed)
                            .random("de.evoal.optimisation.test.references");
    }

    /**
     * @return The references of the models to the data of the problem.
     */
    public DataReferences references(final Problem problem) {
        return new DataReferences(problem, marks, boundaries);
    }

    /**
     * @return The tables of the models whose roots have the class.
     */
    public ModelTypes tables(final ValueDrawer values, final String root) {
        final EClass rootClass = classOf(root);
        final List<EClass> roots = List.of(rootClass);
        final ClassModelTypes source = typeSource();

        return new ModelTypes(source, values, roots);
    }

    /**
     * @return The classes that a place of a model can have.
     */
    public ClassModelTypes typeSource() {
        // the classes of the subtypes are known when they were created once
        if(route == Route.DL) {
            types.getTypes()
                 .forEach(dynamicClasses::toEClass);
        }

        return ClassModelTypes.of(dynamicClasses, ecoreModels);
    }

    /**
     * @return The drawer with the data of the problem.
     */
    public ValueDrawer values(final Problem problem) {
        final DataReferences references = references(problem);

        return new ValueDrawer(boundaries, null, references);
    }

    /**
     * @return The data with the boundaries.
     */
    private static EAttribute within(final EAttribute data, final double lower, final boolean lowerInclusive,
                                     final double upper, final boolean upperInclusive) {
        final BoundaryExtractor.Bound lowerBound = new BoundaryExtractor.Bound(lower, lowerInclusive);
        final BoundaryExtractor.Bound upperBound = new BoundaryExtractor.Bound(upper, upperInclusive);
        final BoundaryExtractor.Extracted both = new BoundaryExtractor.Extracted(Optional.of(lowerBound),
                                                                                 Optional.of(upperBound));
        FeatureBoundaries.annotate(data, both);

        return data;
    }

    /**
     * Where the classes of the models come from.
     */
    public enum Route {
        /**
         * The types of {@code references.dl}.
         */
        DL,

        /**
         * The classes of {@code references.ecore}.
         */
        ECORE
    }
}
