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
package nl.utwente.groove.gui.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.io.File;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.view.ViewOptions;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.util.AIGenerated;

/**
 * Tests that a graph preview dialog lets go of the display options when it is closed.
 * The canvas of the dialog registers with the options, which outlive it; a dialog that
 * stayed registered was refreshed with every later change of an option, also when the
 * grammar of its graph had been replaced by another.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-11")
public class GraphPreviewDialogTest {
    /** Location of the fixture grammar. */
    private static final String GRAMMAR = "junit/samples/ferryman.gps";
    /** Name of the file of the start graph of the fixture grammar. */
    private static final String START_GRAPH = "start.gst";

    /**
     * A dialog registers its canvas with the display options when it is made,
     * and takes it off again when its window is closed. The dialog is never
     * made visible, but it needs a display to exist at all.
     */
    @Test
    public void testClosedDialogDetachesCanvas() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
        GrammarModel grammar = Groove.loadGrammar(GRAMMAR);
        var graph = Groove.loadGraph(new File(GRAMMAR, START_GRAPH));
        var option = Options.instance().getItem(ViewOptions.SHOW_ASPECTS_OPTION);
        int before = option.getItemListeners().length;
        var dialog = new AtomicReference<GraphPreviewDialog<?>>();
        SwingUtilities.invokeAndWait(() -> dialog.set(new GraphPreviewDialog<>(grammar, graph)));
        assertTrue(option.getItemListeners().length > before,
                   "the canvas of the dialog should listen to the display options");
        SwingUtilities.invokeAndWait(() -> dialog.get().dispose());
        // the event that the window is closed is dispatched after the disposal
        SwingUtilities.invokeAndWait(() -> {
            // nothing to do but wait for it
        });
        assertEquals(before, option.getItemListeners().length,
                     "the canvas of a closed dialog should no longer listen");
    }
}
