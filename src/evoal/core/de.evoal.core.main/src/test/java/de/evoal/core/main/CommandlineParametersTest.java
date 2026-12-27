package de.evoal.core.main;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.cdi.Commandline;

public class CommandlineParametersTest {
    /**
     * @return The sorted names (the order of {@code getDeclaredFields} is not specified).
     */
    private static List<String> names(final List<Commandline> annotations) {
        return annotations.stream().map(Commandline::name).sorted().toList();
    }

    static final class SearchEntries {
        @Commandline(main = "search", name = "search:configuration-file", doc = "The configuration.")
        static final String CONFIGURATION_FILE = "search:configuration-file";

        static final String INTERNAL = "search:internal";

        @Commandline(main = {"search", "evaluation"}, name = "search:output-folder", doc = "The output.")
        static final String OUTPUT_FOLDER = "search:output-folder";
    }

    static final class GeneralEntries {
        @Commandline(main = "serch", name = "search:misspelt", doc = "Names an application that does not exist.")
        static final String MISSPELT = "search:misspelt";

        @Commandline(main = "", name = "core:seed", doc = "The seed.")
        static final String SEED = "core:seed";

        @Commandline(main = "", name = "core:override", repeatable = true, doc = "An override.")
        static final String OVERRIDES = "core:override";
    }

    @Nested
    @DisplayName("given the parameters of a search application and general parameters")
    public class GivenSearchAndGeneralParameters {
        private final List<Class<?>> entries = List.of(SearchEntries.class, GeneralEntries.class);

        @Test
        public void theParametersOfApplicationsThatAreNotInstalledAreReported() {
            // given
            final Map<String, List<Commandline>> parameters = CommandlineParameters.byApplication(entries);
            final Set<String> bothApplications = Set.of("search", "evaluation");
            final Set<String> searchOnly = Set.of("search");

            // when
            final Map<String, List<String>> unknownWithBoth =
                    CommandlineParameters.unknownApplications(parameters, bothApplications);
            final Map<String, List<String>> unknownWithSearchOnly =
                    CommandlineParameters.unknownApplications(parameters, searchOnly);

            // then
            Assertions.assertEquals(Map.of("serch", List.of("search:misspelt")), unknownWithBoth);
            Assertions.assertEquals(Map.of("evaluation", List.of("search:output-folder"),
                                           "serch", List.of("search:misspelt")),
                                    unknownWithSearchOnly);
        }

        @Test
        public void theKeysAreTheDocumentedParametersAndTheApplication() {
            // given
            final Map<String, List<Commandline>> parameters = CommandlineParameters.byApplication(entries);

            // when
            final Set<String> keys = CommandlineParameters.keys(parameters);

            // then
            Assertions.assertEquals(Set.of("search:configuration-file", "search:output-folder", "core:seed",
                                           "search:misspelt", "core:override", "core:main"),
                                    keys);
        }

        @Test
        public void theRepeatableKeysAreThoseOfTheRepeatableParameters() {
            // given
            final Map<String, List<Commandline>> parameters = CommandlineParameters.byApplication(entries);

            // when
            final Set<String> keys = CommandlineParameters.repeatableKeys(parameters);

            // then
            Assertions.assertEquals(Set.of("core:override"), keys);
        }

        @Test
        public void eachApplicationHasItsParameters() {
            // when
            final Map<String, List<Commandline>> parameters = CommandlineParameters.byApplication(entries);

            // then
            final List<Commandline> searchParameters = parameters.get("search");
            final List<Commandline> evaluationParameters = parameters.get("evaluation");
            final List<Commandline> generalParameters = parameters.get(CommandlineParameters.GENERAL);
            final List<String> search = names(searchParameters);
            final List<String> evaluation = names(evaluationParameters);
            final List<String> general = names(generalParameters);
            Assertions.assertEquals(List.of("search:configuration-file", "search:output-folder"), search);
            Assertions.assertEquals(List.of("search:output-folder"), evaluation);
            Assertions.assertEquals(List.of("core:override", "core:seed"), general);
        }
    }

    @Nested
    @DisplayName("given only general parameters")
    public class GivenOnlyGeneralParameters {
        @Test
        public void noApplicationIsReportedAsUnknown() {
            // given
            final List<Class<?>> entries = List.of(GeneralEntries.class);
            final Map<String, List<Commandline>> parameters = CommandlineParameters.byApplication(entries);
            parameters.remove("serch");
            final Set<String> noApplications = Set.of();

            // when
            final Map<String, List<String>> unknown =
                    CommandlineParameters.unknownApplications(parameters, noApplications);

            // then
            Assertions.assertTrue(unknown.isEmpty());
        }
    }
}
