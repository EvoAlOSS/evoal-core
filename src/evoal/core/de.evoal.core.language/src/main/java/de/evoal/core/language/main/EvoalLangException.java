package de.evoal.core.language.main;

import java.util.Optional;

/**
 * A failure of the command-line tool {@code evoal-lang}, not an error in the files it checks: Node.js or the
 *   tool is missing, Node.js does not start, or the tool fails. The message says what failed and, if the tool
 *   ran, has its exit code and its standard error, but not its arguments, which name every jar of the run.
 */
public class EvoalLangException extends IllegalStateException {
    /**
     * The standard error of the tool, empty if the tool did not run.
     */
    private final String errorOutput;

    /**
     * The exit code of the tool, {@code null} if the tool did not run or did not end.
     */
    private final Integer exitCode;

    /**
     * A failure before the tool ran or ended, e.g. a missing Node.js.
     *
     * @param message What failed, e.g. the message of {@code evoal-lang.sh}.
     */
    public EvoalLangException(final String message) {
        this(message, null);
    }

    /**
     * A failure before the tool ran or ended, e.g. a Node.js that does not start.
     *
     * @param message What failed, e.g. the message of {@code evoal-lang.sh}.
     * @param cause The cause of the failure.
     */
    public EvoalLangException(final String message, final Throwable cause) {
        super(message, cause);
        this.errorOutput = "";
        this.exitCode = null;
    }

    /**
     * A failure of the tool, e.g. the exit code 2 for a module of {@code --module} that is not found.
     *
     * @param exitCode The exit code of the tool.
     * @param errorOutput The standard error of the tool, which says what failed.
     */
    public EvoalLangException(final int exitCode, final String errorOutput) {
        super(messageOf(exitCode, errorOutput));
        this.errorOutput = errorOutput.strip();
        this.exitCode = exitCode;
    }

    /**
     * @return The standard error of the tool without the line ends around it, empty if the tool did not run.
     */
    public String errorOutput() {
        return errorOutput;
    }

    /**
     * @return The exit code of the tool, empty if the tool did not run or did not end.
     */
    public Optional<Integer> exitCode() {
        return Optional.ofNullable(exitCode);
    }

    /**
     * @return The message of a failure of the tool, e.g. {@code evoal-lang failed with the exit code 2.} and the
     *   standard error in the next lines.
     */
    private static String messageOf(final int exitCode, final String errorOutput) {
        final String failure = "evoal-lang failed with the exit code " + exitCode + ".";
        if(errorOutput.isBlank()) {
            return failure;
        }

        return failure + System.lineSeparator() + errorOutput.strip();
    }
}
