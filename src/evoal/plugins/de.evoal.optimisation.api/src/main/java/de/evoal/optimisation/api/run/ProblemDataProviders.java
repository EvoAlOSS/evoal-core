package de.evoal.optimisation.api.run;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.RunScoped;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.model.ProblemDataProvider;

/**
 * Creates the {@link ProblemDataProvider} of the data of a problem ({@code given} in OL) at the
 *   start of a run. The provider of a type is the bean of type {@link ProblemDataProvider} that is
 *   named after the fully-qualified name of the DL type. The lookup walks the DL chain from the
 *   type of the data up to and including {@code 'problem-data'} (a DL type has at most one
 *   supertype), so {@code 'my-tsp' extends 'tsp-graph'} gets the provider of {@code 'tsp-graph'}.
 *   At most one type of the chain may have a provider, since components inject the concrete
 *   provider class and a provider of a subtype would make that ambiguous. A type without a
 *   provider is allowed: components then read the configuration themselves.
 * <p>
 * The provider is created in the run scope of the caller, so it is the instance that the
 *   components of the same run inject.
 */
@ApplicationScoped
@Slf4j
public class ProblemDataProviders {
    @Inject
    private BeanManager beanManager;

    /**
     * Creates the provider of the data of the problem in the current run and initialises it with
     *   the data.
     *
     * @param problem The problem of the run.
     * @return The initialised provider, or an empty optional if the problem gives no data or no
     *   type of the chain of its data has a provider.
     * @throws IllegalStateException if more than one type of the chain has a provider, if the
     *   provider is not {@link RunScoped}, or if it cannot be created or initialised, with the
     *   problem and the type of the data in the message.
     */
    public Optional<ProblemDataProvider> create(final @NonNull Problem problem) {
        final Configuration data = problem.getProblemData();
        if(data == null) {
            return Optional.empty();
        }

        final String problemName = problem.getName();
        final String type = DynamicEClassProvider.dlTypeOf(data);
        final List<Bean<?>> found = providersOf(data);
        if(found.isEmpty()) {
            log.info("The data of problem '{}' has the type '{}', and neither it nor a supertype up to '{}' "
                     + "has a problem data provider.",
                     problemName, type, ProblemDataProvider.CONFIGURING_TYPE);
            return Optional.empty();
        }

        requireOneProvider(found, problemName, type);
        final Bean<?> bean = found.getFirst();
        final String name = bean.getName();
        requireRunScoped(bean, problemName, type);

        log.info("Preparing the data of problem '{}' (type '{}') with the problem data provider '{}'.",
                 problemName, type, name);
        try {
            final ProblemDataProvider provider = BeanFactory.createComponent(ProblemDataProvider.class, name, data);

            return Optional.of(provider);
        } catch(final RuntimeException e) {
            final String reason = e.getMessage();
            throw new IllegalStateException("Cannot prepare the data of problem '" + problemName + "' of type '"
                                            + type + "': " + reason, e);
        }
    }

    /**
     * @return The type and the class of a provider bean, for an error message.
     */
    private static String describe(final Bean<?> provider) {
        final String type = provider.getName();
        final Class<?> providerClass = provider.getBeanClass();
        final String className = providerClass.getName();

        return "'" + type + "' (" + className + ")";
    }

    /**
     * @return The super class of the dynamic class that belongs to a DL type, or {@code null}.
     */
    private static EClass dlSuperTypeOf(final EClass eClass) {
        return eClass.getESuperTypes()
                     .stream()
                     .filter(superType -> DynamicEClassProvider.toClassDefinition(superType).isPresent())
                     .findFirst()
                     .orElse(null);
    }

    /**
     * @return The provider beans of the types of the chain of the data, the one of the type of
     *   the data first.
     */
    private List<Bean<?>> providersOf(final Configuration data) {
        final Set<Bean<?>> beans = beanManager.getBeans(ProblemDataProvider.class, Any.Literal.INSTANCE);
        final EClass dataClass = data.eClass();
        final List<String> chain = typeChainOf(dataClass);

        return chain.stream()
                    .flatMap(type -> beans.stream()
                                          .filter(bean -> type.equals(bean.getName())))
                    .toList();
    }

    /**
     * @throws IllegalStateException if more than one type of the chain has a provider, with the
     *   problem, the types and the provider classes in the message.
     */
    private static void requireOneProvider(final List<Bean<?>> providers, final String problem, final String type) {
        if(providers.size() == 1) {
            return;
        }

        final String found = providers.stream()
                                      .map(ProblemDataProviders::describe)
                                      .collect(Collectors.joining(" and "));

        throw new IllegalStateException("The data of problem '" + problem + "' has the type '" + type
                                        + "', whose type chain has more than one problem data provider: " + found
                                        + ". At most one type of the chain may have a provider.");
    }

    /**
     * @throws IllegalStateException if the provider is not run-scoped, with the provider, the
     *   problem and the type of its data in the message.
     */
    private static void requireRunScoped(final Bean<?> bean, final String problem, final String type) {
        final Class<? extends Annotation> scope = bean.getScope();
        if(RunScoped.class.equals(scope)) {
            return;
        }

        final String name = bean.getName();
        final String scopeName = scope.getSimpleName();
        throw new IllegalStateException("The problem data provider '" + name + "' for the data of problem '"
                                        + problem + "' of type '" + type + "' has the scope '" + scopeName
                                        + "', but has to be @RunScoped, so that every run prepares the data anew.");
    }

    /**
     * Returns the fully-qualified names of the DL type of the data and of its supertypes, from
     *   the type up to and including {@code 'problem-data'}. The DL supertype of a dynamic class
     *   is its super class that belongs to a DL type, the generated class that a DL type may be
     *   mapped to is skipped.
     *
     * @param eClass The dynamic class of the data.
     * @return The names, the type of the data first.
     */
    static List<String> typeChainOf(final EClass eClass) {
        final List<String> chain = new ArrayList<>();

        for(EClass current = eClass; current != null; current = dlSuperTypeOf(current)) {
            final String type = DynamicEClassProvider.dlTypeOf(current);
            chain.add(type);

            if(ProblemDataProvider.CONFIGURING_TYPE.equals(type)) {
                break;
            }
        }

        return chain;
    }
}
