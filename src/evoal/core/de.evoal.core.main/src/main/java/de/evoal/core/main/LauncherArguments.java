package de.evoal.core.main;

import java.io.File;
import java.lang.module.ModuleDescriptor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.SequencedMap;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.NonNull;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.Commandline;

/**
 * Reads the commands of the launcher, e.g. {@code evoal run search.ol --output out --seed 1 -- -Bcore:override=...},
 *   and translates them into the arguments of the command line ({@code -B<key>=<value>}), which
 *   {@link CommandlineArguments} reads as before. The options ({@link LauncherOptions}) may come before or after the
 *   arguments of the command, as {@code --name <value>} or {@code --name=<value>}. Everything after {@code --} goes
 *   to the application unchanged.
 *
 * <p>Every check that needs no installation happens here, before the CDI container boots, and fails with an
 *   {@link IllegalArgumentException} whose message names the option or the argument that the user typed:
 *   an unknown option, a missing value, an option given twice that is not repeatable, an option of {@code bin/evoal}
 *   that reached Java, an option that is not valid for the application or that the application needs, a value that
 *   is no number of the kind of its option or less than its minimum ({@link LauncherOption}, e.g. {@code --runs 0}),
 *   a value of {@code --logging} that is no logging level, a file of unknown extension, an input file that does not
 *   exist and an argument after {@code --} that sets a key that the command sets already ({@code core:override}
 *   excepted).
 *   {@link #requireInstalled} checks after the boot that the installation declares the keys.</p>
 *
 * <p>Relative paths are relative to the folder of the run, the working folder of the Java virtual machine, which
 *   {@code bin/evoal} changes with {@code --folder}.</p>
 */
final class LauncherArguments {
    /**
     * The option of {@code evoal run} that prints the description of the launcher as JSON.
     */
    static final String DESCRIBE = "--describe";

    /**
     * The option that prints the help.
     */
    static final String HELP = "--help";

    /**
     * The largest edit distance of a proposed option.
     */
    private static final int MAXIMUM_PROPOSAL_DISTANCE = 3;

    /**
     * The start of an argument of the command line.
     */
    private static final String PREFIX = "-B";

    /**
     * The argument that separates the arguments of the launcher from those that go to the application unchanged.
     */
    static final String SEPARATOR = "--";

    /**
     * The argument that prints the version of EvoAl.
     */
    static final String VERSION = "--version";

    private LauncherArguments() {
    }

    /**
     * @return The arguments after {@link #SEPARATOR}, empty without it.
     */
    private static List<String> afterSeparator(final List<String> arguments) {
        final int separator = separatorIndex(arguments);
        final int size = arguments.size();
        if(separator == size) {
            return List.of();
        }

        return arguments.subList(separator + 1, size);
    }

    /**
     * @return The arguments that come before {@link #SEPARATOR}, without the command.
     */
    private static List<String> beforeSeparator(final List<String> arguments) {
        final int separator = separatorIndex(arguments);

        return arguments.subList(1, separator);
    }

    /**
     * @return The command that the first argument names, empty if it names none.
     */
    static Optional<LauncherCommand> commandOf(final List<String> arguments) {
        if(arguments.isEmpty()) {
            return Optional.empty();
        }

        final String first = arguments.getFirst();

        return LauncherCommand.named(first);
    }

    /**
     * @return The applications with the option that selects them, e.g. {@code an evaluation
     *   (heuristic-search-evaluation) with --runs}, joined by "and". The option itself is left out.
     */
    private static String descriptionsFor(final LauncherOption option) {
        return option.applications()
                     .stream()
                     .map(application -> descriptionWithSelection(application, option))
                     .collect(Collectors.joining(" and "));
    }

    private static String descriptionWithSelection(final LauncherApplication application,
                                                   final LauncherOption option) {
        final String selectingOption = application.selectingOption();
        final String name = option.name();
        final boolean isSelectedByOtherOption = selectingOption != null && !selectingOption.equals(name);
        if(isSelectedByOtherOption) {
            return application.description() + " with " + selectingOption;
        }

        return application.description();
    }

