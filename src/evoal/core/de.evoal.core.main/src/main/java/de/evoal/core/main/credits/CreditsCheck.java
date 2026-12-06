package de.evoal.core.main.credits;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import tools.jackson.core.JacksonException;

/**
 * Checks the credits of a module during the build: every shipped third-party library has an
 *   entry in {@value CreditsFiles#CREDITS_FILE} with a purpose and a licence whose text
 *   core.main holds, every entry names a shipped library, and the citations exist in
 *   {@value CreditsFiles#CITATIONS_FILE}.
 * <p>
 * Citations are named by the module, by its libraries and by its DL types and declarations
 *   ({@code @Literature}, {@link LiteratureSources}). A key may be defined in the module's own
 *   {@value CreditsFiles#CITATIONS_FILE} or in the one of a module it depends on (e.g. the
 *   EvoAl paper in core.main). An own entry must not redefine a key of a dependency. Every own
 *   entry must be cited, must have a supported entry type and the required fields of that type
 *   ({@link #REQUIRED_FIELDS}).
 * <p>
 * A library counts as shipped if a jar with the SHA-256 hash of its SBOM component lies in the
 *   folder that the build fills for the release ({@code target/<artifactId>}). Libraries of
 *   the SBOM that the module does not ship, e.g. transitive dependencies of a plugin, are
 *   ignored. EvoAl's own artifacts need no entry. A library whose code is inside the jar of a
 *   shipped library ({@link LibraryCredits#contains()}) counts as shipped as well: it must be
 *   part of the SBOM, must not be shipped as a jar of its own, and its SBOM entry must state
 *   exactly one licence whose text core.main holds.
 * <p>
 * Third-party code inside the module's own jars or inside EvoAl's own artifacts that it ships
 *   ({@link ModuleCredits#bundled()}) is checked like the bundled code of a library, and it
 *   needs a copyright notice for the release's notice file.
 * <p>
 * If the credits are complete, the check marks the shipped libraries in the SBOM
 *   ({@link ShippedScopes}). The build calls {@link #main(String...)} in the
 *   {@code prepare-package} phase, after the dependencies are copied and before the SBOM is
 *   packed into the jar.
 */
public final class CreditsCheck {
    /**
     * The supported BibTeX entry types with their required fields, as in the BibTeX
     *   documentation ({@code btxdoc}). Each element lists alternatives, one of which is
     *   required (e.g. author or editor of a book).
     */
    static final Map<String, List<List<String>>> REQUIRED_FIELDS = requiredFields();

    /**
     * The folder with the files of {@link CreditsFiles} ({@code target/classes/META-INF/evoal}).
     */
    private final Path creditsFolder;

    /**
     * Tells whether core.main holds the text of a licence (SPDX id).
     */
    private final Predicate<String> hasLicenseText;

    /**
     * The keys of the module's DL definitions and the citations of its dependencies.
     */
    private final LiteratureSources literature;

    /**
     * The file name of the module's own jar in {@link #shippedFolder}.
     */
    private final String moduleJar;

    /**
     * The problems found so far.
     */
    private final List<String> problems = new ArrayList<>();

    /**
     * The folder with the module jar and the jars it ships.
     */
    private final Path shippedFolder;

    /**
     * @param creditsFolder The folder with the files of {@link CreditsFiles}.
     * @param shippedFolder The folder with the module jar and the jars it ships.
     * @param moduleJar The file name of the module's own jar.
     * @param hasLicenseText Tells whether core.main holds the text of a licence.
     */
    public CreditsCheck(final Path creditsFolder,
                        final Path shippedFolder,
                        final String moduleJar,
                        final Predicate<String> hasLicenseText) {
        this(creditsFolder, shippedFolder, moduleJar, hasLicenseText, LiteratureSources.NONE);
    }

    /**
     * @param creditsFolder The folder with the files of {@link CreditsFiles}.
     * @param shippedFolder The folder with the module jar and the jars it ships.
     * @param moduleJar The file name of the module's own jar.
     * @param hasLicenseText Tells whether core.main holds the text of a licence.
     * @param literature The keys of the module's DL definitions and the citations of its
     *   dependencies.
     */
    public CreditsCheck(final Path creditsFolder,
                        final Path shippedFolder,
                        final String moduleJar,
                        final Predicate<String> hasLicenseText,
                        final LiteratureSources literature) {
        this.creditsFolder = creditsFolder;
        this.shippedFolder = shippedFolder;
        this.moduleJar = moduleJar;
        this.hasLicenseText = hasLicenseText;
        this.literature = literature;
    }

