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
 *
 * $Id$
 */
package nl.utwente.groove.test.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.grammar.Grammar;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.match.Proof;
import nl.utwente.groove.transform.BasicEvent;
import nl.utwente.groove.transform.CompositeEvent;
import nl.utwente.groove.transform.RuleEvent;
import nl.utwente.groove.transform.RuleEvent.Reuse;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the equality of composite events.
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class CompositeEventTest {
    /**
     * A composite event is a bag of basic events (gh #911): two instances of
     * a subrule may have the same anchor images, and then the event of that
     * instance is there twice. So events with the same number of constituents
     * are equal only if every constituent occurs equally often in both,
     * whatever the order.
     */
    @Test
    public void testEqualsAsBag() throws IOException, FormatException {
        GrammarModel model = Groove.loadGrammar("junit/transform/witnessChoice");
        model.setLocalActiveNames(ResourceKind.HOST, QualName.parse("start"));
        Grammar grammar = model.toGrammar();
        Rule rule = grammar.getRule(QualName.name("choose"));
        assertNotNull(rule);
        Proof proof = rule.getProver().getProof(grammar.getStartGraph());
        assertNotNull(proof);
        // the constituents of a real event: the top level, and one for the
        // choice of every A-node
        List<BasicEvent> parts
            = new ArrayList<>(((CompositeEvent) RuleEvent.createEvent(proof, null)).getEventSet());
        assertTrue(parts.size() >= 4);
        BasicEvent top = parts.get(0);
        BasicEvent one = parts.get(1);
        BasicEvent two = parts.get(2);
        BasicEvent three = parts.get(3);
        RuleEvent distinct = composite(rule, top, one, two, three);
        // the order of the constituents does not matter
        assertEquals(distinct, composite(rule, top, three, one, two));
        assertEquals(composite(rule, top, three, one, two), distinct);
        // the number of occurrences does, in both directions
        RuleEvent oneTwice = composite(rule, top, one, one, two);
        RuleEvent twoTwice = composite(rule, top, one, two, two);
        assertEquals(oneTwice, composite(rule, top, one, two, one));
        assertNotEquals(oneTwice, twoTwice);
        assertNotEquals(twoTwice, oneTwice);
        assertNotEquals(distinct, composite(rule, top, one, two, two));
        assertNotEquals(composite(rule, top, one, two, two), distinct);
        assertNotEquals(distinct, composite(rule, top, one, one, one));
        assertNotEquals(composite(rule, top, one, one, one), distinct);
    }

    /** Creates a composite event out of given constituents, without reuse. */
    private RuleEvent composite(Rule rule, BasicEvent... parts) {
        return new CompositeEvent(null, rule, List.of(parts), Reuse.NONE);
    }
}
