import "data" from 'de.evoal.optimisation.test.imported.data';

/**
 * A DDL module that only names the data of another module.
 */
module 'de.evoal.optimisation.test.constants.names' {
    const data 'imported-column' := data 'z';
}
