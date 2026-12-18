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

import java.awt.Component;

import javax.swing.Icon;
import javax.swing.JTabbedPane;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.util.AIGenerated;

/**
 * Tabbed pane that is the info panel of a display.
 * Enabling or disabling it enables or disables the components of its tabs
 * and not the pane itself, so that any tab can be selected
 * whether or not the display has something to show.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
class InfoTabbedPane extends JTabbedPane {
    /* Passes the enabling on to the components of the tabs. */
    @Override
    public void setEnabled(boolean enabled) {
        this.tabsEnabled = enabled;
        for (int i = 0; i < getTabCount(); i++) {
            getComponentAt(i).setEnabled(enabled);
        }
    }

    /* A tab that comes later is enabled as the tabs that are there. */
    @Override
    public void insertTab(@Nullable String title, @Nullable Icon icon,
                          @Nullable Component component, @Nullable String tip, int index) {
        if (component != null) {
            component.setEnabled(this.tabsEnabled);
        }
        super.insertTab(title, icon, component, tip, index);
    }

    /** Flag indicating that the components of the tabs are enabled. */
    private boolean tabsEnabled = true;
}
