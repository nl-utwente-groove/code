/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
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
package nl.utwente.groove.grammar.model;

import static nl.utwente.groove.grammar.aspect.AspectKind.REMARK;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.ErrorValue;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.grammar.CheckPolicy;
import nl.utwente.groove.grammar.aspect.Aspect;
import nl.utwente.groove.grammar.aspect.AspectContent.TermContent;
import nl.utwente.groove.grammar.aspect.AspectEdge;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.aspect.AspectKind.Category;
import nl.utwente.groove.grammar.aspect.AspectNode;
import nl.utwente.groove.grammar.aspect.NormalAspectGraph;
import nl.utwente.groove.grammar.host.DefaultHostGraph;
import nl.utwente.groove.grammar.host.HostEdge;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.host.HostNode;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.grammar.type.TypeGraph;
import nl.utwente.groove.grammar.type.TypeLabel;
import nl.utwente.groove.graph.GraphInfo;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatErrorSet;
import nl.utwente.groove.util.parse.FormatException;

/** Record consisting of mapping from aspect graph to host graph, together with the host graph itself. */
@NonNullByDefault
class HostModelMorphism {
    /** Converts a given (normal) aspect graph to an implicitly typed mapped model.
     */
    private HostModelMorphism(@Nullable GrammarModel grammar, AspectGraph source) {
        this.source = source;
        // the host graph is a multigraph if the grammar allows parallel edges;
        // this determines the matching mode of the entire grammar, as the
        // GTS host factory is taken from the start graph
        var simple = grammar == null || !grammar.getProperties().getSemantics().isMulti();
        var target = new DefaultHostGraph(source.getName(), simple);
        var map = new HostModelMap(target.getFactory());
        var normalSource = source.normalise();
        var errors = new FormatErrorSet();
        if (normalSource instanceof NormalAspectGraph ng) {
            // errors raised on elements of the normalised graph are pulled
            // back to the source graph, so that the GUI can highlight them
            errors.apply(ng.normalToOriginalMap());
        }
        // copy the nodes from source to target
        // first the non-value nodes because their numbers are fixed
        var family = grammar == null
            ? AlgebraFamily.DEFAULT
            : AlgebraFamily.TERM;
        // the family under which the call expressions in the graph are evaluated
        var evalFamily = grammar == null
            ? AlgebraFamily.DEFAULT
            : grammar.getProperties().getAlgebraFamily();

        for (AspectNode modelNode : normalSource.nodeSet()) {
            if (!modelNode.has(Category.SORT)) {
                // a node that shares its ID with a previous node (which is
                // only legal in host graphs) is merged with the representative
                // of that ID rather than getting an image of its own (gh #780)
                var id = modelNode.getId();
                AspectNode repr = id == null
                    ? modelNode
                    : normalSource.getNodeForId(id);
                @Nullable
                HostNode reprImage = repr == modelNode
                    ? null
                    : map.getNode(repr);
                if (reprImage == null) {
                    processModelNode(family, evalFamily, modelNode, map, target, errors);
                } else {
                    map.putNode(modelNode, reprImage);
                }
            }
        }
        // then the value nodes because their numbers are generated
        // the user point constant is a value under the point family only
        var hasPointFamily = grammar != null && evalFamily == AlgebraFamily.POINT;
        for (AspectNode modelNode : normalSource.nodeSet()) {
            if (modelNode.has(Category.SORT)) {
                if (!hasPointFamily) {
                    checkUserPoint(modelNode, errors);
                }
                processModelNode(family, evalFamily, modelNode, map, target, errors);
            }
        }
        // copy the edges from source to target
        for (AspectEdge modelEdge : normalSource.edgeSet()) {
            processModelEdge(modelEdge, map, target, errors);
        }
        // remove isolated value nodes from the target graph
        for (HostNode modelNode : map.nodeMap().values()) {
            if (modelNode instanceof ValueNode && target.edgeSet(modelNode).isEmpty()) {
                // the node is an isolated value node; remove it
                target.removeNode(modelNode);
            }
        }
        if (normalSource instanceof NormalAspectGraph ng) {
            errors.addAll(ng.getErrors());
            // modify the map so it goes from source rather than normalSource
            var originMap = new HostModelMap(target.getFactory());
            for (var ne : ng.originToNormalMap().nodeMap().entrySet()) {
                var hostNode = map.getNode(ne.getValue());
                if (hostNode != null) {
                    originMap.putNode(ne.getKey(), hostNode);
                }
            }
            for (var ee : ng.originToNormalMap().edgeMap().entrySet()) {
                var hostEdge = map.getEdge(ee.getValue());
                if (hostEdge != null) {
                    originMap.putEdge(ee.getKey(), hostEdge);
                }
            }
            map = originMap;
        } else {
            errors.addAll(source.getErrors());
        }
        // possibly add typing; a source graph that already has errors is typed as well,
        // so that its elements still have types to show (gh #958), but then the errors
        // of the typing are not added: they would at best repeat those of the source,
        // which for a state graph are the type constraint violations found during exploration
        boolean typed = false;
        if (grammar != null) {
            boolean sourceErrors = !errors.isEmpty();
            try {
                var type = grammar.getTypeGraph();
                var typing = type.analyzeHost(target);
                // typing was successful; adapt the target and map
                target = typing.createImage(target.getName());
                var typeMap = new HostModelMap(target.getFactory());
                for (var nodeEntry : map.nodeMap().entrySet()) {
                    HostNode typedNode = typing.getNode(nodeEntry.getValue());
                    if (typedNode != null) {
                        typeMap.putNode(nodeEntry.getKey(), typedNode);
                    }
                }
                for (var edgeEntry : map.edgeMap().entrySet()) {
                    var typedEdge = typing.getEdge(edgeEntry.getValue());
                    if (typedEdge != null) {
                        typeMap.putEdge(edgeEntry.getKey(), typedEdge);
                    }
                }
                if (!sourceErrors && grammar.getProperties().getTypePolicy() != CheckPolicy.OFF) {
                    // constraint violations are reported on the typed host
                    // graph; trace them back to the source graph
                    typeMap.applyInverse(errors);
                    errors.addAll(target.checkTypeConstraints());
                }
                map = typeMap;
                typed = true;
            } catch (FormatException exc) {
                if (!sourceErrors) {
                    map.applyInverse(errors);
                    errors.addAll(exc.getErrors());
                }
            }
        }
        // transfer graph info such as layout from model to resource
        GraphInfo.transferProperties(source, target, map);
        target.setFixed();
        errors.setFixed();
        this.map = map;
        this.target = target;
        this.errors = errors;
        this.typed = typed;
    }

