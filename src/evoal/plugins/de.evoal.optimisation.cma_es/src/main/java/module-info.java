module de.evoal.optimisation.cma_es {
    // declare dependencies to EvoAl
    requires de.evoal.core.main;
    requires de.evoal.models;
    requires de.evoal.optimisation.api;

    // CDI related dependencies
    requires jakarta.inject;
    requires jakarta.cdi;

    // logging
    requires org.slf4j;
    requires static lombok;

    // EMF, the runtime models of the configuration and the candidates
    requires org.eclipse.emf.common;
    requires org.eclipse.emf.ecore;

    // the DL file of the module
    opens de.evoal.optimisation.cma_es;

    // Opening packages to CDI
    opens de.evoal.optimisation.cma_es.main to weld.core.impl;
    opens de.evoal.optimisation.cma_es.main.restart to weld.core.impl;
    opens de.evoal.optimisation.cma_es.main.termination to weld.core.impl;
}
