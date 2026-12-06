module de.evoal.core.main {
    // CDI: Weld with DeltaSpike
    requires jakarta.cdi;
    requires jakarta.inject;
    requires weld.se.core;
    requires deltaspike.cdictrl.api;
    requires deltaspike.cdictrl.weld;
    requires deltaspike.core.api;
    // Weld's relaxed construction creates proxies of beans without a non-private constructor
    // via sun.misc.Unsafe. Weld is an automatic module, so it cannot require the module itself.
    requires jdk.unsupported;

    // logging
    requires ch.qos.logback.classic;
    requires jul.to.slf4j;
    requires org.fusesource.jansi;
    requires org.slf4j;

    requires static lombok;

    // libraries: CSV and JSON data, credits, mathematics
    requires commons.math3;
    requires net.jafama;
    requires org.apache.commons.csv;
    requires tools.jackson.databind;

    // EMF and Xtext
    requires com.google.guice;
    requires org.eclipse.emf.common;
    requires org.eclipse.emf.ecore;
    requires org.eclipse.emf.ecore.xmi;
    requires org.eclipse.xtext;

    // the EvoAl languages
    requires de.evoal.languages.model.base;
    requires de.evoal.languages.model.base.dsl;
    requires de.evoal.languages.model.ddl;
    requires de.evoal.languages.model.ddl.dsl;
    requires de.evoal.languages.model.dl;
    requires de.evoal.languages.model.dl.dsl;
    requires de.evoal.languages.model.interpreter;
    requires de.evoal.languages.model.ol;
    requires de.evoal.languages.model.ol.dsl;
    requires de.evoal.languages.model.utils;
    requires de.evoal.languages.models;

    // the DL and DDL files of the core (base.dl, constraints.dl, ecore.dl, math.dl, si.ddl)
    opens de.evoal.core;

    // the API of the plugins
    exports de.evoal.core.api.board;
    exports de.evoal.core.api.cdi;
    exports de.evoal.core.api.dynamic;
    exports de.evoal.core.api.ecore;
    exports de.evoal.core.api.ecore.info;
    exports de.evoal.core.api.ecore.io;
    exports de.evoal.core.api.ecore.misc;
    exports de.evoal.core.api.ecore.models;
    exports de.evoal.core.api.ecore.stream;
    exports de.evoal.core.api.interpreter;
    exports de.evoal.core.api.languages;
    exports de.evoal.core.api.languages.base;
    exports de.evoal.core.api.languages.paths;
    exports de.evoal.core.api.literature;
    exports de.evoal.core.api.math;
    exports de.evoal.core.api.provenance;
    exports de.evoal.core.api.random;
    exports de.evoal.core.api.reproducibility;
    exports de.evoal.core.api.utils;
    exports de.evoal.core.api.validation.components;
    exports de.evoal.core.api.validation.constraints;
    exports de.evoal.core.api.validation.context;
    exports de.evoal.core.api.validation.model;

    // the validators, which the tests of the plugins run on their configurations
    exports de.evoal.core.main.validation;
    exports de.evoal.core.main.validation.constraints;

    // the packages with beans
    opens de.evoal.core.api.board to weld.core.impl;
    opens de.evoal.core.api.cdi to weld.core.impl;
    opens de.evoal.core.api.dynamic to weld.core.impl;
    opens de.evoal.core.api.ecore to weld.core.impl;
    opens de.evoal.core.api.ecore.info to weld.core.impl;
    opens de.evoal.core.api.ecore.io to weld.core.impl;
    opens de.evoal.core.api.ecore.models to weld.core.impl;
    opens de.evoal.core.api.ecore.stream to weld.core.impl;
    opens de.evoal.core.api.languages to weld.core.impl;
    opens de.evoal.core.api.random to weld.core.impl;
    opens de.evoal.core.api.reproducibility to weld.core.impl;
    opens de.evoal.core.api.utils to weld.core.impl;
    opens de.evoal.core.api.validation.components to weld.core.impl;
    opens de.evoal.core.api.validation.constraints to weld.core.impl;
    opens de.evoal.core.api.validation.context to weld.core.impl;
    opens de.evoal.core.api.validation.model to weld.core.impl;
    opens de.evoal.core.main to weld.core.impl;
    opens de.evoal.core.main.cdi to weld.core.impl;
    opens de.evoal.core.main.ecore to weld.core.impl;
    opens de.evoal.core.main.language to weld.core.impl;
    opens de.evoal.core.main.validation to weld.core.impl;
    opens de.evoal.core.main.validation.constraints to weld.core.impl;

    // Jackson creates the records of credits.json
    opens de.evoal.core.main.credits to tools.jackson.databind;
}
