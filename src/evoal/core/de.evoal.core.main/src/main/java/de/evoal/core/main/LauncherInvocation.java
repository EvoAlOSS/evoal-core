package de.evoal.core.main;

import java.util.List;

/**
 * A command of the launcher translated into the arguments of the command line ({@link LauncherArguments#parse}).
 *
 * @param command The command, e.g. {@code evoal run}.
 * @param application The application that the command starts.
 * @param options The options that were given, each once.
 * @param arguments The arguments of the command line: {@code -Bcore:main=<application>}, the keys of the arguments
 *   of the command, the keys of the options and the arguments after {@code --} unchanged.
 */
record LauncherInvocation(LauncherCommand command,
                          LauncherApplication application,
                          List<LauncherOption> options,
                          List<String> arguments) {
}
