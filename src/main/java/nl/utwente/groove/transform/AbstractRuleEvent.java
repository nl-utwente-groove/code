/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2023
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
package nl.utwente.groove.transform;

import static nl.utwente.groove.transform.RuleEvent.Reuse.EVENT;

import java.util.Iterator;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.host.HostEdge;
import nl.utwente.groove.grammar.host.HostEdgeSet;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.host.HostNode;
import nl.utwente.groove.grammar.host.HostNodeSet;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.grammar.rule.RuleToHostMap;
import nl.utwente.groove.match.MatchGuide;
import nl.utwente.groove.match.Proof;
import nl.utwente.groove.match.TreeMatch;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Visitor;
import nl.utwente.groove.util.cache.AbstractCacheHolder;
import nl.utwente.groove.util.cache.Cache;
import nl.utwente.groove.util.cache.CacheReference;

/**
 * Abstract class providing basic rule event functionality.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
public abstract class AbstractRuleEvent<C extends AbstractRuleEvent.AbstractEventCache>
    extends AbstractCacheHolder<C> implements RuleEvent {
    /** Constructs an event for a given rule. */
    protected AbstractRuleEvent(CacheReference<C> template, Rule rule) {
        super(template);
        this.rule = rule;
    }

    @Override
    public Rule getAction() {
        return this.rule;
    }

    /** The rule for which this is an event. */
    private final Rule rule;

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        result.append(getAction().getQualName());
        result.append(getAnchorImageString());
        return result.toString();
    }

    /**
     * The hash code is based on that of the rule and an initial fragment of the
     * anchor images. This is deliberately also used when events are reused
     * (in which case any hash consistent with the identity-based {@link #equals}
     * would do): a content-based hash makes the iteration order of hash-keyed
     * event collections deterministic across runs.
     */
    @Override
    public int hashCode() {
        return eventHashCode();
    }

    /**
     * Two events are equal if they have the same rule and anchor
     * images.
     * If events are reused, this method only tests for object equality.
     * Use {@link #equalsEvent(RuleEvent)} to always test for the
     * content.
     */
    @Override
    public boolean equals(@Nullable Object obj) {
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof AbstractRuleEvent other)) {
            return false;
        }
        if (getReuse() != EVENT) {
            return equalsEvent(other);
        }
        if (other.getReuse() != EVENT) {
            return other.equalsEvent(this);
        }
        assert !equalsEvent(other);
        return false;
    }

    /**
     * Tests if the content of this event coincides with that of the other. The
     * content consists of the rule and the anchor images. Callback method from
     * {@link #equals(Object)}.
     */
    abstract boolean equalsEvent(RuleEvent other);

    /**
     * The event hash code is based on that of the rule and an initial fragment
     * of the anchor images.
     */
    int eventHashCode() {
        if (this.hashCode == 0) {
            this.hashCode = computeEventHashCode();
            if (this.hashCode == 0) {
                this.hashCode = 1;
            }
        }
        return this.hashCode;
    }

    /**
     * Callback method to compute the event hash code.
     */
    abstract int computeEventHashCode();

    /**
     * Callback factory method to create a fresh, empty node set.
     */
    protected HostNodeSet createNodeSet() {
        return new HostNodeSet();
    }

    /**
     * Callback factory method to create a fresh, empty node set with a given
     * initial capacity.
     */
    protected HostNodeSet createNodeSet(int capacity) {
        return new HostNodeSet(capacity);
    }

    /**
     * Callback factory method to create a fresh, empty edge set.
     */
    protected HostEdgeSet createEdgeSet() {
        return new HostEdgeSet();
    }

    /**
     * Callback factory method to create a fresh, empty edge set with a given
     * initial capacity.
     */
    protected HostEdgeSet createEdgeSet(int capacity) {
        return new HostEdgeSet(capacity);
    }

    @Override
    final public @Nullable Proof getMatch(final HostGraph source) {
        // This implementation does a linear search through the matches that extend the anchor
        // map until one is found for which a proof can be extracted based on this event.
        // For a composite event the search is guided by the constituent events, which leaves
        // out the matches of sub-levels that the event excludes
        assert isCorrectFor(source);
        var prover = getAction().getProver();
        // visitor that selects a proof that corresponds to this event
        Visitor<TreeMatch,@Nullable Proof> matchVisitor = new Visitor<>() {
            @Override
            protected boolean process(TreeMatch match) {
                if (prover.isValidPatternMap(source, match.getPatternMap())) {
                    setResult(extractProof(match));
                }
                return !hasResult();
            }
        };
        Proof result = prover
            .getEventMatcher(source.isSimple())
            .traverse(source, getAnchorMap(), getMatchGuide(), matchVisitor);
        return result;
    }

    /**
     * Returns the guide for the search for a proof of this event, consisting
     * of what the event knows of the sub-levels of that proof.
     * @return the guide, or {@code null} if the event knows nothing of the sub-levels
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Nullable
    MatchGuide getMatchGuide() {
        return null;
    }

    /**
     * Tests if the anchor map fits into a given host graph.
     * @param host the graph to be tested
     * @return <code>true</code> if the anchor map images are all in
     *         <code>host</code>
     */
    private boolean isCorrectFor(HostGraph host) {
        RuleToHostMap anchorMap = getAnchorMap();
        boolean correct = true;
        Iterator<? extends HostEdge> edgeImageIter = anchorMap.edgeMap().values().iterator();
        while (correct && edgeImageIter.hasNext()) {
            correct = host.containsEdge(edgeImageIter.next());
        }
        if (correct) {
            Iterator<? extends HostNode> nodeImageIter = anchorMap.nodeMap().values().iterator();
            while (correct && nodeImageIter.hasNext()) {
                HostNode nodeImage = nodeImageIter.next();
                correct = nodeImage instanceof ValueNode || host.containsNode(nodeImage);
            }
        }
        return correct;
    }

    /**
     * Extracts a proof corresponding to this event from a given match.
     * @return a proof constructed from {@code match} whose events equals this one,
     * or {@code null} if there is no such proof
     */
    abstract protected @Nullable Proof extractProof(TreeMatch match);

    /**
     * The precomputed hash code.
     */
    private int hashCode;
    /** Global empty set of nodes. */
    static final HostNode[] EMPTY_NODE_ARRAY = {};

    /** Cache holding the anchor map. */
    static abstract protected class AbstractEventCache implements Cache {
        // nothing here
    }
}