    /** Returns the source aspect graph of this morphism. */
    AspectGraph source() {
        return this.source;
    }

    private final AspectGraph source;

    /**
     * Returns the source-to-target map of this morphism.
     */
    HostModelMap map() {
        return this.map;
    }

    private final HostModelMap map;

    /**
     * @return Returns the target host graph of this morphism.
     */
    HostGraph target() {
        return this.target;
    }

    private final HostGraph target;

    /** Checks whether the set of errors contains blocking errors. */
    boolean hasErrors() {
        return getErrors().hasErrors();
    }

    /**
     * Returns the errors (which are in the context of the source graph).
     */
    FormatErrorSet getErrors() {
        return this.errors;
    }

    private final FormatErrorSet errors;

    /**
     * Indicates if the target graph is typed by the type graph of the grammar,
     * which may be the case even if there are errors.
     */
    boolean isTyped() {
        return this.typed;
    }

    private final boolean typed;

    /**
     * Processes the information in a model node by updating the model and
     * element map.
     * @param family the algebra family of the target graph
     * @param evalFamily the algebra family under which a call expression is evaluated
     * @param errors the errors of the graph, to which this method adds those
     * of the evaluation
     */
    private void processModelNode(AlgebraFamily family, AlgebraFamily evalFamily,
                                  AspectNode modelNode, HostModelMap map, HostGraph target,
                                  FormatErrorSet errors) {
        // include the node in the model if it is not virtual
        if (!modelNode.has(Category.NESTING) && !modelNode.has(REMARK)) {
            HostNode nodeImage = null;
            Aspect sortAspect = modelNode.get(Category.SORT);
            if (sortAspect != null) {
                var nodeAlgebra = family.getAlgebra(sortAspect.getContentKind().getSort());
                Object value;
                if (!(sortAspect.getContent() instanceof TermContent content)) {
                    // a node with an expression, which stands because of an error
                    // of the graph (gh #950)
                    value = nodeAlgebra.toValue(Constant.error(nodeAlgebra.getSort()));
                } else if (content.get() instanceof Constant constant) {
                    value = nodeAlgebra.toValue(constant);
                } else {
                    value = computeValue(family, evalFamily, content.get(), modelNode, errors);
                }
                nodeImage = target.getFactory().createNode(nodeAlgebra, value);
                target.addNode(nodeImage);
            } else {
                nodeImage = target.addNode(modelNode.getNumber());
            }
            map.putNode(modelNode, nodeImage);
        }
    }

