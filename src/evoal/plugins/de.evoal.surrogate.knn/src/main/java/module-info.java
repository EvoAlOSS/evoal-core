module de.evoal.surrogate.knn {
    // EvoAl
    requires de.evoal.core.main;
    requires de.evoal.models;
    requires de.evoal.surrogate.api;

    // EMF
    requires org.eclipse.emf.ecore;

    // CDI
    requires jakarta.cdi;
    requires jakarta.inject;

    // logging and Lombok
    requires org.slf4j;
    requires static lombok;

    // the folder of the DL file and the CDI beans, for all modules
    opens de.evoal.surrogate.knn;
}
