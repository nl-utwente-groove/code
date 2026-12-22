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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.explore.ExploreType;
import nl.utwente.groove.grammar.Grammar;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.lts.GraphTransition;
import nl.utwente.groove.lts.RuleTransition;
import nl.utwente.groove.match.MatchBoundException;
import nl.utwente.groove.match.MatchGuide;
import nl.utwente.groove.match.Proof;
import nl.utwente.groove.match.TreeMatch;
import nl.utwente.groove.transform.BasicEvent;
import nl.utwente.groove.transform.CompositeEvent;
import nl.utwente.groove.transform.RuleEvent;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.FileType;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the reconstruction of a proof from a rule event
 * (see {@link RuleEvent#getMatch(HostGraph)}).
 * This is the path by which the simulator emphasises a selected match
 * in the state graph.
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.1, 2026-09")
public class EventProofTest {
    /** Location of the test grammars. */
    static private final String INPUT_DIR = "junit/rules";

    /**
     * Regression test for gh #858: the proof reconstructed from a basic event
     * consisted only of the top-level pattern map, dropping the images of
     * non-modifying universal sub-levels.
     */
    @Test
    public void testRegressionGh858() throws FormatException, IOException {
        Grammar grammar = Groove.loadGrammar(INPUT_DIR + "/regression-gh858").toGrammar();
        HostGraph host = grammar.getStartGraph();
        Rule rule = grammar.getRule(QualName.name("subLevelReaders"));
        assertNotNull(rule);
        var proofs = rule.getProver().getAllMatches(host);
        assertEquals(2, proofs.size());
        for (Proof proof : proofs) {
            assertFalse(proof.getSubProofs().isEmpty());
            RuleEvent event = RuleEvent.createEvent(proof, null);
            Proof recovered = event.getMatch(host);
            assertNotNull(recovered);
            assertEquals(proof.getNodeValues(), recovered.getNodeValues());
            assertEquals(proof.getEdgeValues(), recovered.getEdgeValues());
            // each match covers the whole host graph
            assertEquals(host.nodeSet(), recovered.getNodeValues());
            assertEquals(host.edgeSet(), recovered.getEdgeValues());
        }
    }

    /**
     * Reconstruction oracle over the rule fixtures (gh #911): for every
     * grammar under {@code junit/rules} that compiles, every host graph of
     * it and every rule, the proof that is reconstructed from the event of
     * a match is there and gives that event back.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testRuleFixtures() throws IOException {
        File[] dirs = new File(INPUT_DIR).listFiles(f -> FileType.GRAMMAR.hasExtension(f));
        assertNotNull(dirs);
        Arrays.sort(dirs);
        Tally tally = new Tally();
        for (File dir : dirs) {
            GrammarModel model = Groove.loadGrammar(dir.getPath());
            var ruleNames = model.getNames(ResourceKind.RULE);
            for (QualName hostName : model.getNames(ResourceKind.HOST)) {
                // the start graphs are those named after a rule, with a number
                // (as in RuleApplicationTest); the others are expected results
                int dash = hostName.last().lastIndexOf('-');
                if (dash < 0 || !ruleNames
                    .contains(hostName.parent().extend(hostName.last().substring(0, dash)))) {
                    continue;
                }
                model.setLocalActiveNames(ResourceKind.HOST, hostName);
                Grammar grammar;
                try {
                    grammar = model.toGrammar();
                } catch (FormatException exc) {
                    // a grammar or host graph that is there for its errors
                    continue;
                }
                HostGraph host = grammar.getStartGraph();
                for (Rule rule : grammar.getAllRules()) {
                    Collection<Proof> proofs;
                    try {
                        proofs = rule.getProver().getAllMatches(host);
                    } catch (MatchBoundException exc) {
                        // a rule that is there for its number of matches
                        continue;
                    }
                    String where = dir.getName() + ", " + hostName + ", " + rule.getQualName();
                    for (Proof proof : proofs) {
                        tally.check(RuleEvent.createEvent(proof, null), host, where, proofs);
                    }
                }
            }
        }
        tally.assertSound();
    }

    /**
     * Reconstruction oracle over explored state spaces (gh #911): for every
     * rule transition of a number of samples with quantified rules, the
     * proof that is reconstructed from its event in its source graph is
     * there and gives that event back. These events come from the record of
     * the state space, so they are reused and normalised, unlike those of
     * {@link #testRuleFixtures()}.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testSampleTransitions() throws IOException, FormatException {
        Tally tally = new Tally();
        for (String[] sample : SAMPLES) {
            GrammarModel model = Groove.loadGrammar(SAMPLES_DIR + "/" + sample[0]);
            if (sample.length > 1) {
                model.setLocalActiveNames(ResourceKind.HOST, QualName.parse(sample[1]));
            }
            GTS gts = new GTS(model.toGrammar());
            ExploreType.getDefault().newExploration(gts, null).play();
            for (GraphTransition trans : gts.edgeSet()) {
                if (trans instanceof RuleTransition rule) {
                    tally
                        .check(rule.getEvent(), rule.source().getGraph(),
                               sample[0] + ", " + rule.source() + ", " + rule.getEvent(), null);
                }
            }
        }
        tally.assertSound();
    }

    /** Location of the sample grammars. */
    static private final String SAMPLES_DIR = "junit/samples";
    /** The samples with quantified rules and a small state space, each
     * with the name of its start graph if that is not the default one. */
    static private final String[][] SAMPLES = {{"forallCount"}, {"quantifierCounter"}, {"petrinet"},
        {"leader-election", "start-2"}, {"subsets", "start"}, {"poly-growth", "start"},
        {"range-cells"}};

    /**
     * Tests the reconstruction for a rule with an existential level below a
     * universal one (gh #911): in {@code witnessChoice}, every {@code A}-node
     * chooses one of its {@code B}-nodes, so the rule has as many matches as
     * there are combinations of choices, each with an event of its own.
     * Without the guide of the event, the reconstruction builds an event for
     * every proof that comes before its own, which makes testing all events
     * quadratic in the number of matches: 2.7 s for the larger start graph,
     * against 0.1 s with the guide.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testWitnessChoice() throws IOException, FormatException {
        GrammarModel model = Groove.loadGrammar(WITNESS_GRAMMAR);
        testWitnessChoice(model, "start", 243);
        testWitnessChoice(model, "start-large", 2187);
    }

    /**
     * Tests the events of rule {@code choose} in a given start graph of the
     * {@code witnessChoice} grammar.
     * @param matchCount the expected number of matches, all with distinct events
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void testWitnessChoice(GrammarModel model, String startName,
                                   int matchCount) throws FormatException {
        model.setLocalActiveNames(ResourceKind.HOST, QualName.parse(startName));
        Grammar grammar = model.toGrammar();
        HostGraph host = grammar.getStartGraph();
        Rule rule = grammar.getRule(QualName.name("choose"));
        assertNotNull(rule);
        Collection<Proof> proofs = rule.getProver().getAllMatches(host);
        List<RuleEvent> events = new ArrayList<>();
        for (Proof proof : proofs) {
            events.add(RuleEvent.createEvent(proof, null));
        }
        assertEquals(matchCount, events.size());
        assertEquals(matchCount, new HashSet<>(events).size());
        Tally tally = new Tally();
        for (int i = 0; i < events.size(); i++) {
            tally.check(events.get(i), host, startName + ", match " + i, proofs);
        }
        tally.assertSound();
        // the search without a guide finds one match of the top level that
        // stands for all proofs, the guided one a match that stands for one
        RuleEvent last = events.get(events.size() - 1);
        assertEquals(matchCount, searchProofs(rule, host, last, false).size());
        assertEquals(1, searchProofs(rule, host, last, true).size());
    }

    /**
     * Tests the reconstruction where the records of an event do not say
     * which instance they belong to (gh #911): in {@code share}, every
     * {@code C}-node marks one of its successors, and the event records the
     * marked node only. In the start graph, one node is its own successor
     * and that of the other, and the other is a successor of the first.
     * <ul>
     * <li>Without injectivity there are two matches. In one, both nodes mark
     * the first, so its event has the same record twice; the event of the
     * other has these two records once each, so the two events consist of
     * the same records and differ in how often each occurs.
     * <li>With injectivity only the other match is left. Its record of the
     * first node extends the search from that node to a match that is not
     * injective, which the search has to reject.
     * </ul>
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testSharedWitness() throws IOException, FormatException {
        for (boolean injective : new boolean[] {false, true}) {
            GrammarModel model = Groove.loadGrammar(WITNESS_GRAMMAR);
            var properties = model.getProperties().clone();
            properties.setInjective(injective);
            model.setProperties(properties);
            model.setLocalActiveNames(ResourceKind.HOST, QualName.parse("start-loop"));
            Grammar grammar = model.toGrammar();
            HostGraph host = grammar.getStartGraph();
            Rule rule = grammar.getRule(QualName.name("share"));
            assertNotNull(rule);
            Collection<Proof> proofs = testDistinctEvents(rule, host, injective
                ? 1
                : 2);
            if (injective) {
                Proof proof = proofs.iterator().next();
                RuleEvent event = RuleEvent.createEvent(proof, null);
                assertEquals(List.of(proof), searchProofs(rule, host, event, true));
            }
        }
    }

    /**
     * Tests the reconstruction where a record is missing because the
     * guide excludes the match of an optional level (gh #911): in
     * {@code adopt}, every {@code P}-node of a {@code T}-node marks one of
     * its successors, if it has any, and the event records the marked nodes
     * only. In the start graph, the only {@code P}-node of the first
     * {@code T}-node marks a node that the second {@code T}-node also has
     * a {@code P}-node for, next to one with a successor of its own.
     * So the event of the first {@code T}-node fits the second but for that
     * other {@code P}-node, which the event has no record for: that does
     * not make the optional level hold vacuously there.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testOptionalWitness() throws IOException, FormatException {
        GrammarModel model = Groove.loadGrammar(WITNESS_GRAMMAR);
        model.setLocalActiveNames(ResourceKind.HOST, QualName.parse("start-adopt"));
        Grammar grammar = model.toGrammar();
        Rule rule = grammar.getRule(QualName.name("adopt"));
        assertNotNull(rule);
        testDistinctEvents(rule, grammar.getStartGraph(), 2);
    }

    /**
     * Tests the reconstruction for a rule of which every match has an event of its own.
     * @param matchCount the expected number of matches
     * @return the proofs of the rule in the host graph
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Collection<Proof> testDistinctEvents(Rule rule, HostGraph host, int matchCount) {
        Collection<Proof> result = rule.getProver().getAllMatches(host);
        assertEquals(matchCount, result.size());
        for (Proof proof : result) {
            RuleEvent event = RuleEvent.createEvent(proof, null);
            // the reconstruction gives back the proof that the event was created from
            assertEquals(proof, event.getMatch(host));
            // whatever the guided search finds is a proof of the rule,
            // and the proof of the event is among it
            var guided = searchProofs(rule, host, event, true);
            assertTrue(result.containsAll(guided), "Not a proof of the rule: " + guided);
            assertTrue(guided.contains(proof), "Proof not found: " + proof);
        }
        return result;
    }

    /**
     * Returns the proofs that the search for the proof of an event goes through.
     * @param guided if {@code true}, the search is guided by the constituents
     * of the event, as in {@link RuleEvent#getMatch(HostGraph)}; if {@code false}, it
     * is the search for all matches that extend the anchor map of the event
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private List<Proof> searchProofs(Rule rule, HostGraph host, RuleEvent event, boolean guided) {
        MatchGuide guide = null;
        if (guided) {
            guide = new MatchGuide();
            for (BasicEvent part : ((CompositeEvent) event).getEventSet()) {
                guide.addRecord(part.getAction(), part.getAnchorImages());
            }
        }
        List<Proof> result = new ArrayList<>();
        var matches = rule
            .getProver()
            .getEventMatcher(host.isSimple())
            .findAll(host, event.getAnchorMap(), guide);
        for (TreeMatch match : matches) {
            result.addAll(match.toProofSet());
        }
        return result;
    }

    /** Location of the grammar for {@link #testWitnessChoice()},
     * {@link #testSharedWitness()} and {@link #testOptionalWitness()}. */
    static private final String WITNESS_GRAMMAR = "junit/transform/witnessChoice";

    /**
     * Collects the outcomes of reconstructing proofs from events.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    static private class Tally {
        /**
         * Reconstructs the proof of a given event in a given host graph, and
         * tests that it is there and that its event is the given one.
         * @param where description of the case, for the failure message
         * @param proofs the proofs of the rule of the event in the host graph,
         * which the reconstructed one should then be among; may be {@code null}
         */
        void check(RuleEvent event, HostGraph host, String where,
                   @Nullable Collection<Proof> proofs) {
            this.eventCount++;
            if (event instanceof CompositeEvent) {
                this.compositeCount++;
            }
            Proof recovered = event.getMatch(host);
            if (recovered == null) {
                this.failures.add(where + ": no proof for " + event);
            } else if (!event.createEvent(recovered).equals(event)) {
                this.failures.add(where + ": another event than " + event);
            } else if (proofs != null && !proofs.contains(recovered)) {
                this.failures.add(where + ": not a proof of the rule for " + event);
            }
        }

        /** Tests that no reconstruction failed, and that composite events
         * were among those tested. */
        void assertSound() {
            assertTrue(this.failures.isEmpty(), () -> this.failures.size() + " of "
                + this.eventCount + " events not reconstructed:\n"
                + String.join("\n", this.failures));
            assertTrue(this.compositeCount > 0, "No composite event among " + this.eventCount);
        }

        /** The number of events tested. */
        private int eventCount;
        /** The number of composite events among those tested. */
        private int compositeCount;
        /** Descriptions of the events for which the reconstruction failed. */
        private final List<String> failures = new ArrayList<>();
    }
}
