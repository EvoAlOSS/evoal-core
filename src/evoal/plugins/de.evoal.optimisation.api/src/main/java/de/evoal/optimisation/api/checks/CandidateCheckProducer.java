package de.evoal.optimisation.api.checks;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.core.utils.FQNProvider;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;

/**
 * Creates the {@code 'candidate-checks'} of an algorithm configuration:
 * <ul>
 *   <li>rejects a check whose reaction the check type does not support, or whose check
 *     point the algorithm does not offer, {@code repair} without a repair strategy, and
 *     {@code resample} (also as the fallback of a repair) for population checks or
 *     algorithms that cannot create a candidate again,</li>
 *   <li>creates the replacement source of every replacing check from its
 *     {@code 'replacement-source'}. A source of given candidates
 *     ({@code 'specify-candidates'}, {@code 'candidates-from-file'}) repeats its candidates,
 *     which is reported as a warning,</li>
 *   <li>defines the property {@link #REASON} of replacements in the
 *     {@link ExecutionRecorder}: on relationships for population checks, on individuals for
 *     checks of new candidates and for population checks (a replaced member that is new in
 *     the iteration is not recorded), the property {@link #ATTEMPTS} of resampled and
 *     repaired candidates and the property {@link #REPAIR} of repaired candidates, both in
 *     both scopes.</li>
 * </ul>
 */
@ApplicationScoped
@Slf4j
public class CandidateCheckProducer {
    /**
     * The name of the property with the number of attempts of the last check that created the
     *   candidate again or repaired it. A candidate that was created again counts the failed
     *   candidate as the first attempt, also if an earlier attempt was kept, and also if it has the
     *   property {@link #REPAIR}.
     */
    public static final String ATTEMPTS = "attempts";

    /**
     * The DL types of the initial population sources that repeat their candidates.
     */
    private static final Set<String> GIVEN_CANDIDATES = Set.of("de.evoal.optimisation.core.specify-candidates",
                                                               "de.evoal.optimisation.core.candidates-from-file");

    private static final FQNProvider NAMES = new FQNProvider();

    /**
     * The name of the property that states why a candidate was replaced.
     */
    public static final String REASON = "reason";

    /**
     * The name of the property with the repair strategy of a repaired candidate.
     */
    public static final String REPAIR = "repair";

    @Inject
    private AttributeHelper helper;

    @Inject
    private ExecutionRecorder recorder;

    /**
     * @param algorithm The configuration of the algorithm.
     * @param offered The check points the algorithm offers.
     * @param resampling Whether the algorithm can create a new candidate again.
     * @return The configured checks, in the configured order.
     * @throws InitializationException if a check cannot be used with the algorithm.
     */
    public List<ConfiguredCheck> create(final EObject algorithm,
                                        final Set<CheckPoint> offered,
                                        final boolean resampling) throws InitializationException {
        final List<Configuration> configurations = helper.lookup(algorithm, "candidate-checks");
        if(configurations == null || configurations.isEmpty()) {
            return List.of();
        }

        final List<CandidateCheck> checks = configurations.stream()
                                                          .map(CandidateCheckProducer::toCheck)
                                                          .toList();
        final String algorithmName = NAMES.get(algorithm);
        validate(checks, offered, resampling, algorithmName);
        defineProperties(checks);

        final List<ConfiguredCheck> configured = new ArrayList<>();
        for(final CandidateCheck check : checks) {
            if(!check.reactsWith(CheckReaction.REPLACE)) {
                final ConfiguredCheck withoutSource = ConfiguredCheck.withoutSource(check);
                configured.add(withoutSource);
                continue;
            }

            final EObject source = check.replacementSource();
            final String type = NAMES.get(source);
            if(GIVEN_CANDIDATES.contains(type)) {
                final String checkName = check.name();
                final int lastDot = type.lastIndexOf('.');
                final String sourceName = type.substring(lastDot + 1);
                log.warn("The replacements of the check '{}' come from '{}' and repeat the given candidates.",
                         checkName, sourceName);
            }

            final InitialCandidatesProvider provider = BeanFactory.createComponent(InitialCandidatesProvider.class,
                                                                                   source);
            configured.add(new ConfiguredCheck(check, () -> new ReplacementSource(provider)));
        }

        return List.copyOf(configured);
    }

