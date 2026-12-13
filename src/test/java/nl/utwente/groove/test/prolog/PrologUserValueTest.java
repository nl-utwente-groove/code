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
 */
package nl.utwente.groove.test.prolog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import gnu.prolog.vm.PrologException;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.prolog.GrooveEnvironment;
import nl.utwente.groove.prolog.GrooveState;
import nl.utwente.groove.prolog.PrologEngine;
import nl.utwente.groove.prolog.QueryReturnValue;
import nl.utwente.groove.test.algebra.user.UserTypeDisplay;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the Prolog algebra predicates on value nodes of sort {@code user} (gh #962),
 * over the start graph of {@code junit/samples/user-display.gps}.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public class PrologUserValueTest {
    /** Loads the grammar; the start state suffices, so there is no exploration. */
    @BeforeAll
    public static void loadGTS() throws FormatException {
        var grammar = PrologTestUtil.loadGrammar("user-display.gps", "start").toGrammar();
        var gts = new GTS(grammar);
        state = new GrooveState(grammar, gts, gts.startState(), null);
    }

    /** Converting every value node of the graph, user values included, does not break off. */
    @Test
    public void testConvertAll() {
        failure("start_graph(G), graph_node(G,N), is_valuenode(N), \\+ convert_valuenode(N,_)");
    }

    /** A user attribute can be retrieved through {@code node_with_attribute}. */
    @Test
    public void testUserAttribute() {
        success("start_graph(G), label('walk',L), node_with_attribute(G,N,L,_), is_node(N)");
    }

    /** A user value converts to a Java object term holding the record. */
    @Test
    public void testUserValueTerm() throws FormatException, PrologException {
        var state = PrologUserValueTest.state;
        assert state != null;
        var engine = new PrologEngine(new GrooveEnvironment(null, null));
        engine.setGrooveState(state);
        var result = engine.newQuery("start_graph(G), label('walk',L), node_with_attribute(G,_,L,V)");
        // the query may leave a choice point, so plain success is fine
        assertTrue(result.getReturnValue() == QueryReturnValue.SUCCESS
            || result.getReturnValue() == QueryReturnValue.SUCCESS_LAST);
        assertEquals(new UserTypeDisplay("a.zip", "x/y", 3), result.getVariables().get("V"));
        // the term is not an atom, so it does not collide with a string value
        failure("start_graph(G), label('walk',L), node_with_attribute(G,_,L,V), atom(V)");
        // it unifies with the term converted from the same value node
        success("start_graph(G), label('walk',L), node_with_attribute(G,N,L,V), node_with_attribute(G,N,L,V)");
    }

    /** The other attributes of the graph are unaffected. */
    @Test
    public void testStringAttribute() {
        success("start_graph(G), label('name',L), node_with_attribute(G,_,L,'n')");
        failure("start_graph(G), label('name',L), node_with_attribute(G,_,L,'m')");
    }

    private void success(String query) {
        assertTrue(test(query), query);
    }

    private void failure(String query) {
        assertFalse(test(query), query);
    }

    private boolean test(String query) {
        try {
            var state = PrologUserValueTest.state;
            assert state != null;
            return PrologTestUtil.test(state, query);
        } catch (FormatException | PrologException exc) {
            throw new AssertionError(exc);
        }
    }

    private static @Nullable GrooveState state;
}
