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
package nl.utwente.groove.grammar;

import static nl.utwente.groove.grammar.model.ResourceKind.RULE;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import nl.utwente.groove.grammar.Condition.Op;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.NamedResourceModel;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.grammar.rule.RuleEdge;
import nl.utwente.groove.grammar.rule.RuleGraph;
import nl.utwente.groove.grammar.rule.RuleLabel;
import nl.utwente.groove.grammar.rule.RuleNode;
import nl.utwente.groove.grammar.type.TypeEdge;
import nl.utwente.groove.grammar.type.TypeElement;
import nl.utwente.groove.grammar.type.TypeGraph;
import nl.utwente.groove.grammar.type.TypeNode;
import nl.utwente.groove.match.automaton.RegAut;
import nl.utwente.groove.match.automaton.RegAutCalculator;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Class with utilities to compute dependencies between rules in a graph
 * grammar.
 * @author Arend Rensink
 * @version $Revision$ $Date: 2008-03-04 10:51:27 $
 */
public class RuleDependencies {
    /** Returns the set of enabled rules that do not have errors. */
    static private List<Rule> getRules(GrammarModel grammar) {
        List<Rule> result = new ArrayList<>();
        // set rules
        for (NamedResourceModel<?> ruleModel : grammar.getResourceSet(RULE)) {
            try {
                // only add the active rules
                if (ruleModel.isActive()) {
                    result.add(((RuleModel) ruleModel).toResource());
                }
            } catch (FormatException exc) {
                // do not add this rule
            }
        }
        return result;
    }

    /** Constructs a new dependencies object, for a given rule system. */
    public RuleDependencies(GrammarModel grammar) {
        this.rules = getRules(grammar);
        this.properties = grammar.getProperties();
        this.typeGraph = grammar.getTypeGraph();
    }

    /** Constructs a new dependencies object, for a given rule system. */
    public RuleDependencies(Grammar ruleSystem) {
        this.rules = ruleSystem.getAllRules();
        this.properties = ruleSystem.getProperties();
        this.typeGraph = ruleSystem.getTypeGraph();
    }

    /**
     * Returns a map from the rules in this system to their enablers, i.e.,
     * those rules that it may depend upon positively. A rule depends on another
     * positively if the other may increase the applicability of this one.
     * @return A map from rules to sets of rules that the key rule depends upon
     *         positively.
     */
    Map<Rule,Set<Rule>> getEnablerMap() {
        if (!this.rules.isEmpty() && this.enablerMap.isEmpty()) {
            collectCharacteristics();
        }
        return Collections.unmodifiableMap(this.enablerMap);
    }

    /**
     * Returns a map from the rules in this system to their disablers, i.e.,
     * those rules that it may depend upon negatively. A rule depends on another
     * negatively if the other may decrease the applicability of this one.
     * @return A map from rules to sets of rules that the key rule depends upon
     *         negatively.
     */
    Map<Rule,Set<Rule>> getDisablerMap() {
        if (!this.rules.isEmpty() && this.disablerMap.isEmpty()) {
            collectCharacteristics();
        }
        return Collections.unmodifiableMap(this.disablerMap);
    }

    /**
     * Returns, for a given rule, the set of rules it enables, i.e., those rules
     * that are <i>increased</i> in applicability.
     * @param rule the rule for which we want to have the enabled rules
     * @return the set of enabled rules for <code>rule</code>
     */
    public Set<Rule> getEnableds(Rule rule) {
        if (!this.rules.isEmpty() && this.enabledMap.isEmpty()) {
            collectCharacteristics();
        }
        return this.enabledMap.get(rule);
    }

    /**
     * Returns, for a given rule, the set of its enablers, i.e., those rules
     * that <i>increase</i> its applicability.
     * @param rule the rule for which we want to have the enablers
     * @return the set of enablers for <code>rule</code>
     */
    public Set<Rule> getEnablers(Rule rule) {
        if (!this.rules.isEmpty() && this.enablerMap.isEmpty()) {
            collectCharacteristics();
        }
        return this.enablerMap.get(rule);
    }

    /**
     * Returns, for a given rule, the set of rules it disables, i.e., those
     * rules that are <i>decreased</i> in applicability.
     * @param rule the rule for which we want to have the disabled rules
     * @return the set of disabled rules for <code>rule</code>
     */
    public Set<Rule> getDisableds(Rule rule) {
        if (!this.rules.isEmpty() && this.disabledMap.isEmpty()) {
            collectCharacteristics();
        }
        return this.disabledMap.get(rule);
    }

