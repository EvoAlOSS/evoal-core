import "definitions" from 'terms';

module search {
    data:
        /**
         * A logical term.
         */
        data 'term' of instance term;

        /**
         * The number of objects of the term.
         */
        quotient integer data 'size';
}
