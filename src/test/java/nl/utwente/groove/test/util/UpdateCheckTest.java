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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.StringReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.UpdateCheck;
import nl.utwente.groove.util.UpdateCheck.Installer;
import nl.utwente.groove.util.UpdateCheck.Manifest;

/**
 * Tests the parsing, the version comparison and the hash-checked download
 * of {@link UpdateCheck}.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
@SuppressWarnings("javadoc")
public class UpdateCheckTest {
    /** A manifest as release/github/update-manifest.sh writes it. */
    @Test
    public void testParseFull() throws IOException {
        Manifest m = parse("""
            # GROOVE update manifest; see release/README.md
            format=1
            version=8.1.0
            page=https://github.com/nl-utwente-groove/code/releases/tag/release-8_1_0
            installer.windows-x64.msi=groove-8_1_0-windows-x64.msi
            installer.windows-x64.msi.sha256=e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
            """);
        assertEquals("8.1.0", m.version());
        assertEquals(URI
            .create("https://github.com/nl-utwente-groove/code/releases/tag/release-8_1_0"),
                     m.page());
        assertEquals(1, m.installers().size());
        Installer msi = m.installer("windows-x64.msi");
        assertNotNull(msi);
        assertEquals("groove-8_1_0-windows-x64.msi", msi.name());
        assertEquals(EMPTY_SHA256, msi.sha256());
        // resolved against the manifest of the latest release
        assertEquals(URI
            .create("https://github.com/nl-utwente-groove/code/releases/latest/download/groove-8_1_0-windows-x64.msi"),
                     msi.uri());
        assertNull(m.installer("macos-aarch64.dmg"));
        assertNull(m.installer(null));
    }

    /** The installers are assets of the release whose manifest is read. */
    @Test
    public void testParseBase() throws IOException {
        URI base = URI
            .create("https://github.com/nl-utwente-groove/code/releases/download/release-99_0_9/update.properties");
        Manifest m = UpdateCheck.parse(new StringReader("""
            version=99.0.9
            installer.windows-x64.msi=groove-99_0_9-windows-x64.msi
            installer.windows-x64.msi.sha256=%s
            """.formatted(EMPTY_SHA256)), base);
        Installer msi = m.installer("windows-x64.msi");
        assertNotNull(msi);
        assertEquals(URI
            .create("https://github.com/nl-utwente-groove/code/releases/download/release-99_0_9/groove-99_0_9-windows-x64.msi"),
                     msi.uri());
    }

    /** Malformed installer entries are left out; the manifest stays valid. */
    @Test
    public void testParseMalformedInstallers() throws IOException {
        Manifest m = parse("""
            version=8.1.0
            installer.windows-x64.msi=groove-8_1_0-windows-x64.msi
            installer.linux-x64.deb=groove-8_1_0-linux-x64.deb
            installer.linux-x64.deb.sha256=abc
            installer.linux-x64.rpm=../../evil.rpm
            installer.linux-x64.rpm.sha256=%1$s
            installer.macos-aarch64.dmg=https://elsewhere.org/x.dmg
            installer.macos-aarch64.dmg.sha256=%1$s
            installer.macos-x64.dmg=groove-8_1_0-macos-x64.dmg
            installer.macos-x64.dmg.sha256=%1$s
            """.formatted(EMPTY_SHA256));
        assertEquals(1, m.installers().size());
        assertNotNull(m.installer("macos-x64.dmg"));
    }

    @Test
    public void testPlatformKey() {
        assertEquals("windows-x64.msi", UpdateCheck.platformKey("Windows 11", "amd64", "msi"));
        assertEquals("macos-aarch64.dmg", UpdateCheck.platformKey("Mac OS X", "aarch64", "dmg"));
        assertEquals("linux-x64.deb", UpdateCheck.platformKey("Linux", "amd64", "deb"));
        assertNull(UpdateCheck.platformKey("Windows 11", "x86", "msi"));
        assertNull(UpdateCheck.platformKey("SunOS", "amd64", "pkg"));
    }

    @Test
    public void testInstallerType() {
        assertEquals("msi", UpdateCheck.installerType("Windows 11", false));
        assertEquals("dmg", UpdateCheck.installerType("Mac OS X", false));
        assertEquals("deb", UpdateCheck.installerType("Linux", true));
        assertEquals("rpm", UpdateCheck.installerType("Linux", false));
        assertNull(UpdateCheck.installerType("FreeBSD", false));
    }

    /** A copy with the right hash lands at the target, and nothing else does. */
    @Test
    public void testSaveVerified(@TempDir Path dir) throws IOException {
        Path target = dir.resolve("groove.msi");
        Files.writeString(target, "an earlier download");
        long[] last = {-1};
        UpdateCheck.save(stream(CONTENT), CONTENT.length(), target, CONTENT_SHA256, (done, total) -> {
            assertEquals(CONTENT.length(), total);
            last[0] = done;
            return true;
        });
        assertEquals(CONTENT, Files.readString(target));
        assertEquals(CONTENT.length(), last[0]);
        try (var files = Files.list(dir)) {
            assertEquals(1, files.count());
        }
        // case is irrelevant
        UpdateCheck.save(stream(""), -1, target, EMPTY_SHA256.toUpperCase(), (d, t) -> true);
        assertEquals("", Files.readString(target));
    }

    /** A copy with the wrong hash is deleted, and leaves the target alone. */
    @Test
    public void testSaveMismatch(@TempDir Path dir) throws IOException {
        Path target = dir.resolve("groove.msi");
        Files.writeString(target, "an earlier download");
        assertThrows(IOException.class, () -> UpdateCheck
            .save(stream(CONTENT + "!"), -1, target, CONTENT_SHA256, (d, t) -> true));
        assertEquals("an earlier download", Files.readString(target));
        Files.delete(target);
        assertThrows(IOException.class, () -> UpdateCheck
            .save(stream(CONTENT), -1, target, EMPTY_SHA256, (d, t) -> true));
        try (var files = Files.list(dir)) {
            assertEquals(0, files.count());
        }
    }

    /** A cancelled copy is deleted. */
    @Test
    public void testSaveCancelled(@TempDir Path dir) throws IOException {
        Path target = dir.resolve("groove.msi");
        assertThrows(InterruptedIOException.class, () -> UpdateCheck
            .save(stream(CONTENT), -1, target, CONTENT_SHA256, (done, total) -> done == 0));
        try (var files = Files.list(dir)) {
            assertEquals(0, files.count());
        }
    }

    private static ByteArrayInputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.US_ASCII));
    }

    /** Keys unknown to this version are ignored, a missing page has a default. */
    @Test
    public void testParseMinimal() throws IOException {
        Manifest m = parse("version=8.0.1\nformat=7\nsomething.new=x\n");
        assertEquals("8.0.1", m.version());
        assertTrue(m.page().toString().endsWith("/releases/latest"));
    }

    @Test
    public void testParseMalformed() {
        assertThrows(IOException.class, () -> parse("format=1\n"));
        assertThrows(IOException.class, () -> parse("version=8.1\n"));
        assertThrows(IOException.class, () -> parse("version=8.1.0-SNAPSHOT\n"));
        assertThrows(IOException.class, () -> parse("version=08.1.0\n"));
        assertThrows(IOException.class, () -> parse("version=8.1.12345678901\n"));
        assertThrows(IOException.class, () -> parse("version=8.1.0\npage=not a uri\n"));
    }

    @Test
    public void testNewer() throws IOException {
        Manifest m = parse("version=8.1.0\n");
        assertTrue(m.isNewerThan("8.0.0"));
        assertTrue(m.isNewerThan("8.0.10"));
        assertTrue(m.isNewerThan("7.9.9"));
        assertFalse(m.isNewerThan("8.1.0"));
        assertFalse(m.isNewerThan("8.1.1"));
        assertFalse(m.isNewerThan("8.10.0"));
        assertFalse(m.isNewerThan("9.0.0"));
        // a development version counts as the release it leads up to
        assertTrue(m.isNewerThan("8.0.1-SNAPSHOT"));
        assertFalse(m.isNewerThan("8.1.0-SNAPSHOT"));
        // numeric, not lexicographic
        assertTrue(parse("version=8.10.0\n").isNewerThan("8.9.0"));
    }

    private Manifest parse(String text) throws IOException {
        return UpdateCheck.parse(new StringReader(text));
    }

    /** SHA-256 of the empty string. */
    private static final String EMPTY_SHA256
        = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    /** Content of a test download. */
    private static final String CONTENT = "abc";
    /** SHA-256 of {@link #CONTENT}, from FIPS 180-2. */
    private static final String CONTENT_SHA256
        = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
}
