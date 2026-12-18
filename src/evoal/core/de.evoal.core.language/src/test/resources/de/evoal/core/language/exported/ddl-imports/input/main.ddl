import "definitions" from 'de.evoal.core.constraints';
import "data" from 'data';

module main {
    data:
        @UpperBoundary { boundary := 2 * 0.5; inclusive := false; }
        quotient real data 'y';
}