    /**
     * Returns, for a given rule, the set of its disablers, i.e., those rules
     * that <i>increase</i> its applicability.
     * @param rule the rule for which we want to have the disablers
     * @return the set of disablers for <code>rule</code>
     */
    public Set<Rule> getDisablers(Rule rule) {
        if (!this.rules.isEmpty() && this.disablerMap.isEmpty()) {
            collectCharacteristics();
        }
        return this.disablerMap.get(rule);
    }

    /**
     * Constructs and returns a mapping from rules to the sets of labels
     * consumed by those rules.
     */
    public Map<Rule,Set<TypeElement>> getConsumedMap() {
        if (!this.rules.isEmpty() && this.consumedMap.isEmpty()) {
            collectCharacteristics();
        }
        return Collections.unmodifiableMap(this.consumedMap);
    }

    /**
     * Constructs and returns a mapping from rules to the sets of labels
     * occurring in a negative application condition.
     */
    public Map<Rule,Set<TypeElement>> getNegativeMap() {
        if (!this.rules.isEmpty() && this.negativeMap.isEmpty()) {
            collectCharacteristics();
        }
        return Collections.unmodifiableMap(this.negativeMap);
    }

    /**
     * Constructs and returns a mapping from rules to the sets of labels
     * occurring in a positive application condition.
     */
    public Map<Rule,Set<TypeElement>> getPositiveMap() {
        if (!this.rules.isEmpty() && this.positiveMap.isEmpty()) {
            collectCharacteristics();
        }
        return Collections.unmodifiableMap(this.positiveMap);
    }

    /**
     * Constructs and returns a mapping from rules to the sets of labels
     * produced by those rules.
     */
    public Map<Rule,Set<TypeElement>> getProducedElementMap() {
        if (!this.rules.isEmpty() && this.producedMap.isEmpty()) {
            collectCharacteristics();
        }
        return Collections.unmodifiableMap(this.producedMap);
    }

    /**
     * Collect the characteristics of the rules in the grammar into relevant
     * maps.
     */
    void collectCharacteristics() {
        for (Rule rule : this.rules) {
            Set<TypeElement> consumedSet = new HashSet<>();
            this.consumedMap.put(rule, Collections.unmodifiableSet(consumedSet));
            Set<TypeElement> producedSet = new HashSet<>();
            this.producedMap.put(rule, Collections.unmodifiableSet(producedSet));
            collectRuleCharacteristics(rule, consumedSet, producedSet);
            Set<TypeElement> positiveSet = new HashSet<>();
            this.positiveMap.put(rule, Collections.unmodifiableSet(positiveSet));
            Set<TypeElement> negativeSet = new HashSet<>();
            this.negativeMap.put(rule, Collections.unmodifiableSet(negativeSet));
            collectConditionCharacteristics(rule.getCondition(), positiveSet, negativeSet);
        }
        // initialize the dependency maps
        init(this.enablerMap);
        init(this.disablerMap);
        init(this.enabledMap);
        init(this.disabledMap);
        for (Rule rule : this.rules) {
            Set<TypeElement> positives = this.positiveMap.get(rule);
            Set<TypeElement> negatives = this.negativeMap.get(rule);
            assert positives != null && negatives != null; // filled for all rules above
            boolean hasMatchFilter = rule.getMatchFilter().isPresent();
            for (Rule depRule : this.rules) {
                // Positive as well as negative dependencies exist if this rule has a match filter
                if (hasMatchFilter) {
                    addEnabling(depRule, rule);
                    addDisabling(depRule, rule);
                    continue;
                }
                // a positive dependency exists if the other rule produces
                // labels that this one needs
                Set<TypeElement> depProduced = this.producedMap.get(depRule);
                Set<TypeElement> depConsumed = this.consumedMap.get(depRule);
                assert depProduced != null
                    && depConsumed != null; // filled for all rules above
                Set<TypeElement> depProduces = new HashSet<>(depProduced);
                if (depProduces.removeAll(positives)) {
                    addEnabling(depRule, rule);
                }
                // a positive dependency exists if the other rule consumes
                // labels that this one forbids
                Set<TypeElement> depConsumes = new HashSet<>(depConsumed);
                if (depConsumes.removeAll(negatives)) {
                    addEnabling(depRule, rule);
                }
                // a positive dependency exists if the other rule has higher
                // priority than this one
                int rulePriority = rule.getPriority();
                int depRulePriority = depRule.getPriority();
                if (rulePriority < depRulePriority) {
                    addEnabling(depRule, rule);
                }
                // a negative dependency exists if the other rule produces
                // labels that this one forbids, or if the other rule contains mergers
                // HARMEN: what is the point with mergers?
                depProduces = new HashSet<>(depProduced);
                if (depProduces.removeAll(negatives)) {
                    addDisabling(depRule, rule);
                }
                // a negative dependency exists if the other rule consumes
                // labels that this one needs
                depConsumes = new HashSet<>(depConsumed);
                if (depConsumes.removeAll(positives)) {
                    addDisabling(depRule, rule);
                }
            }
        }
    }

