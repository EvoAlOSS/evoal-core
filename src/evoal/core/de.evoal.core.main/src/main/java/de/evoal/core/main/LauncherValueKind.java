package de.evoal.core.main;

/**
 * The kind of value of an option of the launcher ({@link LauncherOption#kind()}), with its name in the description of
 *   the launcher ({@code evoal run --describe}). The launcher checks the numbers ({@link #INTEGER} and
 *   {@link #LONG}). {@link #FILE} and {@link #FOLDER} tell a tool which dialog to offer, the launcher does not check
 *   them.
 */
enum LauncherValueKind {
    /**
     * A path of a file.
     */
    FILE("file"),

    /**
     * A path of a folder.
     */
    FOLDER("folder"),

    /**
     * A whole number of Java's type {@code int}.
     */
    INTEGER("integer"),

    /**
     * A whole number of Java's type {@code long}.
     */
    LONG("long"),

    /**
     * Any text.
     */
    TEXT("text");

    /**
     * The name in the description of the launcher.
     */
    private final String jsonName;

    LauncherValueKind(final String jsonName) {
        this.jsonName = jsonName;
    }

    /**
     * @return The name in the description of the launcher, e.g. {@code integer}.
     */
    String jsonName() {
        return jsonName;
    }
}
