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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.UpdateCheck;
import nl.utwente.groove.util.UpdateCheck.Manifest;

/** Tests the parsing and the version comparison of {@link UpdateCheck}. */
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
}
