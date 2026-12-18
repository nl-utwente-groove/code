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
package nl.utwente.groove.gui.tree;

import static nl.utwente.groove.util.HTMLConverter.HTML_LINEBREAK;
import static nl.utwente.groove.util.HTMLConverter.HTML_TAG;
import static nl.utwente.groove.util.HTMLConverter.NBSP;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.ToolTipManager;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.TreePath;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.grammar.type.TypeLabel;
import nl.utwente.groove.graph.Graph;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.Label;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.gui.action.ActionStore;
import nl.utwente.groove.gui.display.DismissDelayer;
import nl.utwente.groove.gui.menu.ShowHideMenu;
import nl.utwente.groove.gui.view.AspectGraphCanvas;
import nl.utwente.groove.gui.view.CellChange;
import nl.utwente.groove.gui.view.GraphCanvas;
import nl.utwente.groove.gui.view.GraphCanvasListener;
import nl.utwente.groove.gui.view.GraphViewModel;
import nl.utwente.groove.gui.view.LabelledCells;
import nl.utwente.groove.gui.view.ViewCell;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.HTMLConverter;
import nl.utwente.groove.util.Strings;
import nl.utwente.groove.util.Unicode;

/**
 * Scroll pane showing the list of labels currently appearing in the graph
 * model.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
abstract public class LabelTree<G extends Graph> extends CheckboxTree
    implements GraphCanvasListener<G>, TreeSelectionListener {
    /**
     * Constructs a label list associated with a given graph canvas. A further
     * parameter indicates if the label tree should support subtypes.
     * @param simulator the simulator whose actions the tree offers;
     *        {@code null} if the tree is shown outside a simulator
     * @param canvas the canvas with which this list is to be associated
     * @param filtering if {@code true}, the panel has checkboxes to filter labels
     */
    LabelTree(@Nullable Simulator simulator, GraphCanvas<G> canvas, boolean filtering) {
        this.simulator = simulator;
        this.canvas = canvas;
        this.filtering = filtering;
        // make sure tool tips get displayed
        ToolTipManager.sharedInstance().registerComponent(this);
        setEnabled(canvas.isEnabled());
        setLargeModel(true);
        installListeners();
    }

    @SuppressWarnings("unchecked")
    void installListeners() {
        getCanvas().addCanvasListener(this);
        getFilter().addObserver(evt -> {
            LabelTree.this.repaint();
            getCanvas().refresh((Set<ViewCell<G>>) evt.getNewValue(), false);
        });
        addMouseListener(new MyMouseListener());
    }

    @Override
    public void viewModelChanged(GraphCanvas<G> canvas, @Nullable GraphViewModel<G> oldModel,
                                 @Nullable GraphViewModel<G> newModel) {
        updateModel();
    }

    @Override
    public void selectionChanged(GraphCanvas<G> canvas) {
        clearSelection();
    }

    @Override
    protected CellRenderer createRenderer() {
        return new LabelTreeCellRenderer();
    }

    /**
     * Creates an action that, on invocation,
     * will filter all labels occurring in a given array of cells.
     */
    public @Nullable Action createFilterAction(Object[] cells) {
        if (isFiltering()) {
            return new FilterAction(cells);
        } else {
            return null;
        }
    }

    /**
     * Returns the graph canvas with which this label list is associated.
     */
    public GraphCanvas<G> getCanvas() {
        return this.canvas;
    }

    /**
     * The graph canvas permanently associated with this label list.
     */
    private final GraphCanvas<G> canvas;

    /**
     * Returns the simulator whose actions this tree offers, if any.
     */
    protected final @Nullable Simulator getSimulator() {
        return this.simulator;
    }

    /** Returns the action store of the simulator, if there is one. */
    protected final @Nullable ActionStore getActions() {
        var simulator = getSimulator();
        return simulator == null
            ? null
            : simulator.getActions();
    }

    /** The simulator to which this tree belongs; {@code null} if there is none. */
    private final @Nullable Simulator simulator;

    /**
     * Returns the view model with which this label list is associated.
     */
    public @Nullable GraphViewModel<G> getViewModel() {
        return this.viewModel;
    }

    /**
     * Returns the view model with which this label list is associated.
     */
    public GraphViewModel<G> getNonNullViewModel() {
        var result = getViewModel();
        assert result != null;
        return result;
    }

    /**
     * The view model currently being viewed by this label list.
     */
    private @Nullable GraphViewModel<G> viewModel;

    /** Returns the label filter associated with this label tree. */
    abstract LabelFilter<G,?> getFilter();

    /** Indicates if this label tree is actively filtering. */
    public boolean isFiltering() {
        return this.filtering;
    }

    /** Flag indicating if there is active filtering. */
    private final boolean filtering;

    /**
     * Returns the collection of labels and corresponding sets of cells
     * maintained by this label tree.
     */
    public Collection<LabelledCells<G>> getLabels() {
        TreeMap<LabelEntry,Set<ViewCell<G>>> treeMap = new TreeMap<>();
        for (LabelEntry entry : getFilter().getEntries()) {
            treeMap.put(entry, getFilter().getCells(entry));
        }
        var result = new ArrayList<LabelledCells<G>>();
        for (var e : treeMap.entrySet()) {
            result.add(new LabelledCells<>(e.getKey().getContent(), e.getValue()));
        }
        return result;
    }

    /**
     * Refreshes the labels according to the model,
     * if the model has changed.
     */
    public void synchroniseModel() {
        if (isModelStale()) {
            updateModel();
        }
    }

    /** Tests if the model underlying this label tree is stale w.r.t. the canvas. */
    boolean isModelStale() {
        return this.viewModel != getCanvas().getViewModel();
    }

    /**
     * Replaces the view model on which this label list is based with the
     * (supposedly new) model in the associated canvas. Gets the labels from the
     * model and adds them to this label list.
     */
    public void updateModel() {
        this.viewModel = getCanvas().getViewModel();
        clearFilter();
        if (this.viewModel != null) {
            updateFilter();
        }
        updateTree();
        setEnabled(this.viewModel != null);
    }

    /**
     * Clears the filter, in preparation to updating it from the model.
     */
    void clearFilter() {
        getFilter().clear();
    }

    /**
     * Reloads the filter from the model.
     */
    void updateFilter() {
        for (ViewCell<G> cell : getNonNullViewModel().getCells()) {
            getFilter().addCell(cell);
        }
    }

    /**
     * Updates the list from the internally kept label collection.
     */
    void updateTree() {
        // temporarily remove this component as selection listener
        removeTreeSelectionListener(this);
        getUI().uninstallUI(this);
        // remember the collapsed paths
        Set<TreeNode> collapsedNodes = new HashSet<>();
        for (int i = 0; i < getRowCount(); i++) {
            if (isCollapsed(i)) {
                TreePath path = getPathForRow(i);
                assert path != null : "Row %d is within the row count".formatted(i);
                TreeNode child = (TreeNode) path.getLastPathComponent();
                if (child.getChildCount() > 0) {
                    collapsedNodes.add(child);
                }
            }
        }
        // clear the selection first
        clearSelection();
        // clear the list
        getTopNode().removeAllChildren();
        var newNodes = fillTree();
        getModel().reload(getTopNode());
        // expand those paths that were not collapsed before
        for (TreeNode newNode : newNodes) {
            if (newNode.isLeaf()) {
                continue;
            }
            boolean expand = true;
            TreePath path = new TreePath(newNode.getPath());
            for (Object node : path.getPath()) {
                if (collapsedNodes.contains(node)) {
                    expand = false;
                    break;
                }
            }
            if (expand) {
                expandPath(path);
            }
        }
        getUI().installUI(this);
        addTreeSelectionListener(this);
    }

    /** Updates the tree from the labels in the filter,
     * and returns the set of visible top node.
     */
    abstract Collection<? extends TreeNode> fillTree();

    /**
     * Updates the label list according to the cell change.
     */
    @Override
    public void cellsChanged(GraphCanvas<G> canvas, CellChange<G> change) {
        if (processEdit(change)) {
            updateTree();
        }
    }

    /**
     * Records the changes imposed by a cell change.
     */
    private boolean processEdit(CellChange<G> change) {
        boolean result = false;
        // added cells mean added labels
        for (ViewCell<G> cell : change.inserted()) {
            result |= getFilter().addCell(cell);
        }
        for (ViewCell<G> cell : change.modified()) {
            result |= getFilter().modifyCell(cell);
        }
        // removed cells mean removed labels
        for (ViewCell<G> cell : change.removed()) {
            result |= getFilter().removeCell(cell);
        }
        return result;
    }

    /**
     * Emphasises/deemphasises cells in the associated view model, based on the list
     * selection.
     */
    @Override
    public void valueChanged(@Nullable TreeSelectionEvent e) {
        Set<ViewCell<G>> emphSet = new HashSet<>();
        TreePath[] selectionPaths = getSelectionPaths();
        if (selectionPaths != null) {
            for (TreePath selectedPath : selectionPaths) {
                Object treeNode = selectedPath.getLastPathComponent();
                if (treeNode instanceof LabelTree.LabelTreeNode) {
                    LabelEntry entry = ((LabelTreeNode) treeNode).getEntry();
                    Set<ViewCell<G>> occurrences = getFilter().getCells(entry);
                    //if (occurrences != null) {
                    emphSet.addAll(occurrences);
                    //}
                }
            }
        }
        getCanvas().select(emphSet);
    }

    /**
     * Creates a popup menu, consisting of show and hide actions.
     */
    private JPopupMenu createPopupMenu(@Nullable TreePath path) {
        JPopupMenu result = new JPopupMenu();
        addActionItems(result);
        addEntryItems(result, path);
        addFilterItems(result);
        addShowHideItems(result);
        return result;
    }

    /** Adds menu items for colouring and find/replace actions. */
    private void addActionItems(JPopupMenu result) {
        TreePath[] selectedValues = getSelectionPaths();
        ActionStore actions = getActions();
        if (selectedValues != null && selectedValues.length == 1 && actions != null) {
            result.add(actions.getFindReplaceAction());
            if (getCanvas() instanceof AspectGraphCanvas
                && actions.getSelectColorAction().isEnabled()) {
                result.add(actions.getSelectColorAction());
            }
            result.addSeparator();
        }
    }

    /** Adds menu items for the entry at which the menu is asked for.
     * This implementation adds none.
     * @param path the path of the tree node at which the menu is asked for;
     * {@code null} if it is asked for where there is no tree node
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    void addEntryItems(JPopupMenu menu, @Nullable TreePath path) {
        // no items
    }

    /** Returns a line that the tool tip of a given entry has after the description
     * of the entry.
     * This implementation has none.
     * @return the HTML-formatted line, without the tags of a document;
     * {@code null} if the tool tip has no such line
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Nullable
    String getToolTipLine(LabelEntry entry) {
        return null;
    }

    /** Adds menu items to start or stop filtering the selected paths. */
    void addFilterItems(JPopupMenu menu) {
        TreePath[] selectedValues = getSelectionPaths();
        if (isFiltering() && selectedValues != null) {
            menu.add(new FilterAction(selectedValues, true));
            menu.add(new FilterAction(selectedValues, false));
            menu.addSeparator();
        }
    }

    /** Adds menu items for graying out. */
    private void addShowHideItems(JPopupMenu result) {
        // add the show/hide menu
        JPopupMenu restMenu = new ShowHideMenu<>(this.canvas, this::getLabels).getPopupMenu();
        while (restMenu.getComponentCount() > 0) {
            result.add(restMenu.getComponent(0));
        }
    }

    /**
     * If the object to be displayed is a {@link Label}, this implementation
     * returns an HTML-formatted string with the text of the label.
     */
    @Override
    public String convertValueToText(@Nullable Object value, boolean selected, boolean expanded,
                                     boolean leaf, int row, boolean hasFocus) {
        if (value instanceof LabelTreeNode labelNode) {
            LabelEntry entry = labelNode.getEntry();
            var entryText = getText(entry);
            if (COUNT_ON_LABEL && isShowingCounts()) {
                var countText
                    = NBSP + NBSP + NBSP + "[" + getFilter().getCount(entry) + Unicode.TIMES + "]";
                entryText.append(COUNT_COLOUR_TAG.on(countText));
            }
            return HTML_TAG.on(entryText).toString();
        } else {
            return super.convertValueToText(value, selected, expanded, leaf, row, hasFocus);
        }
    }

    /**
     * Returns an HTML-formatted string indicating how a label should be
     * displayed.
     */
    protected StringBuilder getText(LabelEntry entry) {
        StringBuilder result = new StringBuilder();
        var line = entry.getLine();
        boolean specialLabelColour = false;
        if (line.toFlatString().equals(TypeLabel.NODE_LABEL_TEXT)) {
            result.append(Options.NO_LABEL_TEXT);
            specialLabelColour = true;
        } else if (entry.toString().isEmpty()) {
            result.append(Options.EMPTY_LABEL_TEXT);
            specialLabelColour = true;
        } else {
            result.append(line.toHTMLString());
        }
        if (specialLabelColour) {
            HTMLConverter.createColorTag(SPECIAL_COLOR).on(result);
        }
        return result;
    }

    /** Indicates if a given cell is entirely filtered.
     * @return {@code true} if the cell is currently visible
     */
    public boolean isIncluded(ViewCell<G> cell) {
        synchroniseModel();
        // a cell of a model that is not shown on the canvas is unknown to the filter
        // (which may even belong to another type graph), and so it is not filtered
        return cell.getViewModel() != this.viewModel || getFilter().isIncluded(cell);
    }

    /** Indicates if a given key is actively filtered.
     * @return {@code true} if the key is currently visible
     */
    public boolean isIncluded(Label key) {
        synchroniseModel();
        return getFilter().getEntry(key).isSelected();
    }

    /** Colour HTML tag for the foreground colour of special labels. */
    private static final Color SPECIAL_COLOR = Color.LIGHT_GRAY;

    /** Tree node wrapping a filter entry. */
    public static class LabelTreeNode extends TreeNode {
        /**
         * Constructs a new node, for a given filter entry.
         * @param entry The label wrapped in this node
         * @param topNode flag indicating if this is a top type node in the tree
         */
        LabelTreeNode(LabelTree<?> tree, LabelEntry entry, boolean topNode) {
            this.tree = tree;
            this.entry = entry;
            this.topNode = topNode;
        }

        @Override
        public int hashCode() {
            return this.entry.hashCode();
        }

        @Override
        public boolean equals(@Nullable Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof LabelTree.LabelTreeNode other)) {
                return false;
            }
            return this.entry.equals(other.entry);
        }

        /** Returns the label of this tree node. */
        public LabelEntry getEntry() {
            return this.entry;
        }

        /** Indicates if this node is a top label type node in the tree. */
        public final boolean isTopNode() {
            return this.topNode;
        }

        /** Returns the (possibly {@code null}) icon of this node. */
        public @Nullable Icon getIcon() {
            return null;
        }

        /** Indicates if this tree node has a node filtering checkbox. */
        @Override
        public final boolean hasCheckbox() {
            return this.tree.isFiltering() && isTopNode();
        }

        @Override
        public boolean isSelected() {
            return getEntry().isSelected();
        }

        @Override
        public void setSelected(boolean selected) {
            this.tree.getFilter().setSelected(getEntry(), selected);
        }

        @Override
        public final String toString() {
            return "Tree node for " + this.entry.toString();
        }

        private final LabelTree<?> tree;
        private final LabelEntry entry;
        private final boolean topNode;
    }

    /** Class to deal with mouse events over the label list. */
    private class MyMouseListener extends DismissDelayer {
        /**
         * Creates the listener for this tree.
         */
        MyMouseListener() {
            super(LabelTree.this);
        }

        @Override
        public void mouseReleased(@Nullable MouseEvent evt) {
            maybeShowPopup(evt);
        }

        @Override
        public void mouseClicked(@Nullable MouseEvent evt) {
            if (evt != null && evt.getClickCount() == 2) {
                TreePath path = getPathForLocation(evt.getPoint().x, evt.getPoint().y);
                if (path != null) {
                    Object treeNode = path.getLastPathComponent();
                    if (treeNode instanceof LabelTree.LabelTreeNode) {
                        LabelEntry entry = ((LabelTreeNode) treeNode).getEntry();
                        getFilter().changeSelected(entry);
                    }
                }
            }
        }

        private void maybeShowPopup(@Nullable MouseEvent evt) {
            if (evt != null && evt.isPopupTrigger()) {
                createPopupMenu(getPathForLocation(evt.getX(), evt.getY()))
                    .show(evt.getComponent(), evt.getX(), evt.getY());
            }
        }
    }

    private class FilterAction extends AbstractAction {
        FilterAction(Object[] cells) {
            super(Options.FILTER_UNSELECT_ACTION_NAME);
            this.filter = true;
            this.entries = new ArrayList<>();
            for (Object item : cells) {
                @SuppressWarnings("unchecked")
                ViewCell<G> cell = (ViewCell<G>) item;
                this.entries.addAll(getFilter().getEntries(cell));
            }
        }

        FilterAction(TreePath[] cells, boolean filter) {
            super(filter
                ? Options.FILTER_UNSELECT_ACTION_NAME
                : Options.FILTE_SELECT_ACTION_NAME);
            this.filter = filter;
            this.entries = new ArrayList<>();
            for (TreePath path : cells) {
                Object treeNode = path.getLastPathComponent();
                if (treeNode instanceof LabelTree.LabelTreeNode) {
                    LabelEntry entry = ((LabelTreeNode) treeNode).getEntry();
                    this.entries.add(entry);
                }
            }
        }

        @Override
        public void actionPerformed(@Nullable ActionEvent e) {
            getFilter().setSelected(this.entries, !this.filter);
        }

        private final boolean filter;
        private final Collection<LabelEntry> entries;
    }

    /** Adds an icon, tool tip text and label colour. */
    protected class LabelTreeCellRenderer extends CellRenderer {
        /** Constructs an empty renderer. */
        public LabelTreeCellRenderer() {
            super(LabelTree.this);
        }

        @Override
        public JComponent getTreeCellRendererComponent(@Nullable JTree tree, @Nullable Object value,
                                                       boolean sel, boolean expanded, boolean leaf,
                                                       int row, boolean hasFocus) {
            JComponent result = super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf,
                                                                   row, hasFocus);
            // set a sub- or supertype icon if the node label is a subnode
            Icon labelIcon = null;
            if (getTreeNode() instanceof LabelTreeNode entryNode) {
                var entry = entryNode.getEntry();
                var toolTipText = createToolTipText(entry);
                var toolTipLine = getToolTipLine(entry);
                if (toolTipLine != null) {
                    toolTipText.append(HTML_LINEBREAK);
                    toolTipText.append(toolTipLine);
                }
                if (toolTipText.length() != 0) {
                    result.setToolTipText(HTMLConverter.HTML_TAG.on(toolTipText).toString());
                }
                labelIcon = entryNode.getIcon();
            }
            getInner().setIcon(labelIcon);
            return result;
        }

        private StringBuilder createToolTipText(LabelEntry entry) {
            var result = new StringBuilder();
            // set tool tip text
            var occurrenceText = new StringBuilder();
            boolean showCount = !COUNT_ON_LABEL && isShowingCounts();
            if (showCount) {
                int count = getFilter().getCount(entry);
                occurrenceText.append(count);
                occurrenceText.append(" occurrence");
                if (count != 1) {
                    occurrenceText.append("s");
                }
            }
            var labelType = Strings.toUpper(entry.getToolTipDescription());
            if (isFiltering()) {
                if (entry.isSelected()) {
                    if (entry.isPassive()) {
                        result.append(labelType);
                        result.append(HTML_LINEBREAK);
                        result.append("Excluded from view if ");
                        result
                            .append(entry.isForNode()
                                ? "supertype"
                                : "source or target node");
                        result.append(" is excluded");
                        result.append(HTML_LINEBREAK);
                        result.append(occurrenceText);
                        result.append(HTML_LINEBREAK);
                        result.append("Select to actively include in view");
                    } else {
                        result.append(labelType);
                        if (showCount) {
                            result.append(HTML_LINEBREAK);
                            result.append(occurrenceText);
                        }
                        result.append(HTML_LINEBREAK);
                        result.append("Actively included in view; unselect to exclude");
                    }
                } else {
                    if (entry.isPassive()) {
                        result.append(labelType);
                        result.append(HTML_LINEBREAK);
                        result.append("Included in view if incident edge is actively included");
                        if (showCount) {
                            result.append(HTML_LINEBREAK);
                            result.append(occurrenceText);
                        }
                        result.append(HTML_LINEBREAK);
                        result.append("Unselect to actively exclude");
                    } else {
                        result.append(labelType);
                        if (showCount) {
                            result.append(HTML_LINEBREAK);
                            result.append(occurrenceText);
                        }
                        result.append(HTML_LINEBREAK);
                        result.append("Actively excluded from view; select to include");
                    }
                }
            } else {
                result.append(Strings.toUpper(labelType));
                result.append(occurrenceText);
            }
            return result;
        }
    }

    /**
     * Indicates if the occurrence counts of entries should be shown.
     * Counts are suppressed for type graphs, where every type element occurs exactly once,
     * and for rules, where the count mixes readers, erasers, creators and embargoes
     * and so carries no information (gh #959).
     */
    @AIGenerated("Claude Fable 5.1, 2026-09")
    private boolean isShowingCounts() {
        var canvas = getCanvas();
        return !canvas.hasGraphRole(GraphRole.TYPE) && !canvas.hasGraphRole(GraphRole.RULE);
    }

    /** Flag determining whether the occurrence count of entries is shown as part of the label
     * or in the tool tip text.
     */
    static private final boolean COUNT_ON_LABEL = true;
    static private final HTMLConverter.HTMLTag COUNT_COLOUR_TAG
        = HTMLConverter.createColorTag(Color.GRAY);
}