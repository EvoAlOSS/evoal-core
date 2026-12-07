package de.evoal.pipeline.impl.internal;

import de.evoal.languages.v202704.generator.Step;

import java.util.Collection;

public record NamedPipeline(String name, Collection<Step> steps) {
}