    /**
     * @return What an invalid value of the option is not, for the message, e.g. {@code no positive integer}.
     */
    private static String invalidValueText(final LauncherOption option) {
        if(LauncherOptions.LOGGING.equals(option)) {
            return "no logging level. Use " + Blackboard.LOGGING_LEVEL_NAMES;
        }

        final Long minimum = option.minimum();
        if(option.kind() == LauncherValueKind.LONG) {
            final long smallest = minimum == null ? Long.MIN_VALUE : minimum;

            return "no long value (a whole number from " + smallest + " to " + Long.MAX_VALUE + ")";
        }

        if(minimum == null) {
            return "no integer (a whole number from " + Integer.MIN_VALUE + " to " + Integer.MAX_VALUE + ")";
        }

        if(minimum == 1) {
            return "no positive integer";
        }

        return "no integer of at least " + minimum;
    }

    /**
     * @return Whether the name of an unknown option is close enough to the name of a known one to propose it.
     */
    private static boolean isClose(final String name, final String known) {
        final int distance = CommandlineArguments.distance(name, known);

        return distance <= MAXIMUM_PROPOSAL_DISTANCE;
    }

    /**
     * @return Whether the arguments ask for the description of the launcher: {@code evoal run --describe}.
     */
    static boolean isDescribeRequest(final List<String> arguments) {
        final boolean isRun = commandOf(arguments).filter(LauncherCommand.RUN::equals)
                                                  .isPresent();

        return isRun && beforeSeparator(arguments).contains(DESCRIBE);
    }

    /**
     * @return Whether the arguments of a command ask for its help, e.g. {@code evoal run --help}.
     */
    static boolean isHelpRequest(final List<String> arguments) {
        final boolean isCommand = commandOf(arguments).isPresent();

        return isCommand && beforeSeparator(arguments).contains(HELP);
    }

    private static boolean isOption(final String argument) {
        return argument.startsWith(SEPARATOR) && argument.length() > SEPARATOR.length();
    }

    /**
     * @return Whether one of the options selects the application ({@link LauncherApplication#selectingOption()}).
     */
    private static boolean isSelected(final LauncherApplication application, final Set<String> optionNames) {
        final String selectingOption = application.selectingOption();

        return selectingOption != null && optionNames.contains(selectingOption);
    }

    /**
     * @return Whether the first argument is neither a command nor a switch of EvoAl nor an argument of the command
     *   line ({@code -B<key>=<value>}), e.g. {@code evoal search.ol}.
     */
    static boolean isUnknownCommand(final List<String> arguments) {
        if(arguments.isEmpty()) {
            return false;
        }

        final String first = arguments.getFirst();
        final boolean isKnown = first.equals(HELP) || first.startsWith(PREFIX) || commandOf(arguments).isPresent();

        return !isKnown;
    }

    /**
     * @return Whether the option is valid for an application of the command.
     */
    private static boolean isValidForCommand(final LauncherOption option, final LauncherCommand command) {
        return command.applications()
                      .stream()
                      .anyMatch(option::isValidFor);
    }

    /**
     * @return Whether the value is valid for the option: a logging level for {@code --logging}
     *   ({@link Blackboard#isLoggingLevel}), a whole number of the kind of at least the minimum for an option of kind
     *   {@link LauncherValueKind#INTEGER} or {@link LauncherValueKind#LONG}, and any value for another option.
     */
    private static boolean isValidValue(final LauncherOption option, final String value) {
        if(LauncherOptions.LOGGING.equals(option)) {
            return Blackboard.isLoggingLevel(value);
        }

        final LauncherValueKind kind = option.kind();
        final boolean isNumberKind = kind == LauncherValueKind.INTEGER || kind == LauncherValueKind.LONG;
        if(!isNumberKind) {
            return true;
        }

        final OptionalLong number = numberOf(value, kind);
        if(number.isEmpty()) {
            return false;
        }

        final Long minimum = option.minimum();

        return minimum == null || number.getAsLong() >= minimum;
    }

    /**
     * @return The key of an argument of the command line, empty if the argument has another form.
     */
    private static Optional<String> keyOf(final String argument) {
        final int separator = argument.indexOf('=');
        final boolean hasForm = argument.startsWith(PREFIX) && separator > PREFIX.length();
        if(!hasForm) {
            return Optional.empty();
        }

        final String key = argument.substring(PREFIX.length(), separator);

        return Optional.of(key);
    }

    /**
     * @return The whole number of the text, empty if it is no number of the kind: an {@code int} for
     *   {@link LauncherValueKind#INTEGER}, a {@code long} otherwise.
     */
    private static OptionalLong numberOf(final String text, final LauncherValueKind kind) {
        try {
            final long number = kind == LauncherValueKind.INTEGER
                                ? Integer.parseInt(text)
                                : Long.parseLong(text);

            return OptionalLong.of(number);
        } catch(final NumberFormatException e) {
            return OptionalLong.empty();
        }
    }

