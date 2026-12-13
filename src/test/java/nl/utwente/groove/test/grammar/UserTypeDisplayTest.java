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
package nl.utwente.groove.test.grammar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.SwingUtilities;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.gui.tree.TypeTree;
import nl.utwente.groove.gui.tree.TypeTree.TypeTreeNode;
import nl.utwente.groove.gui.view.AspectGraphViewController;
import nl.utwente.groove.gui.view.GraphCanvas;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.line.StringFormat;

/**
 * Tests how a declared user type is shown (gh #944): as {@code user<Stack>}, and in
 * the label tree of a type graph as in the type graph itself, both
 * taking it from {@link Sort#toLine(String)}.
 * The type graph is that of {@link UserTypeFixture}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class UserTypeDisplayTest {
    /**
     * Detaches the canvases that the test made from the display options, which
     * outlive it, and unloads the user classes that the fixture loaded.
     */
    @AfterEach
    public void tearDown() throws Exception {
        SwingUtilities.invokeAndWait(() -> this.canvases.forEach(GraphCanvas::removeListeners));
        this.canvases.clear();
        UserTypeFixture.unloadUserClasses();
    }

    /** The canvases made by the test. */
    private final List<GraphCanvas<?>> canvases = new ArrayList<>();

    /**
     * In the label tree of a type graph, an attribute with a declared user type shows
     * that type, in the form that the type graph has for it; an attribute without
     * declaration shows the sort.
     */
    @Test
    public void testLabelTree() throws Exception {
        var texts = getRowTexts(UserTypeFixture.newGrammar());
        assertEquals(List.of("c", "k", "q", "s", "u"), texts.keySet().stream().sorted().toList());
        assertShows(texts, "s", Sort.USER, "UserTypeStack");
        assertShows(texts, "q", Sort.USER, "UserTypeQueue");
        assertShows(texts, "c", Sort.USER, "UserContainer");
        assertShows(texts, "k", Sort.USER, "UserTypeCounter");
        // without declared user type, the sort is shown
        var undeclared = texts.get("u");
        assert undeclared != null; // tested above
        assertTrue(undeclared.contains(Sort.USER.getName()), undeclared);
        assertFalse(undeclared.contains("UserType"), undeclared);
    }

    /**
     * A sequence attribute with a declared element type shows that type after its
     * sort, as {@code userseq<Stack>} (gh #942).
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testSequenceLabelTree() throws Exception {
        var type = UserTypeFixture
            .typeGraph("type", "userseq:us", "userseq=UserTypeStack:ss",
                       "userseq=UserContainer:cs");
        var texts = getRowTexts(UserTypeFixture.newGrammar(type));
        assertEquals(List.of("cs", "ss", "us"), texts.keySet().stream().sorted().toList());
        assertShows(texts, "ss", Sort.USERSEQ, "UserTypeStack");
        assertShows(texts, "cs", Sort.USERSEQ, "UserContainer");
        var undeclared = texts.get("us");
        assert undeclared != null; // tested above
        assertTrue(undeclared.contains(Sort.USERSEQ.getName()), undeclared);
        assertFalse(undeclared.contains("UserType"), undeclared);
        assertEquals("userseq<Stack>", toString(Sort.USERSEQ.toLine("Stack")));
    }

    /** Returns the texts of the attribute rows in the label tree of the type graph
     * of a given grammar, by the name of the attribute.
     */
    private Map<String,String> getRowTexts(GrammarModel grammar) throws Exception {
        AspectGraph graph = grammar.getTypeModel(QualName.name("type")).getSource();
        var controller = new AspectGraphViewController(null, GraphRole.TYPE, false);
        controller.setGrammar(grammar);
        var canvas = controller.getCanvas();
        this.canvases.add(canvas);
        var model = canvas.newViewModel();
        model.loadGraph(graph);
        canvas.setViewModel(model);
        TypeTree tree = new TypeTree(null, canvas, true);
        tree.synchroniseModel();
        // the texts of the rows under the node type, by the name of the attribute
        Map<String,String> texts = new LinkedHashMap<>();
        var top = tree.getTopNode();
        for (int i = 0; i < top.getChildCount(); i++) {
            var typeRow = top.getChildAt(i);
            for (int j = 0; j < typeRow.getChildCount(); j++) {
                if (typeRow.getChildAt(j) instanceof TypeTreeNode row) {
                    texts
                        .put(row.getEntry().getContent().label().text(),
                             tree.convertValueToText(row, false, false, true, 0, false));
                }
            }
        }
        return texts;
    }

    /** Asserts that the row of a given attribute shows a given sort with a given
     * declared user type as the type graph does.
     */
    private void assertShows(Map<String,String> texts, String attribute, Sort sort,
                             String userType) {
        var text = texts.get(attribute);
        assert text != null; // the caller tested the attributes
        var shown = ": " + sort.toLine(userType).toHTMLString();
        assertTrue(text.contains(shown), text);
    }

    /**
     * A declared user type is shown as a control program writes it, after the sort
     * and in angle brackets; a sort by itself is shown by its name.
     */
    @Test
    public void testTypeLine() {
        assertEquals("user<Stack>", toString(Sort.USER.toLine("Stack")));
        assertEquals("user", toString(Sort.USER.toLine(null)));
        assertEquals("int", toString(Sort.INT.toLine(null)));
        // the sort is in bold, the name of the user type is not
        var html = Sort.USER.toLine("Stack").toHTMLString();
        assertTrue(html.contains("<strong>user</strong>"), html);
        assertFalse(html.contains("<strong>Stack"), html);
    }

    /** Returns the plain text of a line. */
    private String toString(Line line) {
        return line.toString(StringFormat.instance()).toString();
    }
}