    /**
     * Defines the property {@link #REASON} for the check points of the replacing checks.
     */
    private void defineProperties(final List<CandidateCheck> checks) {
        final Set<CheckPoint> replacing = checks.stream()
                                                .filter(check -> check.reactsWith(CheckReaction.REPLACE))
                                                .map(CandidateCheck::checkPoint)
                                                .collect(Collectors.toSet());

        if(replacing.contains(CheckPoint.POPULATION)) {
            recorder.defineProperty(REASON, PropertyScope.RELATIONSHIP, PropertyValueType.TEXT, false,
                                    "Why the target of a replacement failed a candidate check.");
        }

        final boolean resampling = checks.stream()
                                         .anyMatch(check -> check.reactsWith(CheckReaction.RESAMPLE));
        final boolean repairing = checks.stream()
                                        .anyMatch(check -> check.reaction() == CheckReaction.REPAIR);
        if(resampling || repairing) {
            recorder.defineProperty(ATTEMPTS, PropertyScope.RELATIONSHIP, PropertyValueType.INTEGER, false,
                                    "The number of attempts of the last candidate check that created the candidate "
                                    + "again or repaired it. A candidate that was created again counts the failed "
                                    + "candidate as the first attempt, also if an earlier attempt was kept.");
            recorder.defineProperty(ATTEMPTS, PropertyScope.INDIVIDUAL, PropertyValueType.INTEGER, false,
                                    "Like the property of the relationship, for a candidate without predecessor.");
        }

        if(repairing) {
            recorder.defineProperty(REPAIR, PropertyScope.RELATIONSHIP, PropertyValueType.TEXT, false,
                                    "The repair strategy that repaired the candidate after a failed candidate check.");
            recorder.defineProperty(REPAIR, PropertyScope.INDIVIDUAL, PropertyValueType.TEXT, false,
                                    "Like the property of the relationship, for a candidate without predecessor.");
        }

        if(!replacing.isEmpty()) {
            recorder.defineProperty(REASON, PropertyScope.INDIVIDUAL, PropertyValueType.TEXT, false,
                                    "Why the candidate this individual replaced failed a candidate check. Set if the "
                                    + "replaced candidate is not recorded.");
        }
    }

    /**
     * @return The check created from its configuration.
     */
    private static CandidateCheck toCheck(final Configuration configuration) {
        return BeanFactory.createComponent(CandidateCheck.class, configuration);
    }

    /**
     * Checks that every check supports its reaction and that the algorithm offers its check
     *   point.
     *
     * @param checks The checks.
     * @param offered The check points the algorithm offers.
     * @param resampling Whether the algorithm can create a new candidate again.
     * @param algorithm The name of the algorithm, for the message.
     * @throws InitializationException if a check cannot be used with the algorithm.
     */
    public static void validate(final List<CandidateCheck> checks,
                                final Set<CheckPoint> offered,
                                final boolean resampling,
                                final String algorithm) throws InitializationException {
        for(final CandidateCheck check : checks) {
            final Set<CheckReaction> supported = check.supportedReactions();
            final CheckReaction reaction = check.reaction();
            if(!supported.contains(reaction)) {
                throw new InitializationException("The check '" + check.name() + "' does not support the reaction '"
                                                  + reaction + "'. It supports " + supported + ".");
            }

            if(reaction == CheckReaction.REPAIR && check.repair().isEmpty()) {
                throw new InitializationException("The check '" + check.name() + "' has the reaction 'repair', but no "
                                                  + "repair strategy.");
            }

            final boolean resamples = check.reactsWith(CheckReaction.RESAMPLE);
            if(resamples && check.checkPoint() != CheckPoint.NEW_CANDIDATES) {
                throw new InitializationException("The check '" + check.name()
                                                  + "' cannot resample: only new candidates can be created again.");
            }
            if(resamples && !resampling) {
                throw new InitializationException("The algorithm '" + algorithm + "' cannot create a candidate again, "
                                                  + "so the check '" + check.name() + "' cannot resample.");
            }

            final CheckPoint checkPoint = check.checkPoint();
            if(!offered.contains(checkPoint)) {
                throw new InitializationException("The algorithm '" + algorithm + "' does not offer the check point "
                                                  + checkPoint + " of the check '" + check.name() + "'.");
            }
        }
    }
}
