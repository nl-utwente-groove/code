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
package nl.utwente.groove.gui.display;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import javax.swing.AbstractAction;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.border.EmptyBorder;

import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.grammar.Action;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.NamedResourceModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.grammar.model.ResourceModel;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.gui.Icons;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.gui.SimulatorListener;
import nl.utwente.groove.gui.SimulatorModel;
import nl.utwente.groove.gui.SimulatorModel.Change;
import nl.utwente.groove.gui.action.CancelEditAction;
import nl.utwente.groove.gui.action.CopyAction;
import nl.utwente.groove.gui.action.EnableUniqueAction;
import nl.utwente.groove.gui.action.SaveAction;
import nl.utwente.groove.gui.action.SimulatorAction;
import nl.utwente.groove.gui.tree.ResourceTree;
import nl.utwente.groove.util.HTMLConverter;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.Severity;

/**
 * Resource display class that includes a tabbed pane,
 * with a single main tab for switching quickly between resources that are merely displayed,
 * and multiple tabs for pinned editors.
 * @author Arend Rensink
 * @version $Revision$
 */
public class ResourceDisplay extends Display implements SimulatorListener {
    /**
     * Constructs a display, for a given simulator and resource kind.
     */
    ResourceDisplay(Simulator simulator, ResourceKind resource) {
        super(simulator, DisplayKind.toDisplay(resource));
    }

    @Override
    protected void buildDisplay() {
        add(getTabPane());
    }

    /**
     * Returns the panel holding all display tabs.
     * This may or may not be the same as #getDisplayPanel().
     */
    final public JTabbedPane getTabPane() {
        if (this.tabPane == null) {
            this.tabPane = createTabPane();
        }
        return this.tabPane;
    }

    /**
     * Returns the panel holding all display tabs.
     * This may or may not be the same as #getDisplayPanel().
     */
    final protected MyTabbedPane createTabPane() {
        return new MyTabbedPane();
    }

    /** Callback method to create the resource list. */
    @Override
    protected JTree createList() {
        return new ResourceTree(this);
    }

    @Override
    protected void resetList() {
        ResourceTree list = (ResourceTree) getList();
        if (list != null) {
            list.dispose();
        }
        super.resetList();
    }

    /**
     * Callback method to creates a tool bar for the list panel.
     */
    @Override
    protected JToolBar createListToolBar() {
        return createListToolBar(-1);
    }

    /**
     * Creates a tool bar for the list panel.
     * @param separation width of the separator on the tool bar;
     * if negative, the default separator is used
     */
    protected JToolBar createListToolBar(int separation) {
        JToolBar result = Options.createToolBar();
        result.add(getNewAction());
        result.add(getEditAction());
        if (separation >= 0) {
            result.addSeparator(new Dimension(separation, 0));
        } else {
            result.addSeparator();
        }
        result.add(getCopyAction());
        result.add(getDeleteAction());
        result.add(getRenameAction());
        if (separation >= 0) {
            result.addSeparator(new Dimension(separation, 0));
        } else {
            result.addSeparator();
        }
        ResourceKind kind = getResourceKind();
        if (hasEnableButton()) {
            result.add(getEnableButton());
            if (kind == ResourceKind.HOST || kind == ResourceKind.TYPE
                || kind == ResourceKind.PROLOG || kind == ResourceKind.CONTROL) {
                result.add(getEnableUniqueAction());
            }
        }
        if (kind == ResourceKind.GROOVY) {
            result.add(getActions().getExecGroovyAction());
        }
        if (kind == ResourceKind.TYPE || kind == ResourceKind.HOST) {
            if (separation >= 0) {
                result.addSeparator(new Dimension(separation, 0));
            } else {
                result.addSeparator();
            }
            result.add(getActions().getPreviewAction(kind));
        }
        return result;
    }

    @Override
    protected JComponent createInfoPanel() {
        JPanel result = new JPanel();
        result.setLayout(new CardLayout());
        result.add(getSingleInfoPanel(), this.SINGLE_INFO_KEY);
        result.add(getSplitInfoPanel(), this.SPLIT_INFO_KEY);
        result.setBorder(null);
        return result;
    }

    /**
     * Lazily creates and returns a monolithic panel used as info panel in case there is
     * only an upper panel.
     */
    private JPanel getSingleInfoPanel() {
        JPanel result = this.singleInfoPanel;
        if (result == null) {
            this.singleInfoPanel = result = new JPanel();
            result.setLayout(new BorderLayout());
            result.setBorder(null);
        }
        return result;
    }

