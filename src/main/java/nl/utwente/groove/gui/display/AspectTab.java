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

import java.beans.PropertyChangeListener;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.grammar.ResourceProperties;
import nl.utwente.groove.grammar.ResourceProperties.Key;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.dialog.PropertiesTable;
import nl.utwente.groove.gui.list.ErrorEntry;
import nl.utwente.groove.gui.look.Values;
import nl.utwente.groove.gui.tree.RuleLevelTree;
import nl.utwente.groove.gui.tree.TypeTree;
import nl.utwente.groove.gui.view.AspectGraphCanvas;
import nl.utwente.groove.gui.view.AspectGraphViewController;
import nl.utwente.groove.gui.view.AspectGraphViewModel;
import nl.utwente.groove.util.AIGenerated;

/**
 * Tab showing an aspect graph on a canvas, with the label tree and the
 * resource properties as its upper info panel. This is the common part of
 * the tab that views the graph-based resources of a display and the tab that
 * edits one of them; {@link #isEditor()} tells the two apart where the shared
 * components differ in detail.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.1, 2026-09")
abstract public class AspectTab extends ResourceTab implements GraphDisplay<@NonNull AspectGraph> {
    /** Constructs a tab for a given display. */
    protected AspectTab(ResourceDisplay display) {
        super(display);
    }

    /** Returns the graph currently shown, if any. */
    public @Nullable AspectGraph getGraph() {
        var viewModel = getViewModel();
        return viewModel == null
            ? null
            : viewModel.getGraph();
    }

    /* Selects the elements of the selected error on the canvas. */
    @Override
    protected PropertyChangeListener createErrorListener() {
        return arg -> {
            if (getViewModel() != null) {
                var entry = (ErrorEntry) arg.getNewValue();
                if (entry == null) {
                    getCanvas().clearSelection();
                } else {
                    getCanvas().selectElements(entry.getElements());
                }
            }
        };
    }

    @Override
    protected GraphPanel<@NonNull AspectGraph> getEditArea() {
        GraphPanel<@NonNull AspectGraph> result = this.editArea;
        if (result == null) {
            this.editArea = result = new GraphPanel<>(getCanvas());
            if (isEditor()) {
                result.setEnabledBackground(Values.EDITOR_BACKGROUND);
                result.initialise();
                result.setEnabled(true);
            } else {
                result.setFocusable(false);
                result.setEnabled(false);
                result.initialise();
            }
        }
        return result;
    }

    /** Graph panel of this tab. */
    private GraphPanel<@NonNull AspectGraph> editArea;

    @Override
    public GraphPanel<@NonNull AspectGraph> getGraphPanel() {
        return getEditArea();
    }

    @Override
    public final @NonNull AspectGraphCanvas getCanvas() {
        return getController().getCanvas();
    }

    @Override
    public final @NonNull AspectGraphViewController getController() {
        AspectGraphViewController result = this.controller;
        if (result == null) {
            DisplayKind kind = getDisplay().getKind();
            // the trees are built on the canvas, so the context gets them
            // only after the controller (and with it the canvas) exists
            SimulatorAspectContext context = new SimulatorAspectContext(getSimulator(), kind);
            result = this.controller = new AspectGraphViewController(context, kind.getGraphRole(), isEditor());
            context.setLabelTree(getLabelTree());
            context.setLevelTree(getLevelTree());
        }
        return result;
    }

    /** The controller of this tab's graph view. */
    private AspectGraphViewController controller;

    @Override
    public final @Nullable AspectGraphViewModel getViewModel() {
        return getCanvas().getViewModel();
    }

    @Override
    protected JTabbedPane getUpperInfoPanel() {
        JTabbedPane result = this.upperInfoPanel;
        if (result == null) {
            this.upperInfoPanel = result = new JTabbedPane();
            result.add(getLabelPanel());
            if (getResourceKind().hasProperties()) {
                var propertiesPanel = getPropertiesScrollPanel();
                result.add(propertiesPanel);
                int index = result.indexOfComponent(propertiesPanel);
                this.propertiesHeader.setText(propertiesPanel.getName());
                result.setTitleAt(index, null);
                result.setTabComponentAt(index, this.propertiesHeader);
                updatePropertiesNotable();
            }
            result.addChangeListener(createInfoListener(true));
        }
        // the tab that was selected the last time, here or in another tab of the display;
        // this is asked first, as the user types may go while they are selected
        var selected = getDisplay().getInfoTabName(true);
        // the user types come after the labels, so that these two are the first tabs
        // wherever there is a graph, and before the properties, which only a rule has
        getUserTypePanel().update(result, 1);
        // the tab that was selected may not exist here
        for (int i = 0; selected != null && i < result.getTabCount(); i++) {
            if (selected.equals(result.getComponentAt(i).getName())) {
                result.setSelectedIndex(i);
                break;
            }
        }
        return result;
    }

    /** Upper info panel of this tab. */
    private JTabbedPane upperInfoPanel;

    /**
     * Lazily creates and returns the panel with the user types (gh #945), which is
     * the tab after the labels in the upper info panel while there are user classes.
     * It is brought up to date whenever the info panel is asked for, which is at every
     * selection of this tab and at every change of the grammar.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    protected final UserTypePanel getUserTypePanel() {
        var result = this.userTypePanel;
        if (result == null) {
            this.userTypePanel = result = new UserTypePanel(false);
            if (isEditor()) {
                result.setEnabledBackground(Values.EDITOR_BACKGROUND);
            }
        }
        return result;
    }

    /** Panel with the user types of the upper info panel. */
    private @Nullable UserTypePanel userTypePanel;

    private TitledPanel getLabelPanel() {
        TitledPanel result = this.labelPanel;
        if (result == null) {
            TypeTree labelTree = getLabelTree();
            this.labelPanel = result = new TitledPanel(Options.LABEL_PANE_TITLE, labelTree,
                labelTree.createToolBar(), true);
            result.setTitled(false);
            if (isEditor()) {
                result.setEnabledBackground(Values.EDITOR_BACKGROUND);
            }
        }
        return result;
    }

    /** Label panel of this tab. */
    private TitledPanel labelPanel;

    /** Lazily creates and returns the label tree; it filters labels only when viewing. */
    public final TypeTree getLabelTree() {
        TypeTree result = this.labelTree;
        if (result == null) {
            result = this.labelTree = new TypeTree(getSimulator(), getCanvas(), !isEditor());
            // an entry with a declared user type offers to show that type
            result.setUserTypeTree(getUserTypePanel().getTree());
        }
        return result;
    }

    private TypeTree labelTree;

    /**
     * Lazily creates and returns the properties table. When editing, the table
     * is editable and its changes are passed to {@link #propertiesEdited};
     * when viewing, a double click on it opens the editor.
     */
    protected final @NonNull PropertiesTable getPropertiesPanel() {
        PropertiesTable result = this.propertiesPanel;
        if (result == null) {
            final var panel = new PropertiesTable(ResourceProperties.Key.class, isEditor());
            panel.setName(Options.PROPERTIES_PANE_TITLE);
            if (isEditor()) {
                panel.setBackground(Values.EDITOR_BACKGROUND);
                panel.getModel().addTableModelListener(e -> {
                    if (AspectTab.this.listenToPropertiesPanel) {
                        propertiesEdited(panel);
                    }
                });
            } else {
                panel.addMouseListener(new EditMouseListener());
            }
            this.propertiesPanel = result = panel;
            this.listenToPropertiesPanel = true;
        }
        return result;
    }

    /** Properties panel of this tab. */
    private PropertiesTable propertiesPanel;

    /**
     * Callback invoked when the user has edited the properties table.
     * Only called when this tab is an editor; does nothing by default.
     */
    protected void propertiesEdited(PropertiesTable panel) {
        // does nothing by default
    }

    /**
     * Loads given properties into the properties table, without passing the
     * change back through {@link #propertiesEdited}.
     * @param properties the properties to be shown
     * @param graph the graph the properties belong to, used to check them
     */
    protected final void loadProperties(ResourceProperties properties,
                                        @Nullable AspectGraph graph) {
        // get the table first as creating it sets listenToPropertiesPanel to true
        PropertiesTable panel = getPropertiesPanel();
        this.listenToPropertiesPanel = false;
        panel.setProperties(properties);
        panel.setCheckerMap(properties.getCheckers(graph));
        this.listenToPropertiesPanel = true;
    }

    /** Flag indicating if table changes should be propagated to the graph properties. */
    private boolean listenToPropertiesPanel;

    /** Lazily creates and returns the scroll pane around the properties table. */
    protected final @NonNull JScrollPane getPropertiesScrollPanel() {
        var result = this.propertiesScrollPanel;
        if (result == null) {
            var propertiesPanel = getPropertiesPanel();
            this.propertiesScrollPanel = result = new JScrollPane(propertiesPanel);
            result.setName(propertiesPanel.getName());
            result.getViewport().setBackground(propertiesPanel.getBackground());
        }
        return result;
    }

    private JScrollPane propertiesScrollPanel;

    /** Tab component of the properties tab in the upper info panel. */
    private final JLabel propertiesHeader = new JLabel();

    /** Adapts the properties header according to the notability of the properties. */
    protected final void updatePropertiesNotable() {
        var graph = getGraph();
        if (graph != null) {
            boolean notableProperties = ResourceProperties.getProperties(graph).isNotable();
            this.propertiesHeader
                .setForeground(notableProperties
                    ? Values.INFO_NORMAL_FOREGROUND
                    : Values.NORMAL_FOREGROUND);
        }
    }

    @Override
    protected void updateDirty() {
        updatePropertiesNotable();
        super.updateDirty();
    }

    @Override
    public void setPropertyKey(Key propertyKey) {
        var upperInfoPanel = getUpperInfoPanel();
        if (upperInfoPanel != null && propertyKey != null) {
            upperInfoPanel.setSelectedComponent(getPropertiesScrollPanel());
            getPropertiesPanel().setSelected(propertyKey);
        }
    }

    /* The lower info panel of a viewed rule or host graph has the built-in operators,
     * and before them the nesting levels of a rule that has any.
     */
    @Override
    protected @Nullable JComponent getLowerInfoPanel() {
        var opsList = getOpsList();
        if (opsList == null) {
            return null;
        }
        JTabbedPane result = this.lowerInfoPanel;
        if (result == null) {
            this.lowerInfoPanel = result = new JTabbedPane();
            result
                .addTab(Options.OPS_PANE_TITLE, null, new JScrollPane(opsList),
                        Options.OPS_PANE_TIP);
            result.addChangeListener(e -> levelPanelSelected());
        }
        updateLevelPanel(result);
        return result;
    }

    /** Lower info panel of this tab, if it is one in which a rule or host graph is viewed. */
    private @Nullable JTabbedPane lowerInfoPanel;

    /**
     * Lazily creates and returns the list of the built-in operators (gh #945), which is
     * in the lower info panel when viewing a rule or a host graph: an editor of either
     * has the operators in its syntax help, and a type graph does not have expressions.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    protected final @Nullable SyntaxList getOpsList() {
        var result = this.opsList;
        var kind = getResourceKind();
        if (result == null && !isEditor()
            && (kind == ResourceKind.RULE || kind == ResourceKind.HOST)) {
            this.opsList = result = SyntaxList.createOpsList();
        }
        return result;
    }

    private @Nullable SyntaxList opsList;

    /**
     * Brings the tab with the nesting levels in the lower info panel up to date with
     * the rule that is viewed: the tab is the first one, and is there only if the
     * rule has nesting levels. When it comes it is selected, unless the user has
     * selected another tab the last time it was there.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void updateLevelPanel(JTabbedPane infoPanel) {
        RuleLevelTree levelTree = getLevelTree();
        if (levelTree == null) {
            return;
        }
        var panel = this.levelPanel;
        if (panel == null) {
            this.levelPanel = panel = new TitledPanel(Options.LEVEL_PANE_TITLE, levelTree, null, true);
            // the title is that of the tab
            panel.setTitled(false);
        }
        boolean present = infoPanel.indexOfComponent(panel) >= 0;
        if (present == levelTree.hasLevels()) {
            return;
        }
        // the selection changes that this causes are not the user's
        this.levelPanelChanging = true;
        if (present) {
            infoPanel.remove(panel);
        } else {
            infoPanel.insertTab(panel.getName(), null, panel, null, 0);
            if (this.levelPanelPreferred) {
                infoPanel.setSelectedComponent(panel);
            }
        }
        this.levelPanelChanging = false;
    }

    /** Callback for a change of the selected tab of the lower info panel: records
     * whether the user has selected the nesting levels, while these are there.
     */
    private void levelPanelSelected() {
        var infoPanel = this.lowerInfoPanel;
        var panel = this.levelPanel;
        if (!this.levelPanelChanging && infoPanel != null && panel != null
            && infoPanel.indexOfComponent(panel) >= 0) {
            this.levelPanelPreferred = infoPanel.getSelectedComponent() == panel;
        }
    }

    /** Panel with the nesting levels in the lower info panel, once a rule is viewed. */
    private @Nullable TitledPanel levelPanel;
    /** Flag indicating that the tab with the nesting levels is selected when it is there. */
    private boolean levelPanelPreferred = true;
    /** Flag indicating that the tab with the nesting levels is being added or removed. */
    private boolean levelPanelChanging;

    /**
     * Lazily creates and returns the nesting-level tree, which exists only
     * when viewing a rule.
     */
    protected final @Nullable RuleLevelTree getLevelTree() {
        RuleLevelTree result = this.levelTree;
        if (result == null && !isEditor() && getResourceKind() == ResourceKind.RULE) {
            result = this.levelTree = new RuleLevelTree(getCanvas());
        }
        return result;
    }

    private RuleLevelTree levelTree;
}
