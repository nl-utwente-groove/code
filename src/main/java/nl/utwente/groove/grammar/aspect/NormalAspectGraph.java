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
 	 * $Id: AspectGraph.java 6255 2023-10-26 16:08:19Z rensink $
 */
package nl.utwente.groove.grammar.aspect;

import static nl.utwente.groove.grammar.aspect.AspectKind.CREATOR;
import static nl.utwente.groove.grammar.aspect.AspectKind.EMBARGO;
import static nl.utwente.groove.grammar.aspect.AspectKind.ERASER;
import static nl.utwente.groove.grammar.aspect.AspectKind.NESTED;
import static nl.utwente.groove.grammar.aspect.AspectKind.READER;
import static nl.utwente.groove.graph.GraphRole.HOST;
import static nl.utwente.groove.graph.GraphRole.RULE;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.IntSignature;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.syntax.Assignment;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.FieldExpr;
import nl.utwente.groove.algebra.syntax.Variable;
import nl.utwente.groove.grammar.aspect.AspectContent.NestedValue;
import nl.utwente.groove.grammar.aspect.AspectKind.Category;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.Keywords;
import nl.utwente.groove.util.NoNonNull;
import nl.utwente.groove.util.parse.FormatErrorSet;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Normalised version of an {@link AspectGraph}.
 * In a normal aspect graph, all let-, test- or role:sort:field-edges
 * are substituted by primitive attribute syntax (prod-nodes with arg:i and sort:op-edges).
 * The errors in this normalised graph are reported on the level of the
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
public class NormalAspectGraph extends AspectGraph {
    /**
     * Creates the normalised version of a given aspect graph.
     * Normalisation occurs upon the call if {@link #setFixed()}.
     * @param origin the (non-normalised) source of this normalised aspect graph
     */
    public NormalAspectGraph(AspectGraph origin) {
        super(origin.getName(), origin.getRole(), origin.isSimple());
        var toNormalMap = this.originToNormalMap = new AspectGraphMorphism(this);
        origin.cloneTo(toNormalMap);
        this.origin = origin;
        this.normalToOriginMap = initNormalToOriginalMap();
    }

    @Override
    public boolean isNormal() {
        return true;
    }

    /** Returns the (non-normalised) origin of this normalised aspect graph. */
    public AspectGraph getOrigin() {
        return this.origin;
    }

    /** The (non-normalised) source of this normalised aspect graph. */
    private final AspectGraph origin;

    /** Returns the morphism from the source {@link AspectGraph} to this normalised {@link AspectGraph}.
     * Should only be called after the normalised graph has been fixed.
     */
    public AspectGraphMorphism originToNormalMap() {
        assert isFixed();
        return this.originToNormalMap;
    }

    /** Morphism from the source {@link AspectGraph} to the normalised {@link AspectGraph}. */
    private final AspectGraphMorphism originToNormalMap;

    /** Computes the inverse of {@link #originToNormalMap}. */
    private final Map<AspectElement,AspectElement> initNormalToOriginalMap() {
        Map<AspectElement,AspectElement> result = new HashMap<>();
        var toNormalMap = this.originToNormalMap;
        toNormalMap.nodeMap().entrySet().forEach(e -> result.put(e.getValue(), e.getKey()));
        toNormalMap.edgeMap().entrySet().forEach(e -> result.put(e.getValue(), e.getKey()));
        return result;
    }

    /** Adds an entry to the {@link #normalToOriginMap} for a new element in the
     * normalised graph, based on an original element (also of this graph).
     */
    private void addNormalToSource(AspectElement orig, AspectElement added) {
        var normalToSourceMap = this.normalToOriginMap;
        var source = normalToSourceMap.get(orig);
        assert source != null; // orig is an element of the normalised graph
        normalToSourceMap.put(added, source);
    }

    /** Replaces a given aspect edge in this normalised graph by another, in the
     * {@link #originToNormalMap} and {@link #normalToOriginMap}.
     * Does not remove or add either of the edges from or to the graph
     * @param orig the original edge
     * @param replacement the new edge
     */
    private void replaceNormalisedEdge(AspectEdge orig, AspectEdge replacement) {
        var source = this.normalToOriginMap.remove(orig);
        if (source instanceof AspectEdge edge) {
            this.originToNormalMap.putEdge(edge, replacement);
        }
    }

    /** Replaces a given aspect node in this normalised graph by another, in the
     * {@link #originToNormalMap} and {@link #normalToOriginMap}.
     * Does not remove or add either of the nodes from or to the graph
     * @param orig the original node
     * @param replacement the new node
     */
    private void replaceNormalisedNode(AspectNode orig, AspectNode replacement) {
        var source = (AspectNode) this.normalToOriginMap.remove(orig);
        this.originToNormalMap.putNode(source, replacement);
    }

    /** Returns the morphism from this normalised graph to the source {@link AspectGraph}.
     * Should only be called after the normalised graph has been fixed.
     */
    public Map<AspectElement,AspectElement> normalToOriginalMap() {
        assert isFixed();
        return this.normalToOriginMap;
    }

    /** Inverse of the {@link #originToNormalMap} before actual normalisation. */
    private final Map<AspectElement,AspectElement> normalToOriginMap;