    /**
     * Lazily creates and returns a split panel used as info panel in case there is
     * an upper and a lower panel.
     */
    private JSplitPane getSplitInfoPanel() {
        JSplitPane result = this.splitInfoPanel;
        if (result == null) {
            this.splitInfoPanel = result = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
            result.setContinuousLayout(true);
            result.setBorder(null);
        }
        return result;
    }

    /** Adjust the info panel by retrieving upper and lower info subpanels from the selected tab. */
    protected void buildInfoPanel() {
        JComponent upperInfoPanel = null;
        JComponent lowerInfoPanel = null;
        ResourceTab tab = getSelectedTab();
        if (tab != null) {
            upperInfoPanel = tab.getUpperInfoPanel();
            lowerInfoPanel = tab.getLowerInfoPanel();
        }
        JPanel infoPanel = (JPanel) getInfoPanel();
        String key;
        if (lowerInfoPanel == null || !lowerInfoPanel.isEnabled()) {
            // if we switch from split to single, freeze the divider location
            if (upperInfoPanel != null && upperInfoPanel.getParent() == getSplitInfoPanel()) {
                this.frozenDividerPos = getSplitInfoPanel().getDividerLocation();
            }
            getSingleInfoPanel().removeAll();
            if (upperInfoPanel != null) {
                getSingleInfoPanel().add(upperInfoPanel, BorderLayout.CENTER);
                getSingleInfoPanel().validate();
                getSingleInfoPanel().repaint();
            }
            key = this.SINGLE_INFO_KEY;
        } else {
            JSplitPane splitInfoPanel = getSplitInfoPanel();
            int dividerPos = this.frozenDividerPos;
            this.frozenDividerPos = 0;
            if (dividerPos == 0) {
                dividerPos = splitInfoPanel.getDividerLocation();
            }
            splitInfoPanel.setTopComponent(upperInfoPanel);
            splitInfoPanel.setBottomComponent(lowerInfoPanel);
            splitInfoPanel.setDividerLocation(dividerPos);
            key = this.SPLIT_INFO_KEY;
        }
        ((CardLayout) infoPanel.getLayout()).show(infoPanel, key);
    }

    /** The divider location of the split info panel. */
    private int frozenDividerPos;

    /** Gets the name of the currently selected tab of the upper or lower info panel.
     * This is the name of the component in the tab, and not an index: a tab
     * can come and go in front of another (gh #945).
     * @return the name; {@code null} if no selection has been recorded
     */
    @Nullable String getInfoTabName(boolean upper) {
        return upper
            ? this.upperInfoTabName
            : this.lowerInfoTabName;
    }

    /** Changes the name of the currently selected tab of the upper or lower info panel.
     * @param name the name of the component in the tab; may be {@code null}
     */
    public void setInfoTabName(boolean upper, @Nullable String name) {
        if (upper) {
            this.upperInfoTabName = name;
        } else {
            this.lowerInfoTabName = name;
        }
    }

    /** Returns the copy action associated with this kind of resource. */
    protected final CopyAction getCopyAction() {
        return getActions().getCopyAction(getResourceKind());
    }

    /** Returns the delete action associated with this kind of resource. */
    protected final SimulatorAction getDeleteAction() {
        return getActions().getDeleteAction(getResourceKind());
    }

    /** Returns the edit action associated with this kind of resource. */
    protected final SimulatorAction getEditAction() {
        return getActions().getEditAction(getResourceKind());
    }

    /** Returns the edit action associated with this kind of resource. */
    protected final SimulatorAction getEnableAction() {
        return getActions().getEnableAction(getResourceKind());
    }

    /** Returns the new action associated with this kind of resource. */
    protected final SimulatorAction getNewAction() {
        return getActions().getNewAction(getResourceKind());
    }

    /** Returns the rename action associated with this kind of resource. */
    protected final SimulatorAction getRenameAction() {
        return getActions().getRenameAction(getResourceKind());
    }

    /** Returns the save action associated with this kind of resource. */
    protected final SaveAction getSaveAction() {
        return getActions().getSaveAction(getResourceKind());
    }

    /** Returns the save action associated with this kind of resource. */
    protected final CancelEditAction getCancelEditAction() {
        return getActions().getCancelEditAction(getResourceKind());
    }

    /** Returns the enable unique action associated with this resource. */
    protected final EnableUniqueAction getEnableUniqueAction() {
        return getActions().getEnableUniqueAction(getResourceKind());
    }