    private static Map<String, List<List<String>>> requiredFields() {
        final Map<String, List<List<String>>> fields = new LinkedHashMap<>();
        fields.put("article", fields("author", "title", "journal", "year"));
        fields.put("book", List.of(List.of("author", "editor"), List.of("title"), List.of("publisher"), List.of("year")));
        fields.put("incollection", fields("author", "title", "booktitle", "publisher", "year"));
        fields.put("inproceedings", fields("author", "title", "booktitle", "year"));
        fields.put("mastersthesis", fields("author", "title", "school", "year"));
        fields.put("misc", fields("title"));
        fields.put("phdthesis", fields("author", "title", "school", "year"));
        fields.put("techreport", fields("author", "title", "institution", "year"));

        return Collections.unmodifiableMap(fields);
    }

    /**
     * @return The fields, each required without alternative.
     */
    private static List<List<String>> fields(final String... names) {
        return Stream.of(names)
                     .map(List::of)
                     .toList();
    }

    /**
     * @return A collector into a map by the key. The first component wins if two have the same
     *   key (the SBOM lists a library once).
     */
    private static Collector<SbomComponent, ?, Map<String, SbomComponent>> byKey(
            final Function<SbomComponent, String> key) {
        return Collectors.toMap(key, Function.identity(), (first, second) -> first);
    }

    /**
     * Checks that the cited keys exist in the module's citations or in those of a dependency
     *   and records them as cited.
     *
     * @param citer The module, library or DL definition that cites, for the message.
     */
    private void checkCitationKeys(final List<String> citations,
                                   final String citer,
                                   final Set<String> keys,
                                   final Set<String> citedKeys) {
        for(final String key : citations) {
            citedKeys.add(key);

            if(!keys.contains(key) && !literature.dependencyEntries().containsKey(key)) {
                problems.add("The citation '" + key + "' of " + citer + " is missing in "
                             + CreditsFiles.CITATIONS_FILE + " and in the " + CreditsFiles.CITATIONS_FILE
                             + " of the dependencies.");
            }
        }
    }

    /**
     * Checks the citations: every key of the module, its libraries and its DL definitions
     *   exists, every entry is cited, has the required fields of its entry type and does not
     *   redefine an entry of a dependency.
     */
    private void checkCitations(final ModuleCredits credits, final List<BibTeXEntry> entries) {
        final Set<String> keys = entries.stream()
                                        .map(BibTeXEntry::key)
                                        .collect(Collectors.toSet());
        final Set<String> citedKeys = new HashSet<>();

        checkCitationKeys(credits.citations(), "the module", keys, citedKeys);
        for(final LibraryCredits library : credits.libraries()) {
            checkCitationKeys(library.citations(), "'" + library.library() + "'", keys, citedKeys);
        }
        literature.dlCitations()
                  .forEach((key, citers) -> checkCitationKeys(List.of(key), "the DL definition(s) " + String.join(", ", citers),
                                                              keys, citedKeys));
        problems.addAll(literature.problems());

        for(final BibTeXEntry entry : entries) {
            if(!citedKeys.contains(entry.key())) {
                problems.add("The entry '" + entry.key() + "' in " + CreditsFiles.CITATIONS_FILE
                             + " is not cited by the module, a library or a DL definition.");
            }

            final String dependency = literature.dependencyEntries().get(entry.key());
            if(dependency != null) {
                problems.add("The entry '" + entry.key() + "' in " + CreditsFiles.CITATIONS_FILE
                             + " redefines the entry of a dependency (" + dependency + "); cite that one instead.");
            }

            checkRequiredFields(entry);
        }
    }

    /**
     * Checks that the entry has a supported entry type and its required fields
     *   ({@link #REQUIRED_FIELDS}).
     */
    private void checkRequiredFields(final BibTeXEntry entry) {
        final List<List<String>> required = REQUIRED_FIELDS.get(entry.type());
        if(required == null) {
            problems.add("The entry '" + entry.key() + "' in " + CreditsFiles.CITATIONS_FILE + " has the entry type '@"
                         + entry.type() + "', which is not supported; use one of " + REQUIRED_FIELDS.keySet() + ".");
            return;
        }

        for(final List<String> alternatives : required) {
            if(alternatives.stream().noneMatch(entry.fields()::containsKey)) {
                problems.add("The entry '" + entry.key() + "' in " + CreditsFiles.CITATIONS_FILE + " has no "
                             + String.join(" or ", alternatives) + ", which '@" + entry.type() + "' requires.");
            }
        }
    }

