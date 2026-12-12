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

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSeqSignature;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.UserSignature.TypeSet;
import nl.utwente.groove.grammar.aspect.AspectNode;
import nl.utwente.groove.grammar.aspect.NormalAspectGraph;
import nl.utwente.groove.grammar.model.RuleModel.Index;
import nl.utwente.groove.grammar.rule.OperatorNode;
import nl.utwente.groove.grammar.rule.RuleEdge;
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
 * <p>
 * A node can have a declared user type ({@code user=Name:}). On a node without
 * expression the declaration is what the value is taken to be: the set of the node
 * starts out as the declared type. In return, what enters the node has to be
 * <i>known</i> to be of that type: an operation that yields the node, on the level
 * that binds it, and the expression of a declared expression node. What is known of
 * a value (see {@link #getKnown}) follows from declarations, constants and the outcomes
 * of operations only, and not from the uses of the value, as the inferred sets do:
 * those hold on the assumption that no operation yields the error value, which would
 * make a declared type an assumption as well.
 * <p>
 * A node of sort {@code userseq} is treated likewise, through the set of user types
 * that the elements of its value can have (gh #942): the types of the elements of its
 * constant, or its declared element type ({@code userseq=Name:}). A sequence may have
 * no elements, so its set may be empty, and two sets only clash if neither is empty
 * and they have no type in common (see {@link TypeSet#fits}). The built-in operators
 * on these sequences pass the types on (see {@link #applySeqOp} for the inferred sets
 * and {@link UserSignature#getSeqOpSet} for what is known).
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
     * Checks the user operations and the declared user types of the typed patterns
     * of a rule. If no user types are loaded, there is nothing to check but that
     * no user type is declared.
     * @param patternMap the typed patterns, per level
     * @throws FormatException with all errors found, if there are any
     */
    void check(SortedMap<Index,LevelPattern> patternMap) throws FormatException {
        var errors = new FormatErrorSet();
        resolveDeclarations(errors);
        if (TypeSet.all().isEmpty()) {
            errors.throwException();
            return;
        }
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
        checkAssertions(errors);
        Set<RuleEdge> checked = new HashSet<>();
        for (var pattern : patternMap.values()) {
            checkWrites(pattern, checked, errors);
        }
        errors.throwException();
    }

    /**
     * Collects the declared user types of the nodes of the rule: those of the nodes
     * without expression as the sets that the nodes start out with, the others as
     * assertions about the nodes that hold the value of the expression.
     * A declared type that is not the name of a loaded user type or user interface is an error.
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void resolveDeclarations(FormatErrorSet errors) {
        var source = this.compiler.getNormalSource();
        var modelMap = this.compiler.getModelMap();
        // the nodes in the order of their numbers, for deterministic messages
        var nodes = new ArrayList<>(source.nodeSet());
        nodes.sort(Comparator.comparingInt(AspectNode::getNumber));
        for (var node : nodes) {
            var userType = node.getUserType();
            if (userType == null) {
                continue;
            }
            var set = resolve(userType, node, errors);
            if (set != null && modelMap.getNode(node) instanceof VariableNode var) {
                if (node.hasExpression()) {
                    // a constant, in a graph that needed no normalisation
                    this.assertions.add(new Assertion(var, set, node));
                } else {
                    this.declared.put(var, set);
                }
            }
        }
        if (source instanceof NormalAspectGraph normal) {
            for (var assertion : normal.getUserTypeAssertions()) {
                var set = resolve(assertion.userType(), assertion.holder(), errors);
                if (set != null
                    && modelMap.getNode(assertion.node()) instanceof VariableNode var) {
                    this.assertions.add(new Assertion(var, set, assertion.holder()));
                }
            }
        }
    }

    /** Returns the set of user types that a declared user type stands for,
     * or reports the declared type as unknown.
     * @param context the element on which the type is declared
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private @Nullable TypeSet resolve(String userType, Object context, FormatErrorSet errors) {
        var result = UserSignature.getDeclaredSet(userType);
        if (result == null) {
            errors.add("Unknown user type '%s'", userType, context);
        }
        return result;
    }

    /** The declared user types of the variable nodes without expression; only looked up. */
    private final Map<VariableNode,@Nullable TypeSet> declared = new HashMap<>();

    /**
     * The declared user type of an expression node, as an assertion about the node
     * that holds the value of the expression.
     * @param node the node that holds the value
     * @param declared the user types that the declared type stands for
     * @param context the element on which the type is declared
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private record Assertion(@NonNull VariableNode node, @NonNull TypeSet declared,
        @NonNull Object context) {
        // no further members
    }

    /** The declared user types of the expression nodes. */
    private final List<Assertion> assertions = new ArrayList<>();

    /** Checks that the value of every declared expression node is known to be of
     * the declared type (see {@link #getKnown}).
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void checkAssertions(FormatErrorSet errors) {
        for (var assertion : this.assertions) {
            var declared = assertion.declared();
            var known = getKnown(assertion.node());
            if (known == null || declared.includes(known)) {
                continue;
            }
            boolean seq = assertion.node().getSort() == Sort.USERSEQ;
            var message = known.meets(declared)
                ? String
                    .format(seq
                        ? "The elements are not known to be of type %s, as declared: they can be %s"
                        : "The value is not known to be of type %s, as declared: it can be %s",
                            declared.getName(), known.getName())
                : String
                    .format(seq
                        ? "The elements have type %s, but are declared as %s"
                        : "The value has type %s, but is declared as %s", known.getName(),
                            declared.getName());
            errors.add(escape(message), assertion.node(), assertion.context());
        }
    }

    /**
     * Checks that the operations of a scope that yield a node with a declared user type
     * that is bound in the scope are known to yield a value of that type (see {@link #getYield}).
     * An operation further in only tests the value of the node, and is not checked.
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void checkYields(Scope scope, List<OperatorNode> ops, FormatErrorSet errors) {
        for (var op : ops) {
            var target = op.getTarget();
            var declared = this.declared.get(target);
            if (declared == null || !scope.isBound(target)) {
                continue;
            }
            var yield = getYield(op);
            if (yield == null || declared.includes(yield)) {
                continue;
            }
            var name = describe(op);
            boolean seq = target.getSort() == Sort.USERSEQ;
            var message = yield.meets(declared)
                ? String
                    .format(seq
                        ? "%s yields a sequence whose elements are not known to be of type %s, as declared for its target: they can be %s"
                        : "%s yields a value that is not known to be of type %s, as declared for its target: it can be %s",
                            name, declared.getName(), yield.getName())
                : String
                    .format(seq
                        ? "%s yields a sequence with elements of type %s, but its target is declared as %s"
                        : "%s yields a value of type %s, but its target is declared as %s",
                            name, yield.getName(), declared.getName());
            errors.add(escape(message), getContext(List.of(op)), target);
        }
    }

    /** Returns the description of the operator of an operation, for messages. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static String describe(OperatorNode op) {
        var operator = op.getOperator();
        return (UserSignature.isUserOperator(operator)
            ? "User operation '"
            : "Operator '") + operator.getName() + "'";
    }

    /** Tests if the last argument of an operation is the variable argument tail
     * of its operator as a whole (see {@link UserSignature#isWholeUserTail}).
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static boolean isWholeTail(OperatorNode op) {
        return UserSignature
            .isWholeUserTail(op.getOperator(),
                             op.getArguments().stream().map(VariableNode::getSort).toList());
    }

    /**
     * Returns the user types that the value of a node is known to have: the type of
     * its constant; or else what its declared type, the declared types of the attributes
     * it is read from and, for a node without declared type, what the operations that
     * yield it on the level that binds it are known to yield (see {@link #getYield})
     * have in common, as the value is each of these; all user types for a node
     * that has none of them.
     * For a node that holds a sequence of user values, these are the user types
     * that the elements are known to have.
     * @return the user types, or {@code null} if they depend on an operation that is in error
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private @Nullable TypeSet getKnown(VariableNode node) {
        if (node.hasConstant()) {
            var set = UserSignature.getTypeSet(node.getConstant());
            return set == null
                ? TypeSet.all()
                : set;
        }
        var declared = this.declared.get(node);
        var result = declared == null
            ? TypeSet.all()
            : declared;
        for (var read : getReads(node)) {
            var attribute = read.declared();
            if (attribute != null) {
                result = result.meet(attribute);
            }
        }
        var ops = this.sources.get(node);
        if (declared != null || ops == null || !this.visiting.add(node)) {
            // the operations that yield a declared node are checked by themselves;
            // nothing more is known of a value that depends on itself
            return result;
        }
        try {
            for (var op : ops) {
                var yield = getYield(op);
                if (yield == null) {
                    return null;
                }
                result = result.meet(yield);
            }
            return result;
        } finally {
            this.visiting.remove(node);
        }
    }

    /**
     * Returns the user types that an operation is known to yield: those that the
     * profiles of its operator yield which are feasible for what is known of its arguments
     * (see {@link #getKnown}). The target of the operation plays no role.
     * A built-in operator on sequences of user values yields what is known
     * of the arguments that its outcome stems from (see {@link UserSignature#getSeqOpSet}).
     * @return the user types, or {@code null} if the operation is in error or
     * depends on one that is
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private @Nullable TypeSet getYield(OperatorNode op) {
        if (this.failed.contains(op)) {
            return null;
        }
        List<@Nullable TypeSet> args = new ArrayList<>();
        for (var arg : op.getArguments()) {
            TypeSet known = null;
            if (UserSignature.isUserSort(arg.getSort())) {
                known = getKnown(arg);
                if (known == null) {
                    return null;
                }
            }
            args.add(known);
        }
        var seqOp = UserSignature.getSeqOp(op.getOperator());
        if (seqOp != null) {
            return UserSignature.getSeqOpSet(seqOp, args);
        }
        var check = UserSignature.checkTypes(op.getOperator(), args, isWholeTail(op), null);
        if (!check.isOk()) {
            return null;
        }
        var result = check.getResult(op.getOperator());
        return result == null
            ? TypeSet.all()
            : result;
    }

    /** The operations that yield a node, on the level that binds it; only looked up. */
    private final Map<VariableNode,List<OperatorNode>> sources = new HashMap<>();
    /** The nodes of which the known user types are being determined. */
    private final Set<VariableNode> visiting = new HashSet<>();
    /** The operations that were found to be in error, and are not checked again. */
    private final Set<OperatorNode> failed = new HashSet<>();

    /**
     * Binds the user-sorted variable nodes of a graph that are not bound further out
     * in a given scope, and narrows their sets by the user operations of the graph
     * and its built-in operations on sequences of user values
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
        addReads(graph, outerNodes);
        var ops = new ArrayList<OperatorNode>();
        for (var node : nodes) {
            if (outerNodes.contains(node)) {
                continue;
            }
            if (node instanceof VariableNode var && UserSignature.isUserSort(var.getSort())) {
                bind(scope, var, errors);
            } else if (node instanceof OperatorNode op && !op.isSetOperator()
                && (UserSignature.isUserOperator(op.getOperator())
                    || UserSignature.getSeqOp(op.getOperator()) != null)) {
                ops.add(op);
            }
        }
        for (var op : ops) {
            addUses(scope, op);
            if (scope.isBound(op.getTarget())) {
                var sources
                    = this.sources.computeIfAbsent(op.getTarget(), n -> new ArrayList<>());
                assert sources != null;
                sources.add(op);
            }
        }
        boolean changed;
        do {
            changed = false;
            for (var op : ops) {
                if (!this.failed.contains(op)) {
                    changed |= UserSignature.getSeqOp(op.getOperator()) == null
                        ? apply(scope, op, errors)
                        : applySeqOp(scope, op, errors);
                }
            }
        } while (changed);
        checkYields(scope, ops, errors);
    }

    /**
     * Records the attribute edges of a graph that end in a user-sorted variable node
     * which the graph binds: in a match, the node has the value of the attribute.
     * @param graph the left hand side of a level, or an embargo
     * @param outerNodes the nodes of the scopes further out
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void addReads(RuleGraph graph, Set<RuleNode> outerNodes) {
        // the edges in the order of their labels and numbers, for deterministic messages
        var edges = new ArrayList<>(graph.edgeSet());
        edges
            .sort(Comparator
                .comparing((RuleEdge e) -> e.label().text())
                .thenComparingInt(RuleEdge::getNumber));
        for (var edge : edges) {
            if (!(edge.target() instanceof VariableNode var)
                || !UserSignature.isUserSort(var.getSort()) || outerNodes.contains(var)
                || edge.source() instanceof OperatorNode) {
                continue;
            }
            // an edge without type, or with one that is not loaded, counts as undeclared
            var type = edge.getType();
            var userType = type == null
                ? null
                : type.getUserType();
            var declared = userType == null
                ? null
                : UserSignature.getDeclaredSet(userType);
            var reads = this.reads.computeIfAbsent(var, n -> new ArrayList<>());
            assert reads != null;
            reads.add(new Read(edge, declared));
        }
    }

    /**
     * Binds a user-sorted variable node in a scope. Its set starts out as the type
     * of its constant, or else as its declared type and the declared types of the
     * attributes it is read from, taken together.
     * A node with a declared type takes the value of an attribute only if the
     * attribute is declared to hold nothing but that type.
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void bind(Scope scope, VariableNode node, FormatErrorSet errors) {
        var declared = this.declared.get(node);
        TypeSet initial = declared;
        List<String> origins = new ArrayList<>();
        if (declared != null) {
            origins.add("it is declared as " + declared.getName());
        }
        boolean reported = false;
        List<Object> context = new ArrayList<>();
        context.add(node);
        for (var read : getReads(node)) {
            context.add(read.edge());
            var attribute = read.declared();
            var name = read.edge().label().text();
            if (attribute != null) {
                initial = initial == null
                    ? attribute
                    : initial.meet(attribute);
                origins.add("the value of '" + name + "' is declared as " + attribute.getName());
            }
            if (declared == null || node.hasConstant()) {
                continue;
            }
            reported |= attribute == null || !declared.includes(attribute);
            if (attribute == null) {
                errors
                    .add(escape(String
                        .format("The value of '%s' has no declared user type, but is read into a node declared as %s",
                                name, declared.getName())),
                         node, read.edge());
            } else if (!declared.includes(attribute)) {
                errors
                    .add(escape(String
                        .format("The value of '%s' is declared as %s, but is read into a node declared as %s",
                                name, attribute.getName(), declared.getName())),
                         node, read.edge());
            }
        }
        if (initial != null && initial.isEmpty() && !node.hasConstant()
            && node.getSort() == Sort.USER) {
            // the level cannot match; the node is left undetermined, so that
            // the operations on it do not fail as well.
            // A sequence can still be the one without elements
            if (!reported) {
                errors
                    .add(escape("No user type fits all uses of this value: "
                        + String.join(", ", origins)), context);
            }
            initial = null;
        }
        scope.bind(node, initial, origins);
    }

    /** Returns the attribute edges from which a node is read, in the graph that binds it. */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private List<Read> getReads(VariableNode node) {
        var result = this.reads.get(node);
        return result == null
            ? List.of()
            : result;
    }

    /**
     * An attribute edge from which a node is read.
     * @param edge the attribute edge
     * @param declared the user types that the declared type of the attribute stands for;
     * {@code null} if the attribute has no declared user type
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private record Read(@NonNull RuleEdge edge, @Nullable TypeSet declared) {
        // no further members
    }

    /** The attribute edges from which a node is read, in the graph that binds it;
     * only looked up. */
    private final Map<VariableNode,List<Read>> reads = new HashMap<>();

    /**
     * Checks that the values which the creator edges of a level assign to attributes
     * with a declared user type are known to be of that type (see {@link #getKnown}).
     * This is what makes a rule preserve the declared type of an attribute.
     * @param checked the creator edges checked so far, to which those of the level are added
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void checkWrites(LevelPattern pattern, Set<RuleEdge> checked, FormatErrorSet errors) {
        // the edges in the order of their numbers, for deterministic messages
        var edges = new ArrayList<>(pattern.rhs.edgeSet());
        edges.sort(Comparator.comparingInt(RuleEdge::getNumber));
        for (var edge : edges) {
            if (pattern.lhs.containsEdge(edge) || !(edge.target() instanceof VariableNode var)
                || !UserSignature.isUserSort(var.getSort()) || !checked.add(edge)) {
                continue;
            }
            var type = edge.getType();
            var userType = type == null
                ? null
                : type.getUserType();
            var declared = userType == null
                ? null
                : UserSignature.getDeclaredSet(userType);
            var known = getKnown(var);
            if (declared == null || known == null || declared.includes(known)) {
                continue;
            }
            var name = edge.label().text();
            boolean seq = var.getSort() == Sort.USERSEQ;
            var message = known.meets(declared)
                ? String
                    .format(seq
                        ? "The elements of the value assigned to '%s' are not known to be of type %s, as declared: they can be %s"
                        : "The value assigned to '%s' is not known to be of type %s, as declared: it can be %s",
                            name, declared.getName(), known.getName())
                : String
                    .format(seq
                        ? "Sequence with elements of type %s assigned to '%s', which is declared as %s"
                        : "Value of type %s assigned to '%s', which is declared as %s",
                            known.getName(), name, declared.getName());
            errors.add(escape(message), edge, var);
        }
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
            var seqOp = UserSignature.getSeqOp(operator);
            if (seqOp != null) {
                addSeqOpUse(scope, op, seqOp, i);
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
     * The operation is added to the failed ones if it is found to be in error.
     * @return {@code true} if a set has changed
     */
    private boolean apply(Scope scope, OperatorNode op, FormatErrorSet errors) {
        var operator = op.getOperator();
        var argNodes = op.getArguments();
        int argCount = argNodes.size();
        List<@Nullable TypeSet> args = new ArrayList<>();
        for (var arg : argNodes) {
            args.add(UserSignature.isUserSort(arg.getSort())
                ? scope.get(arg)
                : null);
        }
        var target = op.getTarget();
        var targetSet = UserSignature.isUserSort(target.getSort())
            ? scope.get(target)
            : null;
        var check = UserSignature.checkTypes(operator, args, isWholeTail(op), targetSet);
        var message = check.message();
        if (message != null) {
            this.failed.add(op);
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
            if (!UserSignature.isUserSort(node.getSort())) {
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
            if (i < argCount && isConstantSeq(node)) {
                // every element of a constant sequence is certain to be passed
                var elems = scope.get(node);
                if (!join.includes(elems)) {
                    this.failed.add(op);
                    errors
                        .add(escape(String
                            .format("Parameter %s of user operation '%s' should have elements of type %s rather than %s",
                                    i, operator.getName(), join.describe(), elems.getName())),
                             getContext(List.of(op)), node);
                    return true;
                }
            }
            result |= narrow(scope, node, join);
        }
        return result;
    }

    /** Tests if a node holds a constant sequence of user values. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static boolean isConstantSeq(VariableNode node) {
        return node.getSort() == Sort.USERSEQ && node.hasConstant();
    }

    /**
     * Narrows the set of a node by a given set, if the node is bound in a given scope,
     * was not killed there and does not hold a constant, whose set is what it is.
     * @return {@code true} if the set of the node has changed
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static boolean narrow(Scope scope, VariableNode node, TypeSet by) {
        if (!scope.isBound(node) || scope.isDead(node) || isConstantSeq(node)) {
            return false;
        }
        var old = scope.get(node);
        var narrowed = old.meet(by);
        if (narrowed.equals(old)) {
            return false;
        }
        scope.set(node, narrowed);
        return true;
    }

    /**
     * Checks a built-in operation on sequences of user values (see {@link UserSignature#getSeqOp})
     * against the current sets of its arguments and target, and narrows the sets of those
     * that are bound in a given scope (gh #942). The user types pass through such an operation:
     * <ul>
     * <li> the outcome has no user types but those of the arguments that it stems from
     * (see {@link UserSignature#getSeqOpSources}), so the target is narrowed by these,
     * taken together;
     * <li> an element that the operation puts into its outcome ({@code append}, {@code replace},
     * the bracket operator) has to be of a user type of the target, and is narrowed by it;
     * <li> a sequence all of whose elements go into the outcome ({@code append}, {@code concat})
     * has to fit the target, and is narrowed by it; the sequence of {@code replace} is not,
     * as the element that is replaced can be of any type;
     * <li> the element that {@code at} yields is narrowed by the sequence it is taken from,
     * and says nothing about the other elements of that sequence.
     * </ul>
     * A position that does not fit is an error: the operation would yield an error value,
     * or a value that the target cannot have. A constant sequence fits only if the target
     * can have all of its elements. The operation is added to the failed ones if it
     * is found to be in error.
     * @return {@code true} if a set has changed
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private boolean applySeqOp(Scope scope, OperatorNode op, FormatErrorSet errors) {
        var operator = op.getOperator();
        var seqOp = UserSignature.getSeqOp(operator);
        assert seqOp != null;
        var argNodes = op.getArguments();
        var target = op.getTarget();
        var targetSet = scope.get(target);
        var origins = UserSignature.getSeqOpSources(seqOp, argNodes.size());
        List<@Nullable TypeSet> args = new ArrayList<>();
        for (var arg : argNodes) {
            args.add(UserSignature.isUserSort(arg.getSort())
                ? scope.get(arg)
                : null);
        }
        for (int i : origins) {
            var arg = argNodes.get(i);
            var argSet = scope.get(arg);
            String message = null;
            if (target.getSort() == Sort.USER) {
                // at: the element is one of the sequence
                if (!argSet.meets(targetSet)) {
                    message = String
                        .format("Operator '%s' yields an element of type %s, but its target has type %s",
                                operator.getName(), argSet.getName(), targetSet.getName());
                }
            } else if (arg.getSort() == Sort.USER) {
                if (!argSet.meets(targetSet)) {
                    message = String
                        .format("Operator '%s' puts an element of type %s into a sequence with elements of type %s",
                                operator.getName(), argSet.getName(), targetSet.getName());
                }
            } else if (seqOp != UserSeqSignature.Op.REPLACE && (isConstantSeq(arg)
                ? !targetSet.includes(argSet)
                : !argSet.fits(targetSet))) {
                message = String
                    .format("Operator '%s' puts elements of type %s into a sequence with elements of type %s",
                            operator.getName(), argSet.getName(), targetSet.getName());
            }
            if (message != null) {
                this.failed.add(op);
                errors.add(escape(message), getContext(List.of(op)), arg);
                return true;
            }
        }
        boolean result = narrow(scope, target, UserSignature.getSeqOpSet(seqOp, args));
        if (target.getSort() == Sort.USERSEQ) {
            for (int i : origins) {
                var arg = argNodes.get(i);
                if (arg.getSort() == Sort.USER || seqOp != UserSeqSignature.Op.REPLACE) {
                    result |= narrow(scope, arg, targetSet);
                }
            }
        }
        return result;
    }

    /**
     * Records the use of a node bound in a given scope by a built-in operation
     * on sequences of user values, if its user types pass through the operation.
     * @param index the position of the node among the arguments, or the number
     * of arguments for the target
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void addSeqOpUse(Scope scope, OperatorNode op, UserSeqSignature.Op seqOp, int index) {
        var name = op.getOperator().getName();
        var args = op.getArguments();
        var target = op.getTarget();
        boolean yieldsElem = target.getSort() == Sort.USER;
        if (index == args.size()) {
            var set = TypeSet.none();
            for (int i : UserSignature.getSeqOpSources(seqOp, args.size())) {
                set = set.join(scope.get(args.get(i)));
            }
            scope.addUse(target, op, String.format(yieldsElem
                ? "'%s' yields an element of type %s"
                : "'%s' yields a sequence with elements of type %s", name, set.getName()));
        } else if (UserSignature.getSeqOpSources(seqOp, args.size()).contains(index)
            && !yieldsElem) {
            scope
                .addUse(args.get(index), op,
                        String
                            .format("'%s' puts it into a sequence with elements of type %s", name,
                                    scope.get(target).getName()));
        }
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

        /** Binds a node in this scope, with its initial set.
         * @param declared the user types that the node is declared to have, by itself
         * or through the attributes it is read from; {@code null} if nothing is declared
         * @param origins the descriptions of where {@code declared} stems from
         */
        void bind(VariableNode node, @Nullable TypeSet declared, List<String> origins) {
            TypeSet set = node.hasConstant()
                ? UserSignature.getTypeSet(node.getConstant())
                : declared;
            if (set == null) {
                set = TypeSet.all();
            }
            this.sets.put(node, set);
            this.initial.put(node, set);
            if (node.hasConstant()) {
                getUseList(node).add((node.getSort() == Sort.USERSEQ
                    ? "the constant has elements of type "
                    : "the constant has type ") + set.getName());
            } else {
                getUseList(node).addAll(origins);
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