    /**
     * The declared user type of an expression node of the origin, as an assertion
     * about the node of this graph that holds the value of the expression (gh #944).
     * That node cannot carry the declaration itself: it may be a node that the origin
     * has as well, as for an expression that is a variable or a field, and a declaration
     * on a node without expression is what its value is taken to be, not what it
     * is required to be.
     * @param node the node of this graph that holds the value of the expression
     * @param userType the declared user type of the expression node
     * @param holder the expression node, in the origin
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public record UserTypeAssertion(@NonNull AspectNode node, @NonNull String userType,
        @NonNull AspectElement holder) {
        // no further members
    }

    /** Returns the declared user types of the expression nodes of the origin.
     * Should only be called after the normalised graph has been fixed.
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public List<UserTypeAssertion> getUserTypeAssertions() {
        assert isFixed();
        return this.userTypeAssertions;
    }

    /** The declared user types of the expression nodes of the origin. */
    private final List<UserTypeAssertion> userTypeAssertions = new ArrayList<>();

    private AspectNode addNormalisedNode(AspectElement orig) {
        AspectNode result = addNode();
        addNormalToSource(orig, result);
        return result;
    }

    /** Adds a normalised edge, based on a given original aspect element. */
    private AspectEdge addNormalisedEdge(AspectElement orig, AspectNode source, AspectLabel label,
                                         AspectNode target) {
        var result = addEdge(source, label, target);
        addNormalToSource(orig, result);
        return result;
    }

    /** Adds a normalised edge, based on a given original aspect element. */
    private AspectEdge addNormalisedEdge(AspectElement orig, AspectNode source, String text,
                                         AspectNode target) {
        return addNormalisedEdge(orig, source, getFactory().createLabel(text), target);
    }

    @Override
    public boolean setFixed() {
        boolean result = !isFixed();
        if (result) {
            setStatus(Status.NORMALISING);
            doNormalise();
            super.setFixed();
        }
        return result;
    }

    /**
     * Normalises this (non-fixed) aspect graph.
     */
    private void doNormalise() {
        assert !isFixed();
        // identify and remove let- and test-edges
        Set<AspectEdge> letEdges = new LinkedHashSet<>();
        Set<AspectEdge> testEdges = new LinkedHashSet<>();
        Set<AspectEdge> fieldEdges = new LinkedHashSet<>();
        Set<AspectNode> exprNodes = new LinkedHashSet<>();
        for (AspectEdge edge : edgeSet()) {
            if (edge.isTest()) {
                testEdges.add(edge);
            } else if (edge.isAssign()) {
                letEdges.add(edge);
            } else if (edge.isField()) {
                fieldEdges.add(edge);
            }
        }
        for (var node : nodeSet()) {
            if (node.hasExpression()) {
                exprNodes.add(node);
            }
        }
        removeEdgeSet(letEdges);
        removeEdgeSet(testEdges);
        removeEdgeSet(fieldEdges);
        // parse the nodes and edges, to set the derived aspect information
        nodeSet().forEach(AspectNode::setParsed);
        edgeSet().forEach(AspectEdge::setParsed);
        var errors = new FormatErrorSet();
        // add expressions for the expression nodes
        Map<AspectNode,AspectNode> exprNodeMap = new HashMap<>();
        for (var node : exprNodes) {
            AspectNode level = node.getLevelNode();
            var nodeExpr = node.getExpression();
            if (nodeExpr == null) {
                assert node.hasErrors();
                errors.addAll(node.getErrors());
            } else {
                try {
                    assert nodeExpr != null;
                    checkEnumerators(node, nodeExpr);
                    checkEnumerationEdges(node, nodeExpr);
                    AspectNode outcome = addExpression(level, node, nodeExpr);
                    exprNodeMap.put(node, outcome);
                    var userType = node.getUserType();
                    var holder = this.normalToOriginMap.get(node);
                    if (userType != null && holder != null) {
                        // the outcome may be a node that exists by itself, so it
                        // cannot take over the declaration
                        this.userTypeAssertions
                            .add(new UserTypeAssertion(outcome, userType, holder));
                    }
                } catch (FormatException exc) {
                    errors.addAll(exc.getErrors());
                }
            }
        }
        // add assignments for the let-edges
        for (AspectEdge edge : letEdges) {
            if (edge.hasErrors()) {
                continue;
            }
            try {
                AspectNode source = edge.source();
                assert !source.has(Category.NESTING);
                AspectNode level = resolveLevel(edge, source.getLevelNode());
                AspectEdge normalisedEdge
                    = addAssignment(level, edge, edge.getAssign(), edge.getKind(Category.ROLE));
                replaceNormalisedEdge(edge, normalisedEdge);
            } catch (FormatException e) {
                errors.addAll(e.getErrors());
            }
        }
        // add conditions for the test-edges
        for (AspectEdge edge : testEdges) {
            if (edge.hasErrors()) {
                continue;
            }
            try {
                AspectNode source = edge.source();
                boolean sourceIsNesting = source.has(Category.NESTING);
                Expression predicate = edge.getTest();
                assert predicate != null;
                AspectNode level = resolveLevel(edge, sourceIsNesting
                    ? source.getParentNode()
                    : source.getLevelNode());
                if (predicate.isEnumeration() && edge.getFieldTest() == null) {
                    // the test would hold if it holds for some element, which
                    // its text does not convey. A node for the element does;
                    // so does the equality with a field, which tests that the
                    // field value is an element and is displayed like that
                    throw new FormatException(
                        "Enumerator not allowed in test '%s', other than as the value of a field (test a node that has the enumeration as its value)",
                        predicate.toParseString(), edge);
                }
                AspectNode outcome = addExpression(level, edge, predicate);
                // the outcome should be true, also for a negated test: the nodes
                // added for the predicate are then embargoes (see addNestedNode),
                // which already expresses that the test should not hold
                outcome.set(Aspect.newAspect(Constant.instance(true), getRole()));
            } catch (FormatException e) {
                errors.addAll(e.getErrors());
            }
        }
        // add appropriate structure for the field-edges
        for (var edge : fieldEdges) {
            if (edge.hasErrors()) {
                continue;
            }
            AspectNode source = edge.source();
            AspectNode level = source.getLevelNode();
            var label = edge.getField();
            assert label != null;
            var target = addNestedNode(level, edge);
            var sortKind = edge.getKind(Category.SORT);
            assert sortKind != null;
            target.set(sortKind.getAspect());
            AspectEdge normalisedEdge = addNormalisedEdge(edge, source, label, target);
            var role = edge.get(Category.ROLE);
            assert role != null;
            normalisedEdge.set(role);
            normalisedEdge.setParsed();
            replaceNormalisedEdge(edge, normalisedEdge);
        }
        // delete old expression nodes and reroute edges to their images
        resetNodeIdMap();
        for (var entry : exprNodeMap.entrySet()) {
            var node = entry.getKey();
            var image = entry.getValue();
            node
                .getAspects()
                .values()
                .stream()
                .filter(a -> !a.has(Category.SORT))
                .forEach(image::set);
            var inEdges = new LinkedList<>(inEdgeSet(node));
            // remove the incoming edges from the graph as well as from their source nodes
            inEdges
                .stream()
                .filter(e -> e.has(NESTED))
                .forEach(e -> e.source().resetNestingEdge(e));
            removeEdgeSet(inEdges);
            for (var inEdge : inEdges) {
                var inEdgeImage = addNormalisedEdge(inEdge, inEdge.source(), inEdge.label(), image);
                inEdgeImage.setParsed();
                replaceNormalisedEdge(inEdge, inEdgeImage);
            }
            var outEdges = new LinkedList<>(outEdgeSet(node));
            removeEdgeSet(outEdges);
            for (var outEdge : outEdges) {
                // don't copy over any nesting edges
                if (outEdge.has(Category.NESTING)) {
                    continue;
                }
                var outEdgeImage
                    = addNormalisedEdge(outEdge, image, outEdge.label(), outEdge.target());
                outEdgeImage.setParsed();
                replaceNormalisedEdge(outEdge, outEdgeImage);
            }
            replaceNormalisedNode(node, image);
            removeNode(node);
        }
        // only now, so that operator edges drawn by hand have their final ends
        expandElems();
        addErrors(errors);
        getErrors().apply(this.normalToOriginMap);
    }

