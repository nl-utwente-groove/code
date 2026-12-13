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
package nl.utwente.groove.gui.action;

import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Relaunch;

/**
 * Action that quits the Simulator and starts it anew, in a fresh JVM
 * (gh #917), for settings that take effect at the next start. The grammar
 * is reopened, as at any start; everything else of the session, such as the
 * state space, is lost. The action is disabled if the form of the launch
 * does not allow the Simulator to start itself (see {@link Relaunch}).
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public class RestartAction extends SimulatorAction {
    /** Constructs an instance of the action. */
    public RestartAction(Simulator simulator) {
        super(simulator, Options.RESTART_ACTION_NAME, null);
        this.command = Relaunch.command();
        putValue(SHORT_DESCRIPTION, isPossible()
            ? "Quit and start the Simulator again, reopening the grammar; the state space is lost"
            : "This launch of GROOVE cannot restart itself; quit and start it again by hand");
        setEnabled(isPossible());
    }

    @Override
    public void refresh() {
        setEnabled(isPossible());
    }

    @Override
    public void execute() {
        List<String> command = this.command;
        if (command != null) {
            getActions().getQuitAction().tryRestart(command);
        }
    }

    /** Indicates if the Simulator can restart itself. */
    public boolean isPossible() {
        return this.command != null;
    }

    /** The command that starts the Simulator anew, if it can do so. */
    private final @Nullable List<String> command;
}
