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

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.io.Reader;
import java.io.StringReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * Finds out whether a newer GROOVE release exists (gh #952), by reading the
 * update manifest {@code update.properties} of the latest release on github.
 * The release workflow writes that manifest once all installers of a release
 * are uploaded (see {@code release/github/update-manifest.sh}); a release
 * without it counts as nothing new. This class has no GUI dependencies; the
 * Simulator decides when to call it and what to show. Besides the check,
 * the class downloads an installer that the manifest names, verifying its
 * SHA-256 on the way.
 * @author Arend Rensink
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public final class UpdateCheck {
    private UpdateCheck() {
        // no instances
    }

    /**
     * Indicates if the running version takes part in the automatic check:
     * a development version or a test release does not, unless the address
     * of the manifest is overridden (see {@link #isOverridden()}).
     */
    public static boolean isApplicable() {
        return isOverridden() || !Version.isDevelopmentVersion() && !Version.isTestVersion();
    }

    /**
     * Indicates if the address of the manifest is overridden by the system
     * property {@link #MANIFEST_URL_PROPERTY}. That is meant for testing,
     * against a pre-release, so it also lifts the restriction of the
     * automatic check to release versions.
     */
    public static boolean isOverridden() {
        return System.getProperty(MANIFEST_URL_PROPERTY) != null;
    }

    /**
     * Returns the address of the update manifest: that of the latest release,
     * unless the system property {@link #MANIFEST_URL_PROPERTY} overrides it,
     * for instance to test against the manifest of a pre-release.
     * @throws IOException if the overriding address is malformed
     */
    public static URI getManifestURI() throws IOException {
        String result = System.getProperty(MANIFEST_URL_PROPERTY);
        if (result == null) {
            result = DEFAULT_MANIFEST_URL;
        }
        try {
            return new URI(result);
        } catch (URISyntaxException exc) {
            throw new IOException(String
                .format("Malformed value '%s' of property %s", result, MANIFEST_URL_PROPERTY), exc);
        }
    }

    /**
     * Fetches and parses the update manifest at a given address.
     * @return the manifest, or {@code null} if there is none (HTTP 404), as
     * is the case for a release whose installers are not all uploaded yet
     * @throws IOException if the manifest cannot be fetched (offline, timeout,
     * any other HTTP status) or is malformed
     * @throws InterruptedException if the calling thread is interrupted
     * while waiting for the response
     */
    public static @Nullable Manifest fetch(URI uri) throws IOException, InterruptedException {
        // the download address of a release asset redirects to the storage
        // that holds it
        try (HttpClient client = HttpClient
            .newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()) {
            HttpRequest request = HttpRequest
                .newBuilder(uri)
                .timeout(TIMEOUT)
                .header("User-Agent", "GROOVE/" + Version.NUMBER)
                .GET()
                .build();
            HttpResponse<String> response
                = client.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status == 404) {
                return null;
            }
            if (status != 200) {
                throw new IOException(String
                    .format("Fetching %s yielded HTTP status %d", uri, status));
            }
            // the installers are assets of the release of this manifest
            return parse(new StringReader(response.body()), uri);
        }
    }

    /**
     * Parses an update manifest.
     * @throws IOException if the manifest cannot be read, or has no
     * well-formed version
     */
    public static Manifest parse(Reader reader) throws IOException {
        return parse(reader, DEFAULT_BASE);
    }

    /**
     * Parses an update manifest, resolving the asset names of its installers
     * against a given address: that of the manifest itself, since the
     * installers are assets of the same release.
     * An installer entry without a well-formed asset name or SHA-256 is left
     * out, rather than failing the whole manifest: the user then still hears
     * of the release, and is pointed to its page.
     * @throws IOException if the manifest cannot be read, or has no
     * well-formed version
     */
    public static Manifest parse(Reader reader, URI base) throws IOException {
        Properties props = new Properties();
        props.load(reader);
        String version = props.getProperty(VERSION_KEY);
        if (version == null || !VERSION_PATTERN.matcher(version).matches()) {
            throw new IOException(String
                .format("Update manifest has no well-formed version: %s", version));
        }
        String page = props.getProperty(PAGE_KEY);
        URI pageURI = DEFAULT_PAGE;
        if (page != null) {
            try {
                pageURI = new URI(page);
            } catch (URISyntaxException exc) {
                throw new IOException(String
                    .format("Update manifest has a malformed release page '%s'", page), exc);
            }
        }
        Map<String,Installer> installers = new LinkedHashMap<>();
        for (String key : props.stringPropertyNames().stream().sorted().toList()) {
            if (!key.startsWith(INSTALLER_PREFIX) || key.endsWith(SHA256_SUFFIX)) {
                continue;
            }
            String platform = key.substring(INSTALLER_PREFIX.length());
            String name = props.getProperty(key);
            String sha256 = props.getProperty(key + SHA256_SUFFIX);
            if (name == null || !ASSET_PATTERN.matcher(name).matches() || sha256 == null
                || !SHA256_PATTERN.matcher(sha256).matches()) {
                continue;
            }
            installers.put(platform, new Installer(name, base.resolve(name), sha256));
        }
        return new Manifest(version, pageURI, Collections.unmodifiableMap(installers));
    }

    /**
     * Returns the manifest key of the installer of a given type for the
     * running platform, of the form {@code <os>-<arch>.<type>}, or
     * {@code null} if the operating system or architecture is not one that
     * GROOVE has installers for.
     * @param type the file type of the installer, such as {@code msi}
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static @Nullable String platformKey(String type) {
        return platformKey(System.getProperty("os.name", ""), System.getProperty("os.arch", ""),
                           type);
    }

    /**
     * Returns the manifest key of the installer of a given type for a given
     * operating system and architecture, as the system properties
     * {@code os.name} and {@code os.arch} name them, or {@code null} if they
     * are not ones that GROOVE has installers for. A pure function, for testing.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static @Nullable String platformKey(String osName, String osArch, String type) {
        String lowerName = osName.toLowerCase(Locale.ROOT);
        String os;
        if (lowerName.startsWith("windows")) {
            os = "windows";
        } else if (lowerName.startsWith("mac")) {
            os = "macos";
        } else if (lowerName.startsWith("linux")) {
            os = "linux";
        } else {
            return null;
        }
        String arch = switch (osArch.toLowerCase(Locale.ROOT)) {
        case "amd64", "x86_64" -> "x64";
        case "aarch64", "arm64" -> "aarch64";
        default -> null;
        };
        return arch == null
            ? null
            : os + "-" + arch + "." + type;
    }

    /**
     * Returns the file type of the installer that made the running
     * installation, given that it is one (see {@code jpackage.app-path}),
     * or {@code null} if the operating system is not one that GROOVE has
     * installers for.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static @Nullable String installerType() {
        return installerType(System.getProperty("os.name", ""), Files.exists(DPKG_ENTRY));
    }

    /**
     * Returns the file type of the installer that made an installation on a
     * given operating system, or {@code null} if it is not one that GROOVE
     * has installers for. On Linux, the installation came from the
     * {@code .deb} if dpkg knows the package, and from the {@code .rpm}
     * otherwise, these being the only Linux installers. A pure function,
     * for testing.
     * @param osName the operating system, as {@code os.name} names it
     * @param dpkg whether dpkg has the GROOVE package installed
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static @Nullable String installerType(String osName, boolean dpkg) {
        String lowerName = osName.toLowerCase(Locale.ROOT);
        if (lowerName.startsWith("windows")) {
            return "msi";
        } else if (lowerName.startsWith("mac")) {
            return "dmg";
        } else if (lowerName.startsWith("linux")) {
            return dpkg
                ? "deb"
                : "rpm";
        } else {
            return null;
        }
    }

    /**
     * Returns the directory to which installers are downloaded: a
     * directory of the user's own, so that nobody else can replace an
     * installer between its verification and its use.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static Path downloadDir() {
        return downloadDir(System.getProperty("os.name", ""),
                           System.getProperty("java.io.tmpdir", "."),
                           System.getProperty("user.home", "."), System.getenv("XDG_CACHE_HOME"));
    }

    /**
     * Returns the directory to which installers are downloaded on a given
     * operating system. On Windows and macOS that is a subdirectory of the
     * temporary directory, which there is the user's own. On Linux the
     * temporary directory is shared by all users, any of whom could create
     * the subdirectory first and so own what is downloaded into it; the
     * directory is therefore one in the user's cache directory. A pure
     * function, for testing.
     * @param osName the operating system, as {@code os.name} names it
     * @param tmpDir the temporary directory
     * @param home the user's home directory
     * @param xdgCache the value of {@code XDG_CACHE_HOME}, if it is set
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static Path downloadDir(String osName, String tmpDir, String home,
                                   @Nullable String xdgCache) {
        Path parent;
        if (!osName.toLowerCase(Locale.ROOT).startsWith("linux")) {
            parent = Path.of(tmpDir);
        } else if (xdgCache != null && xdgCache.startsWith("/")) {
            // the specification has a relative value ignored
            parent = Path.of(xdgCache);
        } else {
            parent = Path.of(home, ".cache");
        }
        return parent.resolve(DOWNLOAD_DIR);
    }

    /**
     * Downloads an installer to a given file, verifying its SHA-256. The
     * download goes to a temporary file next to the target, which is renamed
     * to the target only once its hash is verified, and deleted otherwise; a
     * failed download thus never leaves a file at the target. The download
     * fails if the response does not start within {@link #TIMEOUT}, or if
     * no data arrives for {@link #STALL_TIMEOUT}; its total duration is not
     * bounded.
     * @param installer the installer to download
     * @param target the file to download to; replaced if it exists
     * @param progress told of the progress of the download, and asked whether
     * to go on
     * @throws IOException if the download fails, is cancelled (an
     * {@link InterruptedIOException}), or has the wrong hash
     * @throws InterruptedException if the calling thread is interrupted
     * while waiting for the response
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static void download(Installer installer, Path target,
                                Progress progress) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient
            .newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()) {
            // no request timeout: from JDK 26 on it covers the response body
            // as well, and would end every download that takes longer
            HttpRequest request = HttpRequest
                .newBuilder(installer.uri())
                .header("User-Agent", "GROOVE/" + Version.NUMBER)
                .GET()
                .build();
            HttpResponse<InputStream> response = awaitResponse(client
                .sendAsync(request, HttpResponse.BodyHandlers.ofInputStream()), progress);
            try (InputStream in = response.body()) {
                int status = response.statusCode();
                if (status != 200) {
                    throw new IOException(String
                        .format("Downloading %s yielded HTTP status %d", installer.uri(), status));
                }
                long length = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                save(in, length, target, installer.sha256(), progress);
            }
        }
    }

    /**
     * Waits for the start of a response, for at most {@link #TIMEOUT},
     * asking meanwhile whether to go on.
     * @throws IOException if the request fails, is cancelled (an
     * {@link InterruptedIOException}) or gets no response in time
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static <T> HttpResponse<T> awaitResponse(CompletableFuture<HttpResponse<T>> future,
                                                     Progress progress) throws IOException,
                                                                        InterruptedException {
        long start = System.nanoTime();
        boolean done = false;
        try {
            while (true) {
                try {
                    HttpResponse<T> result = future.get(POLL.toMillis(), TimeUnit.MILLISECONDS);
                    done = true;
                    return result;
                } catch (TimeoutException exc) {
                    if (!progress.update(0, -1)) {
                        throw new InterruptedIOException("Download cancelled");
                    }
                    if (System.nanoTime() - start >= TIMEOUT.toNanos()) {
                        throw new HttpTimeoutException(String
                            .format("No response within %d seconds", TIMEOUT.toSeconds()));
                    }
                }
            }
        } catch (ExecutionException exc) {
            throw exc.getCause() instanceof IOException cause
                ? cause
                : new IOException(exc.getCause());
        } finally {
            if (!done) {
                future.cancel(true);
            }
        }
    }

    /**
     * Copies a stream to a given file, verifying its SHA-256, and failing
     * if no data arrives for {@link #STALL_TIMEOUT}.
     * @see #save(InputStream, long, Path, String, Progress, Duration)
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static void save(InputStream in, long length, Path target, String sha256,
                            Progress progress) throws IOException {
        save(in, length, target, sha256, progress, STALL_TIMEOUT);
    }

    /**
     * Copies a stream to a given file, verifying its SHA-256. The copy goes
     * to a temporary file next to the target, which is renamed to the target
     * only once its hash is verified, and deleted otherwise. A watchdog
     * thread closes the stream if the copy is cancelled or no data arrives
     * for a given time, since a read that blocks can do neither by itself.
     * @param in the stream to copy; closing it has to end a blocked read
     * @param length the expected length of the stream, or {@code -1} if unknown
     * @param target the file to copy to; replaced if it exists
     * @param sha256 the expected SHA-256 of the stream, in hexadecimal
     * @param progress told of the progress of the copy, and asked whether to
     * go on
     * @param stall the time without data after which the copy fails
     * @throws IOException if the copy fails, stalls, is cancelled (an
     * {@link InterruptedIOException}), or has the wrong hash
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static void save(InputStream in, long length, Path target, String sha256,
                            Progress progress, Duration stall) throws IOException {
        Path part = target.resolveSibling(target.getFileName() + ".part");
        boolean done = false;
        AtomicLong count = new AtomicLong();
        AtomicReference<@Nullable IOException> abort = new AtomicReference<>();
        Thread watchdog = new Thread(() -> watch(in, length, count, progress, stall, abort),
            "GROOVE update watchdog");
        watchdog.setDaemon(true);
        try {
            MessageDigest digest = newDigest();
            // a link at the place of the temporary file is not followed: it
            // would have the download overwrite whatever it points to
            try (OutputStream out = Files
                .newOutputStream(part, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                                 StandardOpenOption.TRUNCATE_EXISTING, LinkOption.NOFOLLOW_LINKS)) {
                byte[] buffer = new byte[64 * 1024];
                if (!progress.update(0, length)) {
                    throw new InterruptedIOException("Download cancelled");
                }
                watchdog.start();
                try {
                    for (int read = in.read(buffer); read >= 0; read = in.read(buffer)) {
                        out.write(buffer, 0, read);
                        digest.update(buffer, 0, read);
                        if (!progress.update(count.addAndGet(read), length)) {
                            throw new InterruptedIOException("Download cancelled");
                        }
                    }
                } catch (IOException exc) {
                    // a read ended by the watchdog fails for the watchdog's reason
                    IOException reason = abort.get();
                    throw reason == null
                        ? exc
                        : reason;
                }
                // a stream closed by the watchdog may also just end
                IOException reason = abort.get();
                if (reason != null) {
                    throw reason;
                }
            }
            String actual = HexFormat.of().formatHex(digest.digest());
            if (!actual.equalsIgnoreCase(sha256)) {
                throw new IOException(String
                    .format("The download has SHA-256 %s instead of %s", actual, sha256));
            }
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
            done = true;
        } finally {
            watchdog.interrupt();
            if (!done) {
                Files.deleteIfExists(part);
            }
        }
    }

    /**
     * Watches over a copy until interrupted: closes the stream that is
     * copied, recording the reason, as soon as the copy is cancelled or no
     * data has arrived for a given time.
     * @param count the number of bytes copied so far
     * @param abort set to the reason for closing the stream
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static void watch(InputStream in, long length, AtomicLong count, Progress progress,
                              Duration stall, AtomicReference<@Nullable IOException> abort) {
        long seen = count.get();
        long since = System.nanoTime();
        try {
            while (true) {
                Thread.sleep(POLL.toMillis());
                long now = count.get();
                IOException reason = null;
                if (!progress.update(now, length)) {
                    reason = new InterruptedIOException("Download cancelled");
                } else if (now != seen) {
                    seen = now;
                    since = System.nanoTime();
                } else if (System.nanoTime() - since >= stall.toNanos()) {
                    reason = new IOException(String
                        .format("The download stalled: no data for %d seconds",
                                stall.toSeconds()));
                }
                if (reason != null) {
                    abort.set(reason);
                    try {
                        in.close();
                    } catch (IOException exc) {
                        // the read then fails or ends by itself
                    }
                    return;
                }
            }
        } catch (InterruptedException exc) {
            // the copy is over
        }
    }

    /** Returns a fresh SHA-256 digest, which every JDK has. */
    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exc) {
            throw Exceptions.unreachable();
        }
    }

    /** System property overriding the address of the update manifest. */
    public static final String MANIFEST_URL_PROPERTY = "groove.update.url";
    /** Address of the update manifest of the latest release. */
    public static final String DEFAULT_MANIFEST_URL
        = "https://github.com/nl-utwente-groove/code/releases/latest/download/update.properties";
    /**
     * Address against which the installers of a manifest are resolved if no
     * other is given: that of the latest release's manifest.
     */
    static private final URI DEFAULT_BASE = URI.create(DEFAULT_MANIFEST_URL);
    /** Release page used if a manifest names none. */
    static private final URI DEFAULT_PAGE
        = URI.create("https://github.com/nl-utwente-groove/code/releases/latest");
    /** Time allowed for connecting, and for the response. */
    static private final Duration TIMEOUT = Duration.ofSeconds(15);
    /** Time without data after which a download counts as stalled. */
    static private final Duration STALL_TIMEOUT = Duration.ofSeconds(30);
    /** Time between two looks at whether a download is cancelled or stalled. */
    static private final Duration POLL = Duration.ofMillis(200);
    /** Name of the directory to which installers are downloaded. */
    static private final String DOWNLOAD_DIR = "groove-update";
    /** Manifest key of the release version. */
    static private final String VERSION_KEY = "version";
    /** Manifest key of the release page address. */
    static private final String PAGE_KEY = "page";
    /**
     * The file in which dpkg lists the files of the GROOVE package; jpackage
     * names the package after the application, in lower case.
     */
    static private final Path DPKG_ENTRY = Path.of("/var/lib/dpkg/info/groove.list");
    /** Prefix of the manifest keys of installers. */
    static private final String INSTALLER_PREFIX = "installer.";
    /** Suffix of the manifest key of an installer's SHA-256. */
    static private final String SHA256_SUFFIX = ".sha256";
    /**
     * Form of an installer's asset name: a plain file name, so that resolving
     * it against the manifest's address stays within the release.
     */
    static private final Pattern ASSET_PATTERN
        = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]{0,199}");
    /** Form of a SHA-256: 64 hexadecimal digits. */
    static private final Pattern SHA256_PATTERN = Pattern.compile("[0-9a-fA-F]{64}");
    /** Form of a release version: three natural numbers, of bounded length. */
    static private final Pattern VERSION_PATTERN
        = Pattern.compile("(0|[1-9]\\d{0,8})\\.(0|[1-9]\\d{0,8})\\.(0|[1-9]\\d{0,8})");

    /**
     * The contents of an update manifest that the check uses.
     * @param version the version of the release, of the form x.y.z
     * @param page the address of the release page
     * @param installers the installers of the release, keyed by platform and
     * type as in {@link #platformKey(String)}
     */
    public record Manifest(String version, URI page, Map<String,Installer> installers) {
        /**
         * Returns the installer with a given key, as returned by
         * {@link UpdateCheck#platformKey(String)}, if the release has one.
         */
        @AIGenerated("Claude Opus 5.5, 2026-12")
        public @Nullable Installer installer(@Nullable String key) {
            return key == null
                ? null
                : installers().get(key);
        }

        /**
         * Indicates if the release of this manifest is newer than a given
         * version. A development version counts as the release it leads up to.
         * @param current a version of the form x.y.z, possibly with a
         * {@code -SNAPSHOT} suffix
         */
        public boolean isNewerThan(String current) {
            String release = current.endsWith(SNAPSHOT_SUFFIX)
                ? current.substring(0, current.length() - SNAPSHOT_SUFFIX.length())
                : current;
            return Version.compareGrammarVersions(version(), release) > 0;
        }

        /** Indicates if the release of this manifest is newer than the running one. */
        public boolean isNewer() {
            return isNewerThan(Version.NUMBER);
        }

        private static final String SNAPSHOT_SUFFIX = "-SNAPSHOT";
    }

    /**
     * An installer of a release, as an update manifest names it.
     * @param name the asset name, a plain file name
     * @param uri the download address
     * @param sha256 the SHA-256 of the installer, in hexadecimal
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public record Installer(String name, URI uri, String sha256) {
        // no further members
    }

    /** Callback for the progress of a download. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @FunctionalInterface
    public interface Progress {
        /**
         * Reports the progress of a download, and asks whether to go on.
         * Called on the downloading thread, and at regular intervals on a
         * watchdog thread as well, so that a download without progress can
         * still be cancelled; implementations have to be thread-safe.
         * @param done the number of bytes downloaded so far
         * @param total the expected number of bytes, or {@code -1} if unknown
         * @return {@code false} if the download is to be cancelled
         */
        boolean update(long done, long total);
    }
}
