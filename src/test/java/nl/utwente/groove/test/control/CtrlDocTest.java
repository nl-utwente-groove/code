/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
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
 *
 * $Id$
 */
package nl.utwente.groove.test.control;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.Test;

import nl.utwente.groove.control.parse.CtrlDoc;
import nl.utwente.groove.util.AIGenerated;

/**
 * Tests the syntax help that {@link CtrlDoc} extracts from the comments of
 * the control grammar. The help is otherwise only built when the Simulator
 * shows its control display, so an invalid help comment would go unnoticed
 * until the GUI fails to start.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public class CtrlDocTest {
    /** Tests that all help entries of the control grammar can be formatted. */
    @Test
    public void testHelpEntries() {
        var doc = new CtrlDoc();
        assertFalse(doc.getItemTree().isEmpty());
        var tips = doc.getToolTipMap().values();
        assertFalse(tips.isEmpty());
        assertTrue(tips.stream().anyMatch(t -> t.contains("Operation of a user value")));
        assertTrue(tips.stream().anyMatch(t -> t.contains("Field of a user value")));
    }
}
