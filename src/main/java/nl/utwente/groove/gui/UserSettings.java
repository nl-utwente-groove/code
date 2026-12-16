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
 */
package nl.utwente.groove.gui;

import java.awt.Frame;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.prefs.Preferences;

import javax.swing.JFrame;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;

import nl.utwente.groove.gui.dialog.GrooveFileChooser;
import nl.utwente.groove.gui.display.DisplayKind;
import nl.utwente.groove.gui.display.LTSDisplay;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;

/**
 * Class that saves some basic information on the status of the Simulator.
 * @author Eduardo Zambon
 */
public class UserSettings {
    /** Reads and applies previously stored settings. */
    public static void applyUserSettings(Simulator simulator) {
        if (started) {
            throw Exceptions.illegalState("User settings initialised multiple times");
        }
        started = true;
        applyFrameSettings(simulator);
        applyLocationSettings(simulator);
        applyDisplaySettings(simulator);
        persistables.forEach(p -> p.apply());
    }

    /** Flag indicating that {@link #applyUserSettings(Simulator)} has been invoked. */
    static private boolean started;

    /** Reads and applies previously stored settings. */
    private static void applyFrameSettings(Simulator simulator) {
        String simMax = userPrefs.get(SIM_MAX_KEY, "");
        String simWidth = userPrefs.get(SIM_WIDTH_KEY, "");
        String simHeight = userPrefs.get(SIM_HEIGHT_KEY, "");

        if (!simMax.isEmpty() && !simWidth.isEmpty() && !simHeight.isEmpty()) {
            JFrame frame = simulator.getFrame();
            if (Boolean.parseBoolean(simMax)) {
                frame.setExtendedState(Frame.MAXIMIZED_BOTH);
            } else {
                int w = Integer.parseInt(simWidth);
                int h = Integer.parseInt(simHeight);
                frame.setSize(w, h);
            }
        }
        simulator.getFrame().addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                simulator.getFrame().removeWindowListener(this);
                applyDividerSettings(simulator);
            }
        });
    }

    /**
     * Restores the divider positions of the simulator's split panes.
     * This has to wait until the frame has been opened: before that, the frame
     * has its packed rather than its final size, and a split pane laid out
     * below its preferred size gives both sides their minimum sizes. Since the
     * displays+info panel hands all extra space to the displays, its info
     * panel would then never get beyond its minimum width.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static void applyDividerSettings(Simulator simulator) {
        JSplitPane grammarPanel = simulator.getGrammarPanel();
        getIntPref(GRAMMAR_DIV_POS_KEY).ifPresent(grammarPanel::setDividerLocation);
        JSplitPane listsPanel = simulator.getListsPanel();
        getIntPref(LISTS_DIV_POS_KEY).ifPresent(listsPanel::setDividerLocation);
        // the width of the displays+info panel follows from the grammar panel's divider
        grammarPanel.validate();
        // the info panel keeps its width, the displays take the rest
        JSplitPane displaysInfoPanel = simulator.getDisplaysInfoPanel();
        int available = displaysInfoPanel.getWidth() - displaysInfoPanel.getInsets().left
            - displaysInfoPanel.getInsets().right - displaysInfoPanel.getDividerSize();
        int infoWidth = getIntPref(INFO_WIDTH_KEY).orElse((int) (available * DEFAULT_INFO_SHARE));
        displaysInfoPanel
            .setDividerLocation(displaysInfoPanel.getInsets().left
                + Math.max(0, available - infoWidth));
    }

    /** Returns the stored integer value for a given key, if there is a well-formed one. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static OptionalInt getIntPref(String key) {
        String value = userPrefs.get(key, "");
        try {
            return value.isEmpty()
                ? OptionalInt.empty()
                : OptionalInt.of(Integer.parseInt(value));
        } catch (NumberFormatException exc) {
            return OptionalInt.empty();
        }
    }

    private static boolean isFrameMaximized(JFrame frame) {
        return frame.getExtendedState() == Frame.MAXIMIZED_BOTH;
    }

    private static int getFrameWidth(JFrame frame) {
        return frame.getWidth();
    }

    private static int getFrameHeight(JFrame frame) {
        return frame.getHeight();
    }

    /** Restores the persisted user preferences into a given simulator. */
    private static void applyLocationSettings(final Simulator simulator) {
        String location = userPrefs.get(LOCATION_KEY, "");
        if (!location.isEmpty()) {
            // Set the value back so that an error in loading does not
            // reoccur forever from now on
            userPrefs.remove(LOCATION_KEY);
            try {
                final SystemStore store = SystemStore.newStore(new File(location), false, false);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            simulator.getActions().getLoadGrammarAction().load(store);
                        } catch (IOException e) {
                            // don't load if we're going to be difficult
                        }
                    }
                });
            } catch (IOException e) {
                // don't load if we're going to be difficult
            }
        }
    }

    private static void applyDisplaySettings(final Simulator simulator) {
        String display = userPrefs.get(DISPLAY_KEY, "");
        DisplayKind kindValue = null;
        if (!display.isEmpty()) {
            try {
                kindValue = DisplayKind.valueOf(display);
            } catch (IllegalArgumentException exc) {
                // do nothing
            }
        }
        int stateBoundValue;
        try {
            stateBoundValue = Integer.parseInt(userPrefs.get(STATE_BOUND_KEY, "1000"));
        } catch (NumberFormatException e) {
            stateBoundValue = 1000;
        }
        final DisplayKind kind = kindValue;
        final int stateBound = stateBoundValue;
        if (kind != null) {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    simulator.getModel().setDisplay(kind);
                    ((LTSDisplay) simulator.getDisplaysPanel().getDisplay(DisplayKind.LTS))
                        .setStateBound(stateBound);
                }
            });
        }
    }

    /** Synchronises saved settings with the current ones. */
    public static void syncSettings(Simulator simulator) {
        if (!started) {
            throw Exceptions.illegalState("User settings not initialised");
        }
        syncFrameSettings(simulator);
        syncLocationSettings(simulator);
        syncDisplaySettings(simulator);
        syncFileChoosers();
        persistables.forEach(p -> p.sync());
    }

    /** Synchronises saved settings with the current ones. */
    private static void syncFrameSettings(Simulator simulator) {
        JFrame frame = simulator.getFrame();
        String simMax = Boolean.toString(isFrameMaximized(frame));
        String simWidth = Integer.toString(getFrameWidth(frame));
        String simHeight = Integer.toString(getFrameHeight(frame));

        userPrefs.put(SIM_MAX_KEY, simMax);
        userPrefs.put(SIM_WIDTH_KEY, simWidth);
        userPrefs.put(SIM_HEIGHT_KEY, simHeight);
        int grammarPos = simulator.getGrammarPanel().getDividerLocation();
        userPrefs.put(GRAMMAR_DIV_POS_KEY, "" + grammarPos);
        int infoWidth = simulator.getDisplaysInfoPanel().getRightComponent().getWidth();
        userPrefs.put(INFO_WIDTH_KEY, "" + infoWidth);
        // superseded by the info panel width
        userPrefs.remove(OLD_DISPLAYS_INFO_DIV_POS_KEY);
        int listsPos = simulator.getListsPanel().getDividerLocation();
        userPrefs.put(LISTS_DIV_POS_KEY, "" + listsPos);
    }

    /** Persists the state of the simulator into the user preferences. */
    private static void syncLocationSettings(Simulator simulator) {
        SimulatorModel model = simulator.getModel();
        if (model != null) {
            SystemStore store = model.getStore();
            if (store != null) {
                File location = store.getLocation();
                userPrefs.put(LOCATION_KEY, location.toString());
            }
        }
    }

    /** Persists the selected display. */
    private static void syncDisplaySettings(Simulator simulator) {
        Object display = simulator.getModel().getDisplay().name();
        userPrefs.put(DISPLAY_KEY, display.toString());
        Integer stateBound = ((LTSDisplay) simulator.getDisplaysPanel().getDisplay(DisplayKind.LTS))
            .getStateBound();
        userPrefs.put(STATE_BOUND_KEY, stateBound.toString());
    }

    /** Persists file choosers. */
    static private void syncFileChoosers() {
        GrooveFileChooser
            .getChoosers()
            .forEach(c -> Options.storeUserPrefs(c.toKey(), c.newPrefs()));
    }

    /** The persistently stored user preferences. */
    private static final Preferences userPrefs = Options.userPrefs;
    /** Key for the selected display. */
    private static final String DISPLAY_KEY = "Selected display";
    /**
     * Former key for the divider position in the displays+info panel,
     * stored from the left and therefore meaningless for another frame width.
     */
    static private final String OLD_DISPLAYS_INFO_DIV_POS_KEY =
        "Displays+info panel divider position";
    /** Key for the width of the info panel, right of the displays. */
    static private final String INFO_WIDTH_KEY = "Info panel width";
    /** Share of the displays+info panel that the info panel gets if no width is stored. */
    static private final double DEFAULT_INFO_SHARE = 0.2;
    /** Key for the divider position in the main panel. */
    static private final String GRAMMAR_DIV_POS_KEY = "Main panel divider position";
    /** Key for the divider position in the lists panel. */
    static private final String LISTS_DIV_POS_KEY = "Rule-Graph divider position";
    /** Key for the grammar location. */
    private static final String LOCATION_KEY = "Grammar location";
    static private final String SIM_HEIGHT_KEY = "Simulator height";
    static private final String SIM_MAX_KEY = "Simulator maximized";
    static private final String SIM_WIDTH_KEY = "Simulator width";
    static private final String STATE_BOUND_KEY = "Maximum state displayed";

    /**
     * Registers a persistable object.
     * This will result in {@link Persistable#apply()} being called upon the object
     * at initialisation, and {@link Persistable#sync()} upon exit.
     */
    static public void register(Persistable persistable) {
        persistables.add(persistable);
        if (started) {
            persistable.apply();
        }
    }

    /** List of registered persistables. */
    static private List<Persistable> persistables = new ArrayList<>();

    /** Interface for classes with persistable information. */
    static public interface Persistable {
        /** Callback method to read and apply user preferences. */
        default public void apply() {
            // empty by default
        }

        /** Callback method to save user preferences. */
        public void sync();

        /** Retrieves the value for a given entry. */
        default public String getPref(Entry entry) {
            return getPrefs().get(entry.key(), entry.defaultValue());
        }

        /** Retrieves the value for a given entry, parsed as a {@link Boolean}. */
        default public Boolean getBoolPref(Entry entry) {
            return Boolean.parseBoolean(getPref(entry));
        }

        /** Inserts a value for a given entry into a given preferences map. */
        default public void putPref(Entry entry, String value) {
            getPrefs().put(entry.key(), value);
        }

        /** Inserts an object-typed value for a given entry into a given preferences map. */
        default public void putPref(Entry entry, Object value) {
            getPrefs()
                .put(entry.key(), value == null
                    ? ""
                    : "" + value);
        }

        /** Returns the preferences object associated with this persistable. */
        public Preferences getPrefs();

        /** User settings entry. */
        static public record Entry(String key, String defaultValue) {
            /** Constructs an entry from a given key and object-typed default value.
             * The actual default value is obtained from the object by prepending it with the empty string.
             */
            public Entry(String key, Object defaultValue) {
                this(key, defaultValue == null
                    ? ""
                    : "" + defaultValue);
            }
            // empty
        }
    }
}