    /**
     * @return The message for an option of a command that comes before the command, e.g. {@code evoal --seed 1 run
     *   search.ol}, with an example of the first command that it is valid for.
     */
    private static String optionBeforeCommandMessage(final LauncherOption option) {
        if(option.isHandledByScript()) {
            return scriptOptionMessage(option);
        }

        final LauncherCommand command = LauncherCommand.ALL.stream()
                                                           .filter(candidate -> isValidForCommand(option, candidate))
                                                           .findFirst()
                                                           .orElseThrow();
        final List<String> commandArguments = command.arguments();
        final String arguments = String.join(" ", commandArguments);
        final String example = "evoal " + command.name() + " " + arguments + " " + option.synopsis();

        return "The option " + option.name() + " belongs after the command, e.g. " + example + ". Run evoal "
               + command.name() + " --help for its options.";
    }

    /**
     * @return The option of the name for the command.
     * @throws IllegalArgumentException if the launcher has no such option or {@code bin/evoal} handles it.
     */
    private static LauncherOption optionNamed(final LauncherCommand command, final String name) {
        final Optional<LauncherOption> option = LauncherOptions.named(name);
        if(option.isEmpty()) {
            final String message = unknownOptionMessage(command, name);
            throw new IllegalArgumentException(message);
        }

        final LauncherOption found = option.get();
        if(found.isHandledByScript()) {
            final String message = scriptOptionMessage(found);
            throw new IllegalArgumentException(message);
        }

        return found;
    }

    /**
     * @return The name of the option in the argument, without the value after {@code =}, e.g. {@code --seed} for
     *   {@code --seed=1}.
     */
    private static String optionNameOf(final String argument) {
        final int equals = argument.indexOf('=');

        return equals < 0 ? argument : argument.substring(0, equals);
    }

    /**
     * Translates a command of the launcher into the arguments of the command line.
     *
     * @param arguments The arguments of EvoAl, starting with the command.
     * @param folder The folder of the run, against which relative paths of input files are checked.
     * @return The command, its application and the arguments of the command line.
     * @throws IllegalArgumentException with a message for the user if the arguments are wrong (see the class).
     */
    static LauncherInvocation parse(final @NonNull List<String> arguments, final @NonNull Path folder) {
        final LauncherCommand command = commandOf(arguments).orElseThrow(
                () -> new IllegalArgumentException("The arguments start with no command of EvoAl."));
        final List<String> own = beforeSeparator(arguments);
        final List<String> passed = afterSeparator(arguments);

        final List<String> values = new ArrayList<>();
        final SequencedMap<LauncherOption, List<String>> options = new LinkedHashMap<>();
        readArguments(command, own, values, options);

        requireArgumentCount(command, values);
        final String firstValue = values.getFirst();
        final Set<LauncherOption> givenOptions = options.keySet();
        final LauncherApplication application = selectApplication(command, firstValue, givenOptions);
        requireValidOptions(application, givenOptions);
        requireRequiredOptions(application, givenOptions);
        requireValidValues(options);
        requireInputs(command, values, folder);

        final SequencedMap<String, String> originByKey = new LinkedHashMap<>();
        final List<String> translated = new ArrayList<>();
        final String applicationArgument = PREFIX + CoreBlackboardEntries.MAIN + "=" + application.name();
        final String commandOrigin = "evoal " + command.name();
        translated.add(applicationArgument);
        originByKey.put(CoreBlackboardEntries.MAIN, commandOrigin);

        final List<String> keys = application.argumentKeys();
        final List<String> commandArguments = command.arguments();
        for(int index = 0; index < keys.size(); ++index) {
            final String key = keys.get(index);
            final String value = values.get(index);
            final String argument = commandArguments.get(index);
            final String translatedArgument = PREFIX + key + "=" + value;
            translated.add(translatedArgument);
            originByKey.put(key, argument);
        }

        for(final Map.Entry<LauncherOption, List<String>> entry : options.entrySet()) {
            final LauncherOption option = entry.getKey();
            final List<String> optionValues = entry.getValue();
            final String key = option.key();
            final String name = option.name();
            final String value = String.join(File.pathSeparator, optionValues);
            final String translatedArgument = PREFIX + key + "=" + value;
            translated.add(translatedArgument);
            originByKey.put(key, name);
        }

        requireNoContradiction(passed, originByKey);
        translated.addAll(passed);

        final List<LauncherOption> given = List.copyOf(givenOptions);
        final List<String> translatedArguments = List.copyOf(translated);

        return new LauncherInvocation(command, application, given, translatedArguments);
    }

