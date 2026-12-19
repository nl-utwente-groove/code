/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2026
 * University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 *
 * $Id$
 */
package nl.utwente.groove.test.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nl.utwente.groove.gui.Viewer;
import nl.utwente.groove.gui.dialog.GraphPreviewDialog.GraphPreviewPanel;
import nl.utwente.groove.test.GuiTest;
import nl.utwente.groove.test.SlowTest;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.line.StringFormat;

/**
 * Asserts that the {@link Viewer} shows a graph file outside a grammar in the context
 * of the grammar given by its grammar option (gh #968).
 * Uses the user-display sample: the display string of a user value in its start graph
 * is known only in the context of that grammar.
 * <p>
 * Excluded from the default test run via the {@link SlowTest} and
 * {@link GuiTest} categories, and skipped in headless environments.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
@Tag(SlowTest.TAG)
@Tag(GuiTest.TAG)
public class ViewerGuiTest {
    /** Location of the fixture grammar. */
    private static final String GRAMMAR = "junit/samples/user-display.gps";
    /** Display string of the user value in the start graph of the fixture grammar. */
    private static final String DISPLAY = "walk <x/y>";

    /** Without the option, the graph is shown by itself; with it, as part of the grammar. */
    @Test
    void grammarOption(@TempDir Path tmp) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
        String loose = tmp.resolve("loose.gxl").toString();
        Files.copy(Path.of(GRAMMAR, "start.gst"), Path.of(loose));
        String plain = view(loose);
        assertFalse(plain.contains(DISPLAY), plain);
        String inContext = view("-g", GRAMMAR, loose);
        assertTrue(inContext.contains(DISPLAY), inContext);
        // the grammar that contains the graph is found without the option
        String contained = view(Path.of(GRAMMAR, "start.gst").toString());
        assertTrue(contained.contains(DISPLAY), contained);
    }

    /** Runs the viewer with given arguments, closes its window and returns
     * the node labels that were shown in it. */
    private String view(String... args) throws Exception {
        Viewer.execute(args);
        var result = new String[1];
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                var panel = window.isShowing()
                    ? findPanel(window)
                    : null;
                if (panel != null) {
                    result[0] = getLabels(panel);
                    // a canvas without context registers with the global display options
                    panel.getCanvas().removeListeners();
                    window.dispose();
                }
            }
        });
        var labels = result[0];
        assertNotNull(labels, "viewer shows no graph");
        return labels;
    }

    /** Returns the text of the labels of all nodes shown on a given panel. */
    private String getLabels(GraphPreviewPanel panel) {
        var model = panel.getCanvas().getViewModel();
        assertNotNull(model);
        return model
            .getCells()
            .stream()
            .map(c -> c.getVisuals().getLabel().toString(StringFormat.instance()).toString())
            .collect(Collectors.joining("\n"));
    }

    /** Recursively searches a component tree for the panel showing the graph. */
    private @Nullable GraphPreviewPanel findPanel(Component comp) {
        if (comp instanceof GraphPreviewPanel result) {
            return result;
        }
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                var result = findPanel(child);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }
}
