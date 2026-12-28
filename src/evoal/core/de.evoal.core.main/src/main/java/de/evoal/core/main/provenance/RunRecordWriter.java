package de.evoal.core.main.provenance;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeMap;
import java.util.stream.Collectors;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.provenance.RecordedOverrides;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.main.credits.InstalledJars;
import de.evoal.core.main.credits.InstalledJars.InstalledJar;

/**
 * Writes the provenance of an execution ({@link RunRecord}) into its folder:
 * <ul>
 *   <li>{@value #ENVIRONMENT}: EvoAl's version and build identity, the application and its
 *     arguments, the overrides that the application applied to its configuration file ({@link RecordedOverrides},
 *     missing without applied overrides),
 *     the seed, start and end, Java with the arguments of its virtual machine, the Node.js that read the
 *     configuration (its version, {@code null} if none did), the operating system, the {@code EVOAL_*}
 *     environment variables and every jar of the installation with its module, version and SHA-256.</li>
 *   <li>{@value #FILES}: every configuration, input and output file with its role, size and
 *     SHA-256.</li>
 *   <li>{@value #CONFIGURATION}: copies of the configuration files.</li>
 * </ul>
 * Paths are relative to the execution folder (the working directory) and the jars relative to
 *   the installation, so the record holds no absolute paths, which could contain a user name. In an override only
 *   the string literals are rewritten, since its path of the path language may start with {@code /}.
 *   For the same reason, the user and host name and {@code EVOAL_HOME} are not recorded, and the address of the
 *   JDWP agent keeps only its port. The other arguments of the JVM are recorded as they are given.
 */
@Slf4j
public final class RunRecordWriter {
    /**
     * The file with the build identity, written by the build into core.main.
     */
    public static final String BUILD_PROPERTIES = "/META-INF/evoal/build.properties";

    /**
     * The folder with the copies of the configuration files.
     */
    public static final String CONFIGURATION = "configuration";

    /**
     * The file with the environment.
     */
    public static final String ENVIRONMENT = "environment.json";

    /**
     * The environment variables that are not recorded: the installation folder is an absolute path.
     */
    private static final List<String> EXCLUDED_VARIABLES = List.of("EVOAL_HOME");

    /**
     * The file with the used files.
     */
    public static final String FILES = "files.json";

    /**
     * The start of the address of the JDWP agent, an option of {@link #JDWP_AGENTS}.
     */
    private static final String JDWP_ADDRESS = "address=";

    /**
     * The starts of the argument of the JVM that loads the JDWP agent, the current and the old form.
     */
    private static final List<String> JDWP_AGENTS = List.of("-agentlib:jdwp=", "-Xrunjdwp:");

    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    /**
     * The start of an argument with an override.
     */
    private static final String OVERRIDE_ARGUMENT = "-B" + CoreBlackboardEntries.OVERRIDES + "=";

    private RunRecordWriter() {
    }

    /**
     * @return The build identity ({@value #BUILD_PROPERTIES}), empty if the build wrote none.
     */
    private static Properties buildProperties() {
        final Properties properties = new Properties();

        try(InputStream input = RunRecordWriter.class.getResourceAsStream(BUILD_PROPERTIES)) {
            if(input != null) {
                properties.load(input);
            }
        } catch(final IOException e) {
            log.warn("Cannot read the build identity {}.", BUILD_PROPERTIES, e);
        }

        return properties;
    }