    /**
     * s Collects the labels produced and consumed by a given rule. In this
     * implementation, if a rule deletes a node, it is assumed to be able to
     * delete all labels; this is to take dangling edges into account. The
     * method also tests for the production of isolated nodes.
     */
    void collectRuleCharacteristics(Rule rule, Set<TypeElement> consumed,
                                    Set<TypeElement> produced) {
        RuleGraph lhs = rule.lhs();
        // test if a node is consumed (and there is no dangling edge check)
        for (RuleNode eraserNode : rule.getEraserNodes()) {
            addEraserNode(consumed, eraserNode, lhs);
        }
        // determine the set of edges consumed
        for (RuleEdge eraserEdge : rule.getEraserEdges()) {
            consumed.addAll(getMatchingTypes(eraserEdge));
        }
        // determine if the rule introduces an isolated node
        for (RuleNode creatorNode : rule.getCreatorNodes()) {
            produced.add(creatorNode.getType());
        }
        // determine the set of edges produced
        for (RuleEdge creatorEdge : rule.getCreatorEdges()) {
            produced.addAll(getMatchingTypes(creatorEdge));
        }
        // determine if the rule contains a merger
        for (RuleEdge merger : rule.getLhsMergers()) {
            addMerger(produced, consumed, lhs, merger);
        }
        for (RuleEdge merger : rule.getRhsMergers()) {
            addMerger(produced, consumed, lhs, merger);
        }
        // Recursively investigate the subrules
        for (Rule subRule : rule.getSubRules()) {
            collectRuleCharacteristics(subRule, consumed, produced);
        }
    }

    /**
     * Adds the types that the erasure of a given rule node consumes: the
     * possible types of the node itself and those of the edges that go with it.
     * Without a dangling edge check, the latter are all edge types that the
     * node may have; with one, only its attributes, as the check leaves those out.
     */
    private void addEraserNode(Set<TypeElement> consumed, RuleNode eraserNode, RuleGraph lhs) {
        Set<TypeNode> sharpEraserTypes = getSharpTypes(eraserNode);
        boolean checkDangling = this.properties.isCheckDangling();
        consumed.addAll(sharpEraserTypes);
        consumed.addAll(getIncidentTypes(sharpEraserTypes, checkDangling));
        // the edges of the node in the rule are erased as well,
        // and are not among the eraser edges of the rule
        for (RuleEdge eraserEdge : lhs.edgeSet(eraserNode)) {
            consumed.addAll(getMatchingTypes(eraserEdge));
        }
    }