    /**
     * Adds the structure corresponding to an assignment.
     * @param level the nesting level node on which the expression should be computed
     * @param holder original element on which the assignment occurs
     * @param assign the parsed assignment
     * @param roleKind flag indicating if the attribute is new (so no eraser need be added for the old value)
     */
    private AspectEdge addAssignment(@Nullable AspectNode level, AspectElement holder,
                                     Assignment assign,
                                     @Nullable AspectKind roleKind) throws FormatException {
        checkEnumerators(holder, assign.getRhs());
        // add the expression structure
        AspectNode target = addExpression(level, holder, assign.getRhs());
        target.setParsed();
        // add a creator edge (for a rule) or normal edge to the assignment target
        var newRoleKind = roleKind == READER
            ? CREATOR
            : roleKind;
        // propagate a parallel-edge multiplicity of the original let-edge
        // onto the normalised field edge, where the host model expansion
        // picks it up
        String multPrefix = holder instanceof AspectEdge holderEdge && holderEdge.getMult() != null
            ? new AspectContent.MultiplicityContent(holderEdge.getMult())
                .toParsableString(AspectKind.MULT)
            : "";
        // propagate an explicit quantifier level name of the original let-edge
        // onto the normalised field edges, where the rule model picks it up
        String levelInfix = holder instanceof AspectEdge holderEdge && holderEdge.hasLevelName()
            ? "" + AspectParser.ASSIGN + holderEdge.getLevelName()
            : "";
        String assignLabelText = multPrefix + (newRoleKind == null
            ? ""
            : newRoleKind.getName() + levelInfix + AspectParser.SEPARATOR) + assign.getLhs();
        var source = holder instanceof AspectNode holderNode
            ? holderNode
            : ((AspectEdge) holder).source();
        AspectLabel assignLabel = parser.parse(assignLabelText, getRole());
        AspectEdge result = addNormalisedEdge(holder, source, assignLabel, target);
        // add an eraser edge if the assignment is a reader
        if (roleKind == READER) {
            Sort sort = target.getSort();
            assert sort != null;
            // add an eraser edge for the old value
            AspectNode oldTarget;
            var oldEdge = findEdge(source, assign.getLhs(), sort);
            if (oldEdge == null) {
                oldTarget = addNestedNode(level, holder);
                // use the type of the new target for the old target node
                oldTarget.set(Aspect.getAspect(sort));
            } else {
                oldTarget = oldEdge.target();
                removeEdge(oldEdge);
            }
            assignLabel = parser
                .parse(ERASER.getName() + levelInfix + AspectParser.SEPARATOR + assign.getLhs(),
                       getRole());
            addNormalisedEdge(holder, source, assignLabel, oldTarget).setParsed();
        }
        result.setParsed();
        return result;
    }

