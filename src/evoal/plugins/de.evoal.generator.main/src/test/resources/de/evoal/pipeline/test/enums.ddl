module 'de.evoal.pipeline.test.enums' {
    types:
        nominal enum 'colour' ( red, green, blue );
        ordinal enum 'size' ( small, medium, large );
    data:
        data 'c' of enum 'colour';
        data 'd' of enum 'colour';
        data 's' of enum 'size';
        nominal integer data 'n';
        quotient real data 'x';
}