    /**
     * Indicates if the resource list of this display offers an enable button
     * (on the tool bar and in the popup menu). The default implementation
     * returns {@code true} if and only if the resource kind is enableable.
     */
    public boolean hasEnableButton() {
        return getResourceKind().isEnableable();
    }

    /** Creates a toggle button wrapping the enable action of this display. */
    protected final JToggleButton getEnableButton() {
        if (this.enableButton == null) {
            this.enableButton = Options.createToggleButton(getEnableAction());
            this.enableButton.setMargin(new Insets(3, 1, 3, 1));
            this.enableButton.setText(null);
        }
        return this.enableButton;
    }

    /** Callback to obtain the main tab of this display. */
    public ResourceTab getMainTab() {
        if (this.mainTab == null) {
            this.mainTab = createMainTab();
        }
        return this.mainTab;
    }

    /** Callback factory method for the main tab. */
    protected ResourceTab createMainTab() {
        ResourceKind kind = getResourceKind();
        if (kind.isGraphBased()) {
            return new AspectViewTab(this);
        } else {
            return new TextTab(this);
        }
    }

    /**
     * Adds an editor panel for the given resource, or selects the
     * one that already exists.
     */
    public void startEditResource(QualName name) {
        ResourceTab result = getEditors().get(name);
        if (result == null) {
            result = createEditorTab(name);
            addEditorTab(result);
            if (getMainTab().removeResource(name)) {
                removeMainTab();
            }
            getEditors().put(name, result);
        }
        if (getTabPane().getSelectedComponent() == result) {
            buildInfoPanel();
            getSimulatorModel().setDisplay(getKind());
        } else {
            getTabPane().setSelectedComponent(result);
        }
    }

    /** Creates and adds an editor panel for the given graph. */
    private void addEditorTab(ResourceTab result) {
        getTabPane().addTab("", result);
        int index = getTabPane().indexOfComponent(result);
        getTabPane().setTabComponentAt(index, result.getTabLabel());
        getListPanel().repaint();
    }

    /** Callback method to create an editor tab for a given named resource. */
    protected ResourceTab createEditorTab(QualName name) {
        ResourceKind kind = getResourceKind();
        if (kind.isGraphBased()) {
            AspectGraph graph
                = getSimulatorModel().getGrammar().getModelGraph(getResourceKind(), name);
            AspectEditorTab result = new AspectEditorTab(this, graph.getRole());
            result.setGraph(graph);
            return result;
        } else {
            String program = getSimulatorModel().getGrammar().getModelText(getResourceKind(), name);
            return new TextTab(this, name, program);
        }
    }

    /**
     * Attempts to save and optionally dispose the editor for a given named resource.
     * @param name the name of the editor to be cancelled
     * @param confirm if {@code true}, the user should explicitly confirm
     * @param dispose if {@code true}, the editor is disposed afterwards
     * (unless the action is cancelled)
     * @return {@code true} if the action was not cancelled
     */
    public boolean saveEditor(QualName name, boolean confirm, boolean dispose) {
        boolean result = true;
        ResourceTab editor = getEditors().get(name);
        if (editor != null) {
            result = editor.saveEditor(confirm, dispose);
        }
        return result;
    }

    /** Returns a list of all editor panels currently displayed. */
    protected final Map<QualName,ResourceTab> getEditors() {
        return this.editorMap;
    }

    /** Indicates if the resource with a given name is currently being edited. */
    protected final boolean isEdited(QualName name) {
        return getEditors().containsKey(name);
    }

    /**
     * Attempts to save all dirty editors on this display,
     * after asking permission from the user.
     * This is done in preparation to changing the grammar.
     * @param dispose if {@code true}, the editors are disposed
     * (unless the action is cancelled)
     * @return {@code true} if the action was not cancelled.
     */
    public boolean saveAllEditors(boolean dispose) {
        boolean result = true;
        for (ResourceTab editor : new ArrayList<>(getEditors().values())) {
            result = editor.saveEditor(true, dispose);
            if (!result) {
                break;
            }
        }
        return result;
    }

    /** Returns the editor for a resource with a given name, if any. */
    public ResourceTab getEditor(QualName name) {
        return getEditors().get(name);
    }

    /** Returns the currently selected tab, or {@code null} if no editor is selected. */
    public ResourceTab getSelectedTab() {
        return (ResourceTab) getTabPane().getSelectedComponent();
    }

