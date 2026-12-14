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
package nl.utwente.groove.match.plan;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import nl.utwente.groove.algebra.Algebra;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.grammar.Condition;
import nl.utwente.groove.grammar.Condition.Op;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.host.AnchorValue;
import nl.utwente.groove.grammar.host.HostNode;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.grammar.rule.Anchor;
import nl.utwente.groove.grammar.rule.AnchorKey;
import nl.utwente.groove.grammar.rule.LabelVar;
import nl.utwente.groove.grammar.rule.RuleEdge;
import nl.utwente.groove.grammar.rule.RuleGraph;
import nl.utwente.groove.grammar.rule.RuleNode;
import nl.utwente.groove.grammar.rule.RuleToHostMap;
import nl.utwente.groove.match.MatchGuide;
import nl.utwente.groove.match.Matcher;
import nl.utwente.groove.match.MatcherFactory;
import nl.utwente.groove.match.TreeMatch;
import nl.utwente.groove.match.plan.PlanSearchStrategy.Search;
import nl.utwente.groove.util.AIGenerated;

/**
 * Search item to test for the satisfaction of a graph condition.
 * @author Arend Rensink
 * @version $Revision$
 */
class ConditionSearchItem extends AbstractSearchItem {
    /**
     * Constructs a search item for a given condition.
     * @param condition the condition to be matched
     */
    public ConditionSearchItem(Condition condition, boolean simple) {
        this.condition = condition;
        this.simple = simple;
        this.matcher = MatcherFactory.instance(simple).createMatcher(condition);
        if (condition.hasPattern()) {
            var properties = condition.getGrammarProperties();
            assert properties != null;
            this.intAlgebra = properties.getAlgebraFamily().getAlgebra(Sort.INT);
            this.rootGraph = condition.getRoot();
            this.neededNodes = condition.getInputNodes();
            this.neededVars = this.rootGraph.varSet();
            this.positive = condition.isPositive();
            this.countNode = condition.getCountNode();
            this.boundNodes = condition.getOutputNodes();
        } else {
            this.intAlgebra = null;
            this.rootGraph = null;
            this.neededNodes = Collections.emptySet();
            this.neededVars = Collections.emptySet();
            this.positive = false;
            this.boundNodes = Collections.emptySet();
            this.countNode = null;
        }
    }

    @Override
    public Collection<RuleNode> needsNodes() {
        return this.neededNodes;
    }

    @Override
    public Collection<LabelVar> needsVars() {
        return this.neededVars;
    }

    @Override
    public Collection<? extends RuleNode> bindsNodes() {
        return this.boundNodes;
    }

    @Override
    public int compareTo(SearchItem item) {
        int result = super.compareTo(item);
        if (result != 0) {
            return result;
        }
        ConditionSearchItem other = (ConditionSearchItem) item;
        return this.condition.getName().compareTo(other.condition.getName());
    }

    @Override
    int getRating() {
        var pattern = this.condition.getPattern();
        var rootGraph = this.rootGraph;
        assert pattern != null;
        return switch (this.condition.getOp()) {
        case EXISTS, FORALL, NOT -> -pattern.nodeCount() - (rootGraph == null
            ? 0
            : rootGraph.size());
        case TRUE -> 0;
        default -> throw new IllegalStateException();
        };
    }

