/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2026 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 */
package nl.utwente.groove.util;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.ProcessBuilder.Redirect;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * Starts the running application anew, in a fresh JVM (gh #917). The command
 * is reconstructed from the way the running JVM was launched; two forms are
 * recognised:
 * <ul>
 * <li>a native installation, whose jpackage launcher sets the system property
 * {@link #APP_PATH_PROPERTY} to its own path: the launcher is run again;
 * <li>a launcher jar of a zip, started by {@code java -jar}: the same jar is
 * run with the Java of the running JVM and its JVM options, except those that
 * attach debuggers or agents.
 * </ul>
 * Any other launch, such as a launch from an IDE, is not recognised, and the
 * user has to restart by hand: a developer restarts from the IDE anyway, and
 * a half-reconstructed command would do worse than none.
 * <p>
 * The command is not given any program arguments: the Simulator reopens the
 * grammar of the previous session by itself.
 * @author Arend Rensink
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public final class Relaunch {
    private Relaunch() {
        // no instances
    }

    /**
     * Returns the command that starts the running application anew, or
     * {@code null} if the form of the launch is not recognised.
     */
    public static @Nullable List<String> command() {
        return command(System.getProperties(),
                       ManagementFactory.getRuntimeMXBean().getInputArguments());
    }

    /**
     * Returns the command that starts an application anew, given the system
     * properties and the JVM options of its launch, or {@code null} if the
     * form of the launch is not recognised. A pure function, for testing.
     * @param props the system properties of the launch
     * @param jvmArgs the options given to the JVM
     */
    public static @Nullable List<String> command(Properties props, List<String> jvmArgs) {
        String appPath = props.getProperty(APP_PATH_PROPERTY);
        if (appPath != null && !appPath.isEmpty()) {
            return List.of(appPath);
        }
        String javaHome = props.getProperty("java.home");
        String classPath = props.getProperty("java.class.path");
        String command = props.getProperty("sun.java.command");
        if (javaHome == null || classPath == null || command == null) {
            return null;
        }
        // java -jar puts the jar on the class path all by itself, and names
        // it, rather than a main class, at the start of the command
        String pathSeparator = props.getProperty("path.separator", File.pathSeparator);
        if (classPath.isEmpty() || classPath.contains(pathSeparator)
            || !classPath.toLowerCase(Locale.ROOT).endsWith(".jar")
            || !(command.equals(classPath) || command.startsWith(classPath + " "))) {
            return null;
        }
        List<String> result = new ArrayList<>();
        result.add(javaExecutable(javaHome, props.getProperty("os.name", "")));
        for (String arg : jvmArgs) {
            if (!isDebugArg(arg)) {
                result.add(arg);
            }
        }
        result.add("-jar");
        result.add(classPath);
        return result;
    }

    /**
     * Returns the Java executable to use: on Windows the one without a
     * console window, since a console-less GUI process that starts the other
     * one would open a console for it.
     */
    private static String javaExecutable(String javaHome, String osName) {
        String bin = javaHome + File.separator + "bin" + File.separator;
        return osName.startsWith("Windows")
            ? bin + "javaw.exe"
            : bin + "java";
    }

    /** Tests if a JVM option attaches a debugger or an agent. */
    private static boolean isDebugArg(String arg) {
        return arg.startsWith("-agentlib:") || arg.startsWith("-agentpath:")
            || arg.startsWith("-javaagent:") || arg.startsWith("-Xrunjdwp")
            || arg.equals("-Xdebug");
    }

    /**
     * Starts a command as a process of its own, whose output is discarded,
     * so that it does not block on a pipe that nobody reads once this JVM
     * has exited.
     * @throws IOException if the process cannot be started
     */
    public static void start(List<String> command) throws IOException {
        new ProcessBuilder(command)
            .redirectOutput(Redirect.DISCARD)
            .redirectError(Redirect.DISCARD)
            .start();
    }

    /** System property in which a jpackage launcher passes its own path. */
    public static final String APP_PATH_PROPERTY = "jpackage.app-path";
}
