module de.evoal.surrogate.smile {
    requires static lombok;

    requires org.slf4j;

    requires jakarta.inject;
    requires jakarta.cdi;

    requires smile.core;
    requires smile.base;
    requires commons.math3;

    requires de.evoal.core.main;
    requires de.evoal.surrogate.api;
    // the ONNX classes of surrogate.api, for the ONNX writers
    requires com.google.protobuf;
    requires org.eclipse.emf.ecore;
    requires de.evoal.languages.models;

    // export API for down-stream plugins
    exports de.evoal.surrogate.smile.api;

    // the DL file ml.dl: LiteratureIndex of core.main finds it as a resource, which needs an opened package
    opens de.evoal.surrogate.smile;

    opens de.evoal.surrogate.smile.boosting to weld.core.impl;
    opens de.evoal.surrogate.smile.gaussian to weld.core.impl;
    opens de.evoal.surrogate.smile.svr to weld.core.impl;
}
