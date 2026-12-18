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

import static nl.utwente.groove.gui.SimulatorModel.Change.GRAMMAR;
import static nl.utwente.groove.gui.SimulatorModel.Change.GTS;
import static nl.utwente.groove.gui.SimulatorModel.Change.MATCH;
import static nl.utwente.groove.gui.SimulatorModel.Change.STATE;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.geom.Point2D;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.WeakHashMap;

import javax.swing.JComponent;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.JTree;


import nl.utwente.groove.grammar.aspect.AspectEdge;
import nl.utwente.groove.grammar.aspect.AspectElement;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.aspect.AspectNode;
import nl.utwente.groove.grammar.aspect.GraphConverter;
import nl.utwente.groove.grammar.aspect.GraphConverter.HostToAspectMap;
import nl.utwente.groove.grammar.host.HostEdge;
import nl.utwente.groove.grammar.host.HostGraphMorphism;
import nl.utwente.groove.grammar.host.HostNode;
import nl.utwente.groove.grammar.host.HostNodeSet;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.HostModelMap;
import nl.utwente.groove.grammar.rule.RuleNode;
import nl.utwente.groove.graph.Element;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.gui.SimulatorListener;
import nl.utwente.groove.gui.SimulatorModel;
import nl.utwente.groove.gui.SimulatorModel.Change;
import nl.utwente.groove.gui.view.AspectViewCell;
import nl.utwente.groove.gui.view.AspectGraphCanvas;
import nl.utwente.groove.gui.view.AspectGraphViewController;
import nl.utwente.groove.gui.view.AspectGraphViewModel;
import nl.utwente.groove.gui.view.AspectViewEdge;
import nl.utwente.groove.gui.view.AspectViewVertex;
import nl.utwente.groove.gui.look.Values;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.gui.view.GraphCanvas;
import nl.utwente.groove.gui.view.GraphCanvas.Overlay;
import nl.utwente.groove.gui.view.GraphCanvasListener;
import nl.utwente.groove.gui.view.ViewCell;
import nl.utwente.groove.gui.list.ErrorEntry;
import nl.utwente.groove.gui.list.ErrorListPanel;
import nl.utwente.groove.gui.look.VisualKey;
import nl.utwente.groove.gui.look.VisualMap;
import nl.utwente.groove.gui.tree.StateTree;
import nl.utwente.groove.gui.tree.TypeTree;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.lts.GraphNextState;
import nl.utwente.groove.lts.GraphState;
import nl.utwente.groove.lts.GraphTransition;
import nl.utwente.groove.lts.MatchResult;
import nl.utwente.groove.lts.RecipeTransition;
import nl.utwente.groove.lts.RuleTransition;
import nl.utwente.groove.lts.StartGraphState;
import nl.utwente.groove.match.Proof;
import nl.utwente.groove.transform.RuleApplication;
import nl.utwente.groove.util.HTMLConverter;
import nl.utwente.groove.util.line.LineStyle;
import nl.utwente.groove.util.parse.FormatError;

/**
 * Window that displays and controls the current lts graph. Auxiliary class for
 * Simulator.
 *
 * @author Arend Rensink
 * @version $Revision$ $Date: 2008-02-05 13:28:06 $
 */
