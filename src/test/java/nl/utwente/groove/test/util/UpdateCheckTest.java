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
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nl.utwente.groove.gui.UpdateChecker;
import nl.utwente.groove.gui.UpdateChecker.Answer;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.UpdateCheck;
import nl.utwente.groove.util.UpdateCheck.Installer;
import nl.utwente.groove.util.UpdateCheck.Manifest;

/**
 * Tests the parsing, the version comparison and the hash-checked download
 * of {@link UpdateCheck}, the latter also against a local HTTP server, and
 * the pure functions of {@link UpdateChecker}.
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

    /** A link at the place of the temporary file is not written through. */
    @Test
    public void testSaveLink(@TempDir Path dir) throws IOException {
        Path target = dir.resolve("groove.deb");
        Path victim = dir.resolve("victim");
        Files.writeString(victim, "precious");
        Path part = dir.resolve("groove.deb.part");
        boolean linked;
        try {
            Files.createSymbolicLink(part, victim);
            linked = true;
        } catch (IOException | UnsupportedOperationException exc) {
            // Windows needs a privilege for this
            linked = false;
        }
        assumeTrue(linked);
        assertThrows(IOException.class, () -> UpdateCheck
            .save(stream(CONTENT), -1, target, CONTENT_SHA256, (d, t) -> true));
        assertEquals("precious", Files.readString(victim));
        assertFalse(Files.exists(target));
    }

    /** A copy without data for the given time fails, and is deleted. */
    @Test
    public void testSaveStalled(@TempDir Path dir) throws IOException {
        Path target = dir.resolve("groove.msi");
        IOException exc = assertTimeoutPreemptively(LIMIT, () -> assertThrows(IOException.class,
                                                                              () -> UpdateCheck
                                                                                  .save(new BlockedStream(),
                                                                                        -1, target,
                                                                                        CONTENT_SHA256,
                                                                                        (d, t) -> true,
                                                                                        Duration
                                                                                            .ofMillis(300))));
        assertFalse(exc instanceof InterruptedIOException);
        assertTrue(String.valueOf(exc.getMessage()).contains("stalled"));
        assertEmpty(dir);
    }

    /** A copy without data can be cancelled. */
    @Test
    public void testSaveStalledCancelled(@TempDir Path dir) throws IOException {
        Path target = dir.resolve("groove.msi");
        // the copying thread asks once, before it blocks; the watchdog then goes on asking
        AtomicInteger calls = new AtomicInteger();
        assertTimeoutPreemptively(LIMIT, () -> assertThrows(InterruptedIOException.class,
                                                            () -> UpdateCheck
                                                                .save(new BlockedStream(), -1,
                                                                      target, CONTENT_SHA256,
                                                                      (d, t) -> calls
                                                                          .incrementAndGet() < 3,
                                                                      Duration.ofMinutes(1))));
        assertEmpty(dir);
    }

    /** A manifest is fetched over HTTP; a release without one has none. */
    @Test
    public void testFetch() throws Exception {
        try (Server server = new Server()) {
            Manifest m = UpdateCheck.fetch(server.uri("/rel/update.properties"));
            assertNotNull(m);
            assertEquals("99.0.9", m.version());
            Installer msi = m.installer("windows-x64.msi");
            assertNotNull(msi);
            assertEquals(server.uri("/rel/groove.msi"), msi.uri());
            assertNull(UpdateCheck.fetch(server.uri("/none/update.properties")));
            assertThrows(IOException.class,
                         () -> UpdateCheck.fetch(server.uri("/error/update.properties")));
        }
    }

    /**
     * The installers are resolved against the address that was asked for,
     * not the one that a redirection led to: github redirects a download
     * to its storage, which has no such neighbours.
     */
    @Test
    public void testFetchRedirected() throws Exception {
        try (Server server = new Server()) {
            Manifest m = UpdateCheck.fetch(server.uri("/latest/update.properties"));
            assertNotNull(m);
            Installer msi = m.installer("windows-x64.msi");
            assertNotNull(msi);
            assertEquals(server.uri("/latest/groove.msi"), msi.uri());
        }
    }

    /** An installer is downloaded over HTTP, with or without a known length. */
    @Test
    public void testDownload(@TempDir Path dir) throws Exception {
        try (Server server = new Server()) {
            Path target = dir.resolve("groove.msi");
            Files.writeString(target, "an earlier download");
            long[] total = {0};
            UpdateCheck.download(installer(server, "/rel/groove.msi"), target, (d, t) -> {
                total[0] = t;
                return true;
            });
            assertEquals(CONTENT, Files.readString(target));
            assertEquals(CONTENT.length(), total[0]);
            // redirected, as github does
            Files.delete(target);
            UpdateCheck.download(installer(server, "/latest/groove.msi"), target, (d, t) -> true);
            assertEquals(CONTENT, Files.readString(target));
            // without a Content-Length
            Files.delete(target);
            UpdateCheck.download(installer(server, "/rel/unsized.msi"), target, (d, t) -> {
                total[0] = t;
                return true;
            });
            assertEquals(CONTENT, Files.readString(target));
            assertEquals(-1, total[0]);
            try (var files = Files.list(dir)) {
                assertEquals(1, files.count());
            }
        }
    }

    /** A failed download leaves nothing, and an earlier download alone. */
    @Test
    public void testDownloadFailed(@TempDir Path dir) throws Exception {
        try (Server server = new Server()) {
            Path target = dir.resolve("groove.msi");
            assertThrows(IOException.class, () -> UpdateCheck
                .download(installer(server, "/none/groove.msi"), target, (d, t) -> true));
            assertEmpty(dir);
            // the wrong content
            Files.writeString(target, "an earlier download");
            Installer wrong
                = new Installer("groove.msi", server.uri("/rel/groove.msi"), EMPTY_SHA256);
            assertThrows(IOException.class,
                         () -> UpdateCheck.download(wrong, target, (d, t) -> true));
            assertEquals("an earlier download", Files.readString(target));
            try (var files = Files.list(dir)) {
                assertEquals(1, files.count());
            }
        }
    }

    /** A download whose data stops arriving can be cancelled. */
    @Test
    public void testDownloadStalledCancelled(@TempDir Path dir) throws Exception {
        try (Server server = new Server()) {
            Path target = dir.resolve("groove.msi");
            // the server sends the content and then holds the connection:
            // cancel once the watchdog reports the same count again
            AtomicInteger calls = new AtomicInteger();
            assertTimeoutPreemptively(LIMIT,
                                      () -> assertThrows(InterruptedIOException.class,
                                                         () -> UpdateCheck
                                                             .download(installer(server,
                                                                                 "/rel/stalled.msi"),
                                                                       target,
                                                                       (d,
                                                                        t) -> d < CONTENT.length()
                                                                            || calls
                                                                                .incrementAndGet() < 3)));
            assertEmpty(dir);
        }
    }

    @Test
    public void testDownloadDir() {
        assertEquals(Path.of("C:\\Temp", "groove-update"), UpdateCheck
            .downloadDir("Windows 11", "C:\\Temp", "C:\\Users\\u", null));
        assertEquals(Path.of("/var/folders/x/T", "groove-update"), UpdateCheck
            .downloadDir("Mac OS X", "/var/folders/x/T", "/Users/u", null));
        // never the shared temporary directory
        assertEquals(Path.of("/home/u", ".cache", "groove-update"),
                     UpdateCheck.downloadDir("Linux", "/tmp", "/home/u", null));
        assertEquals(Path.of("/home/u", ".cache", "groove-update"),
                     UpdateCheck.downloadDir("Linux", "/tmp", "/home/u", "relative"));
        assertEquals(Path.of("/data/cache", "groove-update"),
                     UpdateCheck.downloadDir("Linux", "/tmp", "/home/u", "/data/cache"));
    }

    /** The options of the offer dialog, with and without the download. */
    @Test
    public void testAnswer() {
        assertEquals(Answer.DOWNLOAD, UpdateChecker.answer(0, true));
        assertEquals(Answer.PAGE, UpdateChecker.answer(1, true));
        assertEquals(Answer.LATER, UpdateChecker.answer(2, true));
        assertEquals(Answer.SKIP, UpdateChecker.answer(3, true));
        assertEquals(Answer.LATER, UpdateChecker.answer(-1, true));
        assertEquals(Answer.PAGE, UpdateChecker.answer(0, false));
        assertEquals(Answer.LATER, UpdateChecker.answer(1, false));
        assertEquals(Answer.SKIP, UpdateChecker.answer(2, false));
        assertEquals(Answer.LATER, UpdateChecker.answer(-1, false));
    }

    @Test
    public void testShellQuote() {
        assertEquals("/home/u/.cache/groove-update/groove-8_1_0-linux-x64.deb", UpdateChecker
            .shellQuote("/home/u/.cache/groove-update/groove-8_1_0-linux-x64.deb"));
        assertEquals("'/home/my name/x.deb'", UpdateChecker.shellQuote("/home/my name/x.deb"));
        assertEquals("'/home/o'\\''neill/$x.rpm'",
                     UpdateChecker.shellQuote("/home/o'neill/$x.rpm"));
    }

    private static void assertEmpty(Path dir) throws IOException {
        try (var files = Files.list(dir)) {
            assertEquals(0, files.count());
        }
    }

    private static Installer installer(Server server, String path) {
        return new Installer("groove.msi", server.uri(path), CONTENT_SHA256);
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

    /** Time allowed for a test that would otherwise wait for ever. */
    private static final Duration LIMIT = Duration.ofSeconds(20);

    /** A stream that has no data until it is closed, and none after. */
    private static final class BlockedStream extends InputStream {
        @Override
        public int read() throws IOException {
            try {
                this.closed.await();
            } catch (InterruptedException exc) {
                throw new InterruptedIOException();
            }
            throw new IOException("closed");
        }

        @Override
        public void close() {
            this.closed.countDown();
        }

        private final CountDownLatch closed = new CountDownLatch(1);
    }

    /**
     * A minimal HTTP server on the loopback interface, serving a manifest
     * and an installer under {@code /rel}, redirecting {@code /latest} to
     * it, and failing for anything else. A server of the JDK would need
     * the module {@code jdk.httpserver}, which GROOVE does not require.
     */
    private static final class Server implements AutoCloseable {
        Server() throws IOException {
            this.socket = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
            Thread thread = new Thread(() -> {
                try {
                    while (true) {
                        // one connection at a time
                        try (Socket connection = this.socket.accept()) {
                            handle(connection);
                        }
                    }
                } catch (IOException exc) {
                    // the server is closed
                }
            }, "test server");
            thread.setDaemon(true);
            thread.start();
        }

        URI uri(String path) {
            return URI.create("http://127.0.0.1:" + this.socket.getLocalPort() + path);
        }

        private void handle(Socket connection) {
            try (OutputStream out = connection.getOutputStream()) {
                BufferedReader in = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.US_ASCII));
                String request = in.readLine();
                if (request == null) {
                    return;
                }
                for (String line = in.readLine(); line != null && !line.isEmpty(); line
                    = in.readLine()) {
                    // skip the headers
                }
                String path = request.split(" ")[1];
                if (path.startsWith("/latest/")) {
                    String location = "/rel/" + path.substring("/latest/".length());
                    send(out, "302 Found", "Location: " + location + "\r\nContent-Length: 0", "");
                } else if (path.equals("/rel/update.properties")) {
                    String manifest = """
                        version=99.0.9
                        installer.windows-x64.msi=groove.msi
                        installer.windows-x64.msi.sha256=%s
                        """.formatted(CONTENT_SHA256);
                    send(out, "200 OK", "Content-Length: " + manifest.length(), manifest);
                } else if (path.equals("/rel/groove.msi")) {
                    send(out, "200 OK", "Content-Length: " + CONTENT.length(), CONTENT);
                } else if (path.equals("/rel/unsized.msi")) {
                    // the content ends where the connection does
                    send(out, "200 OK", "Cache-Control: no-store", CONTENT);
                } else if (path.equals("/rel/stalled.msi")) {
                    send(out, "200 OK", "Content-Length: 1000000", CONTENT);
                    this.closed.await();
                } else if (path.startsWith("/error/")) {
                    send(out, "500 Internal Server Error", "Content-Length: 0", "");
                } else {
                    send(out, "404 Not Found", "Content-Length: 0", "");
                }
            } catch (IOException | InterruptedException exc) {
                // the client has gone, or the server is closed
            }
        }

        private void send(OutputStream out, String status, String headers,
                          String body) throws IOException {
            // one request per connection
            String response = "HTTP/1.1 " + status + "\r\n" + headers
                + "\r\nConnection: close\r\n\r\n" + body;
            out.write(response.getBytes(StandardCharsets.US_ASCII));
            out.flush();
        }

        @Override
        public void close() throws IOException {
            this.closed.countDown();
            this.socket.close();
        }

        private final ServerSocket socket;
        private final CountDownLatch closed = new CountDownLatch(1);
    }
}
