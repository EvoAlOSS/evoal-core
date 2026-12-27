module de.evoal.optimisation.pso {
    requires jakarta.cdi;
    requires jakarta.inject;

    requires static lombok;

    requires org.slf4j;

    requires org.eclipse.emf.ecore;
    requires org.eclipse.emf.common;


    requires de.evoal.core.main;
    requires de.evoal.optimisation.api;
    requires de.evoal.models;

    exports de.evoal.optimisation.pso.api.optimiser;
    exports de.evoal.optimisation.pso.api.swarm;

    opens de.evoal.optimisation.pso;
    opens de.evoal.optimisation.pso.main.impl to weld.core.impl;
    opens de.evoal.optimisation.pso.main.mover to weld.core.impl;
    opens de.evoal.optimisation.pso.main.producer to weld.core.impl;
    opens de.evoal.optimisation.pso.main.topology to weld.core.impl;
}
