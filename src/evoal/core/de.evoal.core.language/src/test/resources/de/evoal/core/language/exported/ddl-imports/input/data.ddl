import "definitions" from 'de.evoal.core.constraints';

module 'data' {
    data:
        @LowerBoundary { boundary := 0.0; inclusive := true; }
        quotient real data 'x';
}
