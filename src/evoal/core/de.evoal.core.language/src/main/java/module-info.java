/**
 * Reading configurations through the command-line tool {@code evoal-lang}: starting the tool
 *   ({@code de.evoal.core.language.main.EvoalLang}) and reading the models of its export
 *   ({@code de.evoal.core.language.api.ExportedModels}, {@code de.evoal.core.language.api.ExportedSources}).
 */
module de.evoal.core.language {
    // annotations and logging
    requires static lombok;
    requires org.slf4j;

    // JSON: the index and the lines and texts of an export
    requires tools.jackson.databind;

    // EMF: the reader returns EMF resources and URIs, so its users read EMF as well
    requires transitive org.eclipse.emf.common;
    requires transitive org.eclipse.emf.ecore;
    requires org.eclipse.emf.ecore.xmi;

    // the metamodels of the languages, registered before an export is read
    requires de.evoal.languages.models;

    // the reader of the exports, e.g. for the imports of a file
    exports de.evoal.core.language.api;

    // the tool, started by a run and by the test helpers
    exports de.evoal.core.language.main to de.evoal.core.main, de.evoal.core.junit;
}
