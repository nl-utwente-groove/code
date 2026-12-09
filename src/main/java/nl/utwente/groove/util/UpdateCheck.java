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
import java.io.Reader;
import java.io.StringReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Properties;
import java.util.regex.Pattern;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * Finds out whether a newer GROOVE release exists (gh #952), by reading the
 * update manifest {@code update.properties} of the latest release on github.
 * The release workflow writes that manifest once all installers of a release
 * are uploaded (see {@code release/github/update-manifest.sh}); a release
 * without it counts as nothing new. This class has no GUI dependencies; the
 * Simulator decides when to call it and what to show.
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
            return parse(new StringReader(response.body()));
        }
    }

    /**
     * Parses an update manifest.
     * @throws IOException if the manifest cannot be read, or has no
     * well-formed version
     */
    public static Manifest parse(Reader reader) throws IOException {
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
        return new Manifest(version, pageURI);
    }

    /** System property overriding the address of the update manifest. */
    public static final String MANIFEST_URL_PROPERTY = "groove.update.url";
    /** Address of the update manifest of the latest release. */
    public static final String DEFAULT_MANIFEST_URL
        = "https://github.com/nl-utwente-groove/code/releases/latest/download/update.properties";
    /** Release page used if a manifest names none. */
    static private final URI DEFAULT_PAGE
        = URI.create("https://github.com/nl-utwente-groove/code/releases/latest");
    /** Time allowed for connecting, and for the response. */
    static private final Duration TIMEOUT = Duration.ofSeconds(15);
    /** Manifest key of the release version. */
    static private final String VERSION_KEY = "version";
    /** Manifest key of the release page address. */
    static private final String PAGE_KEY = "page";
    /** Form of a release version: three natural numbers, of bounded length. */
    static private final Pattern VERSION_PATTERN
        = Pattern.compile("(0|[1-9]\\d{0,8})\\.(0|[1-9]\\d{0,8})\\.(0|[1-9]\\d{0,8})");

    /**
     * The contents of an update manifest that the check uses.
     * @param version the version of the release, of the form x.y.z
     * @param page the address of the release page
     */
    public record Manifest(String version, URI page) {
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
}