    /**
     * Computes the value of a call expression in a host graph (gh #950), as a
     * value of the family of the target graph.
     * Under the default and the big family the call is evaluated here, once
     * (see {@link #evaluate}), and the target graph gets the constant for the outcome:
     * so it holds constants only, as it does for a host graph without calls, and it is
     * the same graph in every exploration. An outcome that is an error value is an error of the graph, as a
     * written error constant is.
     * Under the term family the call is a value by itself, and under the point family
     * every call has the one value of its sort, which is not a value of the term
     * family in which the target graph is built; so under those families the target
     * graph holds the call as it is, from which the start state of an exploration
     * gets its value.
     * @param family the algebra family of the target graph
     * @param evalFamily the algebra family under which the call is evaluated
     * @param call the call expression, which is a closed term
     * @param modelNode the node that has the call as its value
     * @param errors the errors of the graph, to which this method adds
     * @return the value of the call, in the algebra of {@code family} for its sort
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Object computeValue(AlgebraFamily family, AlgebraFamily evalFamily, Expression call,
                                AspectNode modelNode, FormatErrorSet errors) {
        var sort = call.getSort();
        if (call.hasUserPoint()) {
            // an error of the graph unless it has the point family; not to be evaluated
            return evalFamily == AlgebraFamily.POINT
                ? family.toValue(call)
                : family.toValue(Constant.error(sort));
        }
        if (evalFamily == AlgebraFamily.TERM || evalFamily == AlgebraFamily.POINT) {
            return family.toValue(call);
        }
        var value = evaluate(evalFamily, call);
        if (value instanceof ErrorValue error) {
            // the error value of a nested call is the cause of that of the outer one
            Exception cause = error.getException();
            while (cause instanceof ErrorValue inner) {
                cause = inner.getException();
            }
            var message = cause.getMessage();
            errors
                .add("Expression '%s' has an error value (%s)", call.toParseString(),
                     message == null
                         ? cause.getClass().getSimpleName()
                         : message,
                     modelNode);
            return family.toValue(Constant.error(sort));
        }
        return family == evalFamily
            ? value
            : family.toValue(evalFamily.getAlgebra(sort).toTerm(value));
    }

    /**
     * Evaluates a closed term under a given algebra family, in such a way that
     * every call is evaluated once for the graph, however often it occurs in it.
     * It occurs more than once, as a part of other terms, if it is the expression
     * of a value node that others refer to by its identifier: the reference is
     * replaced by the expression when the graph is normalised. Since an identifier
     * stands for one value, the operations of that expression are invoked once.
     * @param evalFamily the algebra family, which is the same for all calls of
     * this method
     * @param term the closed term to be evaluated
     * @return the value of the term in {@code evalFamily}, which is an
     * {@link ErrorValue} if an operation cannot be applied
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Object evaluate(AlgebraFamily evalFamily, Expression term) {
        if (!(term instanceof CallExpr call)) {
            return evalFamily.toValue(term);
        }
        var known = this.callValues.get(call);
        if (known != null) {
            return known;
        }
        List<Object> args = new ArrayList<>();
        for (var arg : call.getArgs()) {
            args.add(evaluate(evalFamily, arg));
        }
        var result = evalFamily.getOperation(call.getOperator()).applyStrict(args);
        this.callValues.put(call, result);
        return result;
    }

    /** The values of the calls in the source graph, as far as they have been
     * evaluated; only used while this morphism is built.
     * @see #evaluate
     */
    private final Map<CallExpr,@Nullable Object> callValues = new HashMap<>();