    /**
     * Reads the arguments of the command before {@link #SEPARATOR} into its values and its options.
     */
    private static void readArguments(final LauncherCommand command,
                                      final List<String> arguments,
                                      final List<String> values,
                                      final SequencedMap<LauncherOption, List<String>> options) {
        int index = 0;
        while(index < arguments.size()) {
            final String argument = arguments.get(index);
            index++;

            if(argument.startsWith(PREFIX)) {
                throw new IllegalArgumentException("The argument '" + argument + "' belongs after --, e.g. "
                                                   + "evoal " + command.name() + " ... -- " + argument + ".");
            }

            if(!isOption(argument)) {
                values.add(argument);
                continue;
            }

            final int equals = argument.indexOf('=');
            final String name = optionNameOf(argument);
            final LauncherOption option = optionNamed(command, name);

            final String value;
            if(equals < 0) {
                final String next = index < arguments.size() ? arguments.get(index) : null;
                final boolean hasValue = next != null && !isOption(next);
                value = hasValue ? next : "";
                if(hasValue) {
                    index++;
                }
            } else {
                value = argument.substring(equals + 1);
            }

            if(value.isEmpty()) {
                throw new IllegalArgumentException("The option " + option.name() + " needs a value: "
                                                   + option.synopsis() + ".");
            }

            final boolean isGivenTwice = options.containsKey(option) && !option.repeatable();
            if(isGivenTwice) {
                throw new IllegalArgumentException("The option " + option.name() + " is given twice.");
            }

            options.computeIfAbsent(option, given -> new ArrayList<>())
                   .add(value);
        }
    }

    /**
     * Checks that the command got as many values as it has arguments.
     */
    private static void requireArgumentCount(final LauncherCommand command, final List<String> values) {
        if(values.size() == command.arguments().size()) {
            return;
        }

        final String givenValues = String.join(", ", values);
        final String got = values.isEmpty()
                           ? "none"
                           : values.size() + " (" + givenValues + ")";
        final List<String> commandArguments = command.arguments();
        final String expected = String.join(" ", commandArguments);

        throw new IllegalArgumentException("evoal " + command.name() + " takes the arguments " + expected
                                           + ", but got " + got + ". Usage: " + command.usage());
    }

    /**
     * Checks that the input files of the command exist.
     */
    private static void requireInputs(final LauncherCommand command, final List<String> values, final Path folder) {
        for(final String input : command.inputs()) {
            final int index = command.arguments().indexOf(input);
            final String value = values.get(index);
            final Path file = folder.resolve(value);
            if(!Files.isRegularFile(file)) {
                final Path absoluteFolder = folder.toAbsolutePath();
                throw new IllegalArgumentException("The file '" + value + "' (" + input + ") does not exist in the "
                                                   + "folder of the run " + absoluteFolder + ".");
            }
        }
    }

