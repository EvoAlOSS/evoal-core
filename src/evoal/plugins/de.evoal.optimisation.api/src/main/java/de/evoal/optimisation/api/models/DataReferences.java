package de.evoal.optimisation.api.models;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.builder.DataReferenceSource;
import de.evoal.optimisation.api.builder.ModelFeatures;
import de.evoal.optimisation.api.models.DataReferenceMarks.Target;

/**
 * The data of the problem that the models of a run can refer to ({@code @OneOf}) and the boundaries that
 *   their numbers take from such data ({@code @WithinBoundariesOf}), read by {@link DataReferenceMarks}.
 *   E.g. with {@code @OneOf { values := 'stl-problem'.signals; }} and {@code given 'stl-problem' {
 *   signals := [ data 'x1', data 'x2' ]; … }}, the feature refers to {@code 'x1'} or {@code 'x2'}.
 * <p>
 * The problem of the run is read from the runtime model of the configuration only when a reference or a
 *   dependent number is met, as for {@link AttributeNames}. What it gives is computed once per feature. An
 *   instance belongs to the component that created it, which every run creates anew, and it is safe for
 *   several threads. Types are compared by their full names, since a file can be loaded twice.
 * <p>
 * {@code evoal-lang} checks the annotations of DL types and the data that the problem gives for them. The
 *   annotations of a class of an Ecore metamodel are texts that it does not see, so {@link #problemOf}
 *   checks them here by the same rules.
 */
@Dependent
public class DataReferences implements DataReferenceSource {
    /**
     * The runtime model of the configuration, {@code null} for a test instance.
     */
    @Inject
    private Blackboard board;

    /**
     * The boundaries of the data and of the attributes.
     */
    @Inject
    private FeatureBoundaries boundaries;

    /**
     * Reads the annotations.
     */
    @Inject
    private DataReferenceMarks marks;

    /**
     * The data that the problem gives for an attribute of its data, by the full name of the attribute.
     */
    private final Map<String, Given> givenByName = new ConcurrentHashMap<>();

    /**
     * The problem of the run, read when it is first needed.
     */
    private Problem problem;

    /**
     * Whether {@link #problem} has been read.
     */
    private boolean problemRead;

    /**
     * Why a feature of a class of an Ecore metamodel cannot get a value.
     */
    private final Map<EStructuralFeature, Optional<String>> problems = new ConcurrentHashMap<>();

    /**
     * The boundaries of an attribute with those of a data.
     */
    private final Map<Pair, Range> ranges = new ConcurrentHashMap<>();

    /**
     * Creates the bean.
     */
    public DataReferences() {
    }

    /**
     * Creates the references of a problem without CDI, e.g., for tests.
     *
     * @param problem The problem of the run, {@code null} if there is none.
     * @param marks Reads the annotations.
     * @param boundaries The boundaries of the data and of the attributes.
     */
    public DataReferences(final Problem problem, final @NonNull DataReferenceMarks marks,
                          final @NonNull FeatureBoundaries boundaries) {
        this.problem = problem;
        this.problemRead = true;
        this.marks = marks;
        this.boundaries = boundaries;
    }

    @Override
    public SequencedMap<EStructuralFeature, Boundaries> boundariesByData(final @NonNull EAttribute attribute) {
        final Target target = marks.boundariesOf(attribute)
                                   .orElseThrow();
        final List<EStructuralFeature> data = target.isOwn() ? dataOfOwnReference(attribute, target)
                                                             : givenDataOf(attribute, target).subList(0, 1);
        final SequencedMap<EStructuralFeature, Boundaries> boundariesByData = new LinkedHashMap<>();
        for(final EStructuralFeature current : data) {
            final Boundaries within = boundariesWithin(attribute, target, current);
            boundariesByData.put(current, within);
        }

        return boundariesByData;
    }

    @Override
    public Boundaries boundariesOf(final @NonNull EObject object, final @NonNull EAttribute attribute) {
        final Target target = marks.boundariesOf(attribute)
                                   .orElseThrow();
        final EStructuralFeature data = target.isOwn() ? ownDataOf(object, attribute, target)
                                                       : givenDataOf(attribute, target).getFirst();

        return boundariesWithin(attribute, target, data);
    }

