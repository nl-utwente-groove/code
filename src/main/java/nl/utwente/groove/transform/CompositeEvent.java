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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.host.AnchorValue;
import nl.utwente.groove.grammar.rule.RuleToHostMap;
import nl.utwente.groove.match.MatchGuide;
import nl.utwente.groove.match.Proof;
import nl.utwente.groove.match.TreeMatch;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.cache.CacheReference;

/**
 * Rule event consisting of a set of events.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
public class CompositeEvent extends AbstractRuleEvent<CompositeEvent.CompositeEventCache> {
    /**
     * Creates a composite event on the basis of a given (nonempty) constituent event set.
     * @param record the system record from which this event was created; may be
     * {@code null}.
     * @param rule the rule for which this is an event
     * @param eventSet ordered non-empty collection of constituent events. The
     *        order is assumed to be the prefix traversal order of the
     *        dependency tree of the events, meaning the the first element is
     *        the event corresponding to the top level of <code>rule</code>.
     */
    public CompositeEvent(@Nullable Record record, Rule rule, Collection<BasicEvent> eventSet, Reuse reuse) {
        super(reference, rule);
        assert !eventSet.isEmpty();
        this.record = record;
        this.reuse = reuse;
        this.eventArray = new BasicEvent[eventSet.size()];
        eventSet.toArray(this.eventArray);
    }

    @Override
    public Reuse getReuse() {
        return this.reuse;
    }

    @Override
    public boolean conflicts(RuleEvent other) {
        for (RuleEvent event : this.eventArray) {
            if (event.conflicts(other)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public AnchorValue[] getAnchorImages() {
        return this.eventArray[0].getAnchorImages();
    }

    @Override
    public RuleToHostMap getAnchorMap() {
        return this.eventArray[0].getAnchorMap();
    }

    @Override
    public String getAnchorImageString() {
        List<String> eventLabels = new ArrayList<>();
        for (BasicEvent event : this.eventArray) {
            eventLabels.add(event.getAction().getQualName() + event.getAnchorImageString());
        }
        return Arrays.toString(eventLabels.toArray());
    }

    /** The guide consists of the anchor images of the constituent events. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Override
    @NonNull
    MatchGuide getMatchGuide() {
        return getCache().getMatchGuide();
    }

    /**
     * Extracts a proof corresponding to this event from a given match.
     * The match was found under the guide of this event, which leaves few proofs
     * to go through; but the guide does not make a proof correct, this test does.
     */
    @Override
    protected @Nullable Proof extractProof(TreeMatch match) {
        Proof result = null;
        for (Proof proof : match.toProofSet()) {
            RuleEvent proofEvent = createEvent(proof);
            if (hashCode() == proofEvent.hashCode() && equals(proofEvent)) {
                result = proof;
                break;
            }
        }
        return result;
    }

    @Override
    public RuleEvent createEvent(Proof proof) {
        return RuleEvent.createEvent(proof, this.record);
    }

    @Override
    public void recordEffect(RuleEffect record) throws InterruptedException {
        BasicEvent[] events = this.eventArray;
        int eventCount = events.length;
        for (int i = 0; i < eventCount; i++) {
            events[i].recordEffect(record);
        }
    }

    @Override
    public int compareTo(RuleEvent other) {
        int result = getAction().compareTo(other.getAction());
        if (result == 0) {
            // the same rule, so the other is also a composite event
            BasicEvent[] myEventArray = this.eventArray;
            BasicEvent[] otherEventArray;
            if (other instanceof CompositeEvent e) {
                otherEventArray = e.eventArray;
            } else {
                otherEventArray = new BasicEvent[] {(BasicEvent) other};
            }
            // more events = larger
            result = myEventArray.length - otherEventArray.length;
            if (result == 0) {
                // compare the individual events lexicographically
                for (int i = 0; result == 0 && i < myEventArray.length; i++) {
                    result = myEventArray[i].compareTo(otherEventArray[i]);
                }
            }
        }
        return result;
    }

    /** Returns the set of constituent events of this set event. */
    public Set<BasicEvent> getEventSet() {
        return getCache().getEventSet();
    }

    @Override
    int computeEventHashCode() {
        int result = 1;
        // since the ordering of the sub-events may differ for equal events,
        // we have to sum up their hashcodes
        for (int i = 0; i < this.eventArray.length; i++) {
            result += this.eventArray[i].hashCode();
        }
        return result;
    }

    /**
     * Two composite events are equal if they contain the same primitive events,
     * each equally often: the constituents are compared as bags, since the events
     * of two instances of a subrule are equal if their anchor images are.
     */
    @Override
    boolean equalsEvent(RuleEvent obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof CompositeEvent)) {
            return false;
        }
        BasicEvent[] myEvents = this.eventArray;
        BasicEvent[] otherEvents = ((CompositeEvent) obj).eventArray;
        int count = myEvents.length;
        if (count != otherEvents.length) {
            return false;
        }
        // the ordinary case is that the events are in the same order
        int first = 0;
        while (first < count && myEvents[first].equals(otherEvents[first])) {
            first++;
        }
        if (first == count) {
            return true;
        }
        // the basic events may be differently ordered in the event arrays,
        // so count the occurrences of the remaining ones
        Map<BasicEvent,Integer> surplus = new HashMap<>();
        for (int i = first; i < count; i++) {
            surplus.merge(myEvents[i], 1, Integer::sum);
        }
        for (int i = first; i < count; i++) {
            Integer left = surplus.get(otherEvents[i]);
            if (left == null) {
                return false;
            } else if (left == 1) {
                surplus.remove(otherEvents[i]);
            } else {
                surplus.put(otherEvents[i], left - 1);
            }
        }
        // the arrays have the same length, so nothing is left over
        return true;
    }

    @Override
    public String toString() {
        return this.eventArray[0].toString();
    }

    @Override
    protected CompositeEventCache createCache() {
        return new CompositeEventCache();
    }

    /** Also clears the caches of the constituent events. */
    @Override
    public void clearCache() {
        super.clearCache();
        for (BasicEvent event : this.eventArray) {
            event.clearCache();
        }
    }

    /** Record from which to create new events. May be {@code null}. */
    private final @Nullable Record record;
    /** Indicator of the reuse quality of this event. */
    private final Reuse reuse;
    /** The (non-empty) array of sub-events constituting this event. */
    final BasicEvent[] eventArray;
    /** Cache reference instance for initialisation. */
    static private final CacheReference<CompositeEventCache> reference
        = CacheReference.<CompositeEventCache>newInstance(false);

    /** Cache for composite events. */
    public class CompositeEventCache extends AbstractRuleEvent.AbstractEventCache {
        /**
         * Reconstructs a set of events from the array stored in the composite
         * event.
         */
        SortedSet<BasicEvent> getEventSet() {
            var result = this.eventSet;
            if (result == null) {
                this.eventSet = result
                    = new TreeSet<>(Arrays.asList(CompositeEvent.this.eventArray));
            }
            return result;
        }

        private @Nullable SortedSet<BasicEvent> eventSet;

        /**
         * Returns the constituent events as a guide for the search for a proof.
         */
        @AIGenerated("Claude Fable 5.2, 2026-12")
        MatchGuide getMatchGuide() {
            var result = this.matchGuide;
            if (result == null) {
                this.matchGuide = result = new MatchGuide();
                for (BasicEvent event : CompositeEvent.this.eventArray) {
                    result.addRecord(event.getAction(), event.getAnchorImages());
                }
            }
            return result;
        }

        private @Nullable MatchGuide matchGuide;
    }
}