    /**
     * Checks after the boot of the CDI container that the installation has the application of the command and
     *   declares the keys that the command sets for it. The messages name the plugin and the option.
     *
     * @param invocation The translated command, see {@link #parse}.
     * @param parameters The parameters of the installation by application, see
     *   {@link CommandlineParameters#byApplication}.
     * @param applications The names of the installed applications.
     * @throws IllegalArgumentException with a message for the user if the installation lacks something.
     */
    static void requireInstalled(final @NonNull LauncherInvocation invocation,
                                 final @NonNull Map<String, List<Commandline>> parameters,
                                 final @NonNull Set<String> applications) {
        final LauncherApplication application = invocation.application();
        final String name = application.name();
        if(!applications.contains(name)) {
            throw new IllegalArgumentException("evoal " + invocation.command().name() + " cannot start "
                                               + application.description() + ": the plugin " + application.plugin()
                                               + " is not installed.");
        }

        final Set<String> known = CommandlineParameters.keys(parameters);
        final Set<String> declared = new HashSet<>();
        final List<Commandline> none = List.of();
        parameters.getOrDefault(name, none)
                  .forEach(parameter -> declared.add(parameter.name()));
        parameters.getOrDefault(CommandlineParameters.GENERAL, none)
                  .forEach(parameter -> declared.add(parameter.name()));

        final List<String> argumentKeys = application.argumentKeys();
        final List<String> commandArguments = invocation.command()
                                                        .arguments();
        for(int index = 0; index < argumentKeys.size(); ++index) {
            final String key = argumentKeys.get(index);
            if(!declared.contains(key)) {
                final String argument = commandArguments.get(index);
                throw new IllegalArgumentException("The installed plugin " + application.plugin() + " does not read "
                                                   + argument + " of " + application.description()
                                                   + ". The plugin and the launcher do not match.");
            }
        }

        for(final LauncherOption option : invocation.options()) {
            final String key = option.key();
            if(!known.contains(key)) {
                throw new IllegalArgumentException("The option " + option.name() + " needs the plugin "
                                                   + option.plugin() + ", which is not installed.");
            }

            if(!declared.contains(key)) {
                throw new IllegalArgumentException("The option " + option.name() + " is not valid for "
                                                   + application.description() + " in this installation.");
            }
        }
    }

    /**
     * Checks that no argument after {@link #SEPARATOR} sets a key that the command sets already, except the
     *   repeatable {@link CoreBlackboardEntries#OVERRIDES}.
     */
    private static void requireNoContradiction(final List<String> passed, final Map<String, String> originByKey) {
        for(final String argument : passed) {
            final Optional<String> key = keyOf(argument);
            final boolean isSetAlready = key.filter(originByKey::containsKey)
                                            .filter(name -> !CoreBlackboardEntries.OVERRIDES.equals(name))
                                            .isPresent();
            if(isSetAlready) {
                final String setKey = key.get();
                final String origin = originByKey.get(setKey);
                throw new IllegalArgumentException("The argument '" + argument + "' after -- sets " + setKey
                                                   + ", which " + origin + " sets already.");
            }
        }
    }

    /**
     * Checks that the application has every option that it needs.
     */
    private static void requireRequiredOptions(final LauncherApplication application,
                                               final Set<LauncherOption> options) {
        for(final LauncherOption option : LauncherOptions.requiredFor(application)) {
            if(!options.contains(option)) {
                throw new IllegalArgumentException("The option " + option.synopsis() + " is required for "
                                                   + application.description() + ".");
            }
        }
    }

    /**
     * Checks that every option is valid for the application.
     */
    private static void requireValidOptions(final LauncherApplication application,
                                            final Set<LauncherOption> options) {
        for(final LauncherOption option : options) {
            if(!option.isValidFor(application)) {
                final String valid = descriptionsFor(option);
                throw new IllegalArgumentException("The option " + option.name() + " is not valid for "
                                                   + application.description() + ". It is valid for " + valid
                                                   + ".");
            }
        }
    }

    /**
     * Checks the values of the given options that the launcher can check without the installation, option by option
     *   in the order of {@link LauncherOptions#ALL}.
     *
     * @see #requireValidValuesOf
     */
    private static void requireValidValues(final Map<LauncherOption, List<String>> options) {
        for(final LauncherOption option : LauncherOptions.ALL) {
            final List<String> values = options.getOrDefault(option, List.of());
            requireValidValuesOf(option, values);
        }
    }

    /**
     * Checks every value of the option: a value of kind {@link LauncherValueKind#INTEGER} or
     *   {@link LauncherValueKind#LONG} is such a number and at least the minimum of the option, if it has one, and a
     *   value of {@code --logging} is a logging level ({@link Blackboard#isLoggingLevel}), which also takes the
     *   offered values ({@link LauncherOption#values()}) in any case. The launcher takes any value of another option.
     *
     * @throws IllegalArgumentException with a message that names the first invalid value and the option, e.g.
     *   {@code The value '0' of --runs is no positive integer.}
     */
    static void requireValidValuesOf(final LauncherOption option, final List<String> values) {
        final Optional<String> invalidValue = values.stream()
                                                    .filter(value -> !isValidValue(option, value))
                                                    .findFirst();
        if(invalidValue.isEmpty()) {
            return;
        }

        final String value = invalidValue.get();
        final String name = option.name();
        final String invalid = invalidValueText(option);
        throw new IllegalArgumentException("The value '" + value + "' of " + name + " is " + invalid + ".");
    }

