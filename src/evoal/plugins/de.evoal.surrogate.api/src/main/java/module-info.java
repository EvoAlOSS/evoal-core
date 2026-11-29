module de.evoal.surrogate.api {
    requires jakarta.inject;
    requires jakarta.cdi;
    requires com.google.guice;

    requires static lombok;

    requires org.slf4j;

    requires org.eclipse.emf.ecore;
    requires org.eclipse.emf.common;
    requires org.eclipse.xtext;

    requires tools.jackson.databind;


    requires de.evoal.languages.model.ddl;
    requires de.evoal.languages.model.dl;
    requires de.evoal.languages.model.base;
    requires de.evoal.languages.model.ddl.dsl;
    requires de.evoal.languages.model.dl.dsl;
    requires de.evoal.languages.model.base.dsl;
    requires de.evoal.languages.model.mll.dsl;
    requires de.evoal.languages.model.utils;
    requires de.evoal.languages.model.interpreter;

    requires de.evoal.core.main;
    requires de.evoal.optimisation.api;
    requires de.evoal.generator.main;
    requires smile.base;
    requires de.evoal.languages.models;
    requires commons.math3;
    requires com.microsoft.onnxruntime;
    requires com.google.protobuf;
    requires org.checkerframework.checker.qual;
//    requires org.bytedeco.javacpp;

    // export resources
    exports de.evoal.surrogate.api;
    exports de.evoal.surrogate.api.cdi;
    exports de.evoal.surrogate.api.function;
    exports de.evoal.surrogate.api.io;
    exports de.evoal.surrogate.api.io.pson;
    exports de.evoal.surrogate.api.training;

    opens de.evoal.surrogate;

    // open packages for CDI
    opens de.evoal.surrogate.api to weld.core.impl;
    opens de.evoal.surrogate.api.cdi to weld.core.impl;
    opens de.evoal.surrogate.api.function to weld.core.impl;
    opens de.evoal.surrogate.api.io to weld.core.impl;
    opens de.evoal.surrogate.api.io.pson to weld.core.impl, com.fasterxml.jackson.databind;
//    opens de.evoal.surrogate.api.ea.constraints.strategies.malus to weld.core.impl;
    opens de.evoal.surrogate.api.training to weld.core.impl;

    opens de.evoal.surrogate.main to weld.core.impl;
    opens de.evoal.surrogate.main.cdi to weld.core.impl;
    opens de.evoal.surrogate.main.internal to weld.core.impl;
    opens de.evoal.surrogate.main.literature to weld.core.impl;
    opens de.evoal.surrogate.main.multi to weld.core.impl;
    opens de.evoal.surrogate.main.jackson to weld.core.impl, com.fasterxml.jackson.databind;
    opens de.evoal.surrogate.main.gof to weld.core.impl;
    opens de.evoal.surrogate.main.gof.rmse to weld.core.impl;
    opens de.evoal.surrogate.main.gof.rsquare to weld.core.impl;
    opens de.evoal.surrogate.main.gof.interval to weld.core.impl;
    opens de.evoal.surrogate.main.optimisation to weld.core.impl;
    opens de.evoal.surrogate.main.resampling to weld.core.impl;
//    opens de.evoal.surrogate.main.optimisation.constraints.strategies.malus to weld.core.impl;
//    opens de.evoal.surrogate.main.optimisation.fitness to weld.core.impl;
    opens de.evoal.surrogate.main.pipeline to weld.core.impl;
//    opens de.evoal.surrogate.main.statistics.constraint to weld.core.impl;
//    opens de.evoal.surrogate.main.statistics.correlated to weld.core.impl;
//    opens de.evoal.surrogate.main.statistics.ranged to weld.core.impl;
//    opens de.evoal.surrogate.main.statistics.surrogate to weld.core.impl;
    opens de.evoal.surrogate.main.training to weld.core.impl;
    exports de.evoal.surrogate.api.io.onnx;
    opens de.evoal.surrogate.api.io.onnx to weld.core.impl;

    // the classes of the ONNX schema, generated from src/main/proto, for the ONNX writers
    exports de.evoal.surrogate.protobuf;
}
