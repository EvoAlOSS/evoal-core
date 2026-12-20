package de.evoal.core.api.dynamic;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.apache.commons.math3.util.Pair;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.definitions.UntypedBaseDataDescription;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ddl.DdlFactory;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.generator.ConcreteStep;
import de.evoal.languages.v202704.generator.GeneratorFactory;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.MllFactory;
import de.evoal.languages.v202704.mll.TaskDescription;
import de.evoal.languages.v202704.ol.MinimiseGoal;
import de.evoal.languages.v202704.ol.OLFactory;
import de.evoal.languages.v202704.ol.ProblemInstance;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.ecore.info.FeatureScales;

public class EClassProviderTest {
    /**
     * Enough data descriptions that a hash-based order differs from the declaration order.
     */
    private static final int NUMBER_OF_DESCRIPTIONS = 30;

    private final EClassProvider provider = new EClassProvider();

    /**
     * @return The call statement of a function with the arguments, e.g. {@code 'resample'(scheme, [...], [...])}.
     */
    private static CallStatement callOf(final Expression... arguments) {
        final Call call = ExpressionsFactory.eINSTANCE.createCall();
        call.getParameters().addAll(List.of(arguments));

        final CallStatement statement = ExecutionFactory.eINSTANCE.createCallStatement();
        statement.setCall(call);

        return statement;
    }

    private static List<String> declaredNames(final String prefix) {
        return IntStream.range(0, NUMBER_OF_DESCRIPTIONS)
                        .mapToObj(index -> prefix + index)
                        .toList();
    }

    private static List<DataDescription> descriptions(final List<String> names) {
        return names.stream()
                    .map(EClassProviderTest::description)
                    .toList();
    }

    private static DataDescription description(final String name) {
        final UntypedBaseDataDescription description = DefinitionsFactory.eINSTANCE.createUntypedBaseDataDescription();
        description.setName(name);
        description.setRepresentation(RepresentationType.REAL);

        return description;
    }

    /**
     * @return An instance with one attribute of the value, e.g. {@code 'given-blocks' { feature := data 'b'; }}.
     */
    private static Instance instanceWith(final Expression value) {
        final Attribute attribute = ExpressionsFactory.eINSTANCE.createAttribute();
        attribute.setValue(value);

        final Instance instance = ExpressionsFactory.eINSTANCE.createInstance();
        instance.getAttributes().add(attribute);

        return instance;
    }

    private static TypeDefinitionReference reference(final DataDescription description) {
        final TypeDefinitionReference reference = ExpressionsFactory.eINSTANCE.createTypeDefinitionReference();
        reference.setDefinition(description);

        return reference;
    }

    private static MinimiseGoal goal(final DataDescription description) {
        final MinimiseGoal goal = OLFactory.eINSTANCE.createMinimiseGoal();
        final TypeDefinitionReference reference = reference(description);
        goal.setData(reference);

        return goal;
    }

    private static List<String> featureNames(final EClass eClass) {
        return eClass.getEStructuralFeatures()
                     .stream()
                     .map(ENamedElement::getName)
                     .toList();
    }

    @Nested
    @DisplayName("given a data description module with many descriptions")
    class DataDescriptionModuleWithManyDescriptions {
        private final List<String> declaredNames = declaredNames("x:");

        private final DataDescriptionModule module = DdlFactory.eINSTANCE.createDataDescriptionModule();

        @Test
        public void featuresFollowTheDeclarationOrder() {
            // given
            final List<DataDescription> descriptions = descriptions(declaredNames);
            module.getDescriptions().addAll(descriptions);

            // when
            final EClass eClass = provider.eClassFor(module);

            // then
            final List<String> featureNames = featureNames(eClass);
            Assertions.assertEquals(declaredNames, featureNames);
        }
    }

    @Nested
    @DisplayName("given data of an enum")
    class EnumData {
        private final EClassProvider provider = new EClassProvider(new DynamicEClassProvider());

        @ParameterizedTest
        @ValueSource(strings = {
                "types: ordinal enum 'size' ( small, large ); "
                + "data: @LowerBoundary { boundary := 0; } data 's' of enum 'size';",
                "types: @LowerBoundary { boundary := 0; } ordinal enum 'size' ( small, large ); "
                + "data: data 's' of enum 'size';"
        })
        public void aBoundaryIsAnError(final String content) {
            // given
            final DataDescriptionModule module = LanguageHelper.parse("test.ddl",
                    "import \"definitions\" from 'de.evoal.core.constraints'; module test { " + content + " }");

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> provider.eClassFor(module));

            // then
            Assertions.assertEquals("Boundaries are only supported for numeric data, but data 's' is of type size.",
                                    error.getMessage());
        }

        @Test
        public void theFeatureHasTheLiteralsAndTheScaleOfTheEnum() {
            // given
            final DataDescriptionModule module = LanguageHelper.parse("test.ddl", """
                    module test {
                        types:
                            ordinal enum 'size' ( small, medium, large );
                        data:
                            data 's' of enum 'size';
                    }
                    """);

            // when
            final EClass eClass = provider.eClassFor(module);

            // then
            final EStructuralFeature feature = eClass.getEStructuralFeature("s");
            final EEnum type = Assertions.assertInstanceOf(EEnum.class, feature.getEType());
            final List<String> literals = type.getELiterals()
                                              .stream()
                                              .map(ENamedElement::getName)
                                              .toList();
            Assertions.assertEquals(List.of("small", "medium", "large"), literals);
            Assertions.assertEquals(ScaleType.ORDINAL, FeatureScales.scaleOf(feature));
        }
    }

    @Nested
    @DisplayName("given data that only a configuration names")
    class ConfigurationData {
        @Test
        public void theDataGetFeaturesInTheOrderOfTheirUse() {
            // given
            final List<String> names = List.of("y0", "x0", "x1");
            final List<DataDescription> descriptions = descriptions(names);
            final boolean hadFeatures = descriptions.stream()
                                                    .map(EAnnotationHelper::findFeatureOf)
                                                    .anyMatch(Optional::isPresent);

            // when
            final EClass eClass = provider.eClassForConfigurationData(descriptions);

            // then
            Assertions.assertFalse(hadFeatures);
            Assertions.assertEquals(names, featureNames(eClass));
            for(final DataDescription description : descriptions) {
                final EStructuralFeature feature = EAnnotationHelper.findFeatureOf(description).orElseThrow();
                Assertions.assertSame(eClass, feature.getEContainingClass());
                Assertions.assertEquals(description.getName(), feature.getName());
            }
        }
    }

    @Nested
    @DisplayName("given an optimisation problem with many search and optimisation variables")
    class ProblemWithManyVariables {
        private final List<String> searchNames = declaredNames("x:");

        private final List<String> goalNames = declaredNames("y:");

        private final ProblemInstance problem = OLFactory.eINSTANCE.createProblemInstance();

        @Test
        public void searchSpaceFeaturesFollowTheDeclarationOrder() {
            // given
            final List<DataDescription> descriptions = descriptions(searchNames);
            final List<TypeDefinitionReference> references = descriptions.stream()
                                                                         .map(EClassProviderTest::reference)
                                                                         .toList();
            problem.getSearchSpace().addAll(references);

            // when
            final Pair<EClass, EClass> spaces = provider.eClassFor(problem);

            // then
            final List<String> featureNames = featureNames(spaces.getFirst());
            Assertions.assertEquals(searchNames, featureNames);
        }

        @Test
        public void optimisationSpaceFeaturesFollowTheDeclarationOrder() {
            // given
            final List<DataDescription> descriptions = descriptions(goalNames);
            final List<MinimiseGoal> goals = descriptions.stream()
                                                         .map(EClassProviderTest::goal)
                                                         .toList();
            problem.getOptimisationSpace().addAll(goals);

            // when
            final Pair<EClass, EClass> spaces = provider.eClassFor(problem);

            // then
            final List<String> featureNames = featureNames(spaces.getSecond());
            Assertions.assertEquals(goalNames, featureNames);
        }
    }

    @Nested
    @DisplayName("given a machine learning module whose resampling schemes name data outside the learning task")
    class ResamplingSchemesOfAMachineLearningModule {
        private final DataDescription input = description("x");

        private final DataDescription output = description("y");

        private final DataDescription ofAssessingWith = description("a");

        private final DataDescription ofUseCase = description("b");

        private final DataDescription ofStep = description("c");

        private final MachineLearningModule module = MllFactory.eINSTANCE.createMachineLearningModule();

        @BeforeEach
        public void setUp() {
            final TaskDescription task = MllFactory.eINSTANCE.createTaskDescription();
            task.getInputs().add(input);
            task.getOutputs().add(output);
            // assessing with ['block-cross-validation' { blocks := 'given-blocks' { feature := data 'a'; }; }]
            task.getResampling().add(instanceWith(instanceWith(reference(ofAssessingWith))));
            module.setTask(task);
        }

        @Test
        public void aWrittenOutUseCaseAddsItsDataAfterTheDataOfAssessingWith() {
            // given
            final ConcreteStep step = GeneratorFactory.eINSTANCE.createConcreteStep();
            step.getReads().add(reference(ofStep));
            final ArrayExpression learning = ExpressionsFactory.eINSTANCE.createArrayExpression();
            learning.getValues().add(step);

            final Block resampling = ExecutionFactory.eINSTANCE.createBlock();
            resampling.getStatements().add(callOf(instanceWith(instanceWith(reference(ofUseCase))), learning,
                                                  ExpressionsFactory.eINSTANCE.createArrayExpression()));
            module.setResamplingUseCase(resampling);

            // when
            final EClass eClass = provider.eClassFor(module);

            // then
            Assertions.assertEquals(List.of("x", "y", "a", "b"), featureNames(eClass));
        }

        @Test
        public void withoutAWrittenOutUseCaseTheDataOfAssessingWithFollowsTheTask() {
            // when
            final EClass eClass = provider.eClassFor(module);

            // then
            Assertions.assertEquals(List.of("x", "y", "a"), featureNames(eClass));
        }
    }

    @Nested
    @DisplayName("given a data attribute (#355)")
    class DataAttribute {
        private final DataDescriptionModule module = DdlFactory.eINSTANCE.createDataDescriptionModule();

        private TypedEObject row() {
            module.getDescriptions().add(description("x:0"));

            return new Space(provider.eClassFor(module)).newEObject();
        }

        @Test
        public void aValueEqualToTheDefaultIsSet() {
            // given
            final TypedEObject row = row();
            final EStructuralFeature x = row.eClass().getEStructuralFeature("x:0");

            // when
            row.eSet(x, 0.0);

            // then
            Assertions.assertTrue(row.eIsSet(x));
        }

        @Test
        public void aValueThatNoOneSetIsMissing() {
            // given
            final TypedEObject row = row();

            // then
            Assertions.assertFalse(row.eIsSet(row.eClass().getEStructuralFeature("x:0")));
        }

        @Test
        public void aCopyKeepsAValueEqualToTheDefault() {
            // given
            final TypedEObject row = row();
            final EStructuralFeature x = row.eClass().getEStructuralFeature("x:0");
            row.eSet(x, 0.0);

            // when
            final TypedEObject copy = new TypedEObject(row);

            // then
            Assertions.assertTrue(copy.eIsSet(x));
        }
    }

    @Nested
    @DisplayName("given structured data next to base data")
    class StructuredData {
        private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

        private final EClassProvider structuredProvider = new EClassProvider(dynamicClasses);

        @Test
        public void structuredDataIsAContainmentOfTheClassOfItsType() {
            // given
            final de.evoal.languages.v202704.dl.DefinitionModule types =
                    de.evoal.languages.v202704.dl.DlFactory.eINSTANCE.createDefinitionModule();
            types.setName("com.example.models");
            final de.evoal.languages.v202704.base.definitions.ClassDefinition policy =
                    DefinitionsFactory.eINSTANCE.createClassDefinition();
            policy.setName("policy");
            types.getTypes().add(policy);

            final de.evoal.languages.v202704.base.definitions.StructuredDataDescription structured =
                    DefinitionsFactory.eINSTANCE.createStructuredDataDescription();
            structured.setName("policy");
            structured.setType(policy);

            final DataDescriptionModule module = DdlFactory.eINSTANCE.createDataDescriptionModule();
            module.getDescriptions().add(description("x"));
            module.getDescriptions().add(structured);

            // when
            final EClass eClass = structuredProvider.eClassFor(module);

            // then
            final EStructuralFeature x = eClass.getEStructuralFeature("x");
            Assertions.assertInstanceOf(org.eclipse.emf.ecore.EAttribute.class, x);

            final EStructuralFeature policyFeature = eClass.getEStructuralFeature("policy");
            final org.eclipse.emf.ecore.EReference reference =
                    Assertions.assertInstanceOf(org.eclipse.emf.ecore.EReference.class, policyFeature);
            Assertions.assertTrue(reference.isContainment());
            Assertions.assertSame(dynamicClasses.toEClass(policy), reference.getEReferenceType());
            Assertions.assertTrue(reference.isUnsettable());
        }
    }
}
