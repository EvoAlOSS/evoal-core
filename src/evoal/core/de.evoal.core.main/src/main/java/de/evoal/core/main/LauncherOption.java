package de.evoal.core.main;

import java.util.List;

/**
 * The definition of an option of the launcher ({@link LauncherOptions}), e.g. {@code --seed <n>}. An option either
 *   sets a key of the command line ({@code -B<key>=<value>}) or changes the start of the Java virtual machine or of
 *   the process. The script {@code bin/evoal} handles the latter before Java starts, and they have no key.
 *
 * @param name The name with its leading dashes, e.g. {@code --seed}.
 * @param value The name of the value, e.g. {@code <n>}.
 * @param valueRequired Whether the option needs a value. An optional value is given with {@code =} only, e.g.
 *   {@code --jdwp=5005}.
 * @param repeatable Whether the option may be given several times.
 * @param key The key of the command line that the option sets, {@code null} for an option of {@code bin/evoal}.
 * @param plugin The plugin that declares the key, {@code null} for an option of {@code bin/evoal}.
 * @param applications The applications for which the option is valid.
 * @param requiredFor The applications that need the option.
 * @param help The text of the help.
 */
record LauncherOption(String name,
                      String value,
                      boolean valueRequired,
                      boolean repeatable,
                      String key,
                      String plugin,
                      List<LauncherApplication> applications,
                      List<LauncherApplication> requiredFor,
                      String help) {
    /**
     * @return Whether {@code bin/evoal} handles the option before Java starts.
     */
    boolean isHandledByScript() {
        return key == null;
    }

    /**
     * @return Whether the option is valid for the application.
     */
    boolean isValidFor(final LauncherApplication application) {
        return applications.contains(application);
    }

    /**
     * @return The name with its value as the help shows it, e.g. {@code --seed <n>} or {@code --jdwp[=<port>]}.
     */
    String synopsis() {
        if(valueRequired) {
            return name + " " + value;
        }

        return name + "[=" + value + "]";
    }
}
