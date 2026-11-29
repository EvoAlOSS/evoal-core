import "definitions" from 'de.evoal.core.constraints';

module surrogate {
	data:
		/**
		 * The first variable of ZDT1, the only input of the model of f:1.
		 */
		@LowerBoundary{ boundary := 0.0; 'inclusive' := true; }
		@UpperBoundary{ boundary := 1.0; 'inclusive' := true; }
		quotient real data 'x:0';

		/**
		 * The second variable of ZDT1.
		 */
		@LowerBoundary{ boundary := 0.0; 'inclusive' := true; }
		@UpperBoundary{ boundary := 1.0; 'inclusive' := true; }
		quotient real data 'x:1';

		/**
		 * The first objective of ZDT1, f:1 = x:0.
		 */
		quotient real data 'f:1';

		/**
		 * The second objective of ZDT1.
		 */
		quotient real data 'f:2';
}