    /**
     * @return The boundaries of the attribute in an object with the data ({@link #computeRange}).
     * @throws IllegalStateException with the reason if there are none.
     */
    private Boundaries boundariesWithin(final EAttribute attribute, final Target target, final EStructuralFeature data) {
        final Range range = rangeOf(attribute, data);
        final String reason = range.reason();
        if(reason != null) {
            throw failure(attribute, target, reason);
        }

        return range.boundaries();
    }

    /**
     * @return The boundaries of the attribute that are also those of the data, as inclusive boundaries of
     *   the type of the attribute, or why there are none.
     */
    private Range computeRange(final EAttribute attribute, final EStructuralFeature data) {
        final String name = "the data '" + data.getName() + "'";
        final EClassifier typeOfData = data.getEType();
        if(!EClassifierHelper.isInteger(typeOfData) && !EClassifierHelper.isDouble(typeOfData)) {
            return Range.missing(name + " is no number");
        }
        if(!FeatureBoundaries.isBounded(data)) {
            return Range.missing(name + " needs a lower and an upper boundary");
        }

        final Boundaries own = boundaries.get(attribute);
        final Boundaries ofData = boundaries.get(data);
        final EClassifier type = attribute.getEType();
        final boolean isInteger = EClassifierHelper.isInteger(type);
        final double lowerOfOwn = isInteger ? own.lowestWhole() : own.lowest();
        final double lowerOfData = isInteger ? ofData.lowestWhole() : ofData.lowest();
        final double lower = Math.max(lowerOfOwn, lowerOfData);
        final double upperOfOwn = isInteger ? own.highestWhole() : own.highest();
        final double upperOfData = isInteger ? ofData.highestWhole() : ofData.highest();
        final double upper = Math.min(upperOfOwn, upperOfData);
        if(lower > upper) {
            return Range.missing("the boundaries of " + name + " and of the attribute leave no value");
        }

        // the boundaries of an int attribute are in the range of int, so the casts lose nothing
        final Boundaries combined = isInteger ? new Boundaries((int) lower, true, (int) upper, true)
                                              : new Boundaries(lower, true, upper, true);

        return Range.of(combined);
    }

    /**
     * @return Why the feature of a class of an Ecore metamodel breaks a rule of its annotation or cannot get
     *   a value from the data of the problem.
     */
    private Optional<String> computeProblem(final EStructuralFeature feature) {
        final Optional<String> problemOfList = marks.listOf(feature)
                                                    .flatMap(target -> problemOfList(feature, target));
        if(problemOfList.isPresent()) {
            return problemOfList;
        }

        return marks.boundariesOf(feature)
                    .flatMap(target -> problemOfBoundaries(feature, target));
    }

    @Override
    public List<EStructuralFeature> dataOf(final @NonNull EStructuralFeature reference) {
        final Target target = marks.listOf(reference)
                                   .orElseThrow();

        return givenDataOf(reference, target);
    }

    /**
     * @return The data that the reference of the same class can take, which the annotation of the attribute names.
     * @throws IllegalStateException if the problem does not give them.
     */
    private List<EStructuralFeature> dataOfOwnReference(final EAttribute attribute, final Target target) {
        final String name = target.name();
        final EStructuralFeature reference = attribute.getEContainingClass()
                                                      .getEStructuralFeature(name);

        return dataOf(reference);
    }

    @Override
    public List<EAttribute> dependentsOf(final @NonNull EClass eClass, final @NonNull EStructuralFeature reference) {
        final String name = reference.getName();

        return ModelFeatures.attributesOf(eClass)
                            .stream()
                            .filter(attribute -> marks.boundariesOf(attribute)
                                                      .filter(Target::isOwn)
                                                      .map(Target::name)
                                                      .filter(name::equals)
                                                      .isPresent())
                            .toList();
    }

    private static IllegalStateException failure(final EStructuralFeature feature, final Target target,
                                                 final String reason) {
        final String name = AttributeNameMarks.nameOf(feature);

        return new IllegalStateException(name + " needs '" + target + "', but " + reason + ".");
    }

