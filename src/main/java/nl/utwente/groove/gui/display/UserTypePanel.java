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
package nl.utwente.groove.gui.display;

import javax.swing.JTabbedPane;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.tree.UserTypeTree;
import nl.utwente.groove.util.AIGenerated;

/**
 * Panel with the tree of the loaded user classes (gh #945), to be shown as
 * a tab of an info panel. The tab is there only while the tree has something to show
 * (see {@link #update(JTabbedPane, int)}).
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class UserTypePanel extends TitledPanel {
    /** Constructs a panel with a tree that shows no user classes yet.
     * @param reduced if {@code true}, the tree is in the reduced form
     * @see UserTypeTree#isReduced()
     */
    public UserTypePanel(boolean reduced) {
        this(new UserTypeTree(reduced));
    }

    /** Constructs a panel for a given tree. */
    private UserTypePanel(UserTypeTree tree) {
        super(Options.USER_TYPE_PANE_TITLE, tree, null, true);
        this.tree = tree;
        // the title is that of the tab
        setTitled(false);
    }

    /** Returns the tree in this panel. */
    public UserTypeTree getTree() {
        return this.tree;
    }

    /** The tree in this panel. */
    private final UserTypeTree tree;

    /**
     * Brings the tree up to date with the loaded user classes, and makes this panel
     * the last tab of a given info panel if the tree then has something to show,
     * or removes it from the info panel if it has not.
     * @param infoPanel the info panel that this panel is a tab of
     * @see #update(JTabbedPane, int)
     */
    public void update(JTabbedPane infoPanel) {
        update(infoPanel, -1);
    }

    /**
     * Brings the tree up to date with the loaded user classes, and makes this panel
     * a tab of a given info panel if the tree then has something to show,
     * or removes it from the info panel if it has not.
     * When the tab goes while it is selected, the tab before it is selected.
     * This is to be called at every moment at which the user classes may have changed
     * and the info panel is of interest, which is at least at every change of the grammar;
     * the tree itself tests whether it shows the current user classes
     * (see {@link UserSignature#getCatalog()}), so nothing is registered for their loading.
     * A registration would outlive the info panel.
     * @param infoPanel the info panel that this panel is a tab of
     * @param index the index at which the tab is put when it comes; if negative
     * or beyond the tabs that are there, it is put last
     */
    public void update(JTabbedPane infoPanel, int index) {
        this.tree.refresh();
        int current = infoPanel.indexOfComponent(this);
        if (this.tree.isEmpty()) {
            if (current >= 0) {
                // without this, the tab after it would be selected if there is one
                if (current > 0 && infoPanel.getSelectedIndex() == current) {
                    infoPanel.setSelectedIndex(current - 1);
                }
                infoPanel.removeTabAt(current);
            }
        } else if (current < 0) {
            if (index < 0 || index > infoPanel.getTabCount()) {
                infoPanel.add(this);
            } else {
                infoPanel.insertTab(getName(), null, this, null, index);
            }
        }
    }
}
