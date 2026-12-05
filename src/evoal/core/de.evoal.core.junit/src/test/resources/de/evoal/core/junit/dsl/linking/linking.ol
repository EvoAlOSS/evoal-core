import "data" from 'de.evoal.core.junit.dsl.valid.data';

module 'de.evoal.core.junit.dsl.linking.linking' {
    specify 'unknown' 'test' {
        search for data 'x'

        map with 'unknown' {}

        and minimise data 'y'
    }
}
