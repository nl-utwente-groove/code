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

import java.io.File;
import java.io.IOException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import gnu.prolog.vm.PrologException;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.prolog.GrooveEnvironment;
import nl.utwente.groove.prolog.GrooveState;
import nl.utwente.groove.prolog.PrologEngine;
import nl.utwente.groove.prolog.QueryReturnValue;
import nl.utwente.groove.test.algebra.user.UserTypeIntBool;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests that the Prolog predicate {@code convert_valuenode} turns a value of
 * a sequence sort into the list of the terms of its elements (gh #942), over
 * start graphs of {@code junit/rules/elems.gps} and {@code junit/rules/userSeqs.gps}.
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class PrologSequenceValueTest {
    /** A sequence of integers converts to the list of the integers. */
    @Test
    public void testIntSeq() throws Exception {
        var state = load("elems.gps", "member-0");
        success(state, "start_graph(G), label('xs',L), node_with_attribute(G,_,L,[4,4,7])");
        failure(state, "start_graph(G), label('xs',L), node_with_attribute(G,_,L,[4,7])");
    }

    /** A sequence of user values converts to the list of the Java object terms of the records. */
    @Test
    public void testUserSeq() throws Exception {
        var state = load("userSeqs.gps", "bracket-0");
        var engine = new PrologEngine(new GrooveEnvironment(null, null));
        engine.setGrooveState(state);
        var result = engine
            .newQuery("start_graph(G), label('xs',L), node_with_attribute(G,_,L,[A,B])");
        // the query may leave a choice point, so plain success is fine
        assertTrue(result.getReturnValue() == QueryReturnValue.SUCCESS
            || result.getReturnValue() == QueryReturnValue.SUCCESS_LAST);
        assertEquals(new UserTypeIntBool(1, true), result.getVariables().get("A"));
        assertEquals(new UserTypeIntBool(2, false), result.getVariables().get("B"));
        // the list unifies with the one converted from the same value node,
        // though the start graph builds its records anew on every conversion
        success(state,
                "start_graph(G), label('xs',L), node_with_attribute(G,N,L,V), node_with_attribute(G,N,L,V)");
        // the empty sequence is the empty list
        success(state, "start_graph(G), label('ys',L), node_with_attribute(G,_,L,[])");
        // every value node of the graph converts
        failure(state, "start_graph(G), graph_node(G,N), is_valuenode(N), \\+ convert_valuenode(N,_)");
    }

    private void success(GrooveState state, String query) throws FormatException, PrologException {
        assertTrue(PrologTestUtil.test(state, query), query);
    }

    private void failure(GrooveState state, String query) throws FormatException, PrologException {
        assertFalse(PrologTestUtil.test(state, query), query);
    }

    /** Returns the start state of a grammar among the rule fixtures, for a given start graph. */
    private GrooveState load(String grammarName, String startGraphName) throws IOException,
                                                                       FormatException {
        var model = SystemStore.newGrammar(new File("junit/rules", grammarName));
        model.setLocalActiveNames(ResourceKind.HOST, QualName.parse(startGraphName));
        var grammar = model.toGrammar();
        var gts = new GTS(grammar);
        return new GrooveState(grammar, gts, gts.startState(), null);
    }
}
