package nl.utwente.groove.gui.action;

import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.gui.UserSettings;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Log;
import nl.utwente.groove.util.Relaunch;

/**
 * Action for quitting the simulator.
 */
@NonNullByDefault
public class QuitAction extends SimulatorAction {
    /** Constructs an instance of the action. */
    public QuitAction(Simulator simulator) {
        super(simulator, Options.QUIT_ACTION_NAME, null);
        putValue(ACCELERATOR_KEY, Options.QUIT_KEY);
    }

    @Override
    public void execute() {
        tryQuit();
    }

    /**
     * Tries to quit the simulator, giving the user the chance to save
     * unsaved changes or to cancel.
     * @return {@code true} if the simulator was closed, {@code false}
     * if the user cancelled the quit
     */
    @AIGenerated("Claude Opus 5, 2026-09")
    public boolean tryQuit() {
        return shutDown(null, "");
    }

    /**
     * Tries to quit the simulator and start it anew (gh #917), giving the
     * user the chance to save unsaved changes or to cancel. On success, this
     * JVM exits; the method returns only if it does not.
     * @param command the command that starts the simulator anew (see
     * {@link Relaunch#command()})
     * @return {@code false} if the user cancelled, or if the new simulator
     * could not be started, in which case this one stays open
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public boolean tryRestart(List<String> command) {
        return shutDown(command, "Could not restart the Simulator; please restart it by hand");
    }

    /**
     * Tries to quit the simulator and start the installer of a newer release
     * (gh #952), giving the user the chance to save unsaved changes or to
     * cancel. On success, this JVM exits; the method returns only if it does
     * not. The installer has to start before the exit, but replaces files
     * only once the user has gone through its first pages, and asks to close
     * GROOVE if it still runs by then.
     * @param command the command that starts the installer
     * @return {@code false} if the user cancelled, or if the installer could
     * not be started, in which case the simulator stays open
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public boolean tryInstall(List<String> command) {
        return shutDown(command, "Could not start the installer");
    }

    /**
     * Shuts the simulator down, if the user does not cancel when asked to
     * save unsaved changes, and optionally starts it anew.
     * @param relaunch the command to start just before the exit, if any: one
     * that starts the simulator anew or that installs a newer release;
     * {@code null} for an ordinary quit
     * @param failure the error message if the command cannot be started
     * @return {@code true} if the simulator was closed
     */
    private boolean shutDown(@Nullable List<String> relaunch, String failure) {
        boolean quit = getDisplaysPanel().saveAllEditors(true);
        if (quit) {
            // Saving the user settings is a convenience, whereas disposing of
            // the frame below is the only way the simulator ever closes: the
            // frame itself ignores the window closing event. A failure here is
            // therefore reported, but must not abort the shutdown.
            try {
                UserSettings.syncSettings(getSimulator());
            } catch (Throwable exc) {
                LOGGER.log(Level.WARNING, "Could not persist the user settings", exc);
            }
            if (relaunch != null) {
                // the new simulator reads the preferences at its start,
                // which may come before this one has disposed of anything
                flushPreferences();
                try {
                    Relaunch.start(relaunch);
                } catch (IOException exc) {
                    showErrorDialog(exc, failure);
                    return false;
                }
            }
            getDisplaysPanel().dispose();
            getFrame().dispose();
            flushPreferences();
            if (relaunch != null) {
                // the JVM would exit on disposal of the last window, but a
                // lingering non-daemon thread would then leave two simulators
                System.exit(0);
            }
        }
        return quit;
    }

    /** Tries to persist the user preferences. */
    private void flushPreferences() {
        try {
            Preferences.userRoot().flush();
        } catch (BackingStoreException e) {
            // do nothing if the backing store is inaccessible
        }
    }

    /** Logger for failures encountered while shutting down. */
    static private final Logger LOGGER = Log.getLogger("gui");
}