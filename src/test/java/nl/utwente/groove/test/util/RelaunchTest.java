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
package nl.utwente.groove.test.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.util.List;
import java.util.Properties;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Relaunch;

/**
 * Tests the reconstruction of the launch command by {@link Relaunch}, over
 * synthetic system properties; nothing is started.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
@SuppressWarnings("javadoc")
public class RelaunchTest {
    @Test
    public void testInstalled() {
        Properties props = jarLaunch("Windows 11", "C:\\GROOVE\\bin\\Simulator.jar");
        props.setProperty(Relaunch.APP_PATH_PROPERTY, "C:\\Program Files\\GROOVE\\GROOVE.exe");
        // the launcher wins, and gets neither JVM options nor arguments
        assertEquals(List.of("C:\\Program Files\\GROOVE\\GROOVE.exe"),
                     Relaunch.command(props, List.of("-Xmx2g")));
    }

    @Test
    public void testJarWindows() {
        String jar = "C:\\GROOVE\\bin\\Simulator.jar";
        Properties props = jarLaunch("Windows 11", jar);
        assertEquals(List.of(bin("C:\\jdk") + "javaw.exe", "-Xmx2g", "-jar", jar),
                     Relaunch.command(props, List.of("-Xmx2g")));
    }

    @Test
    public void testJarUnixWithArgument() {
        String jar = "groove/bin/Simulator.jar";
        Properties props = jarLaunch("Linux", jar);
        // the grammar argument is not passed on: the Simulator reopens it itself
        props.setProperty("sun.java.command", jar + " my.gps");
        assertEquals(List.of(bin("C:\\jdk") + "java", "-jar", jar),
                     Relaunch.command(props, List.of()));
    }

    @Test
    public void testDebugArgsDropped() {
        String jar = "Simulator.jar";
        Properties props = jarLaunch("Linux", jar);
        List<String> jvmArgs = List
            .of("-agentlib:jdwp=transport=dt_socket,address=5005", "-Xmx1g",
                "-javaagent:yourkit.jar", "-agentpath:/x/lib.so", "-Xdebug",
                "-Xrunjdwp:transport=dt_socket", "-Dfile.encoding=UTF-8");
        assertEquals(List.of(bin("C:\\jdk") + "java", "-Xmx1g", "-Dfile.encoding=UTF-8", "-jar", jar),
                     Relaunch.command(props, jvmArgs));
    }

    @Test
    public void testUnrecognised() {
        // a main class on a class path, as from an IDE
        Properties props = jarLaunch("Linux", "a.jar" + pathSeparator("Linux") + "b.jar");
        props.setProperty("sun.java.command", "nl.utwente.groove.Simulator");
        assertNull(Relaunch.command(props, List.of()));
        // a single jar, but with a main class rather than -jar
        props = jarLaunch("Linux", "groove.jar");
        props.setProperty("sun.java.command", "nl.utwente.groove.Simulator");
        assertNull(Relaunch.command(props, List.of()));
        // a module-path launch: empty class path
        props = jarLaunch("Linux", "");
        props.setProperty("sun.java.command", "nl.utwente.groove/nl.utwente.groove.Simulator");
        assertNull(Relaunch.command(props, List.of()));
        // no launcher information at all
        assertNull(Relaunch.command(new Properties(), List.of()));
    }

    /** The properties of a {@code java -jar} launch of a given jar. */
    private Properties jarLaunch(String osName, String jar) {
        Properties result = new Properties();
        result.setProperty("os.name", osName);
        result.setProperty("java.home", "C:\\jdk");
        result.setProperty("java.class.path", jar);
        result.setProperty("path.separator", pathSeparator(osName));
        result.setProperty("sun.java.command", jar);
        return result;
    }

    /**
     * The path separator of a given operating system, rather than that of
     * the machine that runs the test: a Windows path contains the separator
     * of Unix.
     */
    private String pathSeparator(String osName) {
        return osName.startsWith("Windows")
            ? ";"
            : ":";
    }

    private String bin(String javaHome) {
        return javaHome + File.separator + "bin" + File.separator;
    }
}
