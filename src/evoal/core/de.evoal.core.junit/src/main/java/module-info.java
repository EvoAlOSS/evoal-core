/**
 * Helpers for the unit tests of EvoAl and its plugins: loading and parsing DSL files through
 *   {@code evoal-lang} ({@code de.evoal.core.junit.dsl.LanguageHelper}) and copying test resources
 *   ({@code de.evoal.core.junit.resources.ResourceUtils}). Plugins use the module in test scope.
 */
module de.evoal.core.junit {
    // annotations and logging
    requires static lombok;
    requires org.slf4j;

    // EMF: the helper returns EMF objects, so its users read EMF as well
    requires org.eclipse.emf.common;
    requires transitive org.eclipse.emf.ecore;

    // the metamodels of the languages, whose objects the helper returns
    requires de.evoal.languages.models;

    // evoal-lang and the reader of its exports
    requires de.evoal.core.language;

    exports de.evoal.core.junit.dsl;
    exports de.evoal.core.junit.resources;
}
