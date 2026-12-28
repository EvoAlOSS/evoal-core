package de.evoal.core.api.random;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.ScopeControl;
import de.evoal.core.api.dynamic.ConfigurationPath;

/**
 * Central source of random numbers. All random numbers of EvoAl have to be drawn from
 *   generators of this service, so that runs can be repeated.
 *
 * <h2>Seed</h2>
 * The seed is read from the blackboard entry {@link CoreBlackboardEntries#SEED}
 *   ({@code --seed} of the launcher or {@code -Bcore:seed=...}, and the start scripts pass the
 *   environment variable {@code EVOAL_SEED} as {@code --seed}). Without a seed, a random seed is
 *   chosen and printed on standard error, so the run can be repeated. The seed is logged in both cases.
 *
 * <h2>Named streams</h2>
 * Each component instance requests its own generator ({@link #random(String)}). The generator
 *   is derived from the seed, the current run, and the name only. Therefore, additional random
 *   numbers drawn by one component do not change the random numbers of the other components.
 * <p>
 * A configured component names its stream with {@link #streamName(String, EObject)}: its CDI
 *   name, {@code @} and the path of its configuration ({@link ConfigurationPath}), e.g.
 *   {@code de.evoal.optimisation.core.noisy-function@/algorithm/problem/function/parts[1]/function}.
 *   Two instances of one component type in one configuration, e.g. two noisy parts of a mixed
 *   function, thus draw different numbers. Renaming an attribute on the path changes the
 *   numbers of a seed.
 *
 * <h2>Runs</h2>
 * Within a run ({@link ScopeControl#inRun}), the generators are derived from the number of
 *   the run and belong to the run ({@link RunStreams}): each run gets different, but
 *   reproducible, random numbers, and a run gets the same numbers whether it is executed
 *   alone or after other runs. Outside a run, e.g., in applications without runs, the
 *   generators are derived from run 0 and belong to the application.
 *
 * <h2>Task streams</h2>
 * Random numbers drawn during an evaluation (e.g., by a random or noisy optimisation
 *   function) come from {@link #taskRandom(String)}. Its generator is derived from the
 *   seed, the run, the name, and the index of the evaluation ({@link EvaluationTask}).
 *   Therefore, the values of an evaluation depend neither on the evaluations before it nor
 *   on the thread that computes it.
 *
 * <h2>Which stream to use</h2>
 * <ul>
 *   <li>Decisions of the algorithm (initial candidates, mutations, neighbour order,
 *     acceptance) use a named component stream ({@link #random(String)}). The algorithm
 *     makes them on its own thread in a fixed order.</li>
 *   <li>Everything drawn while a candidate is evaluated uses a task stream
 *     ({@link #taskRandom(String)}), since evaluations may run in parallel.</li>
 * </ul>
 *
 * <h2>Threads</h2>
 * The generators are not thread-safe. A generator must only be used by one thread at a
 *   time. A named stream is one generator per name and run, shared by everybody who asks for
 *   the name, so it belongs to the loop thread of the algorithm. Parallel code requests one
 *   generator per processed entity (e.g., per particle or per evaluation), which also keeps the
 *   results independent of the thread scheduling.
 */
@ApplicationScoped
@Slf4j
public class RandomService {
    @Inject
    private Blackboard board;

    /**
     * The open scopes, {@code null} for a service with a fixed seed.
     */
    @Inject
    private ScopeControl scopes;

    /**
     * The generators of the current run, {@code null} for a service with a fixed seed.
     */
    @Inject
    private RunStreams runStreams;

    /**
     * The generator algorithm. Its output is specified, i.e., independent of the JDK version.
     */
    private static final RandomGeneratorFactory<RandomGenerator> FACTORY = RandomGeneratorFactory.of("L64X128MixRandom");

    /**
     * The seed of the whole execution.
     */
    private long seed;

    /**
     * The generators outside a run.
     */
    private final Map<String, RandomGenerator> generators = new ConcurrentHashMap<>();

    /**
     * Creates a service. The seed is read in {@link #initialise()}.
     */
    public RandomService() {
    }

    /**
     * Creates a service with a fixed seed and without runs, e.g., for testing.
     */
    public static RandomService withSeed(final long seed) {
        final RandomService service = new RandomService();
        service.seed = seed;
        return service;
    }

