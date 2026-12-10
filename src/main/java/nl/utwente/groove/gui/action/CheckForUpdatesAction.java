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

import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.Simulator;
import nl.utwente.groove.gui.UpdateChecker;
import nl.utwente.groove.util.AIGenerated;

/**
 * Action that checks at once for a newer release of GROOVE (gh #952),
 * whatever the preference and the time of the last check.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public class CheckForUpdatesAction extends AbstractAction {
    /** Constructs an instance of the action. */
    public CheckForUpdatesAction(Simulator simulator) {
        super(Options.CHECK_FOR_UPDATES_ACTION_NAME);
        this.simulator = simulator;
    }

    @Override
    public void actionPerformed(ActionEvent evt) {
        UpdateChecker.checkNow(this.simulator);
    }

    private final Simulator simulator;
}
