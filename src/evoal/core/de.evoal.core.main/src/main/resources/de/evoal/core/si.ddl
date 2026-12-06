import "definitions" from 'de.evoal.core.constraints';

/**
 * Units of the International System of Units (SI) as data types, after the SI Brochure (BIPM,
 *   9th edition 2019, doi 10.59161/AUEZ1291). Data of one of these types has the scale and the
 *   bounds of the type, e.g.
 *
 *     import "data" from 'de.evoal.core.si';
 *
 *     real data 'grind size' of type meter;
 *
 * The scale follows Stevens (1946, doi 10.1126/science.103.2684.677): a quantity with a
 *   natural zero, whose ratios are meaningful, is a quotient (ratio) type, a quantity whose zero
 *   is a convention is a cardinal (interval) type. A quantity that cannot be negative has the
 *   lower boundary 0, a signed quantity (a component of a force, a current against its
 *   reference direction) has none. Data may narrow the bounds of its type with its own
 *   @LowerBoundary and @UpperBoundary.
 */
module 'de.evoal.core.si' {
    types:
        /**
         * Time interval (duration), in seconds (s), an SI base unit. A point in time, e.g. a
         *   date, is not a duration: its zero is a convention, so it is a cardinal quantity and
         *   needs a type of its own.
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type second;

        /**
         * Length, in metres (m), an SI base unit. The name keeps the US spelling "meter".
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type meter;

        /**
         * Mass, in kilograms (kg), an SI base unit.
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type kilogram;

        /**
         * Electric current, in amperes (A), an SI base unit. A current flows through a surface
         *   with a reference direction and is negative against it, so the type has no lower
         *   boundary.
         */
        quotient type ampere;

        /**
         * Thermodynamic temperature, in kelvins (K), an SI base unit. Its zero is the absolute
         *   zero. For temperatures in degrees Celsius see celsius.
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type kelvin;

        /**
         * Amount of substance, in moles (mol), an SI base unit.
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type mole;

        /**
         * Luminous intensity, in candelas (cd), an SI base unit.
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type candela;

        /**
         * Frequency of a periodic phenomenon, in hertz (Hz = s⁻¹).
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type hertz;

        /**
         * Force, in newtons (N = kg·m/s²). A force acts in a direction, so a component of a
         *   force is negative against its axis and the type has no lower boundary. For the
         *   magnitude of a force, give the data a lower boundary of 0.
         */
        quotient type newton;

        /**
         * Pressure, in pascals (Pa = N/m² = kg/(m·s²)). The type is the absolute pressure, which
         *   cannot be negative. A gauge pressure (relative to the ambient pressure) or a
         *   mechanical stress can be negative and needs a type of its own.
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type pascal;

        /**
         * Speed, the magnitude of a velocity, in metres per second (m/s). A component of a
         *   velocity can be negative and needs a type of its own.
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type speed;

        /**
         * Area, in square metres (m²).
         */
        @LowerBoundary { 'boundary' := 0.0; 'inclusive' := true; }
        quotient type area;

        /**
         * Celsius temperature, in degrees Celsius (°C). It is the thermodynamic temperature
         *   minus 273.15 K, t = T − 273.15 K, so a degree Celsius is as large as a kelvin, but
         *   the zero is a convention: the type is cardinal, and its lower boundary is the
         *   absolute zero, −273.15 °C.
         */
        @LowerBoundary { 'boundary' := -273.15; 'inclusive' := true; }
        cardinal type celsius;
}
