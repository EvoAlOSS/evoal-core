import "definitions" from 'de.evoal.core.constraints';

/**
 * Search space of the regression ea-tchebycheff: ZDT2 with 5 variables in [0, 1].
 */
module search {
	data:
		/**
		 * Variable x_1 of ZDT2.
		 */
		@LowerBoundary { boundary := 0.0; inclusive := true; }
		@UpperBoundary { boundary := 1.0; inclusive := true; }
		quotient real data 'x:0';

		/**
		 * Variable x_2 of ZDT2.
		 */
		@LowerBoundary { boundary := 0.0; inclusive := true; }
		@UpperBoundary { boundary := 1.0; inclusive := true; }
		quotient real data 'x:1';

		/**
		 * Variable x_3 of ZDT2.
		 */
		@LowerBoundary { boundary := 0.0; inclusive := true; }
		@UpperBoundary { boundary := 1.0; inclusive := true; }
		quotient real data 'x:2';

		/**
		 * Variable x_4 of ZDT2.
		 */
		@LowerBoundary { boundary := 0.0; inclusive := true; }
		@UpperBoundary { boundary := 1.0; inclusive := true; }
		quotient real data 'x:3';

		/**
		 * Variable x_5 of ZDT2.
		 */
		@LowerBoundary { boundary := 0.0; inclusive := true; }
		@UpperBoundary { boundary := 1.0; inclusive := true; }
		quotient real data 'x:4';

		/**
		 * First objective of ZDT2, f_1 = x_1, minimised.
		 */
		quotient real data 'f:1';

		/**
		 * Second objective of ZDT2, f_2 = g * (1 - (f_1 / g)^2), minimised.
		 */
		quotient real data 'f:2';
}
