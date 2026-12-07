package de.evoal.core.api.ecore.info;

import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EModelElement;

/**
 * The sources of EvoAl's annotations in Ecore metamodels, e.g.
 *   {@code https://evoal.de/v202704/models/core/scale}. A source contains the version of EvoAl that
 *   it was introduced or changed with. An annotation whose source has an earlier version is read
 *   like one of the current version, so metamodels do not change with every version.
 */
public final class AnnotationSources {
    /**
     * The start of every source of EvoAl.
     */
    private static final String EVOAL = "https://evoal.de/";

    /**
     * A source: the version as year and month, then the name.
     */
    private static final Pattern SOURCE = Pattern.compile(Pattern.quote(EVOAL) + "v(?<version>\\d{6})/(?<name>.+)");

    private AnnotationSources() {
    }

    /**
     * Finds the annotation with the given source. Without one, it finds the annotation with the
     *   latest earlier version of the source.
     *
     * @param element The element of a metamodel.
     * @param source The source with the current version.
     * @return The annotation, if the element has one.
     */
    public static Optional<EAnnotation> annotationOf(final @NonNull EModelElement element,
                                                     final @NonNull String source) {
        final EAnnotation current = element.getEAnnotation(source);
        if(current != null) {
            return Optional.of(current);
        }

        // the sources differ only in their versions, so their order is the order of the versions
        return element.getEAnnotations()
                      .stream()
                      .filter(annotation -> isEarlierVersion(annotation.getSource(), source))
                      .max(Comparator.comparing(EAnnotation::getSource));
    }

    /**
     * @param source The source of an annotation, may be {@code null}.
     * @param current A source with the current version.
     * @return {@code true} iff the sources have the same name and the first one has an earlier
     *   version.
     */
    public static boolean isEarlierVersion(final String source, final @NonNull String current) {
        if(source == null) {
            return false;
        }

        final Matcher sourceParts = SOURCE.matcher(source);
        final Matcher currentParts = SOURCE.matcher(current);
        if(!sourceParts.matches() || !currentParts.matches()) {
            return false;
        }

        final String version = sourceParts.group("version");
        final String currentVersion = currentParts.group("version");
        final String name = sourceParts.group("name");
        final String currentName = currentParts.group("name");

        return name.equals(currentName) && version.compareTo(currentVersion) < 0;
    }

    /**
     * @param source The source of an annotation, may be {@code null}.
     * @return {@code true} iff the source starts like the sources of EvoAl.
     */
    public static boolean isFromEvoAl(final String source) {
        return source != null && source.startsWith(EVOAL);
    }
}
