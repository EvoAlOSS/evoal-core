module de.evoal.optimisation.api {
    requires jakarta.cdi;
    requires jakarta.inject;
    requires jakarta.annotation;

    requires static lombok;

    requires org.slf4j;

    requires org.apache.commons.csv;

    requires tools.jackson.databind;

    requires org.eclipse.emf.common;
    requires org.eclipse.emf.ecore;
    requires org.eclipse.emf.ecore.xmi;
    requires org.eclipse.xtext;

    requires de.evoal.languages.model.base;
    requires de.evoal.languages.model.ddl;
    requires de.evoal.languages.model.ddl.dsl;
    requires de.evoal.languages.model.dl;
    requires de.evoal.languages.model.dl.dsl;
    requires de.evoal.languages.model.ol;
    requires de.evoal.languages.model.ol.dsl;
    requires de.evoal.languages.model.interpreter;
    requires com.google.guice;
    requires commons.math3;
    requires de.evoal.core.main;
    requires de.evoal.languages.models;

    opens de.evoal.optimisation; // export dl files.

    exports de.evoal.optimisation.api.board;
    exports de.evoal.optimisation.api.builder;
    exports de.evoal.optimisation.api.cdi;
    exports de.evoal.optimisation.api.checks;
    exports de.evoal.optimisation.api.constraints;
    exports de.evoal.optimisation.api.correlations;
    exports de.evoal.optimisation.api.evaluation;
    exports de.evoal.optimisation.api.events;
    exports de.evoal.optimisation.api.execution;
    exports de.evoal.optimisation.api.fitness;
    exports de.evoal.optimisation.api.model;
    exports de.evoal.optimisation.api.models;
    exports de.evoal.optimisation.api.statistics.io;
    exports de.evoal.optimisation.api.statistics.writer;
    exports de.evoal.optimisation.api.producer;
    exports de.evoal.optimisation.api.run;
    exports de.evoal.optimisation.api.steps;

    // data generation checks the DDL constraints with the ConstraintCompiler
    exports de.evoal.optimisation.main.constraints;
    exports de.evoal.optimisation.main.fitness;
    // the surrogate parameters name the search applications in their @Commandline
    exports de.evoal.optimisation.main.search to de.evoal.surrogate.api;

    opens de.evoal.optimisation.api.board to weld.core.impl;
    opens de.evoal.optimisation.api.cdi to weld.core.impl;
    opens de.evoal.optimisation.api.checks to weld.core.impl;
    opens de.evoal.optimisation.api.constraints to weld.core.impl;
    opens de.evoal.optimisation.api.correlations to weld.core.impl;
    opens de.evoal.optimisation.api.evaluation to weld.core.impl;
    opens de.evoal.optimisation.api.events to weld.core.impl;
    opens de.evoal.optimisation.api.execution to weld.core.impl;
    opens de.evoal.optimisation.api.fitness to weld.core.impl;
    opens de.evoal.optimisation.api.model to weld.core.impl;
    opens de.evoal.optimisation.api.models to weld.core.impl;
    opens de.evoal.optimisation.api.statistics.io to weld.core.impl;
    opens de.evoal.optimisation.api.statistics.writer to weld.core.impl;
    opens de.evoal.optimisation.api.producer to weld.core.impl;
    opens de.evoal.optimisation.api.run to weld.core.impl;
    opens de.evoal.optimisation.api.steps to weld.core.impl;

    opens de.evoal.optimisation.main.checks to weld.core.impl;
    opens de.evoal.optimisation.main.comparator to weld.core.impl;
    opens de.evoal.optimisation.main.constraints to weld.core.impl;
    opens de.evoal.optimisation.main.evaluation to weld.core.impl;
    opens de.evoal.optimisation.main.fitness to weld.core.impl;
    opens de.evoal.optimisation.main.initial to weld.core.impl;
    opens de.evoal.optimisation.main.producer to weld.core.impl;
    opens de.evoal.optimisation.main.search to weld.core.impl;
    opens de.evoal.optimisation.main.statistics to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.constraints to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.correlations to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.individuals to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.memory to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.metrics to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.models to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.io.csv to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.nop to weld.core.impl;
    opens de.evoal.optimisation.main.stopping to weld.core.impl;
    opens de.evoal.optimisation.main.statistics.stopping to weld.core.impl;
}
