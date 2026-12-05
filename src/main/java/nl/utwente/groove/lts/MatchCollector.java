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
package nl.utwente.groove.lts;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.control.Binding.Source;
import nl.utwente.groove.control.Call;
import nl.utwente.groove.control.NestedCall;
import nl.utwente.groove.control.instance.Step;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.UnitPar.RulePar;
import nl.utwente.groove.grammar.host.AnchorValue;
import nl.utwente.groove.grammar.host.HostEdge;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.host.HostNode;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.grammar.rule.MatchChecker;
import nl.utwente.groove.grammar.rule.RuleNode;
import nl.utwente.groove.grammar.rule.RuleToHostMap;
import nl.utwente.groove.grammar.rule.VariableNode;
import nl.utwente.groove.match.MatchBoundException;
import nl.utwente.groove.match.Proof;
import nl.utwente.groove.transform.CompositeEvent;
import nl.utwente.groove.transform.Record;
import nl.utwente.groove.transform.RuleEvent;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.DebugFlag;
import nl.utwente.groove.util.Visitor;
import nl.utwente.groove.util.collect.KeySet;

/**
 * Algorithm to create the set of current match results for a given state.
 * @author Arend Rensink
 * @version $Revision$
 */
public class MatchCollector {
    /**
     * Constructs a match collector for a given (start) state.
     * @param state the state for which matches are to be collected
     */
    public MatchCollector(GraphState state) {
        this.state = state;
        this.record = state.getRecord();
        this.matchBound = state.getGTS().getGrammar().getProperties().getMatchBound();
        // the parent's transitions can only stand in for the matches of this
        // state if none of them is missing: a closed parent that does not
        // store its transitions has lost them if its cache was collected in
        // the meantime, and everything then has to be matched afresh (gh #928)
        if (state instanceof GraphNextState ns && ns.source().getCache().hasAllTransitions()) {
            GraphState parent = ns.source();
            this.parentClosed = parent.isClosed();
            this.parentTransMap = parent.getCache().getTransitionMap();
            Rule lastRule = ns.getEvent().getAction();
            this.enabledRules = this.record.getEnabledRules(lastRule);
            this.disabledRules = this.record.getDisabledRules(lastRule);
        } else {
            this.parentClosed = false;
            this.parentTransMap = null;
            this.enabledRules = null;
            this.disabledRules = null;
        }
    }

    /**
     * Returns the set of matching events for a given control step.
     * @param step the control step for which matches are to be found; non-{@code null}
     * @throws MatchBoundException if the number of matches collected for the
     * state exceeds the match bound set by the grammar properties; the state
     * is flagged as an error state before the exception is propagated
     */
    public MatchResultSet computeMatches(final Step step) throws MatchBoundException {
        try {
            MatchResultSet result = collectMatches(step);
            this.matchCount += result.size();
            return result;
        } catch (MatchBoundException exc) {
            // flag the state as an error state before letting the exception
            // propagate, so that the running exploration halts gracefully
            // rather than crashing (see gh #784)
            this.state.getGraph().addError("%s", exc.getMessage());
            this.state.setError();
            throw exc;
        }
    }

    /**
     * Collects the set of matching events for a given control step.
     * @param step the control step for which matches are to be found; non-{@code null}
     */
    private MatchResultSet collectMatches(final Step step) {
        final MatchResultSet result = new MatchResultSet();
        if (DEBUG) {
            System.out.printf("Matches for %s, %s%n  ", this.state, this.state.getGraph());
        }
        assert step != null;
        var rule = step.getRule();
        // there are three reasons to want to use the parent matches: to
        // save matching time, to reuse added nodes, and to find confluent
        // diamonds. The first is only relevant if the rule is not (re)enabled
        // by the dependency of this step's rule on the parent step's rule,
        // the third only if the parent match target is already closed
        final boolean isDisabled = isDisabled(step.getInnermostCall());
        boolean isModifying = step.isModifying();
        if (!isDisabled) {
            // the parent's matches of this step are the events of its
            // transitions for the same call: the rule alone does not do,
            // since calls of one rule with other arguments have other matches
            NestedCall call = step.getCall();
            for (GraphTransition trans : this.parentTransMap) {
                // the rule is tested first, as the cheap way to pass over the
                // transitions of other rules
                if (trans instanceof RuleTransition ruleTrans
                    && ruleTrans.getAction().equals(rule)) {
                    Step parentStep = ruleTrans.getStep();
                    if (parentStep == step || parentStep.getCall().equals(call)) {
                        result.add(getParentMatch(ruleTrans, step, isModifying));
                        checkMatchBound(result.size(), rule);
                        if (DEBUG) {
                            System.out.print(" T" + System.identityHashCode(trans.getEvent()));
                        }
                    }
                }
            }
        }
        if (isDisabled || isEnabled(step)) {
            // the rule was possibly enabled afresh, so we have to add the fresh
            // matches
            RuleToHostMap boundMap = extractBinding(step);
            if (boundMap != null) {
                final Record record = this.record;
                Optional<MatchChecker> matchFilter = rule.getMatchFilter();
                Visitor<Proof,Boolean> eventCollector = new Visitor<>(false) {
                    @Override
                    protected boolean process(Proof proof) {
                        RuleEvent event = record.getEvent(proof);
                        boolean filtered = false;
                        GraphState state = MatchCollector.this.state;
                        HostGraph host = state.getGraph();
                        if (matchFilter.isPresent()) {
                            try {
                                filtered = matchFilter.get().invoke(host, event.getAnchorMap());
                            } catch (InvocationTargetException exc) {
                                state
                                    .getGTS()
                                    .addError("Error at state %s while applying match filter %s: %s",
                                              state, matchFilter.get().getQualName(),
                                              exc.getCause());
                            }
                        }
                        if (!filtered) {
                            // only look up the event in the parent map if
                            // the rule was disabled, as otherwise the result
                            // already contains all relevant parent results
                            MatchResult match = new MatchResult(event, step);
                            if (isDisabled) {
                                match = getParentTrans(match);
                            }
                            result.add(match);
                            checkMatchBound(result.size(), rule);
                            if (DEBUG) {
                                System.out.print(" E" + System.identityHashCode(match.getEvent()));
                                checkEvent(match.getEvent());
                            }
                            setResult(true);
                        }
                        return true;
                    }
                };
                rule.getProver().traverseMatches(this.state.getGraph(), boundMap, eventCollector);
            }
        }
        if (DEBUG) {
            System.out.println();
        }
        return canonicalise(result);
    }

    /**
     * Returns a match set with the same content as a given one, in which the
     * matches occur in canonical (comparison-based) order. The order in which
     * matches are found reflects the iteration order of the host graph's edge
     * and node sets, which for a state whose cache was collapsed and
     * reconstructed may differ from that of a previous run; imposing a
     * canonical order keeps the exploration sequence deterministic
     * nevertheless.
     */
    private MatchResultSet canonicalise(MatchResultSet matches) {
        if (matches.size() <= 1) {
            return matches;
        }
        List<MatchResult> sorted = new ArrayList<>(matches);
        sorted
            .sort(Comparator
                .comparing(MatchResult::getEvent)
                .thenComparing(MatchResult::getStep));
        MatchResultSet result = new MatchResultSet();
        result.addAll(sorted);
        return result;
    }

    /** Tests if all anchor images in a given event actually occur in the graph. */
    private void checkEvent(RuleEvent event) {
        if (event instanceof CompositeEvent ce) {
            ce.getEventSet().forEach(this::checkEvent);
        } else {
            var anchorImages = event.getAnchorImages();
            for (int i = 0; i < anchorImages.length; i++) {
                AnchorValue anchorImage = anchorImages[i];
                HostGraph host = MatchCollector.this.state.getGraph();
                switch (anchorImage.getAnchorKind()) {
                case EDGE:
                    if (!host.containsEdge((HostEdge) anchorImage)) {
                        assert false : String
                            .format("Edge %s does not occur in graph %s", anchorImage, host);
                    }
                    break;
                case NODE:
                    if (!(anchorImage instanceof ValueNode)
                        && !host.containsNode((HostNode) anchorImage)) {
                        assert false : String
                            .format("Node %s does not occur in graph %s", anchorImage, host);
                    }
                    break;
                default:
                    // nothing to be checked
                }
            }
        }
    }

    /**
     * Indicates if new matches of the call of a given control step might have
     * been enabled with respect to the parent state.
     */
    private boolean isEnabled(Step step) {
        if (this.enabledRules == null || !this.parentClosed
            || this.enabledRules.contains(step.getRule())) {
            return true;
        }
        // since enabledRules != null, it is now certain that this is a NextState
        GraphNextState state = (GraphNextState) this.state;
        if (state.getStep().isModifying()) {
            return true;
        }
        // there may be new matches only if the call was untried in the parent
        // state; this is tested for the nested call, since the arguments of
        // the rule call are bound through the procedure calls around it
        var triedCalls = state.source().getActualFrame().getPastAttempts();
        return !triedCalls.contains(step.getCall());
    }

    /**
     * Indicates if matches of a given control call might have been disabled
     * since the parent state.
     */
    private boolean isDisabled(Call call) {
        if (this.disabledRules == null || this.disabledRules.contains(call.getRule())) {
            return true;
        }
        // since disabledRules != null, it is now certain that this is a NextState
        GraphNextState state = (GraphNextState) this.state;
        if (state.getStep().isModifying()) {
            return true;
        }
        if (call.getRule().isIndeterminate() || state.getStep().getRule().isIndeterminate()) {
            return true;
        }
        return false;
    }

    /** Extracts the morphism from rule nodes to input graph nodes
     * corresponding to the transition's input parameters.
     * @return if {@code null}, the binding cannot be constructed and
     * so the rule cannot match
     */
    private @Nullable RuleToHostMap extractBinding(Step step) {
        RuleToHostMap result = this.state.getGraph().getFactory().createRuleToHostMap();
        var valuator = this.state.getGTS().getRecord().getValuator();
        Object[] stack = this.state.getActualStack();
        valuator.setVarInfo(stack);
        // a step that enters a recipe is only applicable if all in-arguments of
        // the recipe call are defined: an undefined (null) argument makes the
        // recipe as a whole inapplicable, in analogy to rule in-parameters below
        // (see claude/recipe-outpar-deletion.md)
        for (var bind : step.getRecipeParAssign()) {
            if (bind.type() != Source.NONE && valuator.eval(bind) == null) {
                return null;
            }
        }
        for (var bind : step.getParAssign()) {
            if (bind.type() == Source.NONE) {
                // this corresponds to an output or wildcard parameter
                continue;
            }
            var value = valuator.eval(bind);
            RuleNode ruleNode = ((RulePar) bind.par()).getNode();
            if (isCompatible(ruleNode, value)) {
                result.putNode(ruleNode, value);
            } else {
                result = null;
                break;
            }
        }
        return result;
    }

    /** Tests if a given host node can match a given rule node. */
    private boolean isCompatible(RuleNode ruleNode, HostNode hostNode) {
        if (hostNode == null) {
            return false;
        }
        if (!ruleNode.getType().subsumes(hostNode.getType(), ruleNode.isSharp())) {
            return false;
        }
        if (ruleNode instanceof VariableNode && ((VariableNode) ruleNode).hasConstant()) {
            Constant constant = ((VariableNode) ruleNode).getConstant();
            Object value = this.record.getFamily().toValue(constant);
            if (!value.equals(((ValueNode) hostNode).getValue())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns the match of a given control step that stands for a transition
     * of the parent state with the same call. The match wraps the parent's
     * transition for the event and this very step, if there is one and the step
     * does not modify the control state; otherwise only the event is reused.
     * @param parentTrans a transition of the parent state whose step has the
     * call of {@code step}
     * @param step the control step for which matches are collected
     * @param isModifying flag indicating that {@code step} is modifying
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private MatchResult getParentMatch(RuleTransition parentTrans, Step step,
                                       boolean isModifying) {
        MatchResult result;
        if (isModifying) {
            // we can reuse the event but not the control step
            result = new MatchResult(parentTrans.getEvent(), step);
        } else if (parentTrans.getStep() == step) {
            result = parentTrans.getKey();
        } else {
            // another step with the same call: the parent's transition for
            // this step, if any, is preferred, so that the outcome does not
            // depend on the order in which the parent's transitions are met
            result = new MatchResult(parentTrans.getEvent(), step);
            if (this.parentTransMap.get(result) instanceof RuleTransition own) {
                result = own.getKey();
            }
        }
        return result;
    }

    /**
     * Returns the parent state's out-transition for a given event, if any,
     * or otherwise the event itself.
     */
    private MatchResult getParentTrans(MatchResult key) {
        MatchResult result;
        if (this.record.checkDiamonds() && this.parentTransMap != null) {
            RuleTransition trans = (RuleTransition) this.parentTransMap.get(key);
            result = trans == null
                ? key
                : trans.getKey();
        } else {
            result = key;
        }
        return result;
    }

    /**
     * Checks a prospective per-state match count against the match bound.
     * @param freshCount the number of matches collected by the current call
     * of {@link #computeMatches(Step)}
     * @param rule the rule whose matches are being collected
     * @throws MatchBoundException if the bound is set and exceeded
     */
    private void checkMatchBound(int freshCount, Rule rule) throws MatchBoundException {
        int bound = this.matchBound;
        if (bound > 0 && this.matchCount + freshCount > bound) {
            // collection stops at the first violation, so only the lower
            // bound is known; the actual count is not computed, as full
            // enumeration is exactly what the bound is meant to prevent
            throw new MatchBoundException(rule.getQualName().toString(), bound, false, bound);
        }
    }

    /** Match bound set by the grammar properties; {@code 0} means no bound. */
    private final int matchBound;

    /** Number of matches collected for the state so far, accumulated over
     * all calls of {@link #computeMatches(Step)}. */
    private int matchCount;

    /** The host graph we are working on. */
    protected final GraphState state;
    /**
     * Flag indicating that the parent state is closed.
     * This means that all outgoing transitions have been added.
     */
    protected final boolean parentClosed;
    /** The system record is set at construction. */
    protected final Record record;
    /** Possibly {@code null} mapping from rules to sets of outgoing
     * transitions for the parent of this state.
     */
    private final KeySet<GraphTransitionKey,GraphTransition> parentTransMap;
    /** The rules that may be enabled. */
    protected final Set<Rule> enabledRules;
    /** The rules that may be disabled. */
    protected final Set<Rule> disabledRules;

    /** Returns the total number of reused parent events. */
    public static int getEventReuse() {
        return parentOutReuse;
    }

    /** Counter for the number of reused parent events. */
    private static int parentOutReuse;

    /** Debug flag for the match collector. */
    @DebugFlag
    private final static boolean DEBUG = false;
}