    @Override
    public void update(SimulatorModel source, SimulatorModel oldModel, Set<Change> changes) {
        if (suspendListening()) {
            if (changes.contains(Change.GRAMMAR)) {
                updateGrammar(source.getGrammar(), source.getGrammar() != oldModel.getGrammar());
            }
            NamedResourceModel<?> resourceModel = source.getResource(getResourceKind());
            getEnableButton().setSelected(resourceModel != null && resourceModel.isActive());
            selectResource(source.getSelected(getResourceKind()));
            buildInfoPanel();
            activateListening();
        }
    }

    /**
     * Callback method informing the display of a change in the loaded grammar.
     * This should only be called from the {@link SimulatorListener#update}
     * method of the display.
     * @param grammar the loaded grammar
     * @param fresh if {@code true}, the grammar has changed altogether;
     * otherwise, it has merely been refreshed (meaning that the properties
     * or type graph could have changed)
     */
    protected void updateGrammar(GrammarModel grammar, boolean fresh) {
        getMainTab().updateGrammar(grammar);
        int tabCount = getTabPane().getTabCount();
        for (int i = tabCount - 1; i >= 0; i--) {
            ResourceTab tab = (ResourceTab) getTabPane().getComponentAt(i);
            if (tab.isEditor() && fresh) {
                tab.dispose();
            } else if (tab != getMainTab()) {
                tab.updateGrammar(grammar);
            }
        }
        if (getMainTab().getName() == null) {
            removeMainTab();
        }
    }

