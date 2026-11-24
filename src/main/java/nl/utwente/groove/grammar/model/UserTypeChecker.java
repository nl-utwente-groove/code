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
package nl.utwente.groove.grammar.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.UserSignature.TypeSet;
import nl.utwente.groove.grammar.model.RuleModel.Index;
import nl.utwente.groove.grammar.rule.OperatorNode;
import nl.utwente.groove.grammar.rule.RuleGraph;
import nl.utwente.groove.grammar.rule.RuleNode;
import nl.utwente.groove.grammar.rule.VariableNode;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatErrorSet;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Rule compilation stage that infers the user types of the user-sorted variable
 * nodes of a rule and checks the user operations on them (gh #944).
 * Every user-sorted variable node gets the set of user types that it can have
 * in a match of its level in which no operation on that level yields the error value.
 * The set starts out as the type of the node's constant, if it has one, and as all
 * user types otherwise, and is narrowed by the profiles of the operations on the level
 * that take or yield the node (see {@link UserSignature#checkTypes}),
 * until nothing changes. A node is narrowed only by the level that binds it: the
 * first level whose left hand side contains it, or the embargo whose graph does.
 * An operation on a universal sub-level or in an embargo says nothing about the
 * value outside it, so there it only reads the sets of the nodes bound further out.
 * <p>
 * An operation that cannot be applied to the sets of its arguments or its target
 * is an error, and so is a node whose uses leave no user type. Nothing of this is
 * stored in the compiled rule.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-11")
class UserTypeChecker {
    /** Constructs a checker for the rule of a given compiler. */
    UserTypeChecker(RuleCompiler compiler) {
        this.compiler = compiler;
    }

    /** The compiler of the rule being checked. */
    private final RuleCompiler compiler;

    /**
     * Checks the user operations of the typed patterns of a rule.
     * Does nothing if no user types are loaded.
     * @param patternMap the typed patterns, per level
     * @throws FormatException with all errors found, if there are any
     */
    void check(SortedMap<Index,LevelPattern> patternMap) throws FormatException {
        if (TypeSet.all().isEmpty()) {
            return;
        }
        var errors = new FormatErrorSet();
        // only looked up, never iterated
        var scopes = new HashMap<Index,Scope>();
        // the levels in tree order, parents before children
        for (var pattern : patternMap.values()) {
            var parent = pattern.parent;
            var outer = parent == null
                ? null
                : scopes.get(parent.getIndex());
            Set<RuleNode> outerNodes = new HashSet<>();
            for (var ancestor = parent; ancestor != null; ancestor = ancestor.parent) {
                outerNodes.addAll(ancestor.lhs.nodeSet());
            }
            var scope = new Scope(outer);
            scopes.put(pattern.getIndex(), scope);
            process(scope, pattern.lhs, outerNodes, errors);
            for (var nac : pattern.nacs) {
                var nacOuter = new HashSet<>(outerNodes);
                nacOuter.addAll(pattern.lhs.nodeSet());
                process(new Scope(scope), nac, nacOuter, errors);
            }
        }
        errors.throwException();
    }

    /**
     * Binds the user-sorted variable nodes of a graph that are not bound further out
     * in a given scope, and narrows their sets by the user operations of the graph
     * that are not those of a scope further out, until nothing changes.
     * @param scope the scope of the graph
     * @param graph the left hand side of a level, or an embargo
     * @param outerNodes the nodes of the scopes further out
     * @param errors the errors found so far, to which those found here are added
     */
    private void process(Scope scope, RuleGraph graph, Set<RuleNode> outerNodes,
                         FormatErrorSet errors) {
        // the nodes in the order of their numbers, for deterministic messages
        var nodes = new ArrayList<>(graph.nodeSet());
        nodes.sort(Comparator.comparingInt(RuleNode::getNumber));
        var ops = new ArrayList<OperatorNode>();
        for (var node : nodes) {
            if (outerNodes.contains(node)) {
                continue;
            }
            if (node instanceof VariableNode var && var.getSort() == Sort.USER) {
                scope.bind(var);
            } else if (node instanceof OperatorNode op && !op.isSetOperator()
                && UserSignature.isUserOperator(op.getOperator())) {
                ops.add(op);
            }
        }
        for (var op : ops) {
            addUses(scope, op);
        }
        // operations that were found to be in error, and are not checked again
        Set<OperatorNode> failed = new HashSet<>();
        boolean changed;
        do {
            changed = false;
            for (var op : ops) {
                if (!failed.contains(op)) {
                    changed |= apply(scope, op, failed, errors);
                }
            }
        } while (changed);
    }

    /** Records the uses by a given operation of the nodes bound in a given scope. */
    private void addUses(Scope scope, OperatorNode op) {
        var operator = op.getOperator();
        var args = op.getArguments();
        int argCount = args.size();
        for (int i = 0; i <= argCount; i++) {
            var node = i == argCount
                ? op.getTarget()
                : args.get(i);
            if (!scope.isBound(node)) {
                continue;
            }
            var set = UserSignature.getPositionSet(operator, argCount, i);
            if (set != null) {
                scope.addUse(node, op, String.format("'%s' %s %s", operator.getName(), i == argCount
                    ? "yields"
                    : "takes", set.describe()));
            }
        }
    }

    /**
     * Checks a given operation against the current sets of its arguments and target,
     * and narrows the sets of those that are bound in a given scope.
     * @param failed the operations found to be in error so far; the operation is added
     * if it is found to be in error
     * @return {@code true} if a set has changed
     */
    private boolean apply(Scope scope, OperatorNode op, Set<OperatorNode> failed,
                          FormatErrorSet errors) {
        var operator = op.getOperator();
        var argNodes = op.getArguments();
        int argCount = argNodes.size();
        List<@Nullable TypeSet> args = new ArrayList<>();
        for (var arg : argNodes) {
            args.add(arg.getSort() == Sort.USER
                ? scope.get(arg)
                : null);
        }
        var target = op.getTarget();
        var targetSet = target.getSort() == Sort.USER
            ? scope.get(target)
            : null;
        var check = UserSignature.checkTypes(operator, args, targetSet);
        var message = check.message();
        if (message != null) {
            failed.add(op);
            int faulty = check.faulty();
            var node = faulty == argCount
                ? target
                : argNodes.get(faulty);
            var required = UserSignature.getPositionSet(operator, argCount, faulty);
            if (scope.isBound(node) && scope.isNarrowed(node) && required != null
                && !scope.get(node).meets(required)) {
                // the operation is fine by itself, but the node has other uses
                errors
                    .add(escape("No user type fits all uses of this value: "
                        + String.join(", ", scope.getUses(node))), node,
                         getContext(scope.getUsers(node)));
                scope.kill(node);
            } else {
                errors.add(escape(message), getContext(List.of(op)), node);
            }
            return true;
        }
        boolean result = false;
        for (int i = 0; i <= argCount; i++) {
            var node = i == argCount
                ? target
                : argNodes.get(i);
            if (node.getSort() != Sort.USER || !scope.isBound(node) || scope.isDead(node)) {
                continue;
            }
            // the union of the sets of the feasible profiles at this position
            TypeSet join = TypeSet.none();
            boolean free = false;
            for (var profile : check.profiles()) {
                var set = i == argCount
                    ? profile.result()
                    : profile.args().get(i);
                if (set == null) {
                    free = true;
                    break;
                }
                join = join.join(set);
            }
            if (free) {
                continue;
            }
            var old = scope.get(node);
            var narrowed = old.meet(join);
            if (!narrowed.equals(old)) {
                scope.set(node, narrowed);
                result = true;
            }
        }
        return result;
    }

    /** Returns the context of an error on given operations: the operation nodes,
     * and the operator edges from which they stem, which the operation nodes
     * themselves cannot be traced back to.
     */
    private List<Object> getContext(List<OperatorNode> ops) {
        List<Object> result = new ArrayList<>();
        for (var op : ops) {
            result.add(op);
            var edge = this.compiler.getOperatorEdge(op);
            if (edge != null) {
                result.add(edge);
            }
        }
        return result;
    }

    /** Escapes the format specifiers in a message that is passed on as format string. */
    private static String escape(String message) {
        return message.replace("%", "%%");
    }

    /**
     * The sets of user types of the nodes bound by a level or an embargo,
     * on top of those of the scopes further out.
     */
    private static class Scope {
        Scope(@Nullable Scope outer) {
            this.outer = outer;
        }

        /** The scope further out, if any. */
        private final @Nullable Scope outer;

        /** Binds a node in this scope, with its initial set. */
        void bind(VariableNode node) {
            TypeSet set = null;
            if (node.hasConstant()) {
                set = UserSignature.getTypeSet(node.getConstant());
            }
            if (set == null) {
                set = TypeSet.all();
            }
            this.sets.put(node, set);
            this.initial.put(node, set);
            if (node.hasConstant()) {
                getUseList(node).add("the constant has type " + set.getName());
            }
        }

        /** Tests if a node is bound in this scope. */
        boolean isBound(VariableNode node) {
            return this.sets.containsKey(node);
        }

        /** Tests if the set of a node bound in this scope differs from its initial one. */
        boolean isNarrowed(VariableNode node) {
            var set = this.sets.get(node);
            return set != null && !set.equals(this.initial.get(node));
        }

        /** Returns the current set of a node, bound in this scope or further out;
         * all user types for a node whose uses were found to leave none, or one
         * that is not bound anywhere.
         */
        TypeSet get(VariableNode node) {
            if (this.dead.contains(node)) {
                return TypeSet.all();
            }
            var result = this.sets.get(node);
            if (result != null) {
                return result;
            }
            var outer = this.outer;
            return outer == null
                ? TypeSet.all()
                : outer.get(node);
        }

        /** Changes the set of a node bound in this scope. */
        void set(VariableNode node, TypeSet set) {
            assert isBound(node);
            this.sets.put(node, set);
        }

        /** Marks a node bound in this scope as one whose uses leave no user type,
         * after which it is no longer narrowed nor checked.
         */
        void kill(VariableNode node) {
            this.dead.add(node);
        }

        /** Tests if a node was killed in this scope. */
        boolean isDead(VariableNode node) {
            return this.dead.contains(node);
        }

        /** Records a use of a node bound in this scope by an operation. */
        void addUse(VariableNode node, OperatorNode op, String use) {
            getUseList(node).add(use);
            var users = this.users.computeIfAbsent(node, n -> new ArrayList<>());
            assert users != null;
            if (!users.contains(op)) {
                users.add(op);
            }
        }

        /** Returns the descriptions of the uses of a node bound in this scope. */
        List<String> getUses(VariableNode node) {
            return getUseList(node);
        }

        /** Returns the operations that use a node bound in this scope. */
        List<OperatorNode> getUsers(VariableNode node) {
            var result = this.users.get(node);
            return result == null
                ? List.of()
                : result;
        }

        private List<String> getUseList(VariableNode node) {
            var result = this.uses.computeIfAbsent(node, n -> new ArrayList<>());
            assert result != null;
            return result;
        }

        /** The current sets of the nodes bound in this scope; only looked up. */
        private final Map<VariableNode,TypeSet> sets = new HashMap<>();
        /** The initial sets of the nodes bound in this scope; only looked up. */
        private final Map<VariableNode,@Nullable TypeSet> initial = new HashMap<>();
        /** The nodes whose uses leave no user type. */
        private final Set<VariableNode> dead = new HashSet<>();
        /** The descriptions of the uses of the nodes bound in this scope; only looked up. */
        private final Map<VariableNode,List<String>> uses = new HashMap<>();
        /** The operations that use the nodes bound in this scope; only looked up. */
        private final Map<VariableNode,List<OperatorNode>> users = new HashMap<>();
    }
}