    /**
     * Copies the configuration files into the folder, keeping their paths relative to the
     *   execution folder. A file outside it goes below {@code external}, see
     *   {@link RecordedPaths#copyOf}.
     */
    static void copyConfiguration(final List<Path> configurationFiles, final RecordedPaths paths, final Path target)
            throws IOException {
        for(final Path file : configurationFiles) {
            if(!Files.isRegularFile(file)) {
                continue;
            }

            final Path relative = paths.copyOf(file);
            final Path copy = target.resolve(relative);
            Files.createDirectories(copy.getParent());
            Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * @param overrides The applied overrides as {@link RecordedOverrides} gives them, empty for none.
     * @param jvmArguments The arguments of the Java virtual machine without those of EvoAl
     *   ({@link RuntimeMXBean#getInputArguments()}), e.g. the options of {@code --jvm} of the launcher, the JDWP agent
     *   and the module path. The record keeps only the port of the address of the JDWP agent.
     * @return The environment of the execution.
     */
    static ObjectNode environment(final RunRecord record, final String application, final List<String> arguments,
                                  final List<String> overrides, final String seed, final List<String> jvmArguments,
                                  final Map<String, String> variables, final RecordedPaths paths,
                                  final List<InstalledJar> jars) {
        final ObjectNode root = NODES.objectNode();

        final ObjectNode evoal = root.putObject("evoal");
        final Properties build = buildProperties();
        evoal.put("version", InstalledJars.class.getModule().getDescriptor() == null
                             ? null
                             : InstalledJars.class.getModule().getDescriptor().rawVersion().orElse(null));
        evoal.put("commit", build.getProperty("git.commit.id"));
        evoal.put("commitTime", build.getProperty("git.commit.time"));
        final String dirty = build.getProperty("git.dirty");
        if(dirty == null) {
            evoal.putNull("dirty");
        } else {
            evoal.put("dirty", Boolean.parseBoolean(dirty));
        }

        root.put("application", application);
        final ArrayNode argumentsNode = root.putArray("arguments");
        arguments.stream()
                 .map(argument -> recordedArgument(argument, paths))
                 .forEach(argumentsNode::add);
        if(!overrides.isEmpty()) {
            final ArrayNode overridesNode = root.putArray("overrides");
            overrides.forEach(overridesNode::add);
        }
        root.put("seed", seed);
        root.put("start", record.start().toString());
        root.put("end", record.now().toString());

        final ObjectNode java = root.putObject("java");
        java.put("version", System.getProperty("java.version"));
        java.put("vendor", System.getProperty("java.vendor"));
        java.put("vm", System.getProperty("java.vm.name"));
        java.put("vmVersion", System.getProperty("java.vm.version"));
        final ArrayNode jvmArgumentsNode = java.putArray("arguments");
        jvmArguments.stream()
                    .map(argument -> recordedJvmArgument(argument, paths))
                    .forEach(jvmArgumentsNode::add);

        final ObjectNode node = root.putObject("node");
        node.put("version", record.nodeVersion().orElse(null));

        final ObjectNode os = root.putObject("os");
        os.put("name", System.getProperty("os.name"));
        os.put("version", System.getProperty("os.version"));
        os.put("architecture", System.getProperty("os.arch"));

        final ObjectNode environment = root.putObject("environment");
        new TreeMap<>(variables).forEach((name, value) -> {
            if(name.startsWith("EVOAL_") && !EXCLUDED_VARIABLES.contains(name)) {
                final String recorded = paths.rewrite(value);
                environment.put(name, recorded);
            }
        });

        final ArrayNode modules = root.putArray("modules");
        for(final InstalledJar jar : jars) {
            final ObjectNode module = modules.addObject();
            module.put("file", paths.inInstallation(jar.file()));
            module.put("module", jar.module());
            module.put("version", jar.version().orElse(null));
            module.put("sha256", sha256(jar.file()));
        }

        return root;
    }

    /**
     * @return The files with role, size and SHA-256. A file that does not exist (any more) has
     *   neither size nor hash.
     */
    static ArrayNode files(final Map<Path, RunRecord.Role> files, final RecordedPaths paths) {
        final ArrayNode array = NODES.arrayNode();

        files.forEach((file, role) -> {
            final ObjectNode node = array.addObject();
            node.put("path", paths.relative(file));
            node.put("role", role.name().toLowerCase());

            if(Files.isRegularFile(file)) {
                try {
                    node.put("size", Files.size(file));
                } catch(final IOException e) {
                    throw new UncheckedIOException(e);
                }
                node.put("sha256", sha256(file));
            } else {
                node.putNull("size");
                node.putNull("sha256");
            }
        });

        return array;
    }

    /**
     * @return The argument without absolute paths: for an override only in its string literals, see
     *   {@link RecordedPaths#rewriteOverride(String)}.
     */
    private static String recordedArgument(final String argument, final RecordedPaths paths) {
        if(!argument.startsWith(OVERRIDE_ARGUMENT)) {
            return paths.rewrite(argument);
        }

        final String override = argument.substring(OVERRIDE_ARGUMENT.length());

        return OVERRIDE_ARGUMENT + paths.rewriteOverride(override);
    }

    /**
     * @return The argument of the JVM without absolute paths, see {@link RecordedPaths#rewrite(String)}, and the JDWP
     *   agent with only the port of its address, e.g. {@code address=5005} for {@code address=buildhost:5005}.
     */
    private static String recordedJvmArgument(final String argument, final RecordedPaths paths) {
        final String rewritten = paths.rewrite(argument);
        final Optional<String> agent = JDWP_AGENTS.stream()
                                                  .filter(rewritten::startsWith)
                                                  .findFirst();
        if(agent.isEmpty()) {
            return rewritten;
        }

        final String start = agent.get();
        final String options = rewritten.substring(start.length());
        final String recordedOptions = Arrays.stream(options.split(",", -1))
                                             .map(RunRecordWriter::withoutJdwpHost)
                                             .collect(Collectors.joining(","));

        return start + recordedOptions;
    }

    /**
     * @return The SHA-256 of the file as lower-case hex.
     */
    static String sha256(final Path file) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try(InputStream fileInput = Files.newInputStream(file);
                InputStream input = new DigestInputStream(fileInput, digest)) {
                final byte [] buffer = new byte[1 << 16];
                while(input.read(buffer) >= 0) {
                    // the digest stream hashes what is read
                }
            }

            final byte [] hash = digest.digest();

            return HexFormat.of().formatHex(hash);
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot hash " + file, e);
        } catch(final NoSuchAlgorithmException e) {
            throw new IllegalStateException("The Java runtime has no SHA-256.", e);
        }
    }

    /**
     * @return The option of the JDWP agent, its address with only the port, e.g. {@code address=5005} for
     *   {@code address=[::1]:5005}. The JVM reads the port after the last colon.
     */
    private static String withoutJdwpHost(final String option) {
        final int colon = option.lastIndexOf(':');
        final boolean hasHost = option.startsWith(JDWP_ADDRESS) && colon >= 0;
        if(!hasHost) {
            return option;
        }

        final String port = option.substring(colon + 1);

        return JDWP_ADDRESS + port;
    }

    /**
     * Writes the record into its folder, or does nothing if the application named no folder.
     *
     * @param record The record.
     * @param application The name of the application ({@code core:main}).
     * @param arguments The command line arguments of EvoAl.
     * @param seed The seed of the execution, {@code null} if none was chosen.
     * @param board The blackboard of the execution, with the applied overrides ({@link RecordedOverrides}),
     *   {@code null} for none.
     */
    public static void write(final @NonNull RunRecord record, final String application,
                             final @NonNull List<String> arguments, final String seed, final Blackboard board) {
        if(record.folder().isEmpty()) {
            return;
        }

        final Path folder = record.folder().get();

        try {
            final RecordedPaths paths = RecordedPaths.ofThisExecution();
            final List<String> overrides = RecordedOverrides.of(board);
            final RuntimeMXBean runtime = ManagementFactory.getRuntimeMXBean();
            final List<String> jvmArguments = runtime.getInputArguments();
            final Map<String, String> variables = System.getenv();
            final List<InstalledJar> jars = InstalledJars.bootLayerJars();

            Files.createDirectories(folder);
            final JsonMapper mapper = JsonMapper.builder().build();

            final ObjectNode environment = environment(record, application, arguments, overrides, seed, jvmArguments,
                                                       variables, paths, jars);
            final File environmentFile = folder.resolve(ENVIRONMENT).toFile();
            mapper.writerWithDefaultPrettyPrinter().writeValue(environmentFile, environment);

            final ArrayNode files = files(record.files(), paths);
            final File filesFile = folder.resolve(FILES).toFile();
            mapper.writerWithDefaultPrettyPrinter().writeValue(filesFile, files);

            final Path configuration = folder.resolve(CONFIGURATION);
            copyConfiguration(record.configurationFiles(), paths, configuration);

            log.info("Wrote the provenance of the execution to '{}'.", paths.relative(folder));
        } catch(final Exception e) {
            // the record must not fail a run that succeeded
            log.error("Failed to write the provenance of the execution to '{}'.", folder, e);
        }
    }
}