    /**
     * Initialises all listening activity on the display, and
     * calls {@link #activateListening()}.
     */
    @Override
    protected void installListeners() {
        getSimulatorModel().addListener(this, Change.GRAMMAR, Change.toChange(getResourceKind()));
        // adds a mouse listener that offers a popup menu with a detach action
        getTabPane().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON3) {
                    int index = getTabPane().indexAtLocation(e.getX(), e.getY());
                    if (index >= 0) {
                        ResourceTab tab = (ResourceTab) getTabPane().getComponentAt(index);
                        if (tab != getMainTab()) {
                            createDetachMenu(tab).show(ResourceDisplay.this, e.getX(), e.getY());
                        }
                    }
                }
            }
        });
        activateListening();
    }

    /** Creates a popup menu with a detach action for a given component. */
    private JPopupMenu createDetachMenu(final ResourceTab tab) {
        JPopupMenu result = new JPopupMenu();
        result.add(new AbstractAction(Options.CLOSE_THIS_ACTION_NAME) {
            @Override
            public void actionPerformed(ActionEvent e) {
                tab.saveEditor(true, true);
            }
        });
        result.add(new AbstractAction(Options.CLOSE_OTHER_ACTION_NAME) {
            @Override
            public void actionPerformed(ActionEvent e) {
                for (ResourceTab editor : new ArrayList<>(getEditors().values())) {
                    if (editor != tab && !editor.saveEditor(true, true)) {
                        break;
                    }
                }
            }
        });
        result.add(new AbstractAction(Options.CLOSE_ALL_ACTION_NAME) {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveAllEditors(true);
            }
        });
        return result;
    }

    /** Tests if listening is currently activated. */
    protected boolean isListening() {
        return this.listening;
    }

    /**
     * Tests and sets the listening flag.
     * This should be used by all listeners to test if they are
     * supposed to be active, before they take any actions that can cause circular
     * dependencies.
     *
     * @return {@code true} if the listening flag was on
     * before the call.
     */
    protected boolean suspendListening() {
        boolean result = this.listening;
        if (result) {
            this.listening = false;
        }
        return result;
    }

    /**
     * Sets the listening flag to true.
     * This means all listeners to events on this display become active.
     */
    protected void activateListening() {
        if (this.listening) {
            throw new IllegalStateException();
        }
        this.listening = true;
    }

    /** Callback method that is invoked when the tab selection has changed. */
    protected void selectionChanged() {
        if (suspendListening()) {
            Component selection = getTabPane().getSelectedComponent();
            QualName name = selection == null
                ? null
                : QualName.parse(selection.getName());
            getSimulatorModel().doSelect(getResourceKind(), name);
            buildInfoPanel();
            activateListening();
        }
    }

    /**
     * Switches to the display of a given (named) resource,
     * either in an open editor or in the main tab.
     * @return the tab in which the resource is shown
     */
    public ResourceTab selectResource(QualName name) {
        ResourceTab result;
        if (name == null) {
            removeMainTab();
            result = null;
        } else {
            ResourceTab editor = getEditors().get(name);
            if (editor == null) {
                selectMainTab(name);
                getMainTab().repaint();
                result = getMainTab();
            } else {
                getTabPane().setSelectedComponent(editor);
                result = editor;
            }
        }
        setEnabled(name != null);
        return result;
    }

    /**
     * Removes the main panel from the display.
     */
    protected void removeMainTab() {
        getTabPane().remove(getMainTab());
    }

    /**
     * Sets the main panel  to a given (named) graph.
     */
    protected void selectMainTab(QualName name) {
        if (getMainTab().setResource(name)) {
            TabLabel tabLabel = getMainTab().getTabLabel();
            int index = getTabPane().indexOfComponent(getMainTab());
            if (index < 0) {
                index = getMainTabIndex();
                getTabPane().add(getMainTab(), index);
                getTabPane().setTitleAt(index, null);
                getTabPane().setTabComponentAt(index, tabLabel);
            }
            tabLabel.setEnabled(true);
            // the icon may depend on the displayed resource, so it is
            // refreshed here rather than fixed at tab label creation
            tabLabel.getLabel().setIcon(getMainTab().getIcon());
            tabLabel.setTitle(getLabelText(name, true));
            tabLabel.setSeverity(getSeverity(name));
            getTabPane().setSelectedIndex(index);
        }
    }

    /**
     * Callback method to construct the label for a given (named) graph
     * that should be used in the label list.
     */
    public Icon getListIcon(QualName name) {
        Icon result;
        if (this.editorMap.containsKey(name)) {
            result = Icons.getListEditIcon(getResourceKind());
        } else {
            result = Icons.getListIcon(getResourceKind());
        }
        return result;
    }

    /**
     * Callback method to construct the icon of the main tab showing a given
     * (named) resource. This implementation is name-independent; a display
     * whose resources come in visually distinguishable flavours may vary it
     * (see {@link SettingsDisplay}).
     * @param name the name of the displayed resource; may be {@code null} if
     * the main tab is empty
     */
    public Icon getMainTabIcon(QualName name) {
        return Icons.getMainTabIcon(getResourceKind());
    }

    /**
     * Callback method to construct the string description for a
     * given (named) resource that should be used in the label list and
     * tab component.
     * @param full flag indicating if the full name should be used
     */
    public final String getLabelText(QualName name, boolean full) {
        var model = getResource(name);
        return getLabelText(name, "", model != null && model.isActive(), full);
    }

    /**
     * Returns the undecorated text under which a resource of this display's
     * kind is shown wherever its <i>full</i> name is called for: tab titles
     * and dialogs. This implementation returns the qualified name; a display
     * whose names have a segment that the context already implies may shorten
     * it (see {@link SettingsDisplay}).
     */
    public String getDisplayName(QualName name) {
        return name.toString();
    }

    /**
     * Adds HTML formatting to the label text for the main display.
     * Callback method from {@link #getLabelText(QualName, boolean)}.
     * @param name the name of the displayed object. This determines the
     * decoration
     * @param suffix text to appear after the name
     * @param enabled flag indicating if the name should be shown as enabled
     * @param full flag indicating if the full name should be used
     */
    public String getLabelText(QualName name, String suffix, boolean enabled, boolean full) {
        // the model may be null if the label is (re)computed while the
        // component showing it is being torn down after a grammar switch
        NamedResourceModel<?> model = getResource(name);
        StringBuilder result = new StringBuilder(full
            ? getDisplayName(name)
            : name.last());
        if (model instanceof RuleModel && ((RuleModel) model).isProperty()) {
            HTMLConverter.ITALIC_TAG.on(result);
            Action.Role actionRole = ((RuleModel) model).getRole();
            var colorTag = actionRole.getColorTag();
            if (colorTag != null) {
                colorTag.on(result);
            }
        }
        result.append(suffix);
        if (isEdited(name)) {
            var editor = getEditors().get(name);
            assert editor != null; // guaranteed by the isEdited test
            editor.decorateText(result);
        }
        if (enabled) {
            if (getKind() != DisplayKind.RULE) {
                HTMLConverter.STRONG_TAG.on(result);
            }
        } else {
            result.insert(0, "(");
            result.append(")");
        }
        return result.toString();
    }

    /**
     * Callback method to construct the tool tip for a given
     * resource.
     */
    protected String getToolTip(QualName name) {
        NamedResourceModel<?> model = getResource(name);
        boolean active = model != null && model.isActive();
        return getToolTip(name, active);
    }

    /** Returns the tool tip text for a resource, depending on its active status. */
    private String getToolTip(QualName name, boolean active) {
        String result = active
            ? this.activeText
            : this.inactiveText;
        if (result == null) {
            this.activeText = String
                .format("Active %s; doubleclick to edit", getResourceKind().getDescription());
            this.inactiveText = String
                .format("Inactive %s; doubleclick to edit", getResourceKind().getDescription());
            result = active
                ? this.activeText
                : this.inactiveText;
        }
        return result;
    }

    /** Index of the pain panel. This returns {@code 0} by default. */
    protected int getMainTabIndex() {
        return 0;
    }

    /** Indicates if a given (named) resource has blocking errors. */
    final public boolean hasError(QualName name) {
        return getSeverity(name) == Severity.ERROR;
    }

    /** Returns the maximum severity of the diagnostics of a given (named)
     * resource, or {@code null} if there are none. */
    final public @Nullable Severity getSeverity(QualName name) {
        Severity result;
        if (this.editorMap.containsKey(name)) {
            var editor = this.editorMap.get(name);
            assert editor != null; // guaranteed by the containsKey test
            result = editor.getSeverity();
        } else {
            ResourceModel<?> model = getResource(name);
            result = model == null
                ? null
                : model.getErrors().getSeverity();
        }
        return result;
    }

    /** Retrieves the resource model for a given name from the grammar. */
    public final NamedResourceModel<?> getResource(QualName name) {
        return getSimulatorModel().getGrammar().getResource(getResourceKind(), name);
    }

    private JTabbedPane tabPane;
    private JPanel singleInfoPanel;
    private final String SINGLE_INFO_KEY = "Single info panel";
    private JSplitPane splitInfoPanel;
    private final String SPLIT_INFO_KEY = "Split info panel";
    private JToggleButton enableButton;
    /** Name of the selected tab at the upper info panel, if one has been recorded. */
    private @Nullable String upperInfoTabName;
    /** Name of the selected tab at the lower info panel, if one has been recorded. */
    private @Nullable String lowerInfoTabName;
    /** Mapping from graph names to editors for those graphs. */
    private final Map<QualName,ResourceTab> editorMap = new HashMap<>();

    /** Flag indicating that the listeners are currently active. */
    private boolean listening;
    private ResourceTab mainTab;

    /** Tool tip text for an enabled resource. */
    private String activeText;
    /** Tool tip text for a disabled resource. */
    private String inactiveText;

    @Override
    public void doRepeat() {
        var tab = getSelectedTab();
        if (tab instanceof AspectViewTab graphTab) {
            graphTab.getCanvas().scrollToNextSelected();
        }
    }

    private class MyTabbedPane extends JTabbedPane {
        /** Constructs an instance of the panel. */
        public MyTabbedPane() {
            super(BOTTOM);
            setFocusable(false);
            setBorder(new EmptyBorder(0, 0, -4, 0));
        }

        @Override
        public void removeTabAt(int index) {
            // removes the editor panel from the map
            boolean isIndexSelected = getSelectedIndex() == index;
            ResourceTab panel = (ResourceTab) getComponentAt(index);
            super.removeTabAt(index);
            // set this resource as the main tab
            QualName name = panel.getQualName();
            if (getEditors().remove(name) != null && isIndexSelected) {
                selectMainTab(name);
            }
            // make sure the tab component of the selected tab is enabled
            setTabEnabled(getSelectedIndex(), true);
            setEnabled(getTabCount() > 0);
            ListPanel listPanel = getListPanel();
            if (listPanel != null) {
                listPanel.repaint();
            }
        }

        @Override
        public void setSelectedIndex(int index) {
            int selectedIndex = getSelectedIndex();
            if (index != selectedIndex) {
                if (selectedIndex >= 0) {
                    setTabEnabled(selectedIndex, false);
                }
                super.setSelectedIndex(index);
                setTabEnabled(index, true);
            }
            // we also want to notify if the selection actually
            // does not change, so a change listener is no good
            selectionChanged();
        }

        /** Changes the enabled status of the tab component at a given index. */
        private void setTabEnabled(int index, boolean enabled) {
            if (index >= 0) {
                Component label = getTabComponentAt(index);
                if (label != null) {
                    label.setEnabled(enabled);
                }
                getComponentAt(index).requestFocus();
            }
        }
    }
}
