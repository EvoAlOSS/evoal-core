package de.evoal.core.api.validation.components;

import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

import de.evoal.core.api.validation.model.MetaValidator;

/**
 * Component for validating the meta model.
 */
@ApplicationScoped
@Slf4j
public class MetaValidationComponent extends ValidationComponent <MetaValidator> {
    @PostConstruct
    public void init() {
        log.info("Collecting validators for meta validation.");
        loadValidators(MetaValidator.class);
    }

    public void validate(final ResourceSet rs) {
        final List<Resource> resources = rs.getResources();
        validate(resources);
    }

    /**
     * Runs every validator on every resource, in the order of the resources.
     */
    public void validate(final List<Resource> resources) {
        resources.forEach(r -> validators.forEach(v -> v.validate(r)));
    }
}
