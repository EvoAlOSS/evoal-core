import "definitions" from 'de.evoal.core.constraints';
import "definitions" from 'de.evoal.core.ecore';

/**
 * A model of a metamodel that refers to a signal, and the signal.
 */
module 'de.evoal.pipeline.test.ecore-reference-data' {
    data:
        /**
         * The model of a candidate.
         */
        @EcoreType { files := [ "ecore-references.ecore" ]; root := "ecore-references.ecore#//Comparison"; }
        data 'g' of instance 'ecore-model';

        /**
         * The signal.
         */
        @LowerBoundary { boundary := 0.0; }
        @UpperBoundary { boundary := 30.0; }
        quotient real data 'speed';
}
