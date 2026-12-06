/**
 * Helpers for the unit tests of EvoAl and its plugins: loading and parsing DSL files
 *   ({@code de.evoal.core.junit.dsl.LanguageHelper}) and copying test resources
 *   ({@code de.evoal.core.junit.resources.ResourceUtils}). Plugins use the module in test scope.
 */
module de.evoal.core.junit {
    // annotations and logging
    requires static lombok;
    requires org.slf4j;

    // EMF and Xtext: the helper returns EMF objects, so its users read EMF as well
    requires com.google.guice;
    requires org.eclipse.emf.common;
    requires transitive org.eclipse.emf.ecore;
    requires org.eclipse.xtext;

    // the metamodels of the languages, registered before parsing (the generator and MLL
    // metamodels are part of de.evoal.languages.models)
    requires de.evoal.languages.model.ddl;
    requires de.evoal.languages.model.dl;
    requires de.evoal.languages.model.ol;
    requires de.evoal.languages.models;

    // the Xtext set-ups of the languages
    requires de.evoal.languages.model.ddl.dsl;
    requires de.evoal.languages.model.dl.dsl;
    requires de.evoal.languages.model.generator.dsl;
    requires de.evoal.languages.model.mll.dsl;
    requires de.evoal.languages.model.ol.dsl;

    exports de.evoal.core.junit.dsl;
    exports de.evoal.core.junit.resources;
}
