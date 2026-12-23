module de.evoal.surrogate.smile {
    // EvoAl
    requires de.evoal.core.main;
    requires de.evoal.models;
    requires de.evoal.surrogate.api;

    // EMF
    requires org.eclipse.emf.ecore;

    // CDI
    requires jakarta.cdi;
    requires jakarta.inject;

    // Smile
    requires smile.base;
    requires smile.core;

    // the ONNX classes of surrogate.api, for the ONNX writers
    requires com.google.protobuf;

    // logging and Lombok
    requires org.slf4j;
    requires static lombok;

    // export API for down-stream plugins
    exports de.evoal.surrogate.smile.api;

    // the DL file ml.dl: LiteratureIndex of core.main finds it as a resource, which needs an opened package
    opens de.evoal.surrogate.smile;

    // packages with CDI beans
    opens de.evoal.surrogate.smile.boosting to weld.core.impl;
    opens de.evoal.surrogate.smile.gaussian to weld.core.impl;
    opens de.evoal.surrogate.smile.svr to weld.core.impl;
}