    /**
     * Reports a value node that holds the user point constant (gh #942), by itself
     * or as an argument of a user constant or of a call. To be called if the grammar
     * does not
     * have the point algebra family, or if there is no grammar: the constant is
     * the user value of that family, and a host graph that holds it, such as a saved
     * state, is a host graph under that family only.
     * It is reported here rather than in the aspect node, where the error constants
     * are reported, because the aspect graph does not know the family.
     * @see Constant#hasUserPoint()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void checkUserPoint(AspectNode modelNode, FormatErrorSet errors) {
        var sortAspect = modelNode.get(Category.SORT);
        if (sortAspect != null && sortAspect.getContent() instanceof TermContent content
            && content.get().hasUserPoint()) {
            var symbol = content.get() instanceof Constant constant
                ? constant.getSymbol()
                : content.get().toParseString();
            errors.add(Constant.USER_POINT_ERROR, symbol, modelNode);
        }
    }

    /**
     * Processes the information in a model edge by updating the resource, element
     * map and subtypes. An edge with a parallel-edge multiplicity is expanded
     * into that many parallel host edges.
     */
    private void processModelEdge(AspectEdge modelEdge, HostModelMap map, HostGraph target,
                                  FormatErrorSet errors) {
        if (!modelEdge.has(Category.LABEL)) {
            return;
        }
        HostNode hostSource = map.getNode(modelEdge.source());
        assert hostSource != null : String
            .format("Source of '%s' is not in element map %s", modelEdge.source(), map);
        HostNode hostNode = map.getNode(modelEdge.target());
        assert hostNode != null : String
            .format("Target of '%s' is not in element map %s", modelEdge.target(), map);
        TypeLabel hostLabel = modelEdge.getTypeLabel();
        assert hostLabel != null && !hostLabel.isSort() : String
            .format("Inappropriate label %s", hostLabel);
        HostEdge hostEdge = target.addEdge(hostSource, hostLabel, hostNode);
        assert hostEdge != null;
        map.putEdge(modelEdge, hostEdge);
        int mult = modelEdge.getMultCount();
        if (mult > 1) {
            if (target.isSimple()) {
                errors
                    .add("Edge multiplicity requires the semantics grammar property "
                        + "to be SPO-multi or DPO", modelEdge);
            } else {
                for (int i = 1; i < mult; i++) {
                    target.addEdge(hostSource, hostLabel, hostNode);
                }
            }
        }
    }

    /** Convenience method to retrieve the associated type graph. */
    TypeGraph getTypeGraph() {
        return target().getTypeGraph();
    }

    /**
     * Constructor method to compute a mapped model from a given aspect graph.
     */
    static HostModelMorphism instance(@Nullable GrammarModel grammar, AspectGraph source) {
        return new HostModelMorphism(grammar, source);
    }
}