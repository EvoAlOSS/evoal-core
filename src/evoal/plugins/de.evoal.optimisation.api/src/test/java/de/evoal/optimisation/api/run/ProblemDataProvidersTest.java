package de.evoal.optimisation.api.run;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.BeanManager;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.slf4j.LoggerFactory;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.RunScoped;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.model.ProblemDataProvider;

/**
 * The lookup of the {@link ProblemDataProvider} of the data of a problem
 *   ({@link ProblemDataProviders}) for the data types of
 *   {@code de/evoal/optimisation/test/imported/types.dl}, where {@code 'test-special-file'}
 *   extends {@code 'test-file'}, which extends {@code 'problem-data'}. Weld cannot be started in
 *   the module-path tests, so the bean manager and the {@link BeanFactory} are mocked.
 */
public class ProblemDataProvidersTest {
    private static final String PROBLEM_DATA = "de.evoal.optimisation.core.problem-data";

    private static final String TYPES = "de.evoal.optimisation.test.imported.types.";

    private static final String FILE = TYPES + "test-file";

    private static final String SPECIAL_FILE = TYPES + "test-special-file";

    private static final String TABLE = TYPES + "test-table";

    private final BeanManager beanManager = Mockito.mock(BeanManager.class);

    private final DynamicEClassProvider dynamicClasses = new DynamicEClassProvider();

    private final Problem problem = Mockito.mock(Problem.class);

    private final ProblemDataProviders providers = new ProblemDataProviders();

    private DefinitionModule types;

    /**
     * @return A provider bean with the name and the scope.
     */
    private static Bean<?> bean(final String name, final Class<?> scope) {
        return bean(name, scope, ProblemDataProvider.class);
    }

    /**
     * @return A provider bean with the name, the scope and the bean class.
     */
    @SuppressWarnings("unchecked")
    private static Bean<?> bean(final String name, final Class<?> scope, final Class<?> beanClass) {
        final Bean<ProblemDataProvider> bean = Mockito.mock(Bean.class);
        Mockito.when(bean.getName()).thenReturn(name);
        Mockito.doReturn(scope).when(bean).getScope();
        Mockito.doReturn(beanClass).when(bean).getBeanClass();

        return bean;
    }

    /**
     * @return The dynamic class of the type of {@code types.dl}.
     */
    private EClass classOf(final String name) {
        final ClassDefinition type = types.getTypes()
                                          .stream()
                                          .filter(definition -> name.equals(definition.getName()))
                                          .findFirst()
                                          .orElseThrow();

        return dynamicClasses.toEClass(type);
    }

    /**
     * Lets the problem give data of the type of {@code types.dl}.
     */
    private Configuration given(final String name) {
        final EClass type = classOf(name);
        final Configuration data = (Configuration) EcoreUtil.create(type);
        Mockito.when(problem.getProblemData()).thenReturn(data);

        return data;
    }

    /**
     * Registers the provider beans at the bean manager.
     */
    private void register(final Bean<?>... beans) {
        final Set<Bean<?>> definitions = Set.of(beans);
        Mockito.when(beanManager.getBeans(ProblemDataProvider.class, Any.Literal.INSTANCE))
               .thenReturn(definitions);
    }

    @BeforeEach
    public void setUp() throws ReflectiveOperationException {
        dynamicClasses.registerPackage(CorePackage.eINSTANCE);
        types = LanguageHelper.loadFromClasspath("de/evoal/optimisation/test/imported/types.dl");

        final Field field = ProblemDataProviders.class.getDeclaredField("beanManager");
        field.setAccessible(true);
        field.set(providers, beanManager);

        Mockito.when(problem.getName()).thenReturn("tour");
    }

    @Nested
    @DisplayName("given the type 'test-special-file', which extends 'test-file'")
    class TypeChain {
        @Test
        public void theChainOfATypeEndsWithProblemData() {
            // given
            final EClass type = classOf("test-special-file");

            // when
            final List<String> chain = ProblemDataProviders.typeChainOf(type);

            // then
            Assertions.assertEquals(List.of(SPECIAL_FILE, FILE, PROBLEM_DATA), chain);
        }
    }

    @Nested
    @DisplayName("given a problem without data")
    class WithoutData {
        @Test
        public void aProblemWithoutDataCreatesNoProvider() {
            // given
            Mockito.when(problem.getProblemData()).thenReturn(null);

            // when
            final Optional<ProblemDataProvider> provider;
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                provider = providers.create(problem);

                factory.verifyNoInteractions();
            }