    @Override
    int computeHashCode() {
        int result = super.computeHashCode();
        return result * 31 + getCondition().hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || !super.equals(obj)) {
            return false;
        }
        ConditionSearchItem other = (ConditionSearchItem) obj;
        return getCondition().equals(other.getCondition());
    }

    @Override
    public boolean isTestsNodes() {
        return true;
    }

    @Override
    public void activate(PlanSearchStrategy strategy) {
        if (this.condition.getOp() != Condition.Op.NOT) {
            this.condIx = strategy.getCondIx(this.condition);
        }
        this.parentUniversal = strategy.getPlan().getCondition().getOp() == Op.FORALL;
        if (this.condition.hasPattern()) {
            this.nodeIxMap = new HashMap<>();
            for (RuleNode node : this.rootGraph.nodeSet()) {
                this.nodeIxMap.put(node, strategy.getNodeIx(node));
            }
            this.edgeIxMap = new HashMap<>();
            for (RuleEdge edge : this.rootGraph.edgeSet()) {
                this.edgeIxMap.put(edge, strategy.getEdgeIx(edge));
            }
            this.varIxMap = new HashMap<>();
            for (LabelVar var : this.rootGraph.varSet()) {
                this.varIxMap.put(var, strategy.getVarIx(var));
            }
            if (this.countNode != null) {
                this.preCounted = strategy.isNodeFound(this.countNode);
                this.countNodeIx = strategy.getNodeIx(this.countNode);
            }
        }
    }

    @Override
    public Record createRecord(Search search) {
        switch (this.condition.getOp()) {
        case EXISTS:
        case FORALL:
            return new QuantifierRecord(search);
        case NOT:
            return new NegConditionRecord(search);
        case TRUE:
            return new TrueRecord(search);
        case OR:
        case AND:
        case FALSE:
        default:
            throw new IllegalStateException();
        }
    }

    @Override
    public String toString() {
        return String
            .format("%s %s: %s", this.condition.getOp().getName(), this.condition.getName(),
                    ((PlanSearchStrategy) this.matcher.getSearchStrategy()).getPlan());
    }

    @Override
    void setRelevant(boolean relevant) {
        // only change to irrelevant if there are no modifying rules
        // in the condition hierarchy
        super.setRelevant(relevant || isModifying());
    }

    /**
     * Returns the condition wrapped in this search item.
     */
    public Condition getCondition() {
        return this.condition;
    }

    /** Tests if this condition or one of its subconditions is a modifying rule. */
    private boolean isModifying() {
        return isModifying(this.condition);
    }

    /** tests if a given condition or one of its subconditions is a modifying rule. */
    private boolean isModifying(Condition condition) {
        boolean result = false;
        var rule = condition.getRule();
        if (rule != null) {
            result = rule.isModifying();
        } else {
            for (Condition subCondition : condition.getSubConditions()) {
                if (isModifying(subCondition)) {
                    result = true;
                    break;
                }
            }
        }
        return result;
    }

    /**
     * Returns the matcher that finds the matches of the condition for a given record:
     * it is seeded with the anchor of the rule of the condition, on top of
     * the root of the condition. Only used in a search with a guide, so created lazily.
     * @param rule the rule of the condition
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    Matcher getRecordMatcher(Rule rule) {
        Matcher result = this.recordMatcher;
        if (result == null) {
            assert rule == this.condition.getRule();
            // the root part is the seed of the ordinary matcher
            Set<AnchorKey> seed = new LinkedHashSet<>();
            seed.addAll(this.condition.getInputNodes());
            seed.addAll(this.rootGraph.edgeSet());
            seed.addAll(this.rootGraph.varSet());
            seed.addAll(rule.getAnchor());
            this.recordMatcher = result = MatcherFactory
                .instance(this.simple)
                .createMatcher(this.condition, new Anchor(seed));
        }
        return result;
    }

    /** The graph condition that should be matched by this search item. */
    final Condition condition;
    /** Flag indicating that the host graphs are simple graphs. */
    private final boolean simple;
    /** Flag indicating that the condition of the search plan that this item is part of
     * is universal, so that every match of it is part of every proof. */
    private boolean parentUniversal;
    /** The matcher for the condition. */
    final Matcher matcher;
    /** The matcher for the condition and a record of its rule; see {@link #getRecordMatcher}. */
    private Matcher recordMatcher;
    /** The algebra used for integers. */
    final Algebra<?> intAlgebra;
    /** The count node of the universal condition, if any. */
    final RuleNode countNode;
    /** Flag indicating that the condition must be matched at least once. */
    final boolean positive;
    /** The index of the condition in the search. */
    int condIx;
    /** Flag indicating if the match count is predetermined. */
    boolean preCounted;
    /** The index of the count node (if any). */
    int countNodeIx = -1;
    /** The root graph of the condition. */
    private final RuleGraph rootGraph;
    /** The source nodes of the root map. */
    private final Set<RuleNode> neededNodes;
    /** The variables occurring in edges of the root map. */
    private final Set<LabelVar> neededVars;
    /** The set containing the count node of the universal condition, if any. */
    private final Set<? extends RuleNode> boundNodes;
    /** Mapping from the needed nodes to indices in the matcher. */
    Map<RuleNode,Integer> nodeIxMap;
    /** Mapping from the needed nodes to indices in the matcher. */
    Map<RuleEdge,Integer> edgeIxMap;
    /** Mapping from the needed nodes to indices in the matcher. */
    Map<LabelVar,Integer> varIxMap;

    private class TrueRecord extends SingularRecord {
        public TrueRecord(Search search) {
            super(search);
        }

        @Override
        boolean find() {
            return write();
        }

        @Override
        boolean write() {
            this.search
                .putSubMatch(ConditionSearchItem.this.condIx,
                             new TreeMatch(ConditionSearchItem.this.condition, null));
            return true;
        }

        @Override
        void erase() {
            this.search.putSubMatch(ConditionSearchItem.this.condIx, null);
        }

        @Override
        public String toString() {
            return "Match of " + ConditionSearchItem.this.toString();
        }

    }

    /**
     * Search record for a graph condition.
     */
    abstract private class PatternRecord extends SingularRecord {
        /** Constructs a record for a given search. */
        public PatternRecord(Search search) {
            super(search);
        }

        /** Creates a context map for the condition, based on
         * the elements found so far during the search.
         */
        final RuleToHostMap createContextMap() {
            RuleToHostMap result = this.host.getFactory().createRuleToHostMap();
            for (Map.Entry<RuleNode,Integer> nodeIxEntry : ConditionSearchItem.this.nodeIxMap
                .entrySet()) {
                result.putNode(nodeIxEntry.getKey(), this.search.getNode(nodeIxEntry.getValue()));
            }
            for (Map.Entry<RuleEdge,Integer> edgeIxEntry : ConditionSearchItem.this.edgeIxMap
                .entrySet()) {
                result.putEdge(edgeIxEntry.getKey(), this.search.getEdge(edgeIxEntry.getValue()));
            }
            for (Map.Entry<LabelVar,Integer> varIxEntry : ConditionSearchItem.this.varIxMap
                .entrySet()) {
                result.putVar(varIxEntry.getKey(), this.search.getVar(varIxEntry.getValue()));
            }
            return result;
        }
    }

    /**
     * Search record for a quantifier condition.
     */
    private class QuantifierRecord extends PatternRecord {
        /** Constructs a record for a given search. */
        public QuantifierRecord(Search search) {
            super(search);
        }

        @Override
        boolean find() {
            boolean result = true;
            if (ConditionSearchItem.this.preCounted) {
                HostNode countImage = this.search.getNode(ConditionSearchItem.this.countNodeIx);
                this.preCount = (Integer) ((ValueNode) countImage).toJavaValue();
            }
            RuleToHostMap contextMap = createContextMap();
            // In a search with a guide, a level whose instances are recorded
            // (see RuleEvent#collectEvents) is tested against its records.
            // The guide may only take away alternatives: the matches of an existential
            // level, and through a failure of this record the match of the level above,
            // if that is not universal itself. The instances of a universal level are
            // all part of every proof, so none of them may get lost.
            MatchGuide guide = this.search.getGuide();
            Rule rule = guide == null
                ? null
                : ConditionSearchItem.this.condition.getRule();
            boolean recorded = rule != null && rule.isLocallyModifying();
            boolean universal = ConditionSearchItem.this.condition.getOp() == Op.FORALL;
            boolean excluded = false;
            List<TreeMatch> matches;
            if (recorded && !universal) {
                // the alternatives are the matches that have a record
                matches = findRecorded(guide, rule, contextMap);
            } else {
                matches = ConditionSearchItem.this.matcher.findAll(this.host, contextMap, guide);
            }
            if (guide != null && !universal && matches.isEmpty()
                && !ConditionSearchItem.this.positive) {
                // an optional level holds vacuously only if it has no match at all,
                // not if the guide leaves none
                excluded = ConditionSearchItem.this.matcher.find(this.host, contextMap) != null;
            }
            if (recorded && universal && !ConditionSearchItem.this.parentUniversal
                && !allRecorded(guide, rule, matches)) {
                // an instance without a record: this is not the match that is looked for
                result = false;
            } else if (universal && ConditionSearchItem.this.positive && matches.isEmpty()) {
                result = false;
            } else if (ConditionSearchItem.this.preCounted) {
                result = matches.size() == this.preCount;
            } else if (ConditionSearchItem.this.countNode != null) {
                Algebra<?> intAlgebra = ConditionSearchItem.this.intAlgebra;
                this.countImage = this.host
                    .getFactory()
                    .createNode(intAlgebra, intAlgebra.toValueFromJava(matches.size()));
            }
            if (result) {
                this.match = createMatch(matches, excluded);
                result = write();
            } else {
                this.match = null;
            }
            return result;
        }

        /**
         * Finds the matches of the (existential) condition that have a record:
         * for every record of the rule of the condition that agrees with the context
         * map, all matches that extend both. The others cannot be part of
         * the match that is looked for, since any alternative that
         * is chosen has a record; and there may be more than one match for a
         * record, which then differ in the levels below.
         * @param guide the records of the match that is looked for
         * @param rule the rule of the condition
         * @param contextMap the images of the root of the condition
         */
        @AIGenerated("Claude Fable 5.2, 2026-12")
        private List<TreeMatch> findRecorded(MatchGuide guide, Rule rule,
                                             RuleToHostMap contextMap) {
            List<TreeMatch> result = new ArrayList<>();
            Anchor anchor = rule.getAnchor();
            for (List<AnchorValue> images : guide.getRecords(rule)) {
                // the seed map consists of the context map and the record
                RuleToHostMap seedMap = this.host.getFactory().createRuleToHostMap();
                seedMap.putAll(contextMap);
                boolean agrees = true;
                for (int i = 0; agrees && i < images.size(); i++) {
                    AnchorValue image = images.get(i);
                    AnchorValue contextImage = seedMap.put(anchor.get(i), image);
                    agrees = contextImage == null || contextImage.equals(image);
                }
                if (agrees) {
                    // the record may come from another instance of the level
                    // above: the search tests whether the seed map can be part of a match
                    result
                        .addAll(getRecordMatcher(rule).findAll(this.host, seedMap, guide));
                }
            }
            return result;
        }

        /**
         * Tests if all of a given list of matches of the (universal) condition have a record.
         * Every match of a universal level is part of every proof, so
         * if one of them has no record, the match that is looked for is another one.
         * @param guide the records of the match that is looked for
         * @param rule the rule of the condition
         */
        @AIGenerated("Claude Fable 5.2, 2026-12")
        private boolean allRecorded(MatchGuide guide, Rule rule, List<TreeMatch> matches) {
            for (TreeMatch match : matches) {
                if (!guide.hasRecord(rule, match.getPatternMap())) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Creates a match object for a given set of pattern matches.
         * @param excluded if {@code true}, the set is empty because a guide
         * left none of the matches that there are; this counts as the absence
         * of a match where a match is required
         */
        private TreeMatch createMatch(List<TreeMatch> matches, boolean excluded) {
            boolean noMatches = matches.isEmpty();
            boolean positive = ConditionSearchItem.this.positive || excluded;
            Condition.Op op;
            switch (ConditionSearchItem.this.condition.getOp()) {
            case AND:
                op = noMatches
                    ? Op.TRUE
                    : Op.AND;
                break;
            case FORALL:
                op = noMatches
                    ? (positive
                        ? Op.FALSE
                        : Op.TRUE)
                    : Op.AND;
                break;
            case OR:
                op = noMatches
                    ? Op.FALSE
                    : Op.OR;
                break;
            case EXISTS:
                op = noMatches
                    ? (positive
                        ? Op.FALSE
                        : Op.TRUE)
                    : Op.OR;
                break;
            default:
                throw new IllegalStateException();
            }
            TreeMatch result = new TreeMatch(op, ConditionSearchItem.this.condition);
            if (!noMatches) {
                result.addSubMatches(matches);
            }
            return result;
        }

        @Override
        boolean write() {
            boolean result = true;
            if (this.countImage != null) {
                result = this.search.putNode(ConditionSearchItem.this.countNodeIx, this.countImage);
            }
            if (result) {
                result = this.search.putSubMatch(ConditionSearchItem.this.condIx, this.match);
            }
            return result;
        }

        @Override
        void erase() {
            if (this.countImage != null) {
                this.search.putNode(ConditionSearchItem.this.countNodeIx, null);
            }
            this.search.putSubMatch(ConditionSearchItem.this.condIx, null);
        }

        @Override
        public String toString() {
            return "Match of " + ConditionSearchItem.this.toString();
        }

        /** The pre-matched subcondition count. */
        private int preCount;
        /** The actual subcondition count. */
        private ValueNode countImage;
        /** The matches found for the condition. */
        private TreeMatch match;
    }

    /**
     * Search record for a negative graph condition.
     */
    private class NegConditionRecord extends PatternRecord {
        /** Constructs a record for a given search. */
        public NegConditionRecord(Search search) {
            super(search);
        }

        @Override
        boolean find() {
            return ConditionSearchItem.this.matcher.find(this.host, createContextMap()) == null;
        }

        @Override
        boolean write() {
            // There is nothing to write
            return true;
        }

        @Override
        void erase() {
            // There is nothing to erase
        }
    }
}
