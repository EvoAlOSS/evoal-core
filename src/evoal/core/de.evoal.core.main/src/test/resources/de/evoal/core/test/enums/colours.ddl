/**
 * An enum that the tests of enum data import, and data of it.
 */
module 'de.evoal.core.test.enums.colours' {
    types:
        /**
         * A colour.
         */
        nominal enum 'colour' ( red, green, blue );

    data:
        /**
         * The colour of the tests.
         */
        data 'c' of enum 'colour';
}