            // then
            Assertions.assertTrue(provider.isEmpty());
            Mockito.verifyNoInteractions(beanManager);
        }
    }

    @Nested
    @DisplayName("given data of a type with one run-scoped provider in its chain")
    class RunScopedProviders {
        private final ProblemDataProvider created = Mockito.mock(ProblemDataProvider.class);

        private Optional<ProblemDataProvider> createWith(final String name, final Configuration data) {
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(ProblemDataProvider.class, name, data))
                       .thenReturn(created);

                return providers.create(problem);
            }
        }

        @Test
        public void theProviderOfTheNearestSupertypeIsUsed() {
            // given
            final Configuration data = given("test-special-file");
            register(bean(FILE, RunScoped.class), bean(TABLE, RunScoped.class));

            // when
            final Optional<ProblemDataProvider> provider = createWith(FILE, data);

            // then
            Assertions.assertSame(created, provider.orElseThrow());
        }

        @Test
        public void theProviderOfTheTypeItselfIsUsed() {
            // given
            final Configuration data = given("test-special-file");
            register(bean(SPECIAL_FILE, RunScoped.class), bean(TABLE, RunScoped.class));

            // when
            final Optional<ProblemDataProvider> provider = createWith(SPECIAL_FILE, data);

            // then
            Assertions.assertSame(created, provider.orElseThrow());
        }
    }

    @Nested
    @DisplayName("given data of a type whose chain has no provider, only a subtype and another type")
    class NoProvider {
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private Level levelBefore;

        private final Logger logger = (Logger) LoggerFactory.getLogger(ProblemDataProviders.class);

        @BeforeEach
        public void listenToTheLog() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.INFO);
            appender.start();
            logger.addAppender(appender);
        }

        @AfterEach
        public void stopListening() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }

        @Test
        public void theRunGoesOnAndLogsTheType() {
            // given
            given("test-file");
            register(bean(SPECIAL_FILE, RunScoped.class), bean(TABLE, RunScoped.class));

            // when
            final Optional<ProblemDataProvider> provider;
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                provider = providers.create(problem);

                factory.verifyNoInteractions();
            }

            // then
            final List<String> infos = appender.list
                                               .stream()
                                               .filter(event -> event.getLevel() == Level.INFO)
                                               .map(ILoggingEvent::getFormattedMessage)
                                               .toList();
            Assertions.assertTrue(provider.isEmpty());
            Assertions.assertEquals(List.of("The data of problem 'tour' has the type '" + FILE + "', and neither "
                                            + "it nor a supertype up to '" + PROBLEM_DATA + "' has a problem data "
                                            + "provider."),
                                    infos);
        }
    }

    @Nested
    @DisplayName("given data of a type whose chain has providers of two types")
    class TwoProvidersInOneChain {
        @Test
        public void theRunIsStoppedWithBothTypesAndBothProviders() {
            // given
            given("test-special-file");
            register(bean(FILE, RunScoped.class, FileProvider.class),
                     bean(SPECIAL_FILE, RunScoped.class, SpecialFileProvider.class));

            // when
            final IllegalStateException e;
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                e = Assertions.assertThrows(IllegalStateException.class, () -> providers.create(problem));

                factory.verifyNoInteractions();
            }

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The data of problem 'tour' has the type '" + SPECIAL_FILE + "', whose type "
                                    + "chain has more than one problem data provider: '" + SPECIAL_FILE + "' ("
                                    + SpecialFileProvider.class.getName() + ") and '" + FILE + "' ("
                                    + FileProvider.class.getName() + "). At most one type of the chain may have "
                                    + "a provider.", message);
        }
    }

    @Nested
    @DisplayName("given a provider that cannot prepare the data")
    class RejectedProviders {
        @Test
        public void aProviderThatCannotBeCreatedStopsTheRunWithTheProblemAndTheType() {
            // given
            final IllegalArgumentException failure = new IllegalArgumentException("Cannot create the bean '"
                                                                                   + FILE + "'.");

            // when
            final IllegalStateException e = createFailingWith(failure);

            // then
            final String message = e.getMessage();
            final Throwable cause = e.getCause();
            Assertions.assertEquals("Cannot prepare the data of problem 'tour' of type '" + FILE + "': "
                                    + "Cannot create the bean '" + FILE + "'.", message);
            Assertions.assertSame(failure, cause);
        }

        @Test
        public void aProviderThatIsNotRunScopedIsRejected() {
            // given
            given("test-special-file");
            register(bean(FILE, ApplicationScoped.class));

            // when
            final IllegalStateException e;
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                e = Assertions.assertThrows(IllegalStateException.class, () -> providers.create(problem));

                factory.verifyNoInteractions();
            }

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The problem data provider '" + FILE + "' for the data of problem 'tour' of "
                                    + "type '" + SPECIAL_FILE + "' has the scope 'ApplicationScoped', but has to "
                                    + "be @RunScoped, so that every run prepares the data anew.", message);
        }

        @Test
        public void aProviderWhoseInitFailsStopsTheRunWithTheProblemAndTheType() {
            // given
            final IllegalStateException failure = new IllegalStateException("Cannot initialise the component '"
                                                                             + FILE + "': no file.");

            // when
            final IllegalStateException e = createFailingWith(failure);

            // then
            final String message = e.getMessage();
            final Throwable cause = e.getCause();
            Assertions.assertEquals("Cannot prepare the data of problem 'tour' of type '" + FILE + "': "
                                    + "Cannot initialise the component '" + FILE + "': no file.", message);
            Assertions.assertSame(failure, cause);
        }

        @Test
        public void aProviderWhosePreparationThrowsStopsTheRunWithTheProblemAndTheType() {
            // given
            final NullPointerException failure = new NullPointerException("The file is null.");

            // when
            final IllegalStateException e = createFailingWith(failure);

            // then
            final String message = e.getMessage();
            final Throwable cause = e.getCause();
            Assertions.assertEquals("Cannot prepare the data of problem 'tour' of type '" + FILE + "': "
                                    + "The file is null.", message);
            Assertions.assertSame(failure, cause);
        }

        /**
         * Lets the problem give data of {@code 'test-file'}, whose run-scoped provider fails with
         *   the exception when it is created or initialised.
         *
         * @return The exception that stops the run.
         */
        private IllegalStateException createFailingWith(final RuntimeException failure) {
            final Configuration data = given("test-file");
            register(bean(FILE, RunScoped.class));

            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(ArgumentMatchers.eq(ProblemDataProvider.class),
                                                               ArgumentMatchers.eq(FILE),
                                                               ArgumentMatchers.same(data)))
                       .thenThrow(failure);

                return Assertions.assertThrows(IllegalStateException.class, () -> providers.create(problem));
            }
        }
    }

    /**
     * The class of the provider of {@code 'test-file'}.
     */
    private abstract static class FileProvider implements ProblemDataProvider {
    }

    /**
     * The class of the provider of {@code 'test-special-file'}.
     */
    private abstract static class SpecialFileProvider implements ProblemDataProvider {
    }
}