    /** Returns the types that the image of a given rule node may have. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Set<TypeNode> getSharpTypes(RuleNode node) {
        Set<TypeNode> result = new HashSet<>();
        TypeNode type = node.getType();
        if (node.isSharp()) {
            result.add(type);
        } else {
            result.addAll(this.typeGraph.getSubtypes(type));
        }
        return result;
    }

    /**
     * Returns the edge types that a node of one of a given set of node types
     * may have, either all of them or only the attributes.
     * @param nodeTypes the node types, taken as sharp types
     * @param attributesOnly if {@code true}, only the edge types to a data sort
     * are returned
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Set<TypeEdge> getIncidentTypes(Set<TypeNode> nodeTypes, boolean attributesOnly) {
        Set<TypeNode> superTypes = new HashSet<>();
        for (TypeNode type : nodeTypes) {
            superTypes.addAll(type.getSupertypes());
        }
        Set<TypeEdge> result = new HashSet<>();
        for (TypeNode superType : superTypes) {
            if (!attributesOnly) {
                result.addAll(this.typeGraph.inEdgeSet(superType));
            }
            for (TypeEdge outEdge : this.typeGraph.outEdgeSet(superType)) {
                if (!attributesOnly || outEdge.target().isSort()) {
                    result.add(outEdge);
                }
            }
        }
        return result;
    }

    /**
     * Adds the types that a given merger consumes and produces. The source
     * node of the merger disappears, and all its edges are redirected to
     * the target node, whether or not there is a dangling edge check: every
     * edge type that the source node may have is therefore both consumed and
     * produced, and not only those of the edges in the rule.
     */
    private void addMerger(Set<TypeElement> produced, Set<TypeElement> consumed, RuleGraph lhs,
                           RuleEdge merger) {
        RuleNode source = merger.source();
        Set<TypeNode> sharpSourceTypes = getSharpTypes(source);
        consumed.addAll(sharpSourceTypes);
        Set<TypeEdge> redirected = getIncidentTypes(sharpSourceTypes, false);
        consumed.addAll(redirected);
        produced.addAll(redirected);
        for (RuleEdge sourceEdge : lhs.edgeSet(source)) {
            Set<TypeElement> types = getMatchingTypes(sourceEdge);
            consumed.addAll(types);
            produced.addAll(types);
        }
    }

    /** Collects the type elements for which a condition tests positively and negatively. */
    void collectConditionCharacteristics(Condition cond, Set<TypeElement> positive,
                                         Set<TypeElement> negative) {
        if (cond.hasPattern()) {
            collectPatternCharacteristics(cond, positive, negative);
        }
        for (Condition subCond : cond.getSubConditions()) {
            Set<TypeElement> subPositives = new HashSet<>();
            Set<TypeElement> subNegatives = new HashSet<>();
            collectConditionCharacteristics(subCond, subPositives, subNegatives);
            Op subOp = subCond.getOp();
            if (subOp != Op.NOT) {
                positive.addAll(subPositives);
                negative.addAll(subNegatives);
            }
            if (subOp == Op.FORALL || subOp == Op.NOT) {
                negative.addAll(subPositives);
                positive.addAll(subNegatives);
            }
        }
    }

    void collectPatternCharacteristics(Condition cond, Set<TypeElement> positive,
                                       Set<TypeElement> negative) {
        RuleGraph pattern = cond.getPattern();
        assert pattern != null;
        var root = cond.getRoot();
        assert root != null;
        // collected the isolated fresh nodes
        Set<RuleNode> isolatedNodes = new HashSet<>(pattern.nodeSet());
        isolatedNodes.removeAll(root.nodeSet());
        // iterate over the edges that are new in the target
        Set<RuleEdge> freshTargetEdges = new HashSet<>(pattern.edgeSet());
        freshTargetEdges.removeAll(root.edgeSet());
        for (RuleEdge edge : freshTargetEdges) {
            RuleLabel label = edge.label();
            // flag indicating that the edge always tests positively
            // for the presence of connecting structure
            boolean presence = true;
            Set<TypeElement> affectedSet;
            if (label.isNeg()) {
                affectedSet = negative;
                presence = false;
            } else {
                affectedSet = positive;
                presence = !label.getMatchExpr().isAcceptsEmptyWord();
            }
            affectedSet.addAll(getMatchingTypes(edge));
            if (presence) {
                isolatedNodes.remove(edge.source());
                isolatedNodes.remove(edge.target());
            }
        }
        // if there is a dangling edge check, an erased node may have no edges
        // but its attributes and the edges that the rule erases with it. All
        // edge types that the node may have are therefore negative conditions,
        // those of the erased edges included: a second edge of such a type
        // dangles just the same
        if (this.properties.isCheckDangling() && cond.hasRule()) {
            var rule = cond.getRule();
            assert rule != null;
            RuleGraph rhs = rule.rhs();
            for (RuleNode lhsNode : pattern.nodeSet()) {
                if (!rhs.containsNode(lhsNode)) {
                    for (TypeEdge edgeType : getIncidentTypes(getSharpTypes(lhsNode), false)) {
                        if (!edgeType.target().isSort()) {
                            negative.add(edgeType);
                        }
                    }
                }
            }
        }
        // does the condition test for an isolated node?
        for (RuleNode isolatedNode : isolatedNodes) {
            positive.addAll(isolatedNode.getType().getSubtypes());
        }
    }