public class StateDisplay extends Display
    implements SimulatorListener, GraphDisplay<@NonNull AspectGraph> {
    /** Creates a LTS panel for a given simulator. */
    public StateDisplay(Simulator simulator) {
        super(simulator, DisplayKind.STATE);
    }

    @Override
    protected void buildDisplay() {
        JToolBar toolBar = Options.createToolBar();
        fillToolBar(toolBar);
        add(toolBar, BorderLayout.NORTH);
        add(getDisplayPanel());
    }

    @Override
    protected JTree createList() {
        return new StateTree(getSimulator());
    }

    @Override
    protected JToolBar createListToolBar() {
        JToolBar result = Options.createToolBar();
        result.add(getActions().getEditStateAction());
        result.add(getActions().getSaveStateAction());
        result.addSeparator();
        result.add(getActions().getBackAction());
        result.add(getActions().getForwardAction());
        return result;
    }

    @Override
    protected JComponent createInfoPanel() {
        var result = this.infoTabs = new InfoTabbedPane();
        TypeTree labelTree = getLabelTree();
        TitledPanel labelPanel
            = new TitledPanel(Options.LABEL_PANE_TITLE, labelTree, labelTree.createToolBar(), true);
        // the title is that of the tab
        labelPanel.setTitled(false);
        labelPanel.setEnabledBackground(Values.STATE_BACKGROUND);
        result.add(labelPanel);
        this.userTypePanel.setEnabledBackground(Values.STATE_BACKGROUND);
        this.userTypePanel.update(result);
        return result;
    }

    /** The info panel, once it has been created: a tabbed pane with the labels
     * and, while there are user types or user interfaces, those with their fields.
     */
    private @Nullable JTabbedPane infoTabs;

    /** Panel with the user types and their fields (gh #945), which is the last tab
     * of the info panel while there are any. It is in the reduced form: the operations
     * on a user value are of no use in a state.
     */
    private final UserTypePanel userTypePanel = new UserTypePanel(true);

    @Override
    protected void installListeners() {
        this.canvasListener = new GraphCanvasListener<>() {
            @Override
            public void selectionChanged(GraphCanvas<@NonNull AspectGraph> canvas) {
                var selection = canvas.getSelection();
                // change only if cells were removed from the selection
                boolean removed = !selection.containsAll(StateDisplay.this.lastSelection);
                StateDisplay.this.lastSelection = new HashSet<>(selection);
                if (StateDisplay.this.matchSelected && removed) {
                    clearSelectedMatch(false);
                }
            }
        };
        getSimulatorModel().addListener(this, GRAMMAR, GTS, STATE, MATCH);
        activateListening();
    }

    /**
     * Activates all listeners.
     */
    private void activateListening() {
        if (this.listening) {
            throw new IllegalStateException();
        }
        // make sure that removals from the selection model
        // also deselect the match
        this.lastSelection = new HashSet<>(getCanvas().getSelection());
        getCanvas().addCanvasListener(this.canvasListener);
        this.listening = true;
    }

    /**
     * Suspend all listening activity to avoid dependent updates.
     */
    private boolean suspendListening() {
        boolean result = this.listening;
        if (result) {
            getCanvas().removeCanvasListener(this.canvasListener);
            this.listening = false;
        }
        return result;
    }

    private void fillToolBar(JToolBar result) {
        result.removeAll();
        result.add(getActions().getExplorationDialogAction());
        result.addSeparator();
        result.add(getActions().getStartSimulationAction());
        result.add(getActions().getApplyMatchAction());
        result.add(getActions().getAnimateAction());
        result.add(getActions().getExploreAction());
        result.addSeparator();
        result.add(getActions().getBackAction());
        result.add(getActions().getForwardAction());
    }

    /** Lazily creates and returns the top-level display panel. */
    private JSplitPane getDisplayPanel() {
        JSplitPane result = this.displayPanel;
        if (result == null) {
            this.displayPanel = result = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
            result.setTopComponent(getGraphPanel());
            result.setBottomComponent(getErrorPanel());
            result.setDividerSize(0);
            result.setContinuousLayout(true);
            result.setResizeWeight(0.9);
            result.resetToPreferredSizes();
            result.setBorder(null);
        }
        return result;
    }

    /** Split pane containing the {@link #stateGraphPanel} and the {@link #errorPanel}. */
    private JSplitPane displayPanel;

    /** Returns the currently displayed state graph. */
    public AspectGraph getStateGraph() {
        var model = getCanvas().getViewModel();
        assert model != null;
        return model.getGraph();
    }

    /** Returns component on which the state graph is displayed. */
    @Override
    public GraphPanel<@NonNull AspectGraph> getGraphPanel() {
        GraphPanel<@NonNull AspectGraph> result = this.stateGraphPanel;
        if (result == null) {
            result = this.stateGraphPanel = new GraphPanel<>(getCanvas()) {
                @Override
                public void setEnabled(boolean enabled) {
                    super.setEnabled(enabled);
                    getInfoPanel().setEnabled(enabled);
                }
            };
            result.initialise();
            result.setBorder(null);
            result.setEnabledBackground(Values.STATE_BACKGROUND);
            result.getCanvas().setToolTipEnabled(true);
        }
        return result;
    }

    /** Graph panel on this display. */
    private GraphPanel<@NonNull AspectGraph> stateGraphPanel;

    /** Gets the error panel, creating it (lazily) if necessary. */
    private ErrorListPanel getErrorPanel() {
        if (this.errorPanel == null) {
            this.errorPanel = new ErrorListPanel("Errors in state graph");
            this.errorPanel.addSelectionListener(createErrorListener());
        }
        return this.errorPanel;
    }

    /** List of state errors, only shown if there are any errors in the current state. */
    private ErrorListPanel errorPanel;

    /** Returns the canvas of the state display, created by its controller on first request. */
    @Override
    final public AspectGraphCanvas getCanvas() {
        return getController().getCanvas();
    }

    /** Returns the controller of the state graph view, creating it on first request. */
    @Override
    final public AspectGraphViewController getController() {
        AspectGraphViewController result = this.controller;
        if (result == null) {
            // the label tree is built on the canvas, so the context gets it
            // only after the controller (and with it the canvas) exists
            SimulatorAspectContext context = this.viewContext
                = new SimulatorAspectContext(getSimulator(), getKind());
            result = this.controller
                = new AspectGraphViewController(context, GraphRole.HOST, false);
            context.setLabelTree(getLabelTree());
        }
        return result;
    }

    /** The controller of the state graph view. */
    private AspectGraphViewController controller;

    /** Returns the view context of the state graph view, created with the controller. */
    final public SimulatorAspectContext getViewContext() {
        getController();
        SimulatorAspectContext result = this.viewContext;
        assert result != null; // the controller creates the context
        return result;
    }

    /** The view context of the state graph view. */
    private SimulatorAspectContext viewContext;

    /** Lazily creates and returns the label tree for the display. */
    private TypeTree getLabelTree() {
        TypeTree result = this.labelTree;
        if (result == null) {
            result = this.labelTree = new TypeTree(getSimulator(), getCanvas(), true) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (getSimulatorModel().hasAbsentState()) {
                        Values.paintHatch(this, g);
                    }
                }
            };
            // an entry with a declared user type offers to show that type, if the tree
            // has it: in its reduced form it has no user interfaces
            result.setUserTypeTree(this.userTypePanel.getTree());
        }
        return result;
    }

    /** The tree component showing (and allowing filtering of) the transitions in the LTS. */
    private TypeTree labelTree;

    /** Creates the listener of the error panel. */
    private PropertyChangeListener createErrorListener() {
        return arg -> {
            var entry = (ErrorEntry) arg.getNewValue();
            selectError(entry == null
                ? null
                : entry.getError());
        };
    }

    /** Selects the elements of a given error on the canvas. */
    void selectError(FormatError error) {
        if (error == null) {
            getCanvas().clearSelection();
        } else {
            // the error elements may be host elements rather than aspect elements
            List<Element> elements = new ArrayList<>();
            var aspectMap = getAspectMap(getSimulatorModel().getState());
            for (var elem : error.getContext(Element.class)) {
                if (elem instanceof AspectElement) {
                    elements.add(elem);
                } else if (elem instanceof HostNode node) {
                    elements.add(aspectMap.getNode(node));
                } else if (elem instanceof HostEdge edge) {
                    elements.add(aspectMap.getEdge(edge));
                }
            }
            getCanvas().selectElements(elements);
        }
    }

    @Override
    public void update(SimulatorModel source, SimulatorModel oldModel, Set<Change> changes) {
        if (!suspendListening()) {
            return;
        }
        var infoTabs = this.infoTabs;
        if (changes.contains(GRAMMAR) && infoTabs != null) {
            // the user classes are loaded with the grammar
            this.userTypePanel.update(infoTabs);
        }
        getCanvas().setOverlay(source.hasAbsentState()
            ? Overlay.HATCHED
            : Overlay.NONE);
        // as the label tree next to it
        this.userTypePanel.getTree().setHatched(source.hasAbsentState());
        // check if layout should be transferred
        GraphTransition oldTtrans = oldModel.getTransition();
        boolean transferLayout = oldTtrans != null && oldTtrans != source.getTransition()
            && oldTtrans.target() == source.getState();
        if (changes.contains(GTS) && source.getGTS() != oldModel.getGTS()) {
            startSimulation(source.getGTS());
        } else if (changes.contains(STATE)) {
            GraphState newState = source.getState();
            if (newState != null) {
                // clear the match on the current state
                clearSelectedMatch(true);
            } else {
                if (transferLayout) {
                    transferLayout(oldTtrans);
                    transferLayout = false;
                }
            }
            // set the graph model to the new state
            displayState(newState);
        }
        if (changes.contains(MATCH)) {
            if (transferLayout) {
                transferLayout(oldTtrans);
            }
            if (source.getMatch() == null) {
                clearSelectedMatch(true);
            } else {
                selectMatch(source.getMatch().getEvent().getMatch(source.getState().getGraph()));
            }
            // all cells repainted, even though everything but the
            // edge colour seems to be OK even without doing this
            // Grayed-out selected elements should remain selected
            getCanvas().refreshAll(false);
        }
        updateStatus();
        activateListening();
    }

    private void startSimulation(GTS gts) {
        // clear the states from the aspect and model maps
        this.stateToViewModel.clear();
        this.stateToAspectMap.clear();
        // only change the displayed model if we are currently displaying a
        // state
        displayState(getSimulatorModel().getState());
    }

    /**
     * Emphasise the given match.
     * @param match the match to be emphasised (non-null)
     */
    private void selectMatch(Proof match) {
        assert match != null : "Match update should not be called with empty match";
        displayState(getSimulatorModel().getState());
        AspectGraphViewModel model = getCanvas().getViewModel();
        assert model != null;
        HostToAspectMap aspectMap = getAspectMap(getSimulatorModel().getState());
        Set<AspectViewCell> emphElems = new HashSet<>();
        match
            .getNodeValues()
            .stream()
            .map(n -> getCell(model, aspectMap.getNode(n)))
            .filter(c -> c != null)
            .forEach(c -> emphElems.add(c));
        match
            .getEdgeValues()
            .stream()
            .map(e -> getCell(model, aspectMap.getEdge(e)))
            .filter(c -> c != null)
            .forEach(c -> emphElems.add(c));
        getCanvas().select(emphElems);
        this.matchSelected = true;
    }

    /**
     * Returns the cell of a given aspect element in a given model, or {@code null}
     * if the element is {@code null} (because it was not in the aspect map) or
     * has no cell.
     */
    private static @Nullable AspectViewCell getCell(AspectGraphViewModel model,
                                                    @Nullable AspectElement elem) {
        return elem == null
            ? null
            : model.getCell(elem);
    }

    /** Updates the display status bar. */
    private void updateStatus() {
        StringBuilder result = new StringBuilder();
        result.append("Current state");
        GraphState state = getSimulatorModel().getState();
        if (state != null) {
            result.append(": ");
            String stateID = state.toString();
            result.append(HTMLConverter.UNDERLINE_TAG.on(stateID));
            if (stateID.equals("s0")) {
                var startGraph = getSimulatorModel().getGrammar().getStartGraphModel();
                result.append("=");
                result.append(startGraph.getName());
            }
            MatchResult match = getSimulatorModel().getMatch();
            boolean brackets = false;
            if (state.isInner()) {
                result
                    .append(brackets
                        ? ", "
                        : " (");
                brackets = true;
                result.append("transient state");
            }
            if (state.isInner()) {
                result
                    .append(brackets
                        ? ", "
                        : " (");
                brackets = true;
                result.append("not included in state space because the enclosing ");
                result
                    .append(state.isInner()
                        ? "recipe"
                        : "atomic block");
                result.append(" does not terminate");
            }
            if (state.isError()) {
                result
                    .append(brackets
                        ? ", "
                        : " (");
                brackets = true;
                result.append("has errors");
            }
            if (match != null) {
                result
                    .append(brackets
                        ? "; "
                        : " (");
                brackets = true;
                if (getController().isShowAnchors()) {
                    result.append(String.format("with match '%s'", match.getEvent()));
                } else {
                    result
                        .append(String
                            .format("with match of <i>%s</i>",
                                    match.getEvent().getAction().getQualName()));
                }
            }
            if (brackets) {
                result.append(')');
            }
        }
        getGraphPanel().getStatusLabel().setText(HTMLConverter.HTML_TAG.on(result).toString());
    }

    /** Changes the display to a given state. */
    public void displayState(GraphState state) {
        clearSelectedMatch(true);
        boolean error = false;
        boolean internal = false;
        if (state == null) {
            getCanvas().setViewModel(null);
        } else {
            AspectGraphViewModel model = getAspectGraphViewModel(state);
            getCanvas().setViewModel(model);
            getController().doLayout(false);
            error = state.isError();
            internal = state.isInner();
        }
        if (error) {
            getErrorPanel()
                .setEntries(ErrorEntry.wrap(getAspectGraph(state).getErrors().get()));
            getDisplayPanel().setBottomComponent(getErrorPanel());
            getDisplayPanel().resetToPreferredSizes();
        } else {
            getErrorPanel().clearEntries();
            getDisplayPanel().remove(getErrorPanel());
        }
        Color background = Values.getStateBackground(error, internal);
        getGraphPanel().setEnabledBackground(background);
        getLabelTree().setBackground(background);
        this.userTypePanel.getTree().setBackground(background);
    }

    /**
     * Clears the emphasis due to the currently selected match, if any.
     * Also changes the match selection in the rule tree to the corresponding
     * rule.
     * @param clear if {@code true}, the current selection should be cleared;
     *  otherwise it should be preserved
     */
    private boolean clearSelectedMatch(boolean clear) {
        boolean result = this.listening && this.matchSelected;
        if (result) {
            this.matchSelected = false;
            if (clear) {
                getCanvas().clearSelection();
            }
            getSimulatorModel().setMatch(getSimulatorModel().getState(), null);
            updateStatus();
        }
        return result;
    }

    /**
     * Returns a graph model for a given state graph. The graph model is
     * retrieved from {@link #stateToViewModel}; if there is no image for the requested
     * state then one is created.
     */
    private AspectGraphViewModel getAspectGraphViewModel(GraphState state) {
        AspectGraphViewModel result = this.stateToViewModel.get(state);
        if (result == null) {
            if (state instanceof GraphNextState ns) {
                result = createNextStateModel(ns);
            } else {
                // this is the start state
                result = createStartStateModel((StartGraphState) state);
            }
            assert result != null;
            this.stateToViewModel.put(state, result);
        }
        return result;
    }

    /** Copies layout from the host model of the start graph. */
    private AspectGraphViewModel createStartStateModel(StartGraphState state) {
        HostToAspectMap stateMap = getAspectMap(state);
        var result = createAspectGraphViewModel(stateMap.getAspectGraph());
        var startHostModel = getGrammar().getStartGraphModel();
        AspectGraph startGraph = startHostModel.getSource();
        assert startGraph != null;
        HostModelMap startGraphMap = startHostModel.getMap();
        // the AspectGraph in result does not equal startGraph, we have to convert
        var startModel = createAspectGraphViewModel(startGraph);
        for (AspectNode node : startGraph.nodeSet()) {
            var stateNode = stateMap.getNode(startGraphMap.getNode(node));
            AspectViewVertex stateVertex = stateNode == null
                ? null
                : result.getCellForNode(stateNode);
            // nesting nodes are not in the state;
            // data nodes may have been merged
            if (stateVertex == null) {
                continue;
            }
            AspectViewVertex graphVertex = startModel.getCellForNode(node);
            assert graphVertex != null; // the start graph model has a cell for each of its nodes
            // copy only the layout attributes: the start graph map may be
            // non-injective (shared node IDs, see gh #780), in which case the
            // state cell combines several start graph cells and must keep
            // computing its own (refreshable) visuals, in particular its label
            stateVertex.putVisuals(new Attributes(graphVertex).toVisuals());
            stateVertex.setGrayedOut(graphVertex.isGrayedOut());
            result.synchroniseLayout(stateVertex);
            stateVertex.setLayoutable(false);
        }
        for (AspectEdge edge : startGraph.edgeSet()) {
            var stateAspectEdge = stateMap.getEdge(startGraphMap.getEdge(edge));
            AspectViewCell stateEdge = stateAspectEdge == null
                ? null
                : result.getCellForEdge(stateAspectEdge);
            // nesting edges and merged data edges are not in the state
            if (stateEdge == null) {
                continue;
            }
            AspectViewCell graphCell = startModel.getCellForEdge(edge);
            if (stateEdge instanceof AspectViewEdge && graphCell instanceof AspectViewEdge graphEdge) {
                stateEdge.putVisuals(new Attributes(graphEdge).toVisuals());
                stateEdge.setGrayedOut(graphEdge.isGrayedOut());
            }
            result.synchroniseLayout(stateEdge);
        }
        return result;
    }

    private AspectGraphViewModel createNextStateModel(GraphNextState state) {
        var result = createAspectGraphViewModel(getAspectMap(state).getAspectGraph());
        Stack<GraphTransition> stack = new Stack<>();
        GraphState source = state;
        do {
            GraphTransition trans = ((GraphNextState) source).getInTransition();
            stack.push(trans);
            source = trans.source();
        } while (source instanceof GraphNextState && !this.stateToViewModel.containsKey(source));
        AspectGraphViewModel model = getAspectGraphViewModel(source);
        AttributesMap map = extractAttributes(model, getAspectMap(source));
        while (!stack.isEmpty()) {
            GraphTransition trans = stack.pop();
            map = transferAttributes(map, trans);
        }
        applyAttributes(map, result, getAspectMap(state));
        return result;
    }

    /**
     * Returns a map from host graph elements to layout attributes,
     * extracted from a given aspect model under a host-to-aspect map.
     */
    private AttributesMap extractAttributes(AspectGraphViewModel model, HostToAspectMap aspectMap) {
        AttributesMap result = new AttributesMap();
        for (Map.Entry<HostNode,? extends AspectNode> entry : aspectMap.nodeMap().entrySet()) {
            AspectNode aspectNode = entry.getValue();
            AspectViewVertex cell = model.getCellForNode(aspectNode);
            assert cell != null : "Source element " + aspectNode + " unknown";
            result.nodeMap.put(entry.getKey(), new Attributes(cell));
        }
        // compute target edge attributes
        for (Map.Entry<HostEdge,? extends AspectEdge> entry : aspectMap.edgeMap().entrySet()) {
            AspectEdge aspectEdge = entry.getValue();
            AspectViewCell cell = model.getCellForEdge(aspectEdge);
            if (cell instanceof AspectViewEdge) {
                result.edgeMap.put(entry.getKey(), new Attributes((AspectViewEdge) cell));
            }
        }
        return result;
    }

    /** Creates a mapping from host elements to layout attributes for
     * the target graph of a transition, given the attributes mapping for
     * the source graph.
     */
    private AttributesMap transferAttributes(AttributesMap map, GraphTransition trans) {
        AttributesMap result = new AttributesMap();
        HostGraphMorphism morphism = trans.getMorphism();
        Map<HostNode,Attributes> sourceNodeMap = map.nodeMap;
        Map<HostNode,Attributes> resultNodeMap = result.nodeMap;
        Map<HostNode,Color> newColorMap = extractNewColors(trans);
        HostNodeSet newNodes = new HostNodeSet(trans.target().getGraph().nodeSet());
        // transfer node attributes
        for (Map.Entry<HostNode,HostNode> entry : morphism.nodeMap().entrySet()) {
            HostNode sourceNode = entry.getKey();
            Attributes attr = sourceNodeMap.get(sourceNode);
            HostNode targetNode = entry.getValue();
            assert trans.target().getGraph().containsNode(targetNode);
            Color newColor = newColorMap.get(targetNode);
            if (newColor != null) {
                if (attr == null) {
                    attr = new Attributes(newColor);
                } else {
                    attr.color = newColor;
                }
            }
            if (attr != null) {
                resultNodeMap.put(targetNode, attr);
            }
            newNodes.remove(targetNode);
        }
        // add node colours for the new nodes
        for (HostNode newNode : newNodes) {
            Color newColor = newColorMap.get(newNode);
            if (newColor != null) {
                Attributes attr = new Attributes(newColor);
                resultNodeMap.put(newNode, attr);
            }
        }
        // transfer edge attributes
        Map<HostEdge,Attributes> sourceEdgeMap = map.edgeMap;
        Map<HostEdge,Attributes> resultEdgeMap = result.edgeMap;
        for (Map.Entry<HostEdge,HostEdge> entry : morphism.edgeMap().entrySet()) {
            HostEdge sourceEdge = entry.getKey();
            Attributes attr = sourceEdgeMap.get(sourceEdge);
            if (attr != null) {
                HostEdge targetEdge = entry.getValue();
                resultEdgeMap.put(targetEdge, attr);
            }
        }
        return result;
    }

    /** Stores the computed attributes into an aspect model. */
    private void applyAttributes(AttributesMap map, AspectGraphViewModel result,
                                 HostToAspectMap aspectMap) {
        // initially set all cells to layoutable,
        // (which is partially undone later)
        // so the new nodes and edges get a change of being layed out
        result.setLayoutable(true);
        for (Map.Entry<HostNode,Attributes> e : map.nodeMap.entrySet()) {
            AspectNode aspectNode = aspectMap.getNode(e.getKey());
            assert aspectNode != null : "Target element " + e.getKey() + " unknown";
            AspectViewVertex cell = result.getCellForNode(aspectNode);
            assert cell != null : "Target element " + aspectNode + " unknown";
            Attributes attrs = e.getValue();
            cell.putVisuals(attrs.toVisuals());
            cell.setGrayedOut(attrs.grayedOut);
            cell.setLayoutable(attrs.pos == null);
            result.synchroniseLayout(cell);
            if (attrs.color != null) {
                // also colour all outgoing edges
                Iterator<? extends AspectViewEdge> iter = cell.getContext();
                while (iter.hasNext()) {
                    AspectViewEdge edge = iter.next();
                    if (edge.getSourceVertex() == cell) {
                        edge.putVisual(VisualKey.COLOR, attrs.color);
                    }
                }
            }
        }
        // store target edge attributes
        for (Map.Entry<HostEdge,Attributes> e : map.edgeMap.entrySet()) {
            AspectEdge aspectEdge = aspectMap.getEdge(e.getKey());
            assert aspectEdge != null : "Target element " + e.getKey() + " unknown";
            AspectViewCell cell = result.getCellForEdge(aspectEdge);
            if (cell instanceof AspectViewVertex) {
                continue;
            }
            assert cell != null : "Target element " + aspectEdge + " unknown";
            Attributes attr = e.getValue();
            cell.putVisuals(attr.toVisuals());
            cell.setGrayedOut(attr.grayedOut);
            result.synchroniseLayout(cell);
        }
    }

    /** Transfers colours and layout from the source to the target of a given transition. */
    private void transferLayout(GraphTransition trans) {
        AttributesMap map = extractAttributes(this.stateToViewModel.get(trans.source()),
                                              getAspectMap(trans.source()));
        map = transferAttributes(map, trans);
        applyAttributes(map, this.stateToViewModel.get(trans.target()), getAspectMap(trans.target()));
    }

    /**
     * Creates a mapping from host nodes to colours
     * as newly generated by a given transition.
     */
    private Map<HostNode,Color> extractNewColors(GraphTransition trans) {
        Map<HostNode,Color> result = new HashMap<>();
        // transfer colours along transition
        if (trans instanceof RuleTransition) {
            result = transferColors(result, (RuleTransition) trans);
        } else {
            for (RuleTransition ruleTrans : ((RecipeTransition) trans).getPath()) {
                result = transferColors(result, ruleTrans);
            }
        }
        return result;
    }

    /**
     * Transforms a colour map of a transition source graph
     * into a colour map for the transition target graph.
     * @param colorMap original colour map for the source graph
     * @param trans transition from source to target
     * @return colour map for the target graph
     */
    private Map<HostNode,Color> transferColors(Map<HostNode,Color> colorMap, RuleTransition trans) {
        Map<HostNode,Color> result = new HashMap<>();
        // extract new colours from target
        RuleApplication application = trans.createRuleApplication();
        Map<RuleNode,HostNodeSet> comatch = application.getComatch();
        for (Map.Entry<RuleNode,Color> colorEntry : application
            .getRule()
            .getColorMap()
            .entrySet()) {
            HostNodeSet matches = comatch.get(colorEntry.getKey());
            // possibly this node has no matches, for instance if it is universally
            // quantified
            if (matches != null) {
                for (HostNode hostNode : matches) {
                    result.put(hostNode, colorEntry.getValue());
                }
            }
        }
        // now copy colours from source to target
        HostGraphMorphism morphism = trans.getMorphism();
        for (Map.Entry<HostNode,Color> colorEntry : colorMap.entrySet()) {
            HostNode newNode = morphism.getNode(colorEntry.getKey());
            if (!result.containsKey(newNode)) {
                result.put(newNode, colorEntry.getValue());
            }
        }
        return result;
    }

    /** Creates a j-model for a given aspect graph. */
    private AspectGraphViewModel createAspectGraphViewModel(AspectGraph graph) {
        AspectGraphViewModel result = getCanvas().newViewModel();
        result.loadGraph(graph);
        return result;
    }

    /** Convenience method to retrieve the current grammar view. */
    private GrammarModel getGrammar() {
        return getSimulatorModel().getGrammar();
    }

    /**
     * Returns the aspect graph for a given state.
     * Convenience method for {@code getAspectMap(state).getAspectGraph()}.
     */
    private AspectGraph getAspectGraph(GraphState state) {
        return getAspectMap(state).getAspectGraph();
    }

    /**
     * Returns the aspect map for a given state.
     * Retrieves the result from {@link #stateToAspectMap},
     * creating and inserting it if necessary.
     */
    private HostToAspectMap getAspectMap(GraphState state) {
        HostToAspectMap result = this.stateToAspectMap.get(state);
        if (result == null) {
            this.stateToAspectMap.put(state, result = GraphConverter.toAspectMap(state.getGraph()));
        }
        return result;
    }

    /**
     * Mapping from graphs to the corresponding graph models.
     */
    private final Map<GraphState,AspectGraphViewModel> stateToViewModel = new WeakHashMap<>();
    /**
     * Mapping from graphs to the corresponding graph models.
     */
    private final Map<GraphState,HostToAspectMap> stateToAspectMap = new WeakHashMap<>();

    /** Flag indicating that the listeners are activated. */
    private boolean listening;
    private GraphCanvasListener<@NonNull AspectGraph> canvasListener;
    /** The canvas selection at the last selection event, to detect deselected cells. */
    private Set<ViewCell<@NonNull AspectGraph>> lastSelection = new HashSet<>();
    /** Flag indicating if there is any match selected. */
    private boolean matchSelected;

    @Override
    public void doRepeat() {
        getCanvas().scrollToNextSelected();
    }

    /** Temporary record of graph element attributes. */
    private static class Attributes {
        Attributes(AspectViewVertex vertex) {
            VisualMap visuals = vertex.getVisuals();
            this.pos = visuals.getNodePos();
            this.grayedOut = vertex.isGrayedOut();
            this.color = visuals.getColor();
            this.points = null;
            this.labelPosition = null;
            this.lineStyle = null;
        }

        Attributes(Color color) {
            this.pos = null;
            this.grayedOut = false;
            this.color = color;
            this.points = null;
            this.labelPosition = null;
            this.lineStyle = LineStyle.DEFAULT_VALUE;
        }

        Attributes(AspectViewEdge edge) {
            VisualMap visuals = edge.getVisuals();
            this.pos = null;
            this.grayedOut = edge.isGrayedOut();
            this.color = null;
            this.points = visuals.getPoints();
            this.labelPosition = visuals.getLabelPos();
            this.lineStyle = visuals.getLineStyle();
        }

        VisualMap toVisuals() {
            VisualMap result = new VisualMap();
            if (this.pos != null) {
                result.setNodePos(this.pos);
            }
            if (this.color != null) {
                result.setColor(this.color);
            }
            if (this.points != null) {
                result.setPoints(this.points);
            }
            if (this.labelPosition != null) {
                result.setLabelPos(this.labelPosition);
            }
            if (this.lineStyle != null) {
                result.setLineStyle(this.lineStyle);
            }
            return result;
        }

        final Point2D pos;
        Color color;
        final boolean grayedOut;
        final List<Point2D> points;
        final Point2D labelPosition;
        final LineStyle lineStyle;
    }

    /** Mapping from host elements to attributes. */
    private static class AttributesMap {
        final Map<HostNode,Attributes> nodeMap = new HashMap<>();
        final Map<HostEdge,Attributes> edgeMap = new HashMap<>();
    }
}
