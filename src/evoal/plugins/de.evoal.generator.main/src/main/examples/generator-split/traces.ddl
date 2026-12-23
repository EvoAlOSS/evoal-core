/**
 * The events of the traces of a process: every trace is a case of the process, e.g. an order, and has several
 *   events. The outcome tells whether the case ended in time.
 */
module traces {
    types:
        /**
         * How a case ended.
         */
        nominal enum 'outcome' ( 'on-time', 'late' );

    data:
        /**
         * The case that the event belongs to. The events of a case have to stay in one file.
         */
        nominal integer data 'trace';

        /**
         * The position of the event in its case.
         */
        ordinal integer data 'event';

        /**
         * The time that the event took, in hours.
         */
        quotient real data 'duration';

        /**
         * How the case ended, the same for all its events.
         */
        data 'outcome' of enum 'outcome';
}