    /**
     * Adds a pair of rules to the enabling relation.
     * @param enabler rule that enables applications of the other
     * @param enabled rule that receives more applications
     */
    void addEnabling(Rule enabler, Rule enabled) {
        add(this.enablerMap, enabled, enabler);
        add(this.enabledMap, enabler, enabled);
    }

    /**
     * Adds a pair of rules to the disabling relation.
     * @param disabler rule that disables applications of the other
     * @param disabled rule that receives fewer applications
     */
    void addDisabling(Rule disabler, Rule disabled) {
        add(this.disablerMap, disabled, disabler);
        add(this.disabledMap, disabler, disabled);
        // if the disabled rule has (universal) subrules, then its
        // events will be {@link CompositeEvents}, meaning that they will
        // claim that they never match on the next state, even if they
        // actually do.
        // In order not to miss events, the disabled rule must be re-enabled as
        // well.
        // NEWSFLASH: this is no longer true!
        //        if (disabled.hasSubRules()) {
        //            addEnabling(disabler, disabled);
        //        }
    }

    /**
     * Initialises a relational map so that all rules are mapped to empty sets.
     */
    void init(Map<Rule,Set<Rule>> map) {
        for (Rule rule : this.rules) {
            map.put(rule, createRuleSet());
        }
    }

    /**
     * Adds a key/value pair to a map that implements a relation.
     */
    <S,T> void add(Map<S,Set<T>> map, S key, T value) {
        Set<T> valueSet = map.get(key);
        // if (valueSet == null) {
        // map.put(key, valueSet = createRuleSet());
        // }
        assert valueSet != null; // the relation maps are initialised for all rules
        valueSet.add(value);
    }

    /**
     * Returns the type elements that may be matched modulo subtyping by a given
     * rule edge.
     * The label may not wrap {@link nl.utwente.groove.grammar.rule.RegExpr.Neg}.
     */
    private Set<TypeElement> getMatchingTypes(RuleEdge edge) {
        Set<TypeElement> result = new HashSet<>();
        TypeEdge edgeType = edge.getType();
        if (edgeType == null) {
            RuleLabel label = edge.label();
            if (label.isNeg()) {
                var inner = label.getNegOperand();
                assert inner != null;
                label = inner.toLabel();
            }
            RegAut labelAut
                = RegAutCalculator.instance().compute(label.getMatchExpr(), this.typeGraph);
            result.addAll(labelAut.getAlphabet());
            if (labelAut.isAcceptsEmptyWord()) {
                result.addAll(this.typeGraph.nodeSet());
            }
        } else {
            result.addAll(this.typeGraph.getSubtypes(edgeType));
        }
        return result;
    }

    /**
     * Factory method to create a set of rules.
     */
    protected Set<Rule> createRuleSet() {
        return new HashSet<>();
    }

    /** The set of rules for which the analysis is done. */
    private final Collection<Rule> rules;
    /** The system properties of the rules. */
    private final GrammarProperties properties;
    /** Alphabet of the rule system. */
    private final TypeGraph typeGraph;
    /**
     * Mapping from rules to sets of enablers, i.e., rules that may increase
     * their applicability.
     */
    private final Map<Rule,Set<Rule>> enablerMap = new HashMap<>();
    /**
     * Mapping from rules to sets of disablers, i.e., rules that may decrease
     * their applicability.
     */
    private final Map<Rule,Set<Rule>> disablerMap = new HashMap<>();
    /**
     * Mapping from rules to sets of enabled rules, i.e., rules that may be
     * increased in their applicability.
     */
    private final Map<Rule,Set<Rule>> enabledMap = new HashMap<>();
    /**
     * Mapping from rules to sets of disabled rules, i.e., rules that may be
     * decreased in their applicability.
     */
    private final Map<Rule,Set<Rule>> disabledMap = new HashMap<>();
    /** Mapping from rules to the sets of labels tested for positively. */
    private final Map<Rule,Set<TypeElement>> positiveMap = new HashMap<>();
    /** Mapping from rules to the sets of labels tested for negatively. */
    private final Map<Rule,Set<TypeElement>> negativeMap = new HashMap<>();
    /** Mapping from rules to the sets of labels consumed by those rules. */
    private final Map<Rule,Set<TypeElement>> consumedMap = new HashMap<>();
    /** Mapping from rules to the sets of labels produced by those rules. */
    private final Map<Rule,Set<TypeElement>> producedMap = new HashMap<>();
}