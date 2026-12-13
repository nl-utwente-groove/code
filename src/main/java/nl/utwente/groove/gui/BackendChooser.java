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
package nl.utwente.groove.gui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JOptionPane;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.SwingUtilities;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.gui.action.RestartAction;
import nl.utwente.groove.gui.view.GraphBackend;
import nl.utwente.groove.util.AIGenerated;

/**
 * The Simulator's chooser of the graph-visualisation backend: a menu with an item for
 * every backend that can be chosen for after a restart, which are the backends
 * available in this session (see {@link GraphBackend#available()}). The choice is
 * stored as the user preference {@link Options#GRAPH_BACKEND_OPTION} and takes
 * effect after a restart, since the
 * backend is selected at start-up (see {@link GraphBackend#instance()}); a dialog
 * says so whenever a backend other than the one in use is chosen.
 * <p>
 * The check mark of the menu shows the backend expected to be in use after a restart,
 * which is what a choice sets. The expectation applies the selection of the start-up
 * to the backends of the next start: the preferred one if it is among them, otherwise
 * the first in the ranking. If the expected backend is not the one in use in this
 * session, the two are told apart by the suffixes {@link #AFTER_RESTART_SUFFIX} and
 * {@link #THIS_SESSION_SUFFIX} to their names.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.1, 2026-09")
@NonNullByDefault
public class BackendChooser {
    /**
     * Constructs a chooser for a given frame.
     * @param frame the Simulator frame, parent of the chooser's dialogs
     * @param restart the action restarting the Simulator, offered when a
     * backend other than the one in use is chosen
     */
    public BackendChooser(JFrame frame, RestartAction restart) {
        this.frame = frame;
        this.restart = restart;
    }

    private final JFrame frame;
    private final RestartAction restart;

    /**
     * Creates a fresh menu with the backends that can be chosen for after a restart,
     * marked as described in the class comment; the menu reflects the state at the
     * time of the call, so it should be created afresh whenever it is shown.
     * @return the menu, or {@code null} if there is nothing to choose, i.e., if
     * only one backend can be chosen
     */
    public @Nullable JMenu createMenu() {
        // the backends that can be chosen, by name and display name
        Map<String,String> choices = new LinkedHashMap<>();
        for (GraphBackend backend : GraphBackend.available()) {
            choices.put(backend.getName(), backend.getDisplayName());
        }
        if (choices.size() < 2) {
            return null;
        }
        String running = GraphBackend.instance().getName();
        String next = GraphBackend
            .selectName(List.copyOf(choices.keySet()),
                        Options.userPrefs.get(Options.GRAPH_BACKEND_OPTION, null));
        JMenu result = new JMenu(Options.GRAPH_BACKEND_OPTION);
        result.setToolTipText("A change takes effect after a restart of the Simulator");
        boolean changePending = !running.equals(next);
        for (var choice : choices.entrySet()) {
            String name = choice.getKey();
            String displayName = choice.getValue();
            boolean isRunning = name.equals(running);
            boolean isNext = name.equals(next);
            String text = displayName;
            if (changePending && isNext) {
                text += AFTER_RESTART_SUFFIX;
            } else if (changePending && isRunning) {
                text += THIS_SESSION_SUFFIX;
            }
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(text);
            item.setSelected(isNext);
            item
                .setToolTipText(isNext
                    ? (isRunning
                        ? "In use, also after a restart"
                        : "In use after a restart")
                    : (isRunning
                        ? "In use in this session; click to keep it after a restart"
                        : "Click to use after a restart"));
            item.addActionListener(e -> choose(name, displayName, isRunning));
            result.add(item);
        }
        return result;
    }

    /** Records a backend as the choice for after a restart, and says so if it is not the one in use. */
    private void choose(String name, String displayName, boolean isRunning) {
        Options.userPrefs.put(Options.GRAPH_BACKEND_OPTION, name);
        if (!isRunning) {
            // postponed until the menu has closed
            SwingUtilities.invokeLater(() -> reportChange(displayName));
        }
    }

    /**
     * Says that a change of backend takes effect after a restart, and offers
     * to restart at once if the Simulator can do so (gh #917).
     */
    private void reportChange(String displayName) {
        String message = "The graph backend is set to " + displayName
            + "; the change takes effect after a restart of the Simulator.";
        if (this.restart.isPossible()) {
            int answer = JOptionPane
                .showOptionDialog(this.frame, message, CHANGED_TITLE, JOptionPane.DEFAULT_OPTION,
                                  JOptionPane.INFORMATION_MESSAGE, null, RESTART_ANSWERS,
                                  RESTART_ANSWERS[1]);
            if (answer == 0) {
                this.restart.execute();
            }
        } else {
            JOptionPane
                .showMessageDialog(this.frame, message, CHANGED_TITLE,
                                   JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Answers to the offer to restart; the default is not to. */
    private static final String[] RESTART_ANSWERS = {"Restart Now", "Later"};

    /** Suffix to the name of the backend expected after a restart, if that is not the one in use. */
    public static final String AFTER_RESTART_SUFFIX = " (after restart)";
    /** Suffix to the name of the backend in use, if that is not the one expected after a restart. */
    public static final String THIS_SESSION_SUFFIX = " (this session)";
    /** Title of the dialog reporting a changed choice. */
    public static final String CHANGED_TITLE = "Graph backend changed";
}
