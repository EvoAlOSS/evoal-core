module de.evoal.surrogate.simple {
    // EvoAl
    requires de.evoal.core.main;
    requires de.evoal.models;
    requires de.evoal.surrogate.api;

    // EMF
    requires org.eclipse.emf.ecore;

    // CDI
    requires jakarta.cdi;
    requires jakarta.inject;

    // calculations
    requires commons.math3;

    // logging and Lombok
    requires org.slf4j;
    requires static lombok;

    // the folder of the DL file, for all modules
    opens de.evoal.surrogate.simple;

    // packages with CDI beans
    opens de.evoal.surrogate.simple.identity to weld.core.impl;
    opens de.evoal.surrogate.simple.linear to weld.core.impl;
    opens de.evoal.surrogate.simple.polynomial to weld.core.impl;
}
