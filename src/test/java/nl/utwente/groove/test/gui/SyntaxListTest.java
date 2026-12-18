/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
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
 *
 * $Id$
 */
package nl.utwente.groove.test.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.JComponent;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.Algebras;
import nl.utwente.groove.gui.display.SyntaxList;
import nl.utwente.groove.util.AIGenerated;

/**
 * Tests the list of syntax items with their documentation (gh #945):
 * its items, their tool tips, and that nothing can be selected in it.
 * The list is not shown, so this test does not need a display.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class SyntaxListTest {
    /** The items are listed in the order given, each with its documentation as tool tip. */
    @Test
    public void testItems() {
        var list = new SyntaxList(List.of("b", "a", "c"), Map.of("a", "on a", "b", "on b"));
        assertEquals(List.of("b", "a", "c"), items(list));
        assertEquals("on b", toolTip(list, 0));
        assertEquals("on a", toolTip(list, 1));
        assertNull(toolTip(list, 2));
    }

    /** Nothing can be selected. */
    @Test
    public void testSelection() {
        var list = new SyntaxList(List.of("b", "a", "c"), Map.of());
        list.setSelectedIndex(1);
        assertTrue(list.isSelectionEmpty());
        list.setSelectionInterval(0, 2);
        assertTrue(list.isSelectionEmpty());
    }

    /** The list of the operators has the built-in operators, all of them documented. */
    @Test
    public void testOpsList() {
        var docMap = Algebras.getOpDocMap();
        var list = SyntaxList.createOpsList();
        assertEquals(new ArrayList<>(docMap.keySet()), items(list));
        assertTrue(list.getModel().getSize() > 0);
        for (int i = 0; i < list.getModel().getSize(); i++) {
            assertSame(docMap.get(item(list, i)), toolTip(list, i));
        }
    }

    /** Returns the items of a list, in the order of the list. */
    private List<String> items(SyntaxList list) {
        var result = new ArrayList<String>();
        for (int i = 0; i < list.getModel().getSize(); i++) {
            result.add(item(list, i));
        }
        return result;
    }

    /** Returns the item at a given index of a list. */
    private String item(SyntaxList list, int index) {
        var result = list.getModel().getElementAt(index);
        if (result == null) {
            throw new AssertionError("No item at index " + index);
        }
        return result;
    }

    /** Returns the tool tip with which a list shows the item at a given index. */
    private @Nullable String toolTip(SyntaxList list, int index) {
        var renderer = (JComponent) list
            .getCellRenderer()
            .getListCellRendererComponent(list, item(list, index), index, false, false);
        return renderer.getToolTipText();
    }
}
