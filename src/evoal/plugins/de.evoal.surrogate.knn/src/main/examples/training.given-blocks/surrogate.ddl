module surrogate {
    data:
        /**
         * The batch in which a row was measured, 1 to 4.
         */
        nominal integer data 'batch';

        /**
         * Input of the surrogate, between 1 and 8.5.
         */
        quotient real data 'x:0';

        /**
         * Output of the surrogate: y = x (12 - x).
         */
        quotient real data 'y:0';
}
