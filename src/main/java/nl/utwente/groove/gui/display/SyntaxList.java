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
import java.util.Collection;
import java.util.Map;

import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListSelectionModel;
import javax.swing.JList;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Algebras;
import nl.utwente.groove.util.AIGenerated;

/**
 * List of syntax items, each with its documentation as tool tip.
 * This is the content of a tab of the label syntax help of an editor;
 * the list of the built-in operators (see {@link #createOpsList()}) is also shown
 * where nothing is edited (gh #945).
 * Nothing can be selected in the list.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class SyntaxList extends JList<String> {
    /**
     * Constructs a list of given syntax items.
     * @param items the syntax items, in the order in which they are listed
     * @param docMap mapping from syntax items to their HTML-formatted documentation;
     * an item that is not in the map has no tool tip
     */
    public SyntaxList(Collection<String> items, Map<String,String> docMap) {
        this.docMap = docMap;
        setCellRenderer(new Renderer());
        setListData(items.toArray(String[]::new));
        addMouseListener(new DismissDelayer(this));
        setSelectionModel(new DefaultListSelectionModel() {
            @Override
            public void setSelectionInterval(int index0, int index1) {
                // do nothing
            }

            @Override
            public void setLeadSelectionIndex(int leadIndex) {
                // do nothing
            }
        });
    }

    /** Mapping from the syntax items to their documentation. */
    private final Map<String,String> docMap;

    /**
     * Creates and returns a list of the built-in attribute operators.
     * The user operations are not among them: they are in the tree of the user types.
     * @see Algebras#getOpDocMap()
     */
    public static SyntaxList createOpsList() {
        var docMap = Algebras.getOpDocMap();
        return new SyntaxList(docMap.keySet(), docMap);
    }

    /** Cell renderer that sets the documentation of an item as its tool tip. */
    private class Renderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, @Nullable Object value,
                                                      int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            Component result
                = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (result == this) {
                setToolTipText(SyntaxList.this.docMap.get(value));
            }
            return result;
        }
    }
}
