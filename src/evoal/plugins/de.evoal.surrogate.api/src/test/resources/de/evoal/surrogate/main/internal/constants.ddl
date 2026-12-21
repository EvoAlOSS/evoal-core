import "definitions" from 'de.evoal.surrogate.pipeline';

import "data" from 'de.evoal.surrogate.main.internal.data';

module 'de.evoal.surrogate.main.internal.constants' {
    const data 'imported-groups' := data 'z:0';
    const instance 'block-definition' 'imported-blocks' := 'given-blocks' { feature := 'imported-groups'; };
    const instance 'resampling-scheme' 'imported-scheme' := 'block-cross-validation' { blocks := 'imported-blocks'; };
}
