package nl.utwente.groove.gui.dialog;

import java.awt.Dialog;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;

import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import org.eclipse.jdt.annotation.NonNull;

import nl.utwente.groove.control.graph.ControlGraph;
import nl.utwente.groove.grammar.aspect.GraphConverter;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.graph.Graph;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.gui.display.SimulatorAspectContext;
import nl.utwente.groove.gui.display.DisplayKind;
import nl.utwente.groove.gui.display.GraphPanel;
import nl.utwente.groove.gui.display.SimulatorViewContext;
import nl.utwente.groove.gui.view.AspectGraphViewController;
import nl.utwente.groove.gui.view.CtrlGraphViewController;
import nl.utwente.groove.gui.view.GraphCanvas;
import nl.utwente.groove.gui.view.PlainGraphViewController;

/**
 * Dialog showing an given graph in the most appropriate
 * GUI component.
 */
public class GraphPreviewDialog<G extends @NonNull Graph> extends JDialog {
    /** Constructs a new dialog, for a given graph. */
    public GraphPreviewDialog(GrammarModel grammar, G graph) {
        this(null, grammar, graph);
    }

    /** Constructs a new dialog, for a given graph. */
    public GraphPreviewDialog(Simulator simulator, G graph) {
        this(simulator, null, graph);
    }

    /** Constructs a new dialog, for a given graph. */
    private GraphPreviewDialog(Simulator simulator, GrammarModel grammar, G graph) {
        super(simulator == null
            ? null
            : simulator.getFrame());
        this.simulator = simulator;
        this.grammar = grammar;
        this.graph = graph;
        setTitle(graph.getRole().getDescription() + ": " + graph.getName());
        if (simulator != null) {
            Point p = simulator.getFrame().getLocation();
            setLocation(new Point(p.x + 50, p.y + 50));
        }
        add(getContent());
        setSize(600, 700);
        // a preview is shown once and never again, so closing it disposes of it;
        // its canvas then has to let go of the display options and of the simulator,
        // which outlive the dialog and would go on refreshing the canvas
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                getCanvas().removeListeners();
            }
        });
        pack();
    }

    /** Returns the main panel shown on this dialog. */
    public GraphPreviewPanel getContent() {
        if (this.contentPanel == null) {
            this.contentPanel = new GraphPreviewPanel(getCanvas());
            this.contentPanel.initialise();
            this.contentPanel.setEnabled(true);
            // make any dialog in which this panel is embedded resizable
            // taken from https://blogs.oracle.com/scblog/entry/tip_making_joptionpane_dialog_resizable
            this.contentPanel.addHierarchyListener(new HierarchyListener() {
                @Override
                public void hierarchyChanged(HierarchyEvent e) {
                    Window window
                        = SwingUtilities.getWindowAncestor(GraphPreviewDialog.this.contentPanel);
                    if (window instanceof Dialog dialog) {
                        if (!dialog.isResizable()) {
                            dialog.setResizable(true);
                        }
                    }
                }
            });
        }
        return this.contentPanel;
    }

    private GraphPreviewPanel contentPanel;

    /** Returns the canvas shown on this dialog. */
    private GraphCanvas<G> getCanvas() {
        if (this.canvas == null) {
            this.canvas = createCanvas();
        }
        return this.canvas;
    }

    /**
     * Creates the proper canvas for the graph set in the constructor,
     * through a controller of the role of the graph.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    protected GraphCanvas<G> createCanvas() {
        GraphCanvas canvas;
        Graph shownGraph = this.graph;
        switch (this.graph.getRole()) {
        case CTRL:
            if (shownGraph instanceof ControlGraph) {
                canvas = new CtrlGraphViewController(createContext()).getCanvas();
            } else {
                canvas = null;
            }
            break;
        case HOST:
        case TYPE:
        case RULE:
            if (this.simulator != null || this.grammar != null) {
                shownGraph = GraphConverter.toAspect(this.graph);
                DisplayKind kind
                    = DisplayKind.toDisplay(ResourceKind.toResource(this.graph.getRole()));
                Simulator simulator = this.simulator;
                var controller = new AspectGraphViewController(simulator == null
                    ? null
                    : new SimulatorAspectContext(simulator, kind), kind.getGraphRole(), false);
                if (simulator == null) {
                    controller.setGrammar(this.grammar);
                }
                canvas = controller.getCanvas();
            } else {
                canvas = null;
            }
            break;
        default:
            canvas = null;
        }
        if (canvas == null) {
            canvas = new PlainGraphViewController(createContext()).getCanvas();
        }
        canvas.showGraph(shownGraph);
        canvas.getController().doLayout(false);
        return canvas;
    }

    /**
     * Creates a view context for a graph view of this dialog,
     * or returns {@code null} if the dialog has no simulator.
     */
    private <H extends @NonNull Graph> SimulatorViewContext<H> createContext() {
        Simulator simulator = this.simulator;
        return simulator == null
            ? null
            : new SimulatorViewContext<>(simulator);
    }

    private GraphCanvas<G> canvas;
    /** The graph to be displayed in the dialog. */
    protected final G graph;
    /** The simulator reference, may be null. */
    protected final Simulator simulator;
    /** The grammar model in case the simulator is null. */
    protected final GrammarModel grammar;

    /** Sets the static simulator in a global variable,
     * to be used by calls to {@link #showGraph(Graph)}.
     * @param simulator the simulator to be used by {@link #showGraph(Graph)}
     */
    public static void setSimulator(Simulator simulator) {
        GraphPreviewDialog.globalSimulator = simulator;
    }

    /**
     * Creates a dialog for the given graph, and sets it to visible.
     */
    public static void showGraph(Graph graph) {
        showGraph(globalSimulator, graph);
    }

    /**
     * Creates a dialog for the given graph and (possibly {@code null})
     * simulator, and sets it to visible. A graph with the same name and
     * role as one previewed less than a second ago is suppressed, so that a
     * call from a loop or from a repeatedly evaluated Prolog query does not
     * open a window per invocation.
     */
    public static <G extends Graph> void showGraph(Simulator simulator, G graph) {
        final GraphRole role = graph.getRole();
        final String name = graph.getName();
        synchronized (recentPreviews) {
            final Set<String> previews = recentPreviews.get(role);
            assert previews != null; // all graph roles are pre-populated
            if (previews.add(name)) {
                new GraphPreviewDialog<>(simulator, graph).setVisible(true);
                final Timer timer = new Timer();
                timer.schedule(new TimerTask() {
                    @Override
                    public void run() {
                        synchronized (recentPreviews) {
                            previews.remove(name);
                        }
                        timer.cancel();
                    }
                }, 1000);
            }
        }
    }

    /** Creates a panel showing a preview of a given graph. */
    static public GraphPreviewPanel createPanel(GrammarModel grammar, Graph graph) {
        return new GraphPreviewDialog<>(grammar, graph).getContent();
    }

    private static Simulator globalSimulator;
    private static Map<GraphRole,Set<String>> recentPreviews = new EnumMap<>(GraphRole.class);

    static {
        for (GraphRole role : GraphRole.values()) {
            recentPreviews.put(role, new HashSet<>());
        }
    }

    /** A panel showing a graph canvas. */
    public static class GraphPreviewPanel extends GraphPanel<@NonNull Graph> {
        /** Creates a panel for a given canvas. */
        public GraphPreviewPanel(GraphCanvas<? extends Graph> canvas) {
            super(canvas);
        }
    }
}