    /**
     * Tests that an expression on an element of this graph calls at most one
     * enumerator. Every enumerator call is enumerated on its own: several of
     * them in one expression would range over all combinations of their values,
     * and two textually equal calls would not stand for the same value.
     * @param holder the original element on which the expression occurs
     * @param expr the parsed expression, taken as a whole
     * @throws FormatException if the expression calls more than one enumerator
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void checkEnumerators(AspectElement holder, Expression expr) throws FormatException {
        if (expr.getEnumeratorCount() > 1) {
            throw new FormatException("Expression '%s' has more than one enumerator",
                expr.toParseString(), holder);
        }
    }

    /**
     * Tests that no embargo edge points to a node whose value is an
     * enumeration, unless the node is itself an embargo. An edge to an
     * enumeration node tests that the value is an element. As an embargo
     * between nodes that are both read, it would hold if some element is not
     * the value, which is not the negation of that test; the negation is that
     * the enumeration node is an embargo.
     * @param node a node of this graph that has an expression
     * @param expr the expression of the node
     * @throws FormatException if the expression is an enumeration, and an
     * embargo edge points to the node though it is not an embargo
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void checkEnumerationEdges(AspectNode node, Expression expr) throws FormatException {
        if (!expr.isEnumeration() || node.has(EMBARGO)) {
            return;
        }
        for (var edge : inEdgeSet(node)) {
            if (edge.has(EMBARGO)) {
                throw new FormatException(
                    "Embargo edge to enumeration '%s' not allowed (make the node an embargo)",
                    expr.toParseString(), edge);
            }
        }
    }

    /**
     * Adds the structure corresponding to an expression, and returns the node in
     * which the expression result is collected.
     * The result node is parsed.
     * @param level the nesting level node on which the expression should be computed
     * @param holder the original element on which the expression occurs
     * @param expr the parsed expression
     * @return the node holding the value of the expression
     */
    private AspectNode addExpression(@Nullable AspectNode level, AspectElement holder,
                                     Expression expr) throws FormatException {
        if (getRole() == HOST) {
            return addHostExpression(holder, expr);
        }
        return switch (expr.getKind()) {
        case CONST -> addConstant(holder, (Constant) expr);
        case FIELD -> addField(level, holder, (FieldExpr) expr);
        case CALL -> addCall(level, holder, (CallExpr) expr);
        case VAR -> addVar(holder, (Variable) expr);
        };
    }

    /**
     * Adds a constant node to this graph, based on a constant expression.
     * The result node is parsed.
     * @param holder the original element on which the constant was specified; used for its NAC status and nesting level
     * @param constant the constant for which we add a node
     * @return the node representing the constant
     */
    private AspectNode addConstant(AspectElement holder, Constant constant) {
        AspectNode result = addNormalisedNode(holder);
        result.set(Aspect.newAspect(constant, getRole()));
        result.setParsed();
        return result;
    }

    /**
     * Creates or retrieves the target of a field expression.
     * @param level the nesting level node on which the expression should be computed
     * @param holder the original element on which the field expression occurs; used for its NAC status and nesting level,
     * and possibly as owner of the field if it specifies self
     * @param expr the field expression
     * @return the target node of the identifier
     */
    private AspectNode addField(@Nullable AspectNode level, AspectElement holder,
                                FieldExpr expr) throws FormatException {
        if (getRole() != RULE) {
            throw new FormatException("Field expression '%s' only allowed in rules",
                expr.toDisplayString(), holder);
        }
        // look up the field owner
        AspectNode owner;
        String ownerName = expr.getTarget();
        if (ownerName == null || ownerName.equals(Keywords.SELF)) {
            owner = holder instanceof AspectNode source
                ? source
                : ((AspectEdge) holder).source();
            if (owner.has(Category.SORT)) {
                throw new FormatException("Self-field '%s' not allowed for value nodes",
                    expr.toDisplayString(), holder);
            }
        } else {
            owner = getNodeForId(ownerName);
            if (owner == null) {
                throw new FormatException("Unknown node identifier '%s' in field expression '%s'",
                    ownerName, expr.toDisplayString(), holder);
            }
        }
        if (owner.has(Category.ROLE, AspectKind::isCreator)) {
            throw new FormatException("Unassigned creator node field in expression '%s'",
                expr.toDisplayString(), owner, holder);
        }
        if (owner.has(Category.NESTING) && !expr.getField().equals(NestedValue.COUNT.toString())) {
            throw new FormatException("Quantifier node does not have '%s'-edge", expr.getField(),
                owner, holder);
        }
        // look up the field
        Sort exprSort = expr.getSort();
        AspectNode result = findTarget(owner, expr.getField(), exprSort);
        if (result == null) {
            var levelNode = owner.has(Category.NESTING)
                ? owner.getParentNode()
                : owner.getLevelNode();
            // the count of a quantifier always exists, hence it is read outside
            // any embargo in which it is tested
            result = owner.has(Category.NESTING)
                ? addNestedNode(levelNode, holder, false)
                : addNestedNode(levelNode, holder);
            result.set(Aspect.getAspect(exprSort));
            // add edge to newly created field
            AspectLabel idLabel = parser.parse(expr.getField(), getRole());
            addNormalisedEdge(holder, owner, idLabel, result).setParsed();
        }
        return result;
    }