    /**
     * @param name The full name of the DL type and the name of its attribute.
     * @return The data of the attribute in the problem data, or why there is none.
     */
    private Given findGiven(final String name) {
        final Problem current = problem();
        if(current == null) {
            return Given.missing("the run has no problem");
        }

        final String problemName = current.getName();
        final EObject data = current.getProblemData();
        if(data == null) {
            return Given.missing("the problem '" + problemName + "' gives no data ('given')");
        }

        final EClass dataClass = data.eClass();
        final Optional<EStructuralFeature> feature = dataClass.getEAllStructuralFeatures()
                                                              .stream()
                                                              .filter(candidate -> hasFullName(candidate, name))
                                                              .findFirst();
        if(feature.isEmpty()) {
            final String type = DynamicEClassProvider.dlTypeOf(dataClass);

            return Given.missing("the data of the problem '" + problemName + "' has the type '" + type
                                 + "' without this attribute");
        }

        final EStructuralFeature attribute = feature.get();
        final Object value = data.eGet(attribute);
        final List<?> values = value instanceof List<?> list ? list : value == null ? List.of() : List.of(value);
        if(values.isEmpty()) {
            return Given.missing("it names no data in the problem '" + problemName + "'");
        }

        final boolean holdsData = values.stream()
                                        .allMatch(EStructuralFeature.class::isInstance);
        if(!holdsData) {
            return Given.missing("it holds no data");
        }

        final List<EStructuralFeature> features = values.stream()
                                                        .map(EStructuralFeature.class::cast)
                                                        .toList();

        return new Given(attribute, features, null);
    }

    private Given given(final Target target) {
        final String name = target.name();

        return givenByName.computeIfAbsent(name, this::findGiven);
    }

    /**
     * @throws IllegalStateException if the problem does not give the data that the annotation names.
     */
    private List<EStructuralFeature> givenDataOf(final EStructuralFeature feature, final Target target) {
        final Given given = given(target);
        final String reason = given.reason();
        if(reason != null) {
            throw failure(feature, target, reason);
        }

        return given.data();
    }

    private static boolean hasFullName(final EStructuralFeature feature, final String name) {
        final EClass type = feature.getEContainingClass();
        final String fullName = DynamicEClassProvider.dlTypeOf(type) + "." + feature.getName();

        return name.equals(fullName);
    }

    @Override
    public boolean isDependent(final @NonNull EStructuralFeature feature) {
        return marks.boundariesOf(feature)
                    .isPresent();
    }

    @Override
    public boolean isReference(final @NonNull EStructuralFeature feature) {
        return !feature.isMany()
               && marks.listOf(feature)
                       .isPresent();
    }

    /**
     * @return The data that the object refers to with the feature that the annotation names.
     */
    private static EStructuralFeature ownDataOf(final EObject object, final EAttribute attribute,
                                                final Target target) {
        final String name = target.name();
        final EStructuralFeature reference = object.eClass()
                                                   .getEStructuralFeature(name);
        final Object data = reference == null ? null : object.eGet(reference);
        if(!(data instanceof EStructuralFeature feature)) {
            throw failure(attribute, target, "the object refers to no data");
        }

        return feature;
    }

    /**
     * @return The problem of the run, read from the runtime model when it is first needed.
     */
    private synchronized Problem problem() {
        if(!problemRead) {
            problem = AttributeNames.problemOf(board);
            problemRead = true;
        }

        return problem;
    }

    @Override
    public Optional<String> problemOf(final @NonNull EStructuralFeature feature, final @NonNull String subject) {
        // evoal-lang has checked the types of a DL
        if(AttributeNameMarks.definitionOf(feature).isPresent()) {
            return Optional.empty();
        }

        return problems.computeIfAbsent(feature, this::computeProblem)
                       .map(problem -> subject + " " + problem);
    }

