import "definitions" from 'formulas';

module search {
    data:
        /**
         * A formula of temporal logic.
         */
        data 'formula' of instance formula;

        /**
         * The number of objects of the formula.
         */
        quotient integer data 'size';
}