    /** Looks for an outgoing edge matching a given field expression, to a sorted non-expression node.
     * @param owner the node that should have the outgoing edge
     * @param fieldName expected label of the edge
     * @param sort expected target source of the edge
     */
    private @Nullable AspectEdge findEdge(AspectNode owner, String fieldName, Sort sort) {
        boolean allEdgesOK = getRole() != RULE || owner.has(Category.NESTING);
        Optional<? extends AspectEdge> result = outEdgeSet(owner)
            .stream()
            .filter(e -> allEdgesOK || e.has(Category.ROLE, AspectKind::inLHS))
            .filter(e -> !e.hasLevelName())
            .filter(e -> e.getInnerText().equals(fieldName))
            .filter(e -> e.target().has(Category.SORT, k -> k.hasSort(sort)))
            .filter(e -> e.target().hasConstant() || !e.target().hasExpression())
            .findAny();
        return NoNonNull.orElse(result, null);
    }

    /** Looks for an outgoing edge matching a given field expression, to a sorted non-expression node.
     * @param owner the node that should have the outgoing edge
     * @param fieldName expected label of the edge
     * @param sort expected target source of the edge
     */
    private @Nullable AspectNode findTarget(AspectNode owner, String fieldName, Sort sort) {
        var result = findEdge(owner, fieldName, sort);
        return result == null
            ? null
            : result.target();
    }

    /**
     * Adds the structure for a call expression
     * @param level the nesting level node on which the expression should be computed
     * @param holder original element on which the expression occurs; used for its NAC status and nesting level
     * @param call the call expression
     * @return the node representing the value of the expression
     */
    private AspectNode addCall(@Nullable AspectNode level, AspectElement holder,
                               CallExpr call) throws FormatException {
        if (getRole() != RULE) {
            throw new FormatException("Call expression '%s' only allowed in rules and host graphs",
                call.toParseString(), holder);
        }
        var levelErrors = new FormatErrorSet();
        AspectNode argLevel;
        Operator operator = call.getOperator();
        if (operator.isVarArgs()) {
            Expression arg = call.getArgs().get(0);
            argLevel = getLevel(arg);
            var callSource = holder instanceof AspectNode origNode
                ? origNode
                : ((AspectEdge) holder).source();
            if (argLevel == null || callSource.getLevelNode() != argLevel.getParentNode()) {
                levelErrors
                    .add("Set operator argument '%s' should be one level deeper than source node '%s'",
                         arg, holder);
            }
        } else {
            argLevel = level;
        }
        var argErrors = new FormatErrorSet();
        var argResults = new ArrayList<AspectNode>();
        for (var arg : call.getArgs()) {
            try {
                argResults.add(addExpression(argLevel, holder, arg));
            } catch (FormatException exc) {
                argErrors.addAll(exc.getErrors());
            }
        }
        argErrors.throwException();
        levelErrors.throwException();
        AspectNode product = addNestedNode(argLevel, holder);
        product.set(AspectKind.PRODUCT.getAspect());
        for (int i = 0; i < argResults.size(); i++) {
            var argResult = argResults.get(i);
            AspectLabel argLabel = parser.parse(AspectKind.ARGUMENT.getPrefix() + i, getRole());
            addNormalisedEdge(holder, product, argLabel, argResult).setParsed();
        }
        // add the operator edge
        AspectNode result = addNestedNode(level, holder);
        result.set(AspectKind.toAspectKind(call.getSort()).getAspect());
        AspectLabel operatorLabel = parser.parse(operator.getFullName(), getRole());
        addNormalisedEdge(holder, product, operatorLabel, result).setParsed();
        // add the arguments
        return result;
    }

