module de.evoal.surrogate.adaption {
    // EvoAl
    requires de.evoal.core.main;
    requires de.evoal.models;
    requires de.evoal.optimisation.api;
    requires de.evoal.surrogate.api;
    requires de.evoal.surrogate.smile;

    // EMF
    requires org.eclipse.emf.ecore;

    // CDI
    requires jakarta.cdi;
    requires jakarta.inject;

    // numerics
    requires commons.math3;
    requires smile.base;

    // export API for down-stream plugins
    exports de.evoal.surrogate.adaption.api;

    // AdaptionStep has an injected field
    opens de.evoal.surrogate.adaption.api to weld.core.impl;

    // the CDI beans and the DL files of both adaptions and the DL file of their base type: LiteratureIndex of
    // core.main finds the DL files as resources, which needs packages that are open to all modules, Weld included
    opens de.evoal.surrogate.adaption;
    opens de.evoal.surrogate.adaption.density;
    opens de.evoal.surrogate.adaption.interval;
}
