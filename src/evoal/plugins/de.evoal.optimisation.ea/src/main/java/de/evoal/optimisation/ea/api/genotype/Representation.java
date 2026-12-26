package de.evoal.optimisation.ea.api.genotype;

/**
 * The representation of the genes of a chromosome, which the log line of the genotype names
 *   ({@link Chromosome#toString()}). It is no DL enumeration: the chromosome types of the DL
 *   give the representation.
 */
public enum Representation {
    /**
     * One real gene per real feature ({@link RealGenes}).
     */
    DOUBLE("double"),

    /**
     * One integer gene per integer feature ({@link IntegerGenes}).
     */
    INTEGER("integer"),

    /**
     * The position of the literal per enum feature ({@link IntegerGenes}).
     */
    CATEGORICAL("categorical"),

    /**
     * Bits in standard binary code ({@link BitGenes}).
     */
    BIT("bit"),

    /**
     * Bits, with real and integer features in Gray code ({@link BitGenes}).
     */
    GRAY("gray"),

    /**
     * One model per structured feature ({@link ModelGenes}).
     */
    MODEL("model");

    /**
     * The name of the representation in the log.
     */
    private final String literal;

    Representation(final String literal) {
        this.literal = literal;
    }

    @Override
    public String toString() {
        return literal;
    }
}
