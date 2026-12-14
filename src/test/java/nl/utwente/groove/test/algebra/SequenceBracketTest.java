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
package nl.utwente.groove.test.algebra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.SortMap;
import nl.utwente.groove.explore.ExploreType;
import nl.utwente.groove.grammar.aspect.AspectEdge;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.HostModel;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.grammar.type.TypeLabel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.graph.plain.PlainNode;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.transform.RuleApplication;
import nl.utwente.groove.transform.RuleEvent;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests bracket expressions (gh #942): a sequence given by its elements between
 * square brackets, at least one of which is not a constant, as in {@code [x, y + 1]}.
 * Such an expression is a call of the bracket operator of its sequence sort, which
 * takes the elements as arguments and cannot be written in any other way.
 * The tests are of its typing, its printed forms, what the four algebra families make
 * of it, and where it is allowed: in rules, as an argument of a user operation and in
 * control (see also {@code ProgramBuildTest}), but not in host graphs.
 * <p>
 * Every rule has a node {@code a} of type {@code Buf} and a node {@code c} of type
 * {@code Cell}, in the context of the fixture {@code junit/rules/elems}, whose type
 * graph has a field for a sequence and for a value of every sort.
 * The effects of rules with bracket expressions are also tested on the fixture
 * {@code junit/rules/seqBrackets}, by {@code RuleApplicationTest}.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class SequenceBracketTest {
    /** A sequence of constants is the constant that it was before bracket expressions. */
    @Test
    public void testConstants() throws FormatException {
        for (var text : List
            .of("[1, 2, 3]", "[-1]", "[1.5, -2.0]", "[\"a\", \"b\"]", "[true, false]",
                "intseq:[]", "intseq:[1, 2]")) {
            var expr = parse(text);
            assertInstanceOf(Constant.class, expr, text);
        }
        assertEquals(Sort.INTSEQ.createConstant("[1, 2, 3]"), parse("[1, 2, 3]"));
        // a constant in a larger expression is not affected either
        var call = (CallExpr) parse("append([1, 2], x)");
        assertFalse(call.isBracket());
        assertInstanceOf(Constant.class, call.getArgs().get(0));
    }

    /**
     * A bracket expression has the sort of the sequences of its elements; it is
     * the call of the bracket operator of that sort on the elements, which is another
     * expression than the calls of {@code append} that build the same sequence.
     */
    @Test
    public void testTyping() throws FormatException {
        var expr = parse("[x, 1]");
        assertSame(Sort.INTSEQ, expr.getSort());
        var call = assertInstanceOf(CallExpr.class, expr);
        assertTrue(call.isBracket());
        var bracket = call.getOperator();
        assertSame(Sort.INTSEQ.getOperator(Operator.BRACKET_NAME), bracket);
        assertTrue(bracket.isBracket());
        assertTrue(bracket.hasTail());
        assertFalse(bracket.isVarArgs());
        assertEquals(List.of(Sort.INT), bracket.getParamSorts());
        assertEquals(2, call.getArgs().size());
        assertSame(Sort.INT, call.getArgs().get(0).getSort());
        assertEquals(Constant.instance(1), call.getArgs().get(1));
        assertNotEquals(parse("append(append([], x), 1)"), expr);
        assertFalse(((CallExpr) parse("append(append([], x), 1)")).isBracket());
        // an element that is a call makes it a bracket expression as well
        assertTrue(((CallExpr) parse("[1 + 1]")).isBracket());
        // the operator cannot be called by name, and its name is not taken from anyone
        assertError("", "intseq:" + Operator.BRACKET_NAME + "(x, 1)");
        assertError("", "seqOf(x, 1)");
        for (var sort : Sort.values()) {
            assertEquals(sort.isSequence(), sort.hasOperator(Operator.BRACKET_NAME),
                         sort.getName());
        }
        // the other sorts, each fixed by one element of a known sort
        assertSame(Sort.REALSEQ, parse("[x, 1.0]").getSort());
        assertSame(Sort.STRINGSEQ, parse("[\"a\", x, y]").getSort());
        assertSame(Sort.BOOLSEQ, parse("[x, y & z]").getSort());
        assertSame(Sort.INTSEQ, parse("[x, intseq:size(xs)]").getSort());
        assertSame(Sort.REALSEQ, parse("[at(realseq:xs, 0)]").getSort());
        // a prefix fixes the sort where the elements do not
        assertSame(Sort.INTSEQ, parse("intseq:[x, y]").getSort());
        assertSame(Sort.STRINGSEQ, parse("stringseq:[x]").getSort());
        assertSame(Sort.REALSEQ, parse("realseq:[x, 1.0]").getSort());
        // and so does the context
        assertSame(Sort.INTSEQ, parse("append([x], 1)").getSort());
        assertSame(Sort.INT, parse("size([x, 1])").getSort());
        assertSame(Sort.INT, parse("at([x, y], 0) + 1").getSort());
        assertSame(Sort.INTSEQ, parse("[x, y] + [1]").getSort());
        assertSame(Sort.BOOL, parse("[x, y] == [1, 2]").getSort());
        assertSame(Sort.BOOL, parse("xs == [x, 1]").getSort());
        assertSame(Sort.INT, parse("elems([x, 1])").getSort());
        // a required sort does
        assertSame(Sort.BOOLSEQ, Expression.parse("[x, y]").toExpression(Sort.BOOLSEQ).getSort());
        // known sorts of the variables do
        var sortMap = SortMap.newInstance();
        sortMap.add(QualName.name("x"), Sort.REAL);
        assertSame(Sort.REALSEQ, Expression.parse("[x, y]").toExpression(sortMap).getSort());
    }

    /**
     * A bracket expression is rejected if its elements are not of one sort, if they
     * are of a sort that has no sequences, if the sort is not that of a prefix, or
     * if nothing fixes the sort.
     */
    @Test
    public void testTypingErrors() {
        assertError("not of one sort", "[x + 1, 1.0]");
        assertError("not of one sort", "[x + 1, \"a\"]");
        assertError("not of one sort", "[intseq:size(xs), true]");
        assertError("no sequences of intseq values", "[[1], xs]");
        assertError("no sequences of intseq values", "[append(xs, 1)]");
        assertError("not of the declared sort", "realseq:[x, 1]");
        assertError("Invalid sorted expression", "int:[x, 1]");
        assertError("error value", "[x, NaI]");
        assertError("unique type", "[x, y]");
        assertError("unique type", "[x]");
        assertError("Repeated sort prefix", "intseq:intseq:[x]");
        // the syntax is that of the constants
        assertError("", "[x, ]");
        assertError("", "[x 1]");
        assertError("", "[x, 1");
        // where a sort is required, the sequence has to have it
        assertThrows(FormatException.class,
                     () -> Expression.parse("[x, 1]").toExpression(Sort.REALSEQ));
        assertThrows(FormatException.class,
                     () -> Expression.parse("[x, 1]").toExpression(Sort.INT));
    }

    /**
     * The display string and the parse string of a bracket expression have the
     * brackets, also where the expression is a part of a larger one, and the
     * parse string parses back to the expression.
     */
    @Test
    public void testPrinting() throws FormatException {
        for (var text : List
            .of("[x, 1]", "[x, y + 1]", "[1 + 1]", "[x, 1.5]", "[\"a\" + x]", "[x & y]",
                "size([x, 1])", "at([x, y + 1], 0)", "[x, 1] + [1, 2]", "[x] + [y, 1]",
                "append([x], 1)", "[size([x, 1]), 2]", "[x, 1] == xs", "elems([x, 1])")) {
            var expr = parse(text);
            assertEquals(text, expr.toDisplayString());
            assertEquals(text, expr.toParseString());
            assertEquals(expr, Expression.parse(expr.toParseString()).toExpression(), text);
        }
        // a prefix is not displayed, and is in the parse string; that of a part of an
        // expression is built, not kept, and has the brackets as well
        var prefixed = parse("size(intseq:[x, y])");
        assertEquals("size([x, y])", prefixed.toDisplayString());
        var arg = ((CallExpr) prefixed).getArgs().get(0);
        assertEquals("intseq:[x, y]", arg.toParseString());
        assertEquals(arg, Expression.parse(arg.toParseString()).toExpression());
        arg = ((CallExpr) parse("size([x, y + 1])")).getArgs().get(0);
        assertEquals("[x, add(y, 1)]", arg.toParseString());
        assertEquals(arg, Expression.parse(arg.toParseString()).toExpression());
        // the tree prints with its brackets as well
        assertEquals("[x, 1]", Expression.parse("[x,1]").toLine().toFlatString());
        assertEquals("size([x, y+1])", Expression.parse("size([x, y+1])").toLine().toFlatString());
        // a relabelled expression keeps its brackets
        var tree = Expression.parse("[a.x, 1]");
        var relabelled = tree
            .relabel(TypeLabel.createBinaryLabel("x"), TypeLabel.createBinaryLabel("y"),
                     SortMap.newInstance());
        assertEquals("[a.y, 1]", relabelled.toExpression().toDisplayString());
        assertEquals("[a.y, 1]",
                     tree
                         .toExpression()
                         .relabel(TypeLabel.createBinaryLabel("x"),
                                  TypeLabel.createBinaryLabel("y"))
                         .toDisplayString());
    }

    /**
     * In the default and big families a bracket expression is the sequence of the
     * values of its elements, of every sequence sort; an element that is an error
     * makes it the error value of the sequence sort.
     */
    @Test
    public void testDefaultAndBigFamilies() throws FormatException {
        var cases = new LinkedHashMap<String,String>();
        cases.put("[1 + 1, 3]", "[2, 3]");
        cases.put("[size([7, 8]), 1 + 1, 0]", "[2, 2, 0]");
        cases.put("[1.5 + 1.0]", "[2.5]");
        cases.put("[\"a\" + \"b\", \"c\"]", "[\"ab\", \"c\"]");
        cases.put("[true & false, true | false]", "[false, true]");
        cases.put("[at([4, 5], 1)] + [1 + 1]", "[5, 2]");
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            for (var e : cases.entrySet()) {
                var expr = parse(e.getKey());
                var value = family.toValue(expr);
                assertEquals(family.toValue(parse(e.getValue())), value, e.getKey());
                assertEquals(e.getValue(), family.getAlgebra(expr.getSort()).toSymbol(value));
            }
            var size = family.toValue(parse("size([1 + 1, 3])"));
            assertEquals(2, family.getAlgebra(Sort.INT).toJavaValue(size));
            assertEquals(true, family.toValue(parse("[1 + 1, 3] == [2, 3]")));
            // equality on sequences of reals has its tolerance here as well
            assertEquals(true, family.toValue(parse("[0.5 + 0.5, 2.0] == [1.0, 2.0]")));
            assertEquals(false, family.toValue(parse("[0.5 + 0.6, 2.0] == [1.0, 2.0]")));
            var error = family.toValue(parse("[1 / 0, 3]"));
            assertTrue(family.getAlgebra(Sort.INTSEQ).isErrorValue(error), family::getName);
            error = family.toValue(parse("[1, at([2], 1)]"));
            assertTrue(family.getAlgebra(Sort.INTSEQ).isErrorValue(error), family::getName);
        }
    }

    /** In the point family a bracket expression is the one sequence that there is. */
    @Test
    public void testPointFamily() throws FormatException {
        var family = AlgebraFamily.POINT;
        for (var text : List.of("[1 + 1, 3]", "[1.5 + 1.0]", "[\"a\" + \"b\"]", "[true & false]")) {
            var expr = parse(text);
            assertEquals(family.toValue(expr.getSort().getDefaultValue()), family.toValue(expr),
                         text);
        }
    }

    /**
     * In the term family a bracket expression is the term that it stands for: the
     * bracket operator applied to the terms of its elements. Nothing is simplified,
     * so with an element that is not a constant it is another term than the constant
     * of the values; of constants it is the constant.
     */
    @Test
    public void testTermFamily() throws FormatException {
        var family = AlgebraFamily.TERM;
        var algebra = family.getAlgebra(Sort.INTSEQ);
        var expr = parse("[1 + 1, 3]");
        var value = family.toValue(expr);
        assertEquals(expr, value);
        assertTrue(algebra.isValidValue(value));
        assertEquals(expr, algebra.toTerm(value));
        assertEquals("[1 + 1, 3]", algebra.toSymbol(value));
        // the terms of the elements, which are constants here
        var bracket = Sort.INTSEQ.getOperator(Operator.BRACKET_NAME);
        assertEquals(parse("[2, 3]"),
                     family
                         .getOperation(bracket)
                         .applyStrict(List.of(Constant.instance(2), Constant.instance(3))));
        assertNotEquals(family.toValue(parse("[2, 3]")), value);
        assertEquals(AlgebraFamily.DEFAULT.toValue(parse("[2, 3]")), algebra.toJavaValue(value));
    }

    /**
     * A normalised rule has one call of the bracket operator in place of a bracket
     * expression, with an argument for every element; the rule itself keeps the expression.
     */
    @Test
    public void testNormalForm() {
        var graph = ruleGraph(edge("a", "let:xs = [c.v, x + 1]", "a"));
        assertFalse(graph.hasErrors(), () -> graph.getErrors().toString());
        var normal = graph.normalise();
        assertFalse(normal.hasErrors(), () -> normal.getErrors().toString());
        assertEquals(List.of("int:add", "intseq:" + Operator.BRACKET_NAME), operators(normal));
        var product = normal
            .edgeSet()
            .stream()
            .filter(e -> e.label().toString().endsWith(Operator.BRACKET_NAME))
            .findAny()
            .get()
            .source();
        assertEquals(2,
                     normal.outEdgeSet(product).stream().filter(AspectEdge::isArgument).count());
        assertEquals(List.of(), operators(graph));
    }

    /**
     * A rule assigns a bracket expression of fields of its nodes, in the default and
     * big families: the sequence of the values of the elements.
     */
    @Test
    public void testAssignment() throws Exception {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            assertEquals("[5, 3]",
                         apply(family, "xs", edge("a", "let:xs = [c.v, intseq:size(xs)]", "a")));
            assertEquals("[4, 4, 7, 5, 8]",
                         apply(family, "xs", edge("a", "let:xs = xs + [c.v, x + 1]", "a")));
            assertEquals("[5]", apply(family, "xs", edge("a", "let:xs = intseq:[c.v]", "a")));
            // of the other sorts
            assertEquals("[2.5, 5.0]",
                         apply(family, "rs", edge("a", "let:rs = [c.r, c.r + 2.5]", "a")));
            assertEquals("[\"ab\", \"c\"]",
                         apply(family, "ss", edge("a", "let:ss = [c.s + \"b\", \"c\"]", "a")));
            assertEquals("[true, false]",
                         apply(family, "bs", edge("a", "let:bs = [c.t, x < 5]", "a")));
        }
    }

    /** A rule tests a sequence against a bracket expression, and a value against a part of one. */
    @Test
    public void testTest() throws Exception {
        var family = AlgebraFamily.DEFAULT;
        assertEquals(1, matches(family, edge("a", "test:xs == [4, x - 3, c.v + 2]", "a")));
        assertEquals(0, matches(family, edge("a", "test:xs == [4, x, c.v + 2]", "a")));
        assertEquals(1, matches(family, edge("a", "test:x == at([c.v, 7], 1)", "a")));
        assertEquals(1, matches(family, edge("a", "not:test:xs == [4, x, c.v + 2]", "a")));
        // on a value node of its own, with the sort of the node
        assertEquals(1, matches(family, edge("s", "intseq:[4, a.x - 3, c.v + 2]", "s"),
                                edge("a", "xs", "s")));
        assertEquals(1, matches(AlgebraFamily.BIG,
                                edge("a", "test:xs == [4, x - 3, c.v + 2]", "a")));
    }

    /**
     * Under the point family the assigned sequence is the one that there is, and
     * every test holds; under the term family it is the term of the bracket operator
     * on the terms of the elements, which is the constant if those are constants.
     */
    @Test
    public void testPointAndTermRules() throws Exception {
        var point = AlgebraFamily.POINT;
        var pointSeq
            = point.getAlgebra(Sort.INTSEQ).toSymbol(point.toValue(Sort.INTSEQ.getDefaultValue()));
        assertEquals(pointSeq,
                     apply(point, "xs", edge("a", "let:xs = [c.v, intseq:size(xs)]", "a")));
        assertEquals(1, matches(point, edge("a", "test:xs == [4, x, c.v + 2]", "a")));
        var term = AlgebraFamily.TERM;
        assertEquals("[5, size([4, 4, 7])]",
                     apply(term, "xs", edge("a", "let:xs = [c.v, intseq:size(xs)]", "a")));
        assertEquals("[5, 7]", apply(term, "xs", edge("a", "let:xs = [c.v, 7]", "a")));
    }

    /** A rule is displayed with its bracket expressions as they were written. */
    @Test
    public void testDisplay() {
        assertDisplay("[c.v, x + 1]", AspectEdge::isAssign,
                      edge("a", "let:xs = [c.v, x + 1]", "a"));
        assertDisplay("[4, x, c.v + 2]", AspectEdge::isTest,
                      edge("a", "test:xs == [4, x, c.v + 2]", "a"));
        assertDisplay("size([c.v, x]) + 1", AspectEdge::isAssign,
                      edge("a", "let:x = size(intseq:[c.v, x]) + 1", "a"));
        var graph = ruleGraph(edge("s", "intseq:[c.v, x + 1]", "s"), edge("a", "xs", "s"));
        var node = graph.nodeSet().stream().filter(n -> n.hasExpression()).findAny().orElseThrow();
        assertEquals("[c.v, x + 1]", node.getExpressionLine().toFlatString());
    }

    /**
     * In a host graph, a bracket expression is allowed as the value of an attribute
     * if its elements can be evaluated by themselves (gh #950); it is rejected with
     * an error if it has a field, and as the label of a value node, which is a constant.
     */
    @Test
    public void testHostGraph() throws Exception {
        var grammar = getGrammar(AlgebraFamily.DEFAULT);
        for (var value : List.of("intseq:[1 + 1, 3]", "let:xs = [x]", "let:xs = intseq:[x]")) {
            var graph = hostGraph(value, "5");
            assertTrue(graph.hasErrors() || new HostModel(grammar, graph).hasErrors(), value);
        }
        for (var value : List.of("let:xs = [1, 3]", "let:xs = [1 + 1, 3]",
                                 "let:xs = append([], 1)")) {
            var graph = hostGraph(value, "5");
            assertFalse(graph.hasErrors() || new HostModel(grammar, graph).hasErrors(), value);
        }
    }

    /**
     * A bracket expression is an argument of a user operation wherever a sequence is:
     * as a parameter of a sequence sort, and as the variable argument tail as a whole.
     */
    @Test
    public void testUserOperations() throws FormatException {
        UserSignature
            .setUserClass(Stream
                .of("UserTypePoly", "UserOpsSeq", "UserTypeSeqPair", "UserOpsSeqAny")
                .map(PACKAGE_NAME::extend)
                .toList());
        try {
            // a parameter of a sequence sort
            assertSame(Sort.INT, parse("pick([x, 1], 0)").getSort());
            assertEquals(7, AlgebraFamily.DEFAULT.toValue(parse("pick([3 + 4, 1], 0)")));
            assertEquals("pick([x, 1], 0)", parse("pick([x, 1], 0)").toDisplayString());
            // the tail as a whole: the elements are not of the element sort themselves
            var horner = parse("horner(2, [1 + 1, 3])");
            assertSame(Sort.INT, horner.getSort());
            assertEquals(AlgebraFamily.DEFAULT.toValue(parse("horner(2, 2, 3)")),
                         AlgebraFamily.DEFAULT.toValue(horner));
            assertEquals(AlgebraFamily.BIG.toValue(parse("horner(2, 2, 3)")),
                         AlgebraFamily.BIG.toValue(horner));
            // a constructor with a sequence component is no constant then
            var pair = parse("UserTypeSeqPair([1 + 1, 2], 3)");
            assertSame(Sort.USER, pair.getSort());
            assertInstanceOf(CallExpr.class, pair);
            assertEquals(AlgebraFamily.DEFAULT.toValue(parse("UserTypeSeqPair([2, 2], 3)")),
                         AlgebraFamily.DEFAULT.toValue(pair));
            // the result of a user operation as an element
            assertSame(Sort.INTSEQ, parse("[pick([1, 2], 0), 3]").getSort());
        } finally {
            UserSignature.setUserClass(Collections.emptyList());
        }
    }

    /**
     * A bracket expression is an input argument in a control program, with control
     * variables in its elements; it is evaluated in the algebra family of the grammar.
     * The fixture calls a rule that stores its argument, with {@code [y, y + 1]} for
     * {@code y = 4}.
     */
    @Test
    public void testControlArgument() throws Exception {
        assertEquals(List.of("[4, 5]"), exploreControl(AlgebraFamily.DEFAULT));
        assertEquals(List.of("[4, 5]"), exploreControl(AlgebraFamily.BIG));
        assertEquals(List.of("[4, 4 + 1]"), exploreControl(AlgebraFamily.TERM));
        var point = AlgebraFamily.POINT;
        var pointSeq
            = point.getAlgebra(Sort.INTSEQ).toSymbol(point.toValue(Sort.INTSEQ.getDefaultValue()));
        assertEquals(List.of(pointSeq), exploreControl(point));
    }

    /**
     * Explores the control fixture under a given algebra family, and returns the
     * symbols of the sequences in its states, in alphabetical order.
     */
    private List<String> exploreControl(AlgebraFamily family) throws Exception {
        var grammar = Groove.loadGrammar("junit/control/seqArgs");
        var properties = grammar.getProperties().clone();
        properties.setAlgebraFamily(family);
        grammar.setProperties(properties);
        var gts = new GTS(grammar.toGrammar());
        var exploration = ExploreType.getDefault().newExploration(gts, null).play();
        assertFalse(exploration.isHalted(), () -> exploration.getLastMessage());
        assertFalse(gts.hasErrors());
        var result = new TreeSet<String>();
        for (var state : gts.nodeSet()) {
            for (var node : state.getGraph().nodeSet()) {
                if (node instanceof ValueNode value && value.getSort() == Sort.INTSEQ) {
                    result.add(value.getSymbol());
                }
            }
        }
        return List.copyOf(result);
    }

    /** Parses an expression of which the sort is not given. */
    private Expression parse(String text) throws FormatException {
        return Expression.parse(text).toExpression();
    }

    /** Asserts that an expression cannot be parsed and typed, with a given part of the message. */
    private void assertError(String message, String text) {
        var exc = assertThrows(FormatException.class, () -> parse(text), text);
        assertTrue(String.valueOf(exc.getMessage()).contains(message),
                   () -> "Error for " + text + " is " + exc.getMessage());
    }

    /** Returns the labels of the operator edges of a graph, in alphabetical order. */
    private List<String> operators(AspectGraph graph) {
        List<String> result = new ArrayList<>();
        for (var edge : graph.edgeSet()) {
            if (edge.isOperator()) {
                result.add(edge.label().toString());
            }
        }
        Collections.sort(result);
        return result;
    }

    /**
     * Applies a rule to the host of this test, and returns the symbol of the value
     * of a field of the node of type {@code Buf} afterwards.
     * @param family the algebra family of the rule and the host
     * @param field the name of the field
     * @param edges the edges of the rule, on top of the nodes {@code a} and {@code c}
     */
    private String apply(AlgebraFamily family, String field, String[]... edges) throws Exception {
        var grammar = getGrammar(family);
        var rule = new RuleModel(grammar, ruleGraph(edges)).toResource();
        var host
            = new HostModel(grammar, hostGraph(HOST_SEQ, HOST_VALUE)).toResource().clone(family);
        var proofs = rule.getProver().getAllMatches(host);
        assertEquals(1, proofs.size());
        var event = RuleEvent.createEvent(proofs.iterator().next(), null);
        var target = new RuleApplication(event, host,
            grammar.getProperties().getValueOracle()).getTarget();
        var symbols = new TreeSet<String>();
        for (var edge : target.edgeSet()) {
            if (edge.label().text().equals(field) && edge.target() instanceof ValueNode value) {
                symbols.add(value.getSymbol());
            }
        }
        assertEquals(1, symbols.size(), symbols::toString);
        return symbols.first();
    }

    /** Returns the number of matches of a rule in the host of this test. */
    private int matches(AlgebraFamily family, String[]... edges) throws Exception {
        var grammar = getGrammar(family);
        var rule = new RuleModel(grammar, ruleGraph(edges)).toResource();
        var host
            = new HostModel(grammar, hostGraph(HOST_SEQ, HOST_VALUE)).toResource().clone(family);
        return rule.getProver().getAllMatches(host).size();
    }

    /**
     * Asserts the display text of an edge of a rule on its source node.
     * @param expected the expected end of the text, with a single space wherever the
     * display puts white space
     * @param filter the property that singles out the edge to be displayed
     * @param edges the edges of the rule, on top of the nodes {@code a} and {@code c}
     */
    private void assertDisplay(String expected, java.util.function.Predicate<AspectEdge> filter,
                               String[]... edges) {
        var edge = ruleGraph(edges).edgeSet().stream().filter(filter).findAny().orElseThrow();
        var text = edge
            .toLine(true, edge.source().getAspects())
            .toFlatString()
            .replaceAll("[\\s  ]+", " ");
        assertTrue(text.endsWith(expected), () -> "Display is " + text);
    }

    /** Returns an edge of a rule, as its source node name, label and target node name. */
    private String[] edge(String source, String label, String target) {
        return new String[] {source, label, target};
    }

    /**
     * Builds a rule graph with a node {@code a} of type {@code Buf}, a node
     * {@code c} of type {@code Cell}, and given further edges, between nodes that
     * are created as they are named.
     */
    private AspectGraph ruleGraph(String[]... edges) {
        var plain = new PlainGraph("rule", GraphRole.RULE, true);
        Map<String,PlainNode> nodes = new LinkedHashMap<>();
        var a = plain.addNode();
        nodes.put("a", a);
        plain.addEdge(a, "type:Buf", a);
        plain.addEdge(a, "id:a", a);
        var c = plain.addNode();
        nodes.put("c", c);
        plain.addEdge(c, "type:Cell", c);
        plain.addEdge(c, "id:c", c);
        for (var edge : edges) {
            var source = nodes.computeIfAbsent(edge[0], k -> plain.addNode());
            var target = nodes.computeIfAbsent(edge[2], k -> plain.addNode());
            plain.addEdge(source, edge[1], target);
        }
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /**
     * Builds a host graph with a node of type {@code Buf} that has a sequence
     * and the fields {@code x = 7}, {@code rs}, {@code ss} and {@code bs}, and a node of
     * type {@code Cell} with a field {@code v} and the fields {@code r = 2.5},
     * {@code s = "a"} and {@code t = true}.
     * @param seq the label on the node of type {@code Buf} that gives it its sequence {@code xs},
     * or the label of the value node of that sequence
     * @param value the value of {@code v}
     */
    private AspectGraph hostGraph(String seq, String value) {
        var plain = new PlainGraph("host", GraphRole.HOST, true);
        var buf = plain.addNode();
        plain.addEdge(buf, "type:Buf", buf);
        if (seq.startsWith("let:")) {
            plain.addEdge(buf, seq, buf);
        } else {
            var seqNode = plain.addNode();
            plain.addEdge(seqNode, seq, seqNode);
            plain.addEdge(buf, "xs", seqNode);
        }
        plain.addEdge(buf, "let:x = 7", buf);
        plain.addEdge(buf, "let:rs = realseq:[]", buf);
        plain.addEdge(buf, "let:ss = stringseq:[]", buf);
        plain.addEdge(buf, "let:bs = boolseq:[]", buf);
        var cell = plain.addNode();
        plain.addEdge(cell, "type:Cell", cell);
        plain.addEdge(cell, "let:v = " + value, cell);
        plain.addEdge(cell, "let:r = 2.5", cell);
        plain.addEdge(cell, "let:s = \"a\"", cell);
        plain.addEdge(cell, "let:t = true", cell);
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /**
     * Returns the grammar in whose context the rules and hosts are built, with a given
     * algebra family: that of the fixture of the enumerator of the elements, whose type graph
     * has a field for a sequence and for a value of every sort.
     */
    private static GrammarModel getGrammar(AlgebraFamily family) throws IOException,
                                                                 FormatException {
        var result = grammars.get(family);
        if (result == null) {
            result = Groove.loadGrammar("junit/rules/elems");
            var properties = result.getProperties().clone();
            properties.setAlgebraFamily(family);
            result.setProperties(properties);
            grammars.put(family, result);
        }
        return result;
    }

    /** The grammars in whose context the rules and hosts are built, once loaded. */
    private static final Map<AlgebraFamily,@Nullable GrammarModel> grammars
        = new LinkedHashMap<>();

    /** The sequence {@code xs} of the host of the rule tests. */
    private static final String HOST_SEQ = "intseq:[4, 4, 7]";
    /** The value {@code v} of the host of the rule tests. */
    private static final String HOST_VALUE = "5";
    /** The package of the user classes of this test. */
    private static final QualName PACKAGE_NAME
        = QualName.name("nl.utwente.groove.test.algebra.user");
}
