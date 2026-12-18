/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2023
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

import java.awt.Color;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.JComponent;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.ToolTipManager;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreePath;

import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.control.parse.CtrlDoc;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.gui.SimulatorModel;
import nl.utwente.groove.gui.SimulatorModel.Change;
import nl.utwente.groove.util.QualName;

/**
 * The Simulator panel that shows the control program, with a button that shows
 * the corresponding control automaton.
 *
 * @author Tom Staijen
 * @version $0.9$
 */
final public class ControlDisplay extends ResourceDisplay {
    /**
     * @param simulator The Simulator the panel is added to.
     */
    ControlDisplay(Simulator simulator) {
        super(simulator, ResourceKind.CONTROL);
    }

    @Override
    protected void installListeners() {
        super.installListeners();
        getSimulatorModel().addListener(this, Change.GRAMMAR, Change.CONTROL);
    }

    @Override
    protected JComponent createInfoPanel() {
        var result = this.infoTabs = new InfoTabbedPane();
        var syntaxPanel = new TitledPanel(SYNTAX_PANE_TITLE, getDocPane(), null, true);
        // the title is that of the tab
        syntaxPanel.setTitled(false);
        result.add(syntaxPanel);
        // a control program can have expressions as arguments
        var opsPanel = new TitledPanel(Options.OPS_PANE_TITLE, this.opsList, null, true);
        opsPanel.setTitled(false);
        result.addTab(Options.OPS_PANE_TITLE, null, opsPanel, Options.OPS_PANE_TIP);
        this.userTypePanel.update(result);
        return result;
    }

    /** The info panel, once it has been created: a tabbed pane with the control syntax,
     * the built-in operators and, while there are user classes, the user types.
     */
    private @Nullable JTabbedPane infoTabs;

    /** Panel with the user types (gh #945), which is the last tab
     * of the info panel while there are user classes.
     */
    private final UserTypePanel userTypePanel = new UserTypePanel(false);

    /** List of the built-in operators (gh #945), which is the second tab of the info panel. */
    private final SyntaxList opsList = SyntaxList.createOpsList();

    @Override
    protected void buildInfoPanel() {
        // do nothing
    }

    private JTree getDocPane() {
        if (this.docPane == null) {
            this.docPane = createDocPane();
        }
        return this.docPane;
    }

    private JTree createDocPane() {
        final DefaultMutableTreeNode root = new DefaultMutableTreeNode();
        for (Map.Entry<?,? extends List<?>> docEntry : getDoc().getItemTree()
            .entrySet()) {
            DefaultMutableTreeNode node = new DefaultMutableTreeNode(docEntry.getKey());
            root.add(node);
            for (Object rule : docEntry.getValue()) {
                node.add(new DefaultMutableTreeNode(rule));
            }
        }
        final JTree result = new JTree(root) {
            @Override
            public String getToolTipText(MouseEvent evt) {
                if (getRowForLocation(evt.getX(), evt.getY()) == -1) {
                    return null;
                }
                TreePath curPath = getPathForLocation(evt.getX(), evt.getY());
                assert curPath != null : "There is a row at the location";
                Object userObject =
                    ((DefaultMutableTreeNode) curPath.getLastPathComponent()).getUserObject();
                return getToolTip(userObject);
            }
        };
        result.setRootVisible(false);
        result.setShowsRootHandles(true);
        DefaultTreeCellRenderer renderer = (DefaultTreeCellRenderer) result.getCellRenderer();
        renderer.setBackgroundNonSelectionColor(null);
        renderer.setBackgroundSelectionColor(null);
        renderer.setTextSelectionColor(null);
        renderer.setLeafIcon(null);
        renderer.setClosedIcon(null);
        renderer.setOpenIcon(null);
        result.setCellRenderer(renderer);
        ToolTipManager.sharedInstance()
            .registerComponent(result);
        result.addMouseListener(new DismissDelayer(result));
        for (int i = 0; i < root.getChildCount(); i++) {
            result
                .expandPath(new TreePath(((DefaultMutableTreeNode) root.getChildAt(i)).getPath()));
        }
        result.setBackground(null);
        return result;
    }

    private String getToolTip(Object value) {
        if (this.toolTipMap == null) {
            this.toolTipMap = getDoc().getToolTipMap();
        }
        return this.toolTipMap.get(value);
    }

    /** Tool type map for syntax help. */
    private Map<?,String> toolTipMap;

    /** The control document object. */
    private CtrlDoc getDoc() {
        if (this.doc == null) {
            this.doc = new CtrlDoc();
        }
        return this.doc;
    }

    private CtrlDoc doc;

    @Override
    protected JToolBar createListToolBar(int separation) {
        JToolBar result = super.createListToolBar(separation);
        result.add(getActions().getPreviewControlAction());
        return result;
    }

    @Override
    public void update(SimulatorModel source, SimulatorModel oldModel, Set<Change> changes) {
        super.update(source, oldModel, changes);
        var infoTabs = this.infoTabs;
        if (changes.contains(Change.GRAMMAR) && infoTabs != null) {
            // the user classes are loaded with the grammar
            this.userTypePanel.update(infoTabs);
        }
        if (suspendListening()) {
            QualName selection = source.getSelected(ResourceKind.CONTROL);
            Color background = selection == null ? null : Color.WHITE;
            getDocPane().setBackground(background);
            this.opsList.setBackground(background);
            this.userTypePanel.getTree().setBackground(background);
            activateListening();
        }
    }

    /** Documentation tree. */
    private JTree docPane;

    /** Title of the tab with the control syntax in the info panel. */
    public static final String SYNTAX_PANE_TITLE = "Control syntax";
}