    /**
     * Adds a value node to this host graph for an expression (gh #950). The node
     * stands for the value of the expression, which is computed when the host graph
     * is compiled; so the node gets a closed term, in which every reference to
     * another value node by its identifier is replaced by the term of that node.
     * Unlike in a rule, a call is not unfolded into product nodes and operator edges:
     * there is nothing to match in a host graph, which has no such elements.
     * The result node is parsed.
     * @param holder the original element on which the expression occurs
     * @param expr the expression
     * @return the node representing the value of the expression
     * @throws FormatException if the expression is not allowed in a host graph
     * @see #toHostTerm
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private AspectNode addHostExpression(AspectElement holder,
                                         Expression expr) throws FormatException {
        var errors = new FormatErrorSet();
        var term = toHostTerm(holder, expr, errors);
        errors.throwException();
        assert term != null; // there is a term if there are no errors
        AspectNode result = addNormalisedNode(holder);
        result.set(Aspect.newAspect(term, getRole()));
        result.setParsed();
        return result;
    }

    /**
     * Turns an expression in a host graph into a term that can be evaluated by itself,
     * if it is one that a host graph allows.
     * A variable has to be the identifier of a value node of the graph, and is
     * replaced by the term of that node, which may in turn refer to other value nodes;
     * not in a circle, which is an error of the graph that keeps it from being
     * normalised (see {@link DependencyChecker}). An expression is refused if it has a field, or at any
     * depth an enumerator, which has a value per match only, a set operator, which
     * works on a quantified level, or an operator that is declared to be indeterminate,
     * as a host graph is the same graph every time it is compiled. That an operator is
     * determinate is the declaration of its author
     * (see {@link Operator#isIndeterminate()}), which is not checked.
     * @param holder the original element on which the expression occurs
     * @param expr the expression, or a part of it
     * @param errors the errors found, which this method adds to
     * @return the closed term for {@code expr}, or {@code null} if there are errors
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private @Nullable Expression toHostTerm(AspectElement holder, Expression expr,
                                            FormatErrorSet errors) {
        if (expr instanceof Constant) {
            return expr;
        } else if (expr instanceof Variable var) {
            return toHostTerm(holder, var.getName(), errors);
        } else if (expr instanceof CallExpr call) {
            var operator = call.getOperator();
            if (operator.isEnumerator()) {
                errors.add("Enumerator '%s' only allowed in rules", operator.getName(), holder);
            } else if (operator.isVarArgs()) {
                errors.add("Set operator '%s' only allowed in rules", operator.getName(), holder);
            } else if (operator.isIndeterminate()) {
                errors
                    .add("Indeterminate operator '%s' not allowed in host graphs",
                         operator.getName(), holder);
            }
            var args = new ArrayList<Expression>();
            boolean changed = false;
            for (var arg : call.getArgs()) {
                var argTerm = toHostTerm(holder, arg, errors);
                if (argTerm != null) {
                    args.add(argTerm);
                    changed |= argTerm != arg;
                }
            }
            if (!errors.isEmpty()) {
                return null;
            }
            return changed
                ? new CallExpr(call.isPrefixed(), operator, args)
                : call;
        } else {
            errors
                .add("Field expression '%s' only allowed in rules", expr.toDisplayString(),
                     holder);
            return null;
        }
    }

    /**
     * Returns the term of the value node of this host graph that has a given identifier.
     * @param holder the original element on which the identifier occurs
     * @param id the identifier, which is a variable of an expression on {@code holder}
     * @param errors the errors found, which this method adds to
     * @return the closed term of the value node, or {@code null} if there are errors
     * @see #toHostTerm(AspectElement, Expression, FormatErrorSet)
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private @Nullable Expression toHostTerm(AspectElement holder, String id,
                                            FormatErrorSet errors) {
        var node = getNodeForId(id);
        if (node == null) {
            errors.add("Unknown node identifier '%s'", id, holder);
            return null;
        }
        var value = node.getValue();
        if (value != null) {
            return value;
        }
        var nodeExpr = node.getExpression();
        if (nodeExpr == null) {
            // the node is not a value node, or its expression has errors of its own
            errors.add("Node '%s' has no value", id, holder);
            return null;
        }
        return toHostTerm(holder, nodeExpr, errors);
    }

    /**
     * Replaces every call of the enumerator {@code elems} in this graph by the indexed
     * form that defines it (gh #942): {@code elems(s)} becomes {@code at(s, i)} for a
     * fresh node {@code i} with the value {@code range(size(s))}.
     * The elements of a sequence are thereby matched once per position, so that an
     * element that occurs more than once is found as often as it occurs; the position
     * is a node of the rule that nothing else refers to.
     * This is done on the operator edges, after the expressions have been turned into
     * those, so that it covers the calls in expressions and the operator edges that
     * were drawn by hand alike.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void expandElems() {
        if (getRole() != RULE) {
            // enumerators are confined to rules
            return;
        }
        // collected first, since the expansion changes the edge set
        var elemsEdges = new ArrayList<AspectEdge>();
        for (var edge : edgeSet()) {
            var operator = edge.getOperator();
            if (operator != null && isElems(operator)) {
                elemsEdges.add(edge);
            }
        }
        elemsEdges.forEach(this::expandElems);
    }

    /**
     * Replaces one operator edge of the enumerator {@code elems} by the indexed form.
     * The edge is left as it is if its product node does not have a sequence of the
     * right sort as its only argument: that is an error of the product node, which is
     * reported in terms of what was drawn.
     * @param elemsEdge an operator edge of this graph, with an operator that satisfies
     * {@link #isElems(Operator)}
     * @see #expandElems()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void expandElems(AspectEdge elemsEdge) {
        var elems = elemsEdge.getOperator();
        assert elems != null;
        Sort seqSort = elems.getDeclaringSort();
        AspectNode product = elemsEdge.source();
        AspectNode seq = null;
        int argCount = 0;
        // a product node drawn by hand may have further operators
        boolean shared = false;
        for (var outEdge : outEdgeSet(product)) {
            if (outEdge.isArgument()) {
                argCount++;
                if (outEdge.getArgument() == 0) {
                    seq = outEdge.target();
                }
            } else if (outEdge.isOperator() && outEdge != elemsEdge) {
                shared = true;
            }
        }
        if (seq == null || argCount != 1 || seq.getSort() != seqSort) {
            return;
        }
        AspectNode level = product.getLevelNode();
        boolean embargo = product.has(EMBARGO);
        AspectEdge sizeEdge
            = addOperation(level, elemsEdge, embargo, getOperator(seqSort, "size"), seq);
        Operator range = IntSignature.Op.RANGE.getOperator();
        AspectEdge rangeEdge = addOperation(level, elemsEdge, embargo, range, sizeEdge.target());
        AspectNode position = rangeEdge.target();
        this.elemsRanges.put(rangeEdge, elems);
        // the product node of the call becomes that of the indexed form, unless
        // it also serves other operators
        AspectNode atProduct = product;
        if (shared) {
            atProduct = addProduct(level, elemsEdge, embargo, seq);
        }
        addArgument(elemsEdge, atProduct, 1, position);
        var atLabel = parser.parse(getOperator(seqSort, "at").getFullName(), getRole());
        var atEdge = addNormalisedEdge(elemsEdge, atProduct, atLabel, elemsEdge.target());
        atEdge.setParsed();
        removeEdge(elemsEdge);
        // the edge of the origin from which the call stems, if that is an operator edge
        // drawn by hand; an expression is on an element that has an image of its own
        var origin = this.normalToOriginMap.remove(elemsEdge);
        if (origin instanceof AspectEdge originEdge
            && this.originToNormalMap.getEdge(originEdge) == elemsEdge) {
            this.originToNormalMap.putEdge(originEdge, atEdge);
        }
    }

    /**
     * Indicates if a given operator is the enumerator of the elements of a sequence,
     * of any of the sequence sorts. A graph with an operator edge for it is not
     * normal, also if it has no expressions.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    static boolean isElems(Operator operator) {
        return operator.isEnumerator() && operator.getDeclaringSort().isSequence();
    }

    /** Returns the operator of a given sort with a given name, which is known to exist. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Operator getOperator(Sort sort, String name) {
        var result = sort.getOperator(name);
        assert result != null;
        return result;
    }

    /**
     * Adds the structure for the application of an operator to nodes of this graph:
     * a product node with its argument edges, and a node for the outcome with the
     * operator edge to it.
     * @param level the nesting level node on which the operator should be applied
     * @param orig the element of this graph from which the new ones are derived
     * @param embargo if {@code true}, the new nodes are embargoes
     * @param operator the operator to be applied
     * @param args the nodes that hold the arguments
     * @return the operator edge, of which the target holds the outcome
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private AspectEdge addOperation(@Nullable AspectNode level, AspectElement orig,
                                    boolean embargo, Operator operator, AspectNode... args) {
        AspectNode product = addProduct(level, orig, embargo, args);
        AspectNode result = addNestedNode(level, orig, embargo);
        result.set(AspectKind.toAspectKind(operator.getResultSort()).getAspect());
        AspectLabel operatorLabel = parser.parse(operator.getFullName(), getRole());
        AspectEdge operatorEdge = addNormalisedEdge(orig, product, operatorLabel, result);
        operatorEdge.setParsed();
        return operatorEdge;
    }

    /**
     * Adds a product node with argument edges to given nodes of this graph.
     * @param level the nesting level node of the product node
     * @param orig the element of this graph from which the new ones are derived
     * @param embargo if {@code true}, the product node is an embargo
     * @param args the nodes that hold the arguments
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private AspectNode addProduct(@Nullable AspectNode level, AspectElement orig, boolean embargo,
                                  AspectNode... args) {
        AspectNode result = addNestedNode(level, orig, embargo);
        result.set(AspectKind.PRODUCT.getAspect());
        for (int i = 0; i < args.length; i++) {
            addArgument(orig, result, i, args[i]);
        }
        return result;
    }

    /** Adds an argument edge from a product node of this graph.
     * @param orig the element of this graph from which the new edge is derived
     * @param product the product node
     * @param index the position of the argument
     * @param arg the node that holds the argument
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void addArgument(AspectElement orig, AspectNode product, int index, AspectNode arg) {
        AspectLabel argLabel = parser.parse(AspectKind.ARGUMENT.getPrefix() + index, getRole());
        addNormalisedEdge(orig, product, argLabel, arg).setParsed();
    }

    /**
     * Returns the enumerator that an operator edge of this graph stands for in the
     * origin, if any. This is the operator of the edge if that is an enumerator,
     * except for the range over the positions of a sequence by which a call of
     * {@code elems} was replaced (see {@link #expandElems()}): that stands for
     * the enumerator {@code elems} of the call.
     * Should only be called after the normalised graph has been fixed.
     * @return the enumerator, or {@code null} if the edge has no enumerator as its operator
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public @Nullable Operator getEnumerator(AspectEdge edge) {
        assert isFixed();
        var result = this.elemsRanges.get(edge);
        if (result == null) {
            var operator = edge.getOperator();
            if (operator != null && operator.isEnumerator()) {
                result = operator;
            }
        }
        return result;
    }

    /** The operator edges of this graph that range over the positions of a sequence
     * in place of a call of {@code elems}, with the enumerator of that call. */
    private final Map<AspectEdge,@Nullable Operator> elemsRanges = new HashMap<>();