    /**
     * Checks the libraries inside the jars of shipped libraries ({@link LibraryCredits#contains()}).
     *
     * @param components All libraries of the SBOM.
     * @param shipped The libraries whose jars are shipped.
     */
    private void checkContained(final ModuleCredits credits,
                                final List<SbomComponent> components,
                                final List<SbomComponent> shipped) {
        final Map<String, SbomComponent> componentsByCoordinates = components.stream()
                                                                             .collect(byKey(SbomComponent::coordinates));
        final Set<String> shippedCoordinates = shipped.stream()
                                                      .map(SbomComponent::coordinates)
                                                      .collect(Collectors.toSet());
        final Set<String> containedCoordinates = new HashSet<>();

        for(final LibraryCredits library : credits.libraries()) {
            for(final String contained : library.contains()) {
                final String user = "'" + contained + "' inside '" + library.library() + "'";

                final boolean isNew = containedCoordinates.add(contained);
                if(!isNew) {
                    problems.add("The library " + user + " is named twice in 'contains'.");
                    continue;
                }

                final SbomComponent component = componentsByCoordinates.get(contained);
                if(component == null) {
                    problems.add("The library " + user + " is not part of the SBOM of the module.");
                    continue;
                }

                if(component.isEvoal()) {
                    problems.add("The library " + user + " is one of EvoAl's own artifacts.");
                    continue;
                }

                if(shippedCoordinates.contains(contained)) {
                    problems.add("The library " + user + " is also shipped as a jar of its own.");
                    continue;
                }

                final String hint = "; a library inside another one is used under the licence of its POM.";
                final List<String> licenseIds = singleSbomLicense(component, contained, hint);
                checkLicenseTexts(licenseIds, contained);
            }
        }
    }

    /**
     * Checks the entries against the shipped libraries.
     */
    private void checkEntries(final ModuleCredits credits, final List<SbomComponent> shipped) {
        final Map<String, SbomComponent> shippedByCoordinates = shipped.stream()
                                                                      .filter(component -> !component.isEvoal())
                                                                      .collect(byKey(SbomComponent::coordinates));
        final Set<String> coordinatesWithEntry = new HashSet<>();

        for(final LibraryCredits library : credits.libraries()) {
            final boolean isNewEntry = coordinatesWithEntry.add(library.library());
            if(!isNewEntry) {
                problems.add("The library '" + library.library() + "' has two entries in "
                             + CreditsFiles.CREDITS_FILE + ".");
                continue;
            }

            final SbomComponent component = shippedByCoordinates.get(library.library());
            if(component == null) {
                problems.add("The entry '" + library.library() + "' in " + CreditsFiles.CREDITS_FILE
                             + " names no third-party library that the module ships.");
                continue;
            }

            checkLibrary(library, component);
        }

        for(final SbomComponent component : shippedByCoordinates.values()) {
            if(!coordinatesWithEntry.contains(component.coordinates())) {
                problems.add("The shipped library '" + component.coordinates() + "' (version " + component.version()
                             + ") has no entry in " + CreditsFiles.CREDITS_FILE + ".");
            }
        }
    }

    /**
     * Checks the purpose, the licences and the bundled code of a shipped library.
     */
    private void checkLibrary(final LibraryCredits library, final SbomComponent component) {
        final boolean hasPurpose = library.purpose() != null && !library.purpose().isBlank();
        if(!hasPurpose) {
            problems.add("The entry '" + library.library() + "' has no purpose.");
        }

        final List<String> licenseIds = licensesOf(library, component);
        checkLicenseTexts(licenseIds, library.library());

        checkBundled(library.bundled(), "'" + library.library() + "'", library.library() + "/", false);
    }

    /**
     * Checks bundled code: every entry has a unique name, a licence whose text core.main holds
     *   and, if required, a copyright notice.
     *
     * @param owner The module or library that contains the code, for the messages.
     * @param prefix The prefix of the code's name in the messages, e.g. the library.
     * @param isCopyrightRequired Whether the entries need a copyright notice.
     */
    private void checkBundled(final List<BundledCredits> bundled,
                              final String owner,
                              final String prefix,
                              final boolean isCopyrightRequired) {
        final Set<String> names = new HashSet<>();

        for(final BundledCredits code : bundled) {
            final boolean hasName = code.name() != null && !code.name().isBlank();
            if(!hasName) {
                problems.add("Bundled code of " + owner + " has no name.");
            }

            final String user = prefix + code.name();
            final boolean isNewName = !hasName || names.add(code.name());
            if(!isNewName) {
                problems.add("The bundled code '" + user + "' has two entries in " + CreditsFiles.CREDITS_FILE + ".");
            }

            if(code.licenses().isEmpty()) {
                problems.add("The bundled code '" + user + "' has no licence.");
            }

            final boolean hasCopyright = code.copyright() != null && !code.copyright().isBlank();
            if(isCopyrightRequired && !hasCopyright) {
                problems.add("The bundled code '" + user + "' has no copyright notice.");
            }

            checkLicenseTexts(code.licenses(), user);
        }
    }

