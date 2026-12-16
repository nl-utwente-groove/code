// GROOVE: GRaphs for Object Oriented VErification
// Copyright 2003--2026 University of Twente

// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
// http://www.apache.org/licenses/LICENSE-2.0

// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
// either express or implied. See the License for the specific
// language governing permissions and limitations under the License.
package nl.utwente.groove.test.grammar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import java.io.IOException;

import org.junit.Test;

import nl.utwente.groove.grammar.aspect.AspectEdge;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.aspect.AspectNode;
import nl.utwente.groove.grammar.model.GraphBasedModel.TypeModelMap;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.grammar.type.TypeEdge;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;

/**
 * Tests that the type map of a rule model is keyed on the elements of the
 * model's <em>source</em> graph, also for a rule whose {@code let} and
 * {@code test} edges make the compiler work on a separate normalised graph.
 * The views look up the source elements, so a map keyed on the normalised
 * elements, which are never equal to them, left the label panel of such a
 * rule empty.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
public class RuleTypeMapTest {
    /** Returns the model of a named rule in the {@code sequences} grammar,
     * after asserting that it compiles and needs normalisation. */
    private RuleModel getRuleModel(String ruleName) {
        try {
            var result = Groove
                .loadGrammar("junit/rules/sequences.gps")
                .getRuleModel(QualName.parse(ruleName));
            assertFalse(result.getErrors().toString(), result.hasErrors());
            assertFalse(result.getSource().isNormal());
            return result;
        } catch (IOException exc) {
            fail(exc.getMessage());
            throw new IllegalStateException();
        }
    }

    /** Returns the unique edge of a graph whose string form contains a given text. */
    private AspectEdge getEdge(AspectGraph graph, String text) {
        AspectEdge result = null;
        for (AspectEdge edge : graph.edgeSet()) {
            if (edge.toString().contains(text)) {
                assertFalse("Several edges contain " + text, result != null);
                result = edge;
            }
        }
        assertNotNull("No edge contains " + text, result);
        return result;
    }

    /** Asserts that every node of the rule's source graph is typed. */
    private TypeModelMap assertNodesTyped(RuleModel model) {
        var result = model.getTypeMap();
        assertNotNull(result);
        for (AspectNode node : model.getSource().nodeSet()) {
            assertNotNull("Untyped node " + node, result.getNode(node));
        }
        return result;
    }

    /** Asserts that an edge of the rule's source graph has a type with a given label. */
    private void assertEdgeType(RuleModel model, TypeModelMap typeMap, String text, String label) {
        TypeEdge type = typeMap.getEdge(getEdge(model.getSource(), text));
        assertNotNull("Untyped edge " + text, type);
        assertEquals(label, type.label().text());
    }

    /** A rule with a {@code test} and a {@code let} edge. */
    @Test
    public void testLetRule() {
        var model = getRuleModel("push");
        var typeMap = assertNodesTyped(model);
        assertEdgeType(model, typeMap, "let:xs", "xs");
    }

    /** A rule that also has a creator node and plain edges besides its {@code let} edges. */
    @Test
    public void testMixedRule() {
        var model = getRuleModel("fresh");
        var typeMap = assertNodesTyped(model);
        assertEdgeType(model, typeMap, "not:flag:hit", "hit");
        assertEdgeType(model, typeMap, "let:n", "n");
    }
}
