module de.evoal.optimisation.local_search {
    // declare dependencies to EvoAl
    requires de.evoal.core.main;
    requires de.evoal.languages.models;
    requires de.evoal.languages.utils;
    requires de.evoal.optimisation.api;

    // declare dependencies to EMF
    requires org.eclipse.emf.ecore;

    // CDI related dependencies
    requires jakarta.cdi;
    requires jakarta.inject;

    // logging
    requires org.slf4j;
    requires static lombok;

    exports de.evoal.optimisation.local_search.api.accepting;
    exports de.evoal.optimisation.local_search.api.cooling;
    exports de.evoal.optimisation.local_search.api.neighbour;
    exports de.evoal.optimisation.local_search.api.probability;

    // Opening packages to CDI
    opens de.evoal.optimisation.local_search;
    opens de.evoal.optimisation.local_search.main to weld.core.impl;
    opens de.evoal.optimisation.local_search.main.accepting to weld.core.impl;
    opens de.evoal.optimisation.local_search.main.cooling to weld.core.impl;
    opens de.evoal.optimisation.local_search.main.neighbour to weld.core.impl;
    opens de.evoal.optimisation.local_search.main.probability to weld.core.impl;
}
