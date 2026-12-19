/**
 * The EMF models of EvoAl's runtime, e.g. of the optimisation and its memory, and the annotations and exceptions
 *   that the components of EvoAl share ({@code de.evoal.models.core}).
 */
module de.evoal.models {
    // EMF: the classes of the models are EMF objects, so their users read EMF as well
    requires transitive org.eclipse.emf.common;
    requires transitive org.eclipse.emf.ecore;

    // the models of the languages, which the models of the runtime refer to
    requires transitive de.evoal.languages;

    // the classes that are written by hand
    exports de.evoal.models.core.cdi;
    exports de.evoal.models.core.ecore;
    exports de.evoal.models.core.exceptions;
    exports de.evoal.models.core.utils;

    // the code that EMF generates from the metamodels
    exports de.evoal.models.v202704.core;
    exports de.evoal.models.v202704.core.impl;
    exports de.evoal.models.v202704.core.util;
    exports de.evoal.models.v202704.dynamic;
    exports de.evoal.models.v202704.dynamic.impl;
    exports de.evoal.models.v202704.dynamic.util;
    exports de.evoal.models.v202704.optimisation;
    exports de.evoal.models.v202704.optimisation.execution;
    exports de.evoal.models.v202704.optimisation.execution.impl;
    exports de.evoal.models.v202704.optimisation.execution.util;
    exports de.evoal.models.v202704.optimisation.impl;
    exports de.evoal.models.v202704.optimisation.memory;
    exports de.evoal.models.v202704.optimisation.memory.impl;
    exports de.evoal.models.v202704.optimisation.memory.util;
    exports de.evoal.models.v202704.optimisation.model;
    exports de.evoal.models.v202704.optimisation.model.impl;
    exports de.evoal.models.v202704.optimisation.model.util;
    exports de.evoal.models.v202704.optimisation.util;
    exports de.evoal.models.v202704.pipeline;
    exports de.evoal.models.v202704.pipeline.impl;
    exports de.evoal.models.v202704.pipeline.util;
}
