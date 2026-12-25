package de.evoal.pipeline;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import jakarta.inject.Inject;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.EvoalBuiltinFunction;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.interpreter.ExpressionInterpreter;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.EvoAlEvaluationException;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.pipeline.PipelineModule;
import de.evoal.optimisation.main.constraints.ImportedDataModules;

import de.evoal.pipeline.api.board.PipelineBlackboardEntries;
import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.sequence.Sequence;
import de.evoal.pipeline.api.sequence.SequenceFactory;
import de.evoal.pipeline.api.split.RowDistance;
import de.evoal.pipeline.api.split.SplitScheme;
import de.evoal.pipeline.impl.components.functions.ExecuteFunction;
import de.evoal.pipeline.impl.components.functions.GenerateAllFunction;
import de.evoal.pipeline.impl.components.functions.GenerateAllSplitFunction;
import de.evoal.pipeline.impl.components.functions.GenerateFunction;
import de.evoal.pipeline.impl.components.functions.GenerateSplitFunction;
import de.evoal.pipeline.impl.components.io.CsvValueWriter;
import de.evoal.pipeline.impl.components.io.EmptyObjectGenerator;
import de.evoal.pipeline.impl.components.io.Reader;
import de.evoal.pipeline.impl.components.io.SplitWriter;
import de.evoal.pipeline.impl.components.io.TemplateSink;
import de.evoal.pipeline.impl.components.io.Writer;
import de.evoal.pipeline.impl.components.misc.ConditionFilter;
import de.evoal.pipeline.impl.components.misc.Limit;
import de.evoal.pipeline.impl.components.optimisation.MemoryModelSource;
import de.evoal.pipeline.impl.components.optimisation.TreeMeasures;
import de.evoal.pipeline.impl.components.sequences.ExpressionBasedSequence;
import de.evoal.pipeline.impl.components.sequences.SequenceGenerator;
import de.evoal.pipeline.impl.components.split.EuclideanDistance;
import de.evoal.pipeline.impl.components.split.KennardStoneSplit;
import de.evoal.pipeline.impl.components.split.MahalanobisDistance;
import de.evoal.pipeline.impl.components.split.OrderedSplit;
import de.evoal.pipeline.impl.components.split.RandomSplit;
import de.evoal.pipeline.impl.components.split.RangeScaledEuclideanDistance;
import de.evoal.pipeline.impl.components.split.StandardisedEuclideanDistance;
import de.evoal.pipeline.impl.components.statistics.CorrelationEstimation;
import de.evoal.pipeline.impl.internal.GeneratorConversions;

/**
 * Runs the text of a generator module without CDI: the steps and the functions {@code execute},
 *   {@code generate}, {@code 'generate-all'}, {@code 'generate-split'} and {@code 'generate-all-split'} are the ones
 *   of EvoAl, and the split schemes draw from a {@link RandomService} with the seed {@value #SEED}. A data file has
 *   one line per row with the values separated by commas, and {@code -} for a missing value, without a header.
 */
public final class GeneratorProgram {
    private static final Map<String, Supplier<PipelineComponentImpl>> COMPONENTS =
            Map.ofEntries(Map.entry("condition-filter", ConditionFilter::new),
                          Map.entry("correlation-estimation", CorrelationEstimation::new),
                          Map.entry("csv-writer", CsvValueWriter::new), Map.entry("empty", EmptyObjectGenerator::new),
                          Map.entry("limit", Limit::new), Map.entry("memory-model-reader", MemoryModelSource::new),
                          Map.entry("reader", Reader::new), Map.entry("sequence-generator", SequenceGenerator::new),
                          Map.entry("split-writer", SplitWriter::new),
                          Map.entry("template", TemplateSink::new), Map.entry("tree-measures", TreeMeasures::new),
                          Map.entry("writer", Writer::new));

    /**
     * The distances between rows by the names of their DL types.
     */
    private static final Map<String, Supplier<RowDistance>> DISTANCES =
            Map.of("euclidean-distance", EuclideanDistance::new, "mahalanobis-distance", MahalanobisDistance::new,
                   "range-scaled-euclidean-distance", RangeScaledEuclideanDistance::new,
                   "standardised-euclidean-distance", StandardisedEuclideanDistance::new);

    private static final Map<String, Supplier<EvoalBuiltinFunction<?>>> FUNCTIONS =
            Map.of("execute", ExecuteFunction::new, "generate", GenerateFunction::new,
                   "generate-all", GenerateAllFunction::new, "generate-all-split", GenerateAllSplitFunction::new,
                   "generate-split", GenerateSplitFunction::new);

    private static final String MISSING = "-";

    /**
     * The split schemes by the names of their DL types.
     */
    private static final Map<String, Supplier<SplitScheme>> SCHEMES =
            Map.of("kennard-stone-split", KennardStoneSplit::new, "ordered-split", OrderedSplit::new,
                   "random-split", RandomSplit::new);

    /**
     * The seed of the random numbers of a run.
     */
    public static final long SEED = 42;

    /**
     * The sequences of 'sequence-generator' by the names of their DL types.
     */
    private static final Map<String, Supplier<Sequence>> SEQUENCES =
            Map.of("expression-based-sequence", ExpressionBasedSequence::new);

    private final Map<Class<?>, Object> beans = new HashMap<>();

    /**
     * The blackboard of the run with the imported DDL modules.
     */
    private final Blackboard board = Mockito.mock(Blackboard.class);

    private final DynamicEClassProvider provider = new DynamicEClassProvider();

    private GeneratorProgram() {
        final AttributeHelper helper = new AttributeHelper();
        beans.put(AttributeEvaluator.class, new AttributeEvaluator());
        inject(helper);
        beans.put(AttributeHelper.class, helper);
        final SequenceFactory sequences = new SequenceFactory();
        inject(sequences);
        beans.put(SequenceFactory.class, sequences);
        beans.put(DynamicEClassProvider.class, provider);
        beans.put(EAnnotationHelper.class, new EAnnotationHelper());
        final EcoreModels ecoreModels = new EcoreModels(List.of());
        beans.put(EcoreModels.class, ecoreModels);
        beans.put(Blackboard.class, board);
        beans.put(EClassProvider.class, new EClassProvider(provider, ecoreModels));
        beans.put(RandomService.class, RandomService.withSeed(SEED));
    }

    private PipelineComponentImpl createComponent(final EObject configuration,
                                                  final Consumer<PipelineComponentImpl> preInit) {
        final String name = configuration.eClass()
                                         .getName();
        final PipelineComponentImpl component = COMPONENTS.get(name)
                                                          .get();
        inject(component);
        preInit.accept(component);

        try {
            return component.init(configuration);
        } catch(final InitializationException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private static RowDistance createDistance(final EObject configuration) {
        final String name = configuration.eClass()
                                         .getName();
        final RowDistance distance = DISTANCES.get(name)
                                              .get();

        try {
            return distance.init(configuration);
        } catch(final InitializationException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private SplitScheme createScheme(final EObject configuration) {
        final String name = configuration.eClass()
                                         .getName();
        final SplitScheme scheme = SCHEMES.get(name)
                                          .get();
        inject(scheme);

        try {
            return scheme.init(configuration);
        } catch(final InitializationException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private Sequence createSequence(final EObject configuration) {
        final String name = configuration.eClass()
                                         .getName();
        final Sequence sequence = SEQUENCES.get(name)
                                           .get();
        inject(sequence);

        try {
            return sequence.init(configuration);
        } catch(final InitializationException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private void inject(final Object target) {
        for(Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for(final Field field : type.getDeclaredFields()) {
                if(!field.isAnnotationPresent(Inject.class)) {
                    continue;
                }
                try {
                    final Object bean = beans.get(field.getType());
                    field.setAccessible(true);
                    field.set(target, bean);
                } catch(final IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    /**
     * Runs a module.
     *
     * @param text The text of the module.
     * @throws RuntimeException the one that stopped the run.
     */
    public static void run(final String text) {
        new GeneratorProgram().runModule(text);
    }

    private void runModule(final String text) {
        final GeneratorModule module = LanguageHelper.parse("test.generator", text);
        final EcoreModels ecoreModels = (EcoreModels) beans.get(EcoreModels.class);
        final EClass type = new EClassProvider(provider, ecoreModels).eClassFor(module);
        final Space space = new Space(type);
        final List<DataDescriptionModule> importedModules = ImportedDataModules.of(module);
        Mockito.when(board.getOrNull(PipelineBlackboardEntries.IMPORTED_DATA_MODULES))
               .thenReturn(importedModules);
        final PipelineModule converted = GeneratorConversions.convert(module, space, provider);

        final InterpreterState state = new InterpreterState();
        state.setSpace(space);
        final ProgramExecutionSwitch interpreter = new Interpreter(state);

        try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
            factory.when(() -> BeanFactory.createComponent(ArgumentMatchers.eq(PipelineComponentImpl.class),
                                                           ArgumentMatchers.any(EObject.class),
                                                           ArgumentMatchers.<Consumer<PipelineComponentImpl>>any()))
                   .thenAnswer(invocation -> createComponent(invocation.getArgument(1), invocation.getArgument(2)));
            factory.when(() -> BeanFactory.createComponent(ArgumentMatchers.eq(SplitScheme.class),
                                                           ArgumentMatchers.any(EObject.class)))
                   .thenAnswer(invocation -> createScheme(invocation.getArgument(1)));
            factory.when(() -> BeanFactory.createComponent(ArgumentMatchers.eq(RowDistance.class),
                                                           ArgumentMatchers.any(EObject.class)))
                   .thenAnswer(invocation -> createDistance(invocation.getArgument(1)));
            factory.when(() -> BeanFactory.createComponent(ArgumentMatchers.eq(Sequence.class),
                                                           ArgumentMatchers.any(EObject.class)))
                   .thenAnswer(invocation -> createSequence(invocation.getArgument(1)));
            factory.when(() -> BeanFactory.create(ArgumentMatchers.anyString(),
                                                  ArgumentMatchers.eq(EObjectReader.class)))
                   .thenAnswer(invocation -> new LineReader());
            factory.when(() -> BeanFactory.create(ArgumentMatchers.anyString(),
                                                  ArgumentMatchers.eq(EObjectWriter.class)))
                   .thenAnswer(invocation -> new LineWriter());

            interpreter.doSwitch(converted.getProgram());
        }
    }

    /**
     * Calls the functions without CDI.
     */
    private static final class Interpreter extends ProgramExecutionSwitch {
        Interpreter(final InterpreterState state) {
            super(state);
        }

        @Override
        public Object caseCallStatement(final CallStatement statement) {
            final Call call = statement.getCall();
            final ExpressionInterpreter expressions = new ExpressionInterpreter(context);
            final Object[] arguments = call.getParameters()
                                           .stream()
                                           .map(expressions::execute)
                                           .toArray();
            final String name = call.getFunction()
                                    .getName();
            final EvoalBuiltinFunction<?> function = FUNCTIONS.get(name)
                                                              .get();

            try {
                return function.call(context, arguments);
            } catch(final EvoAlEvaluationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static final class LineReader implements EObjectReader {
        private Iterator<String> lines;

        private Space specification;

        @Override
        public void close() {
        }

        @Override
        public boolean hasNext() {
            return lines.hasNext();
        }

        @Override
        public EObjectReader init(final File input, final Space space) throws EvoalIOException {
            specification = space;
            final Path path = input.toPath();
            try {
                lines = Files.readAllLines(path)
                             .iterator();
            } catch(final IOException e) {
                throw new EvoalIOException("Cannot read '" + path + "'.", e);
            }

            return this;
        }

        @Override
        public TypedEObject next() {
            final String[] values = lines.next()
                                         .split(",");
            final TypedEObject row = specification.newEObject();
            int position = 0;
            for(final EStructuralFeature feature : specification) {
                final EClassifier type = feature.getEType();
                final Double number = Double.valueOf(values[position]);
                final Object value = NumericConversions.toType(number, type);
                row.eSet(feature, value);
                ++position;
            }

            return row;
        }
    }

    private static final class LineWriter implements EObjectWriter {
        private final List<String> lines = new ArrayList<>();

        private Path output;

        private Space specification;

        @Override
        public void add(final @NonNull TypedEObject row) {
            final List<String> values = specification.stream()
                                                     .map(feature -> textOf(row, feature))
                                                     .toList();
            final String line = String.join(",", values);
            lines.add(line);
        }

        @Override
        public void close() throws Exception {
            Files.write(output, lines);
        }

        @Override
        public EObjectWriter init(final File outputFile, final Space space) {
            output = outputFile.toPath();
            specification = space;

            return this;
        }

        private static String textOf(final TypedEObject row, final EStructuralFeature feature) {
            return row.eIsSet(feature) ? String.valueOf(row.eGet(feature)) : MISSING;
        }
    }
}