    /**
     * Checks that the licences have texts in core.main.
     */
    private void checkLicenseTexts(final List<String> licenseIds, final String user) {
        for(final String licenseId : licenseIds) {
            if(!hasLicenseText.test(licenseId)) {
                problems.add("core.main has no text for the licence '" + licenseId + "' of '" + user + "' ("
                             + CreditsFiles.LICENSES_FOLDER + "/" + licenseId + ".txt).");
            }
        }
    }

    /**
     * Matches the jars of {@link #shippedFolder} with the SBOM.
     *
     * @return The shipped components.
     */
    private List<SbomComponent> findShipped(final List<SbomComponent> components) throws IOException {
        final Map<String, SbomComponent> componentsByHash = components.stream()
                                                                      .filter(component -> component.sha256() != null)
                                                                      .collect(byKey(SbomComponent::sha256));
        final List<SbomComponent> shipped = new ArrayList<>();

        for(final Path jar : shippedJars()) {
            final String hash = CreditsFiles.hashOf(jar);
            final SbomComponent component = componentsByHash.get(hash);
            if(component == null) {
                problems.add("The shipped jar '" + jar.getFileName() + "' is not part of the SBOM of the module.");
                continue;
            }

            shipped.add(component);
        }

        return shipped;
    }

    /**
     * @return Whether core.main holds the text of the licence.
     */
    private static boolean isLicenseKnown(final String licenseId) {
        try {
            return CreditsFiles.readLicenseText(licenseId)
                               .isPresent();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return The licences under which EvoAl uses the library: the ones of the entry, or else
     *   the single SPDX id of the SBOM. Reports a missing or ambiguous licence.
     */
    private List<String> licensesOf(final LibraryCredits library, final SbomComponent component) {
        if(!library.licenses().isEmpty()) {
            return library.licenses();
        }

        final String hint = "; state the licence under which EvoAl uses it in 'licenses'.";

        return singleSbomLicense(component, library.library(), hint);
    }

    /**
     * Runs the check of one module and fails the build if it finds a problem.
     *
     * @param arguments The Maven packaging of the module, the folder with the files of
     *   {@link CreditsFiles}, the folder with the module jar and the jars it ships, and the file
     *   name of the module jar. A module with packaging {@code pom} ships nothing and is not
     *   checked. Such a module is e.g. the parent of the plugins, which passes the check on.
     * @throws IllegalArgumentException if the number of arguments is wrong.
     * @throws IllegalStateException with the list of problems.
     */
    public static void main(final String... arguments) {
        if(arguments.length != 4) {
            throw new IllegalArgumentException("Expected the packaging, the credits folder, the shipped folder and the "
                                               + "module jar, but got " + arguments.length + " arguments.");
        }

        final String packaging = arguments[0];
        if(packaging.equals("pom")) {
            return;
        }

        final Path creditsFolder = Path.of(arguments[1]);
        final Path shippedFolder = Path.of(arguments[2]);
        final String moduleJar = arguments[3];
        final CreditsCheck check = new CreditsCheck(creditsFolder,
                                                    shippedFolder,
                                                    moduleJar,
                                                    CreditsCheck::isLicenseKnown,
                                                    readLiterature(creditsFolder));
        final List<String> problems = check.run();

        if(!problems.isEmpty()) {
            final String list = String.join("\n  - ", problems);
            throw new IllegalStateException("The credits of '" + moduleJar + "' have " + problems.size()
                                            + " problem(s):\n  - " + list);
        }
    }

    /**
     * Reads the literature of the module: the build runs the check in a JVM of its own with the
     *   class path of the module ({@code exec:exec}, compile scope), which holds its output folder
     *   and its dependencies.
     *
     * @param creditsFolder The folder {@value CreditsFiles#FOLDER} in the output folder of the
     *   module.
     */
    private static LiteratureSources readLiterature(final Path creditsFolder) {
        final Path classesFolder = creditsFolder.toAbsolutePath().normalize().getParent().getParent();
        final ClassLoader classpath = Optional.ofNullable(Thread.currentThread().getContextClassLoader())
                                              .orElse(CreditsCheck.class.getClassLoader());

        try {
            return LiteratureSources.read(classesFolder, classpath);
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot read the literature of the module.", e);
        }
    }

    /**
     * Marks the shipped libraries and the ones inside their jars in the SBOM.
     */
    private void markShipped(final ModuleCredits credits, final List<SbomComponent> shipped) throws IOException {
        final Set<String> coordinates = new HashSet<>();
        shipped.forEach(component -> coordinates.add(component.coordinates()));
        credits.libraries()
               .forEach(library -> coordinates.addAll(library.contains()));

        ShippedScopes.mark(creditsFolder.resolve(CreditsFiles.SBOM_FILE), coordinates);
    }

    /**
     * @return The content of the file in {@link #creditsFolder}, empty if it does not exist.
     */
    private Optional<String> readOptional(final String fileName) throws IOException {
        final Path file = creditsFolder.resolve(fileName);
        if(!Files.exists(file)) {
            return Optional.empty();
        }

        return Optional.of(Files.readString(file));
    }

    /**
     * Checks the module.
     *
     * @return The problems, empty if the credits are complete.
     */
    public List<String> run() {
        try {
            runChecks();
        } catch(final IOException e) {
            problems.add("Cannot read the credits: " + e.getMessage());
        }

        return List.copyOf(problems);
    }

    private void runChecks() throws IOException {
        final Optional<String> sbom = readOptional(CreditsFiles.SBOM_FILE);
        if(sbom.isEmpty()) {
            problems.add("The SBOM " + creditsFolder.resolve(CreditsFiles.SBOM_FILE) + " is missing.");
            return;
        }

        final List<SbomComponent> components = CreditsFiles.readSbom(sbom.get());
        final List<SbomComponent> shipped = findShipped(components);

        final ModuleCredits credits;
        try {
            credits = readOptional(CreditsFiles.CREDITS_FILE).map(CreditsFiles::readCredits)
                                                              .orElseGet(ModuleCredits::empty);
        } catch(final JacksonException e) {
            problems.add(CreditsFiles.CREDITS_FILE + " is not valid: " + e.getOriginalMessage());
            return;
        }

        checkBundled(credits.bundled(), "the module", "", true);
        checkEntries(credits, shipped);
        checkContained(credits, components, shipped);

        final List<BibTeXEntry> entries;
        try {
            entries = readOptional(CreditsFiles.CITATIONS_FILE).map(BibTeXParser::parse)
                                                                .orElseGet(List::of);
        } catch(final IllegalArgumentException e) {
            problems.add(CreditsFiles.CITATIONS_FILE + " is not valid: " + e.getMessage());
            return;
        }

        checkCitations(credits, entries);

        if(problems.isEmpty()) {
            markShipped(credits, shipped);
        }
    }

    /**
     * @return The jars in {@link #shippedFolder} except the module jar, sorted by name, or none if
     *   the folder does not exist. The check runs before the module jar is packed, so the folder
     *   is missing in a clean build of a module that ships no library.
     */
    private List<Path> shippedJars() throws IOException {
        if(!Files.isDirectory(shippedFolder)) {
            return List.of();
        }

        try(Stream<Path> files = Files.list(shippedFolder)) {
            return files.filter(file -> file.getFileName().toString().endsWith(".jar"))
                        .filter(file -> !file.getFileName().toString().equals(moduleJar))
                        .sorted()
                        .toList();
        }
    }

    /**
     * @return The single SPDX id that the SBOM states for the library. It reports a missing,
     *   unnamed or ambiguous licence with the hint and returns an empty list then.
     */
    private List<String> singleSbomLicense(final SbomComponent component, final String library, final String hint) {
        if(!component.licenseNames().isEmpty()) {
            problems.add("The POM of '" + library + "' states a licence without SPDX id "
                         + component.licenseNames() + hint);
            return List.of();
        }

        if(component.licenseIds().isEmpty()) {
            problems.add("The POM of '" + library + "' states no licence" + hint);
            return List.of();
        }

        if(component.licenseIds().size() > 1) {
            problems.add("The POM of '" + library + "' states several licences " + component.licenseIds() + hint);
            return List.of();
        }

        return component.licenseIds();
    }
}