    @PostConstruct
    void initialise() {
        final Object configured = board.getOrNull(CoreBlackboardEntries.SEED);

        if(configured == null || configured.toString().isBlank()) {
            seed = new SecureRandom().nextLong();
            log.info("Using random seed {}. Pass --seed {} (or -B{}={}) to repeat the execution.", seed, seed,
                     CoreBlackboardEntries.SEED, seed);
            System.err.println(chosenSeedMessage(seed));

            // make the chosen seed available, e.g., for writing it to the results
            board.bind(CoreBlackboardEntries.SEED, Long.toString(seed));
        } else {
            try {
                seed = configured instanceof Number number ? number.longValue() : Long.parseLong(configured.toString().trim());
            } catch(final NumberFormatException e) {
                throw new IllegalArgumentException("The value of " + CoreBlackboardEntries.SEED + " is not a number: " + configured, e);
            }
            log.info("Using seed {} of {}.", seed, CoreBlackboardEntries.SEED);
        }
    }

    /**
     * @param seed The chosen seed.
     * @return The line that tells the user how to repeat a run with a chosen seed.
     */
    static String chosenSeedMessage(final long seed) {
        return "EvoAl uses the random seed " + seed + ". Pass --seed " + seed + ", or -B" + CoreBlackboardEntries.SEED
               + "=" + seed + " in the -B form, to repeat the run.";
    }

    /**
     * Names the stream of a configured component instance.
     *
     * @param name The CDI name of the component.
     * @param configuration The configuration of the instance.
     * @return The name, {@code @} and the path of the configuration ({@link ConfigurationPath}).
     */
    public static String streamName(final @NonNull String name, final @NonNull EObject configuration) {
        final String path = ConfigurationPath.of(configuration);

        return name + "@" + path;
    }

    /**
     * @return The seed of the whole execution.
     */
    public long getSeed() {
        return seed;
    }

    /**
     * @return The number of the current run, 0 outside a run.
     */
    public long getRun() {
        return isInRun() ? scopes.runNumber() : 0;
    }

    /**
     * Returns the generator for the given name. Within a run, the same name always returns
     *   the same generator instance. Outside a run, the application always gets the same one.
     *
     * @param name A stable name, e.g., the CDI name of the component, optionally followed by a key
     *   such as {@code "/particle-3"}.
     */
    public RandomGenerator random(final @NonNull String name) {
        if(isInRun()) {
            final long run = scopes.runNumber();
            return runStreams.get(name, n -> FACTORY.create(derive(seed, run, n)));
        }

        return generators.computeIfAbsent(name, n -> FACTORY.create(derive(seed, 0, n)));
    }

    /**
     * Returns a new generator for the given name and the current evaluation
     *   ({@link EvaluationTask#current()}). The generator is not cached: each call returns a
     *   new generator that starts at the beginning of the stream, so a component calls it
     *   once per evaluation and draws all its values from the returned generator.
     *
     * @param name A stable name, e.g., the CDI name of the component.
     * @throws IllegalStateException if the current thread does not evaluate a candidate.
     */
    public RandomGenerator taskRandom(final @NonNull String name) {
        final EvaluationTask task = EvaluationTask.current()
                                                  .orElseThrow(() -> new IllegalStateException("The task stream '" + name + "' is only available during an evaluation."));

        return FACTORY.create(deriveTask(seed, task.run(), name, task.index()));
    }

    /**
     * Returns the seed for the given name, e.g., for libraries that need a seed instead of a generator.
     */
    public long seedFor(final @NonNull String name) {
        return derive(seed, getRun(), name);
    }

    /**
     * @return {@code true} iff a run is open for the current code.
     */
    private boolean isInRun() {
        return scopes != null && scopes.isRunActive();
    }

    /**
     * Derives the seed of a named generator from the execution's seed and the run.
     */
    static long derive(final long seed, final long run, final String name) {
        return mix(mix(mix(seed) ^ run) ^ hash(name));
    }

    /**
     * Derives the seed of a task generator from the seed of the named generator and the index
     *   of the evaluation. The extra mixing step separates the task streams from the named
     *   stream of the same name.
     */
    static long deriveTask(final long seed, final long run, final String name, final long index) {
        return mix(mix(derive(seed, run, name)) ^ index);
    }

    /**
     * Finalisation function of SplitMix64, spreads the bits of the value.
     */
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    /**
     * 64-bit FNV-1a hash of the UTF-8 encoded name. Unlike {@link String#hashCode()}, it uses all 64 bits.
     */
    private static long hash(final String name) {
        long hash = 0xcbf29ce484222325L;
        for(final byte b : name.getBytes(StandardCharsets.UTF_8)) {
            hash ^= (b & 0xff);
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}