    /**
     * Checks {@code @WithinBoundariesOf} of a class of an Ecore metamodel.
     */
    private Optional<String> problemOfBoundaries(final EStructuralFeature feature, final Target target) {
        final EClassifier type = feature.getEType();
        final boolean isNumeric = EClassifierHelper.isInteger(type) || EClassifierHelper.isDouble(type);
        if(!(feature instanceof EAttribute attribute) || !isNumeric) {
            return Optional.of("has the annotation " + DataReferenceMarks.WITHIN_BOUNDARIES_OF_SOURCE
                               + ", which is only allowed on an attribute of the type int or double");
        }

        final String start = "takes its boundaries from '" + target + "', but ";
        Target source = target;
        if(target.isOwn()) {
            final String name = target.name();
            final EStructuralFeature reference = feature.getEContainingClass()
                                                        .getEStructuralFeature(name);
            if(reference == null || !isReference(reference)) {
                return Optional.of(start + "this is no reference of the same class to data of the problem");
            }
            if(EcoreModelTypes.isOptionalFeature(reference)) {
                return Optional.of(start + "this is optional, and without data there are no boundaries");
            }

            source = marks.listOf(reference)
                          .orElseThrow();
        }

        final Given given = given(source);
        final String missing = given.reason();
        if(missing != null) {
            // the reference of the same class reports it
            return target.isOwn() ? Optional.empty() : Optional.of(start + missing);
        }
        if(!target.isOwn() && given.attribute().isMany()) {
            return Optional.of(start + "this is an array, so it names no single data");
        }

        return given.data()
                    .stream()
                    .map(data -> rangeOf(attribute, data))
                    .map(Range::reason)
                    .filter(reason -> reason != null)
                    .findFirst()
                    .map(reason -> start + reason);
    }

    /**
     * Checks {@code @OneOf} of a class of an Ecore metamodel.
     */
    private Optional<String> problemOfList(final EStructuralFeature feature, final Target target) {
        if(!ModelFeatures.isData(feature)) {
            return Optional.of("has the annotation " + DataReferenceMarks.ONE_OF_SOURCE + ", which is only allowed on "
                               + "a reference of the type ecore::EStructuralFeature without containment");
        }

        final String start = "refers to data of '" + target + "', but ";
        if(target.isOwn()) {
            return Optional.of(start + "this is no attribute of the data of the problem");
        }

        final Given given = given(target);
        final String missing = given.reason();
        if(missing != null) {
            return Optional.of(start + missing);
        }
        if(!given.attribute().isMany()) {
            return Optional.of(start + "this is no array of data");
        }

        final Set<String> names = new HashSet<>();
        final List<String> repeated = new ArrayList<>();
        for(final EStructuralFeature data : given.data()) {
            final String name = data.getName();
            if(!names.add(name)) {
                repeated.add(name);
            }
        }

        if(repeated.isEmpty()) {
            return Optional.empty();
        }

        final String firstRepeated = repeated.getFirst();

        return Optional.of(start + "it names several data with the name '" + firstRepeated + "'");
    }

    private Range rangeOf(final EAttribute attribute, final EStructuralFeature data) {
        final Pair pair = new Pair(attribute, data);

        return ranges.computeIfAbsent(pair, key -> computeRange(attribute, data));
    }

    /**
     * The data that the problem gives for an attribute of its data, or why there is none.
     *
     * @param attribute The attribute of the problem data, {@code null} if there is none.
     * @param data The data, empty if there is none.
     * @param reason Why there is no data, {@code null} if there is.
     */
    private record Given(EStructuralFeature attribute, List<EStructuralFeature> data, String reason) {
        private static Given missing(final String reason) {
            return new Given(null, List.of(), reason);
        }
    }

    /**
     * An attribute and a data whose boundaries it keeps. EMF compares both by their identity.
     */
    private record Pair(EAttribute attribute, EStructuralFeature data) {
    }

    /**
     * The boundaries of an attribute, or why there are none.
     *
     * @param boundaries The inclusive boundaries, {@code null} if there are none.
     * @param reason Why there are no boundaries, {@code null} if there are.
     */
    private record Range(Boundaries boundaries, String reason) {
        private static Range missing(final String reason) {
            return new Range(null, reason);
        }

        private static Range of(final Boundaries boundaries) {
            return new Range(boundaries, null);
        }
    }
}
