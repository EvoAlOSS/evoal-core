/**
 * The measurements of a process: the yield of a reaction at a temperature and a pressure.
 */
module measurements {
    data:
        /**
         * The temperature of the reaction, in degrees Celsius.
         */
        cardinal real data 'temperature';

        /**
         * The pressure of the reaction, in bar.
         */
        quotient real data 'pressure';

        /**
         * The yield of the reaction, in percent.
         */
        quotient real data 'yield';
}
