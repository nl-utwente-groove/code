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
import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.ProgressMonitor;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Log;
import nl.utwente.groove.util.Relaunch;
import nl.utwente.groove.util.UpdateCheck;
import nl.utwente.groove.util.UpdateCheck.Installer;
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
 * An installation made by one of GROOVE's installers downloads the
 * installer of the newer release and verifies its SHA-256. On Windows, the
 * Simulator then asks once more, quits and starts the installer's wizard,
 * whose last page offers to start the new version; on macOS it opens the disk image and
 * offers to quit, for the user to drag the application into place; on Linux
 * it opens the package with the desktop's software installer, and names the
 * command that installs it. A zip installation is pointed to the release
 * page.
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
    public static void checkAtStartUp(Simulator simulator) {
        if (!isDue()) {
            return;
        }
        Thread thread = new Thread(() -> {
            try {
                Manifest manifest = UpdateCheck.fetch(UpdateCheck.getManifestURI());
                recordCheck();
                if (manifest != null && manifest.isNewer()
                    && !manifest.version().equals(getSkippedVersion())) {
                    SwingUtilities.invokeLater(() -> offer(simulator, manifest));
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
    public static void checkNow(Simulator simulator) {
        JFrame frame = simulator.getFrame();
        Thread thread = new Thread(() -> {
            try {
                Manifest manifest = UpdateCheck.fetch(UpdateCheck.getManifestURI());
                recordCheck();
                if (manifest != null && manifest.isNewer()) {
                    SwingUtilities.invokeLater(() -> offer(simulator, manifest));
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
    private static void offer(Simulator simulator, Manifest manifest) {
        JFrame frame = simulator.getFrame();
        if (DOWNLOADING.get()) {
            // the offer was taken up already
            JOptionPane
                .showMessageDialog(frame, String
                    .format("The installer of GROOVE %s is already being downloaded.",
                            manifest.version()), TITLE, JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String type = getInstallerType();
        Installer installer = type == null
            ? null
            : manifest.installer(UpdateCheck.platformKey(type));
        String message = String
            .format("<html>GROOVE %s is available; you are running %s.<br>"
                + "Its release page has the release notes and the downloads.", manifest.version(),
                    Version.NUMBER);
        String[] answers = ANSWERS;
        if (installer != null) {
            assert type != null;
            message += "<br><br>" + switch (type) {
            case MSI_TYPE -> "Install Now downloads the installer, closes GROOVE and starts the "
                + "installation;<br>its last page offers to start the new version.";
            case DMG_TYPE -> "Download Now downloads the disk image and opens it, "
                + "for you to drag GROOVE<br>into Applications once this GROOVE is closed.";
            default -> "Download Now downloads the package and opens it with the "
                + "software installer;<br>File &gt; Restart then starts the new version.";
            };
            answers = MSI_TYPE.equals(type)
                ? INSTALL_ANSWERS
                : DOWNLOAD_ANSWERS;
        }
        int answer = JOptionPane
            .showOptionDialog(frame, message, TITLE, JOptionPane.DEFAULT_OPTION,
                              JOptionPane.INFORMATION_MESSAGE, null, answers, answers[0]);
        switch (answer(answer, installer != null)) {
        case DOWNLOAD -> {
            assert installer != null && type != null;
            download(simulator, manifest, installer, type);
        }
        case PAGE -> browse(frame, manifest.page());
        case SKIP -> Options.userPrefs.put(SKIPPED_VERSION_KEY, manifest.version());
        default -> {
            // later: ask again after the next interval
        }
        }
    }

    /**
     * Returns the answer that an option of the offer dialog stands for.
     * A pure function, for testing.
     * @param option the index of the chosen option, or a negative number if
     * the dialog was closed
     * @param installable whether the dialog offered to download an
     * installer, as its first option
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static Answer answer(int option, boolean installable) {
        if (option < 0) {
            return Answer.LATER;
        }
        // align the options with those without the download
        int index = installable
            ? option
            : option + 1;
        return switch (index) {
        case 0 -> Answer.DOWNLOAD;
        case 1 -> Answer.PAGE;
        case 3 -> Answer.SKIP;
        // later, or the dialog was closed
        default -> Answer.LATER;
        };
    }

    /** The answers to the offer of a newer release. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public enum Answer {
        /** Download the installer, and install or open it. */
        DOWNLOAD,
        /** Open the release page. */
        PAGE,
        /** Ask again after the next interval. */
        LATER,
        /** Never offer this version again. */
        SKIP
    }

    /**
     * Returns the file type of the installer that made this GROOVE, if it
     * was made by one: only an installation reveals itself, by the system
     * property {@link Relaunch#APP_PATH_PROPERTY} that its jpackage launcher
     * sets. A zip, or a development launch, has no installer to update with.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static @Nullable String getInstallerType() {
        String appPath = System.getProperty(Relaunch.APP_PATH_PROPERTY);
        if (appPath == null || appPath.isEmpty()) {
            return null;
        }
        return UpdateCheck.installerType();
    }

    /**
     * Downloads the installer of a newer release on a background thread,
     * showing the progress, and hands it over once it is verified: an msi
     * is installed, a disk image or package is opened. Only one download
     * runs at a time.
     * Called on the event dispatch thread.
     * @param type the file type of the installer
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static void download(Simulator simulator, Manifest manifest, Installer installer,
                                 String type) {
        JFrame frame = simulator.getFrame();
        // the check stays available during a download, which another one
        // into the same file would spoil
        if (!DOWNLOADING.compareAndSet(false, true)) {
            JOptionPane
                .showMessageDialog(frame, "The installer is already being downloaded.", TITLE,
                                   JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Path dir = UpdateCheck.downloadDir();
        Path target = dir.resolve(installer.name());
        ProgressMonitor monitor = new ProgressMonitor(frame,
            String.format("Downloading the installer of GROOVE %s", manifest.version()), null, 0,
            PROGRESS_MAX);
        monitor.setMillisToDecideToPopup(100);
        monitor.setMillisToPopup(300);
        // the monitor does not tell when it is cancelled, so it is asked,
        // independently of the progress, which a stalled download has none of.
        // It also decides to show itself only when told of the progress, and
        // not before it has existed for a while, so it is told the current
        // progress as well: otherwise a download that stalls at once, or
        // waits for its response, shows no dialog and so cannot be cancelled
        AtomicBoolean cancelled = new AtomicBoolean();
        AtomicInteger current = new AtomicInteger();
        Timer cancelPoll = new Timer(CANCEL_POLL_MILLIS, evt -> {
            if (monitor.isCanceled()) {
                cancelled.set(true);
            } else {
                monitor.setProgress(current.get());
            }
        });
        cancelPoll.start();
        AtomicInteger shown = new AtomicInteger(-1);
        UpdateCheck.Progress progress = (done, total) -> {
            int value = total > 0
                ? (int) Math.min(PROGRESS_MAX - 1, done * PROGRESS_MAX / total)
                : 0;
            // with an unknown total, show the progress per 100 kB
            int step = total > 0
                ? value
                : (int) (done / 100_000);
            current.set(value);
            if (shown.getAndSet(step) != step) {
                String note = total > 0
                    ? String.format("%.1f of %.1f MB", done / 1e6, total / 1e6)
                    : String.format("%.1f MB", done / 1e6);
                SwingUtilities.invokeLater(() -> {
                    if (!monitor.isCanceled()) {
                        monitor.setNote(note);
                        monitor.setProgress(value);
                    }
                });
            }
            return !cancelled.get();
        };
        Thread thread = new Thread(() -> {
            Exception failure = null;
            try {
                Files.createDirectories(dir);
                removeOtherFiles(dir, target);
                UpdateCheck.download(installer, target, progress);
            } catch (InterruptedException exc) {
                Thread.currentThread().interrupt();
                failure = exc;
            } catch (IOException | RuntimeException exc) {
                failure = exc;
            }
            Exception outcome = failure;
            SwingUtilities.invokeLater(() -> {
                try {
                    cancelPoll.stop();
                    // a download may complete although it was just cancelled
                    boolean stopped = cancelled.get() || monitor.isCanceled()
                        || outcome instanceof InterruptedIOException
                        || outcome instanceof InterruptedException;
                    monitor.close();
                    if (stopped) {
                        // nothing to tell; the next download clears the directory
                    } else if (outcome != null) {
                        reportFailure(frame, manifest, outcome);
                    } else {
                        switch (type) {
                        case MSI_TYPE -> install(simulator, manifest, target);
                        case DMG_TYPE -> openDiskImage(simulator, target);
                        default -> openPackage(simulator, target, type);
                        }
                    }
                } finally {
                    DOWNLOADING.set(false);
                }
            });
        }, "GROOVE update download");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Tells the user that the installer could not be downloaded, and offers
     * the release page instead.
     * Called on the event dispatch thread.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static void reportFailure(JFrame frame, Manifest manifest, Exception exc) {
        LOG.log(Level.WARNING, "Downloading the installer failed", exc);
        String reason = exc.getMessage();
        int answer = JOptionPane
            .showOptionDialog(frame, "Could not download the installer: " + (reason == null
                ? exc.getClass().getSimpleName()
                : reason), TITLE, JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null,
                              FAILURE_ANSWERS, FAILURE_ANSWERS[0]);
        if (answer == 0) {
            browse(frame, manifest.page());
        }
    }

    /**
     * Deletes the files of the download directory other than a given one:
     * installers of earlier updates, and parts of failed downloads.
     * A file that cannot be deleted is left.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static void removeOtherFiles(Path dir, Path keep) throws IOException {
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
            for (Path file : files) {
                if (!file.equals(keep) && Files.isRegularFile(file)) {
                    try {
                        Files.delete(file);
                    } catch (IOException exc) {
                        LOG.log(Level.DEBUG, "Could not delete " + file, exc);
                    }
                }
            }
        }
    }

    /**
     * Asks whether to install now, since the user may have gone on working
     * during the download, and if so quits the Simulator, giving the user
     * the chance to save unsaved changes, and starts the wizard of a
     * downloaded installer. Once the wizard has started, GROOVE is closed
     * whatever becomes of the installation. The
     * installation is per user, so it needs no elevation; the installer
     * replaces the running version on account of its upgrade code. The
     * wizard writes a log next to the installer.
     * Called on the event dispatch thread.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static void install(Simulator simulator, Manifest manifest, Path msi) {
        String systemRoot = System.getenv("SystemRoot");
        String msiexec = systemRoot == null
            ? "msiexec"
            : systemRoot + File.separator + "System32" + File.separator + "msiexec.exe";
        Path log = msi.resolveSibling(INSTALL_LOG);
        List<String> command = List.of(msiexec, "/i", msi.toString(), "/l*v", log.toString());
        int answer = JOptionPane
            .showOptionDialog(simulator.getFrame(), String
                .format("<html>The installer of GROOVE %s is downloaded and verified.<br>"
                    + "Close GROOVE and start the installation?", manifest.version()), TITLE,
                              JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                              READY_ANSWERS, READY_ANSWERS[0]);
        if (answer != 0 || !simulator.getActions().getQuitAction().tryInstall(command)) {
            JOptionPane
                .showMessageDialog(simulator.getFrame(),
                                   "GROOVE was not updated. The downloaded installer is at\n" + msi,
                                   TITLE, JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * Opens a downloaded disk image in the Finder, and offers to close
     * GROOVE, which the Finder cannot replace while it runs. The
     * replacement itself is the user's: dragging the application into
     * Applications, as at the first installation. Replacing it from here,
     * by mounting the image and copying the application from a helper
     * script, is possible in principle but fragile.
     * Called on the event dispatch thread.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static void openDiskImage(Simulator simulator, Path dmg) {
        JFrame frame = simulator.getFrame();
        if (!open(dmg)) {
            JOptionPane
                .showMessageDialog(frame, "<html>Could not open the disk image; it is at<br>" + escape(dmg.toString())
                    + "<br>Open it, then close GROOVE and drag it into Applications.", TITLE,
                                   JOptionPane.WARNING_MESSAGE);
            return;
        }
        int answer = JOptionPane
            .showOptionDialog(frame,
                              "<html>The disk image of the new version is open in the Finder.<br>"
                                  + "Close GROOVE, drag GROOVE from the disk image into "
                                  + "Applications,<br>replacing the old version, and start it "
                                  + "again.",
                              TITLE, JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                              null, CLOSE_ANSWERS, CLOSE_ANSWERS[0]);
        if (answer == 0) {
            simulator.getActions().getQuitAction().tryQuit();
        }
    }

    /**
     * Opens a downloaded Linux package with the desktop's handler for its
     * type, normally a software installer that asks for the password
     * needed to install as root. GROOVE keeps running: the package manager
     * replaces files by renaming new ones into place, so the running JVM
     * keeps the jars it has open, and File &gt; Restart starts the new
     * version. That only holds for files that are open already, though: a
     * class from a jar that the JVM has not opened yet is no longer found.
     * The message therefore asks to restart at once. Since not every
     * desktop installs local packages, it also gives the command that does.
     * Called on the event dispatch thread.
     * @param type {@code deb} or {@code rpm}
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static void openPackage(Simulator simulator, Path pkg, String type) {
        String file = escape(shellQuote(pkg.toString()));
        // the packages are not signed, which zypper refuses by default
        String command = DEB_TYPE.equals(type)
            ? "sudo apt install " + file
            : "sudo dnf install " + file + "<br>or: sudo zypper install --allow-unsigned-rpm "
                + file;
        String opened = open(pkg)
            ? "The package of the new version is opened with the software installer."
            : "Could not open the package with a software installer.";
        JOptionPane
            .showMessageDialog(simulator.getFrame(),
                               "<html>" + opened + "<br>If it does not install it, install it "
                                   + "from a terminal:<br><tt>" + command + "</tt><br><br>"
                                   + "Once it is installed, restart GROOVE at once "
                                   + "(File &gt; Restart):<br>this starts the new version, and the "
                                   + "running one may fail now that its files are replaced.",
                               TITLE, JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Quotes a string for use as a single word of a shell command, if it
     * has any character that a shell might treat specially.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static String shellQuote(String word) {
        return word.matches("[A-Za-z0-9_@%+=:,./-]+")
            ? word
            : "'" + word.replace("'", "'\\''") + "'";
    }

    /** Escapes a string for use in the HTML text of a dialog. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Opens a file with the desktop's handler for its type.
     * @return {@code true} if the desktop accepted the request
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static boolean open(Path file) {
        try {
            if (Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file.toFile());
                return true;
            }
        } catch (IOException exc) {
            LOG.log(Level.DEBUG, "Opening " + file + " failed", exc);
        }
        return false;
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
    /** Answers to the offer of a newer release that can be installed from within. */
    private static final String[] INSTALL_ANSWERS
        = {"Install Now", "Go to Release Page", "Later", "Skip This Version"};
    /** Answers to the offer of a newer release that can be downloaded and opened. */
    private static final String[] DOWNLOAD_ANSWERS
        = {"Download Now", "Go to Release Page", "Later", "Skip This Version"};
    /** Answers to the request to close GROOVE for a replacement by hand. */
    private static final String[] CLOSE_ANSWERS = {"Close GROOVE", "Keep Running"};
    /** Answers to the request to install a downloaded installer. */
    private static final String[] READY_ANSWERS = {"Install Now", "Not Now"};
    /** Answers to the report of a failed download. */
    private static final String[] FAILURE_ANSWERS = {"Go to Release Page", "Close"};
    /** File type of the Windows installer. */
    private static final String MSI_TYPE = "msi";
    /** File type of the macOS installer. */
    private static final String DMG_TYPE = "dmg";
    /** File type of the Debian package. */
    private static final String DEB_TYPE = "deb";
    /** Set while an installer is being downloaded. */
    private static final AtomicBoolean DOWNLOADING = new AtomicBoolean();
    /** Time between two looks at whether the download is cancelled, in milliseconds. */
    private static final int CANCEL_POLL_MILLIS = 200;
    /** File name of the installation log, next to the installer. */
    private static final String INSTALL_LOG = "install.log";
    /** Maximum of the download progress. */
    private static final int PROGRESS_MAX = 1000;
    private static final Logger LOG = Log.getLogger("update");
}
