package de.evoal.optimisation.api.model;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.exceptions.InitializationException;

/**
 * The guard of the {@link AbstractProblemDataProvider}: a provider gives its data only after
 *   {@code init}.
 */
public class AbstractProblemDataProviderTest {
    private final FileProvider provider = new FileProvider();

    /**
     * A provider that prepares the name of a file, or fails if the configuration is
     *   {@code null}.
     */
    private static final class FileProvider extends AbstractProblemDataProvider {
        private String file;

        String file() {
            requireInitialised();

            return file;
        }

        @Override
        protected void prepare(final EObject configuration) throws InitializationException {
            if(configuration == null) {
                throw new InitializationException("No file.");
            }

            file = "graph.txt";
        }
    }

    @Nested
    @DisplayName("given a provider that has not been initialised")
    class BeforeInit {
        @Test
        public void theDataIsRejectedWithTheProviderAndGiven() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, provider::file);

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The problem data provider '" + FileProvider.class.getName() + "' has no data: "
                                    + "the problem of the run gives no data of its type ('given' in the OL file), "
                                    + "but a component asks for it.", message);
            Assertions.assertFalse(provider.isInitialised());
        }
    }

    @Nested
    @DisplayName("given a provider that is initialised with the data of the problem")
    class AfterInit {
        @Test
        public void theDataIsGiven() throws InitializationException {
            // given
            final EObject configuration = Mockito.mock(EObject.class);

            // when
            final ProblemDataProvider initialised = provider.init(configuration);

            // then
            final String file = provider.file();
            Assertions.assertSame(provider, initialised);
            Assertions.assertEquals("graph.txt", file);
            Assertions.assertTrue(provider.isInitialised());
        }
    }

    @Nested
    @DisplayName("given a provider whose preparation fails")
    class FailedPreparation {
        @Test
        public void theProviderIsNotInitialised() {
            // when
            Assertions.assertThrows(InitializationException.class, () -> provider.init(null));

            // then
            Assertions.assertFalse(provider.isInitialised());
            Assertions.assertThrows(IllegalStateException.class, provider::file);
        }
    }
}