    /**
     * Adds the structure for a variable expression.
     * @param holder the original element on which the variable occurs
     * @param var the variable expression
     * @return the node representing the value of the expression
     */
    private AspectNode addVar(AspectElement holder, Variable var) throws FormatException {
        if (getRole() != RULE) {
            throw new FormatException("Field expression '%s' only allowed in rules",
                var.toDisplayString(), holder);
        }
        // look up the field owner
        AspectNode result;
        String name = var.getName();
        result = getNodeForId(name);
        if (result == null) {
            throw new FormatException("Unknown node identifier '%s'", name, holder);
        }
        return result;
    }

    /** Adds a node with a given nesting level, from a given source node (used for its embargo status).
     * @param level the nesting level node on which the node should be created
     * @param orig the original element from which the new one is derived;
     * used for its embargo status
     */
    private AspectNode addNestedNode(@Nullable AspectNode level, AspectElement orig) {
        return addNestedNode(level, orig, orig.has(EMBARGO));
    }

    /** Adds a node with a given nesting level and embargo status, from a given source node.
     * @param level the nesting level node on which the node should be created
     * @param orig the original element from which the new one is derived
     * @param embargo if {@code true}, the new node should be an embargo
     */
    private AspectNode addNestedNode(@Nullable AspectNode level, AspectElement orig,
                                     boolean embargo) {
        AspectNode result = addNormalisedNode(orig);
        if (embargo) {
            result.set(EMBARGO.getAspect());
        }
        if (level != null) {
            addNormalisedEdge(orig, result, NestedValue.AT.toString(), level).setParsed();
        }
        return result;
    }

