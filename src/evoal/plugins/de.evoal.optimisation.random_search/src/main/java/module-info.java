module de.evoal.optimisation.random_search {
    // declare dependencies to EvoAl
    requires de.evoal.core.main;
    requires de.evoal.languages.models;
    requires de.evoal.optimisation.api;

    // declare dependencies to EMF
    requires org.eclipse.emf.ecore;

    // CDI related dependencies
    requires jakarta.cdi;
    requires jakarta.inject;

    // Opening packages to CDI
    opens de.evoal.optimisation.random_search;
    opens de.evoal.optimisation.random_search.main to weld.core.impl;
}