    /**
     * @return The message for an option of {@code bin/evoal} that reached Java, e.g. because EvoAl was started without
     *   {@code bin/evoal}.
     */
    private static String scriptOptionMessage(final LauncherOption option) {
        return "The option " + option.name() + " is handled by bin/evoal before Java starts. Start EvoAl with "
               + "bin/evoal.";
    }

    /**
     * Selects the application of the command by the extension of its first value and by the options that select an
     *   application.
     *
     * @throws IllegalArgumentException if the extension is unknown.
     */
    private static LauncherApplication selectApplication(final LauncherCommand command,
                                                         final String firstValue,
                                                         final Set<LauncherOption> options) {
        final List<LauncherApplication> candidates = command.applications()
                                                            .stream()
                                                            .filter(application -> startsFile(application, firstValue))
                                                            .toList();
        if(candidates.isEmpty()) {
            final String message = unknownExtensionMessage(command, firstValue);
            throw new IllegalArgumentException(message);
        }

        final Set<String> optionNames = options.stream()
                                               .map(LauncherOption::name)
                                               .collect(Collectors.toSet());
        final Optional<LauncherApplication> selected = candidates.stream()
                                                                 .filter(application -> isSelected(application,
                                                                                                   optionNames))
                                                                 .findFirst();

        return selected.orElseGet(() -> candidates.stream()
                                                  .filter(application -> application.selectingOption() == null)
                                                  .findFirst()
                                                  .orElseThrow());
    }

    /**
     * @return The index of {@link #SEPARATOR}, the number of arguments without it.
     */
    private static int separatorIndex(final List<String> arguments) {
        final int separator = arguments.indexOf(SEPARATOR);

        return separator < 0 ? arguments.size() : separator;
    }

    /**
     * @return Whether the command starts the application for the file: its extension matches, or the application
     *   has none.
     */
    private static boolean startsFile(final LauncherApplication application, final String file) {
        final String extension = application.extension();

        return extension == null || file.endsWith(extension);
    }

    /**
     * @return The message for a first argument that names no command, see {@link #isUnknownCommand}.
     */
    static String unknownCommandMessage(final List<String> arguments) {
        final String first = arguments.getFirst();
        final String name = optionNameOf(first);
        final Optional<LauncherOption> option = LauncherOptions.named(name);
        if(option.isPresent()) {
            final LauncherOption found = option.get();

            return optionBeforeCommandMessage(found);
        }

        final String commands = LauncherCommand.ALL.stream()
                                                   .map(LauncherCommand::name)
                                                   .collect(Collectors.joining(", "));

        return "'" + first + "' is no command of EvoAl. The commands are " + commands
               + ", and the -B form starts with -B<key>=<value>. Run evoal --help for the usage.";
    }

    /**
     * @return The message for a file whose extension selects no application of the command.
     */
    private static String unknownExtensionMessage(final LauncherCommand command, final String file) {
        final String extensions = command.applications()
                                         .stream()
                                         .filter(application -> application.selectingOption() == null)
                                         .map(application -> application.extension() + " (" + application.kind()
                                                             + ")")
                                         .collect(Collectors.joining(", "));

        return "evoal " + command.name() + " cannot start '" + file + "': its extension is none of " + extensions
               + ".";
    }

    /**
     * @return The message for an unknown option, with the closest options of the launcher.
     */
    private static String unknownOptionMessage(final LauncherCommand command, final String name) {
        final String message = "The option '" + name + "' is unknown for evoal " + command.name() + ".";
        final Comparator<String> byDistance = Comparator.comparingInt(known -> CommandlineArguments.distance(name,
                                                                                                            known));
        final Optional<String> proposal = LauncherOptions.ALL.stream()
                                                             .map(LauncherOption::name)
                                                             .filter(known -> isClose(name, known))
                                                             .min(byDistance);
        if(proposal.isPresent()) {
            return message + " Did you mean " + proposal.get() + "?";
        }

        return message + " Run evoal " + command.name() + " --help for its options.";
    }

    /**
     * @return The version line of {@code evoal --version}, e.g. {@code EvoAl 2026.12.0}, from the version of the
     *   module.
     */
    static String versionText(final Module module) {
        final ModuleDescriptor descriptor = module.getDescriptor();
        final Optional<String> version = descriptor == null ? Optional.empty() : descriptor.rawVersion();

        return "EvoAl " + version.orElse("(unknown version)");
    }
}
