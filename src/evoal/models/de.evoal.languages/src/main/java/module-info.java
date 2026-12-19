/**
 * The EMF models of EvoAl's languages and the evaluation of their expressions
 *   ({@code de.evoal.languages.interpreter}).
 */
module de.evoal.languages {
    // logging
    requires org.slf4j;

    // EMF: the classes of the models are EMF objects, so their users read EMF as well
    requires transitive org.eclipse.emf.common;
    requires transitive org.eclipse.emf.ecore;

    // the classes that are written by hand
    exports de.evoal.languages.interpreter;
    exports de.evoal.languages.interpreter.numeric;

    // the code that EMF generates from the metamodels
    exports de.evoal.languages.v202704.base;
    exports de.evoal.languages.v202704.base.definitions;
    exports de.evoal.languages.v202704.base.definitions.impl;
    exports de.evoal.languages.v202704.base.definitions.util;
    exports de.evoal.languages.v202704.base.expressions;
    exports de.evoal.languages.v202704.base.expressions.impl;
    exports de.evoal.languages.v202704.base.expressions.util;
    exports de.evoal.languages.v202704.base.impl;
    exports de.evoal.languages.v202704.base.types;
    exports de.evoal.languages.v202704.base.types.impl;
    exports de.evoal.languages.v202704.base.types.util;
    exports de.evoal.languages.v202704.base.util;
    exports de.evoal.languages.v202704.ddl;
    exports de.evoal.languages.v202704.ddl.impl;
    exports de.evoal.languages.v202704.ddl.util;
    exports de.evoal.languages.v202704.dl;
    exports de.evoal.languages.v202704.dl.impl;
    exports de.evoal.languages.v202704.dl.util;
    exports de.evoal.languages.v202704.execution;
    exports de.evoal.languages.v202704.execution.impl;
    exports de.evoal.languages.v202704.execution.util;
    exports de.evoal.languages.v202704.generator;
    exports de.evoal.languages.v202704.generator.impl;
    exports de.evoal.languages.v202704.generator.util;
    exports de.evoal.languages.v202704.mll;
    exports de.evoal.languages.v202704.mll.impl;
    exports de.evoal.languages.v202704.mll.util;
    exports de.evoal.languages.v202704.ol;
    exports de.evoal.languages.v202704.ol.impl;
    exports de.evoal.languages.v202704.ol.util;
}
