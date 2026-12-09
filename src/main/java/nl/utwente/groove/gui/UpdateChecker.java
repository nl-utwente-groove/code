/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2026 University of Twente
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
 */
package nl.utwente.groove.gui;

import java.awt.Desktop;
import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.time.Duration;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Log;
import nl.utwente.groove.util.UpdateCheck;
import nl.utwente.groove.util.UpdateCheck.Manifest;
import nl.utwente.groove.util.Version;

/**
 * The Simulator's side of the check for a newer release (gh #952): when to
 * check, and what to tell the user. The check itself is {@link UpdateCheck}.
 * <p>
 * The automatic check runs at start-up, on a background thread, at most once
 * per {@link #INTERVAL}, in a release version only, and not at all if the
 * user has switched off {@link Options#CHECK_FOR_UPDATES_OPTION}. A failure
 * is silent and does not count as a check. The manual check runs whatever the
 * preference and the time of the last check, and reports any outcome.
 * <p>
 * For now, every form of installation is pointed to the release page;
 * installing from within GROOVE is a later step of gh #952.
 * @author Arend Rensink
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public final class UpdateChecker {
    private UpdateChecker() {
        // no instances
    }

    /**
     * Starts the automatic check, if it is due: on a background thread, so
     * the caller returns at once. To be called once the frame is visible.
     */
    public static void checkAtStartUp(JFrame frame) {
        if (!isDue()) {
            return;
        }
        Thread thread = new Thread(() -> {
            try {
                Manifest manifest = UpdateCheck.fetch(UpdateCheck.getManifestURI());
                recordCheck();
                if (manifest != null && manifest.isNewer()
                    && !manifest.version().equals(getSkippedVersion())) {
                    SwingUtilities.invokeLater(() -> offer(frame, manifest));
                }
            } catch (IOException exc) {
                LOG.log(Level.DEBUG, "Update check failed", exc);
            } catch (InterruptedException exc) {
                Thread.currentThread().interrupt();
            }
        }, "GROOVE update check");
        thread.setDaemon(true);
        thread.start();
    }

    /** Indicates if the automatic check is to be carried out now. */
    private static boolean isDue() {
        if (!UpdateCheck.isApplicable()) {
            return false;
        }
        if (!Options.instance().isSelected(Options.CHECK_FOR_UPDATES_OPTION)) {
            return false;
        }
        if (UpdateCheck.isOverridden()) {
            // testing: check at every start
            return true;
        }
        long last = Options.userPrefs.getLong(LAST_CHECK_KEY, 0);
        long now = System.currentTimeMillis();
        // a last check in the future means a clock that was put back: check
        return now - last >= INTERVAL.toMillis() || now < last;
    }

    /**
     * Checks at once, on a background thread, and reports the outcome in
     * a dialog, whatever it is.
     */
    public static void checkNow(JFrame frame) {
        Thread thread = new Thread(() -> {
            try {
                Manifest manifest = UpdateCheck.fetch(UpdateCheck.getManifestURI());
                recordCheck();
                if (manifest != null && manifest.isNewer()) {
                    SwingUtilities.invokeLater(() -> offer(frame, manifest));
                } else {
                    SwingUtilities
                        .invokeLater(() -> JOptionPane
                            .showMessageDialog(frame,
                                               String
                                                   .format("No newer release of GROOVE is available; you are running %s.",
                                                           Version.NUMBER),
                                               TITLE, JOptionPane.INFORMATION_MESSAGE));
                }
            } catch (IOException exc) {
                SwingUtilities
                    .invokeLater(() -> JOptionPane
                        .showMessageDialog(frame,
                                           "Could not check for updates: " + exc.getMessage(),
                                           TITLE, JOptionPane.WARNING_MESSAGE));
            } catch (InterruptedException exc) {
                Thread.currentThread().interrupt();
            }
        }, "GROOVE update check");
        thread.setDaemon(true);
        thread.start();
    }

    /** Records the time of a successful check. */
    private static void recordCheck() {
        Options.userPrefs.putLong(LAST_CHECK_KEY, System.currentTimeMillis());
    }

    /** Returns the version the user has chosen to skip, if any. */
    private static @Nullable String getSkippedVersion() {
        return Options.userPrefs.get(SKIPPED_VERSION_KEY, null);
    }

    /** Tells the user about a newer release, and acts on the answer. */
    private static void offer(JFrame frame, Manifest manifest) {
        String message = String
            .format("<html>GROOVE %s is available; you are running %s.<br>"
                + "Its release page has the release notes and the downloads.", manifest.version(),
                    Version.NUMBER);
        int answer = JOptionPane
            .showOptionDialog(frame, message, TITLE, JOptionPane.DEFAULT_OPTION,
                              JOptionPane.INFORMATION_MESSAGE, null, ANSWERS, ANSWERS[0]);
        switch (answer) {
        case 0 -> browse(frame, manifest.page());
        case 2 -> Options.userPrefs.put(SKIPPED_VERSION_KEY, manifest.version());
        default -> {
            // later, or the dialog was closed: ask again after the next interval
        }
        }
    }

    /** Opens a page in the user's browser, or names it if that is impossible. */
    private static void browse(JFrame frame, URI page) {
        try {
            if (Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(page);
                return;
            }
        } catch (IOException exc) {
            LOG.log(Level.DEBUG, "Opening the release page failed", exc);
        }
        JOptionPane
            .showMessageDialog(frame, "The release page is at " + page, TITLE,
                               JOptionPane.INFORMATION_MESSAGE);
    }

    /** Minimal time between two automatic checks. */
    static final Duration INTERVAL = Duration.ofDays(7);
    /** User preference key of the time of the last successful check. */
    private static final String LAST_CHECK_KEY = "updateLastCheck";
    /** User preference key of the version the user has chosen to skip. */
    private static final String SKIPPED_VERSION_KEY = "updateSkippedVersion";
    /** Title of the dialogs. */
    private static final String TITLE = "GROOVE Update";
    /** Answers to the offer of a newer release. */
    private static final String[] ANSWERS = {"Go to Release Page", "Later", "Skip This Version"};
    private static final Logger LOG = Log.getLogger("update");
}