    /** Returns the (possibly {@code null} nesting level on which an expression can be evaluated, in terms
     * of the associated quantifier node.
     * @throws FormatException if there is no common nesting level for all sub-expressions
     */
    private @Nullable AspectNode getLevel(Expression expr) throws FormatException {
        AspectNode result = null;
        switch (expr.getKind()) {
        case CALL:
            for (Expression sub : ((CallExpr) expr).getArgs()) {
                AspectNode subLevel = getLevel(sub);
                if (result == null) {
                    result = subLevel;
                    continue;
                } else if (subLevel == null || isChild(result, subLevel)) {
                    continue;
                } else if (isChild(subLevel, result)) {
                    result = subLevel;
                    continue;
                }
                throw new FormatException(
                    "Incompatible quantified nodes '%s' and '%s' in expression '%s'", result,
                    subLevel, expr);
            }
            break;
        case CONST:
            break;
        case FIELD:
            AspectNode target = getNodeForId(((FieldExpr) expr).getTarget());
            if (target != null) {
                result = target.getLevelNode();
            }
            break;
        case VAR:
            // a variable stands for the node of that identifier
            AspectNode varNode = getNodeForId(((Variable) expr).getName());
            if (varNode != null) {
                result = varNode.getLevelNode();
            }
            break;
        default:
            throw Exceptions.unreachable();
        }
        return result;
    }

    private boolean isChild(AspectNode child, AspectNode parent) {
        boolean result = child.equals(parent);
        @Nullable
        AspectNode next = child;
        while (!result && next != null) {
            next = next.getParentNode();
            result = parent.equals(next);
        }
        return result;
    }

    /** Resolves the explicit quantifier level name of a given (let- or test-)edge, if any,
     * against the default level derived from the edge's source node.
     * Mirrors the level resolution for ordinary rule edges in {@code RuleModel}:
     * the deeper of the two levels wins.
     * @param edge the edge whose level is to be resolved
     * @param defaultLevel the (possibly {@code null}) level derived from the edge's source node
     * @return {@code defaultLevel} if the edge has no level name, otherwise the deeper
     * of the named and the default level
     * @throws FormatException if the level name does not correspond to a quantifier node,
     * or the named and default levels are incomparable
     */
    @AIGenerated("Claude Fable 5, 2026-08")
    private @Nullable AspectNode resolveLevel(AspectEdge edge,
                                              @Nullable AspectNode defaultLevel) throws FormatException {
        var result = defaultLevel;
        var name = edge.getLevelName();
        if (name != null) {
            var levelNode = getNodeForId(name);
            if (levelNode == null || !levelNode.has(Category.NESTING)) {
                throw new FormatException("Undefined nesting level '%s' in edge %s", name, edge);
            }
            if (defaultLevel == null || isChild(levelNode, defaultLevel)) {
                result = levelNode;
            } else if (!isChild(defaultLevel, levelNode)) {
                throw new FormatException(
                    "Nesting level '%s' in edge %s is incompatible with the source node level",
                    name, edge);
            }
        }
        return result;
    }

    /** The singleton aspect parser instance. */
    private static final AspectParser parser = AspectParser.getInstance();

}
