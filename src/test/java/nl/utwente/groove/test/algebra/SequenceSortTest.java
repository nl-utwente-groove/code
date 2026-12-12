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
package nl.utwente.groove.test.algebra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.ErrorValue;
import nl.utwente.groove.algebra.IntSeqSignature;
import nl.utwente.groove.algebra.PointAlgebra;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.BoolSeq;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.RealSeq;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.annotation.StringSeq;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;
import nl.utwente.groove.util.parse.Severity;

/**
 * Tests the sequence sorts (gh #942): their constants, the typing and printing of
 * expressions over them, and their operators in the four algebra families.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class SequenceSortTest {
    /** The sequence sorts know their element sorts, and the other way around. */
    @Test
    public void testSorts() {
        assertTrue(Sort.INTSEQ.isSequence());
        assertSame(Sort.INT, Sort.INTSEQ.getElementSort());
        assertSame(Sort.INTSEQ, Sort.INT.getSeqSort());
        assertFalse(Sort.INT.isSequence());
        assertNull(Sort.INT.getElementSort());
        assertNull(Sort.INTSEQ.getSeqSort());
        // the sequences of user values have no Java sequence type of their own (gh #942)
        assertSame(Sort.USERSEQ, Sort.USER.getSeqSort());
        assertSame(Sort.USER, Sort.USERSEQ.getElementSort());
        assertNull(Sort.USERSEQ.getSeqSort());
        assertSame(Sort.USERSEQ, Sort.toSort("userseq"));
        assertFalse(Sort.USERSEQ.isSystem());
        assertSame(Sort.INTSEQ, Sort.toSort("intseq"));
        assertSame(Sort.INTSEQ, Sort.toSort(IntSeq.class));
        // the new sorts come after the existing ones, whose ordinals feed hash codes
        assertEquals(5, Sort.INTSEQ.ordinal());
        // the other sequence sorts
        for (var c : CASES) {
            assertTrue(c.sort().isSequence());
            assertSame(c.elementSort(), c.sort().getElementSort());
            assertSame(c.sort(), c.elementSort().getSeqSort());
            assertNull(c.sort().getSeqSort());
            assertSame(c.sort(), Sort.toSort(c.sort().getName()));
            assertSame(c.sort(), Sort.toSort(c.seqType()));
        }
        assertEquals(6, Sort.REALSEQ.ordinal());
        assertEquals(7, Sort.STRINGSEQ.ordinal());
        assertEquals(8, Sort.BOOLSEQ.ordinal());
        assertEquals(9, Sort.USERSEQ.ordinal());
    }

    /**
     * The signatures of the sequence sorts are copies of one another up to the element
     * sort: every sequence sort has the operators of {@code stringseq}, with the same
     * properties and with {@code stringseq} and {@code string} replaced by the sort and
     * its element sort. The copies are only read by reflection, so a slip in one of them,
     * such as {@code INT} for {@code INTSEQ}, would otherwise still yield valid operators.
     * The reference is {@code stringseq} because its element sort, unlike {@code int}
     * and {@code bool}, plays no other role in the signature.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testSignatureConsistency() {
        var reference = Sort.STRINGSEQ;
        int count = 0;
        for (var sort : Sort.values()) {
            if (!sort.isSequence()) {
                continue;
            }
            var elementSort = sort.getElementSort();
            assert elementSort != null;
            var expected = opProfiles(reference, s -> s == reference
                ? sort
                : s == Sort.STRING
                    ? elementSort
                    : s);
            assertEquals(expected, opProfiles(sort, s -> s), sort.getName());
            count++;
        }
        assertEquals(5, count);
    }

    /**
     * Returns the properties of the operators of a sequence sort that its signature
     * determines, per operator name, with the sorts as given by a translation.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static Map<String,String> opProfiles(Sort sort,
                                                 UnaryOperator<Sort> sorts) {
        var result = new TreeMap<String,String>();
        for (var opValue : sort.getOpValues()) {
            var op = opValue.getOperator();
            assertSame(sort, op.getDeclaringSort(), op.toString());
            var profile = String
                .format("%s -> %s, kind %s, symbol %s, enumerator %b, varargs %b, zeroargs %b",
                        op.getParamSorts().stream().map(sorts).toList(),
                        sorts.apply(op.getResultSort()), op.getKind(),
                        op.hasSymbol()
                            ? op.getSymbol()
                            : "-",
                        op.isEnumerator(), op.isVarArgs(), op.isZeroArgs());
            assertNull(result.put(op.getName(), profile), op.toString());
        }
        return result;
    }

    /**
     * The sequence sorts other than {@code intseq}, with their element sorts, their
     * sequence types, a constant of two elements, its value in the default family and
     * the elements of that value, a constant of one element and their error symbols.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private record Case(Sort sort, Sort elementSort, Class<?> seqType, String two, Seq<?> twoValue,
                        String one, String error) {
        // no body
    }

    /** The cases for the sequence sorts other than {@code intseq}. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static final List<Case> CASES = List
        .of(new Case(Sort.REALSEQ, Sort.REAL, RealSeq.class, "[1.5, -2.0]", RealSeq.of(1.5, -2.0),
            "[3.0]", "NaRS"),
            new Case(Sort.STRINGSEQ, Sort.STRING, StringSeq.class, "[\"a\", \"b\"]",
                StringSeq.of("a", "b"), "[\"c\"]", "NaSS"),
            new Case(Sort.BOOLSEQ, Sort.BOOL, BoolSeq.class, "[true, false]",
                BoolSeq.of(true, false), "[true]", "NaBS"));

    /** The constants of the other sequence sorts are bracketed lists of their elements. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherConstants() throws FormatException {
        for (var c : CASES) {
            var sort = c.sort();
            var two = sort.createConstant(c.two());
            assertSame(sort, two.getSort());
            assertEquals(2, two.getSeqRepr().size());
            for (var elem : two.getSeqRepr()) {
                assertSame(c.elementSort(), elem.getSort());
            }
            assertEquals(c.two(), two.getSymbol());
            assertFalse(two.isError());
            assertNotEquals(two, sort.createConstant(c.one()));
            var empty = sort.createConstant("[]");
            assertEquals("[]", empty.getSymbol());
            assertEquals(empty, sort.getDefaultValue());
            assertNotEquals(empty, Sort.INTSEQ.getDefaultValue());
            var error = sort.createConstant(c.error());
            assertTrue(error.isError());
            assertSame(Constant.error(sort), error);
            assertTrue(sort.denotesValue(c.one()));
            assertTrue(sort.denotesValue(c.error()));
            assertFalse(sort.denotesValue("[1, 2.0]"));
            assertFalse(sort.denotesValue(Sort.INTSEQ.getErrorSymbol()));
        }
        // elements of the wrong sort
        for (var symbol : List.of("[1]", "[\"a\"]", "[true]", "[1.0, 1]")) {
            assertThrows(FormatException.class, () -> Sort.REALSEQ.createConstant(symbol), symbol);
        }
        for (var symbol : List.of("[1]", "[1.0]", "[true]", "[a]")) {
            assertThrows(FormatException.class, () -> Sort.STRINGSEQ.createConstant(symbol),
                         symbol);
        }
        for (var symbol : List.of("[1]", "[\"true\"]", "[True]", "[true, 1]")) {
            assertThrows(FormatException.class, () -> Sort.BOOLSEQ.createConstant(symbol), symbol);
        }
    }

    /** Expressions over the other sequence sorts are typed by the sorts of their operators. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherTyping() throws FormatException {
        for (var c : CASES) {
            var sort = c.sort();
            var elem = c.elementSort();
            var prefix = sort.getName() + ":";
            assertSame(sort, parse(c.two()).getSort(), c.two());
            assertInstanceOf(Constant.class, parse(c.two()));
            assertSame(sort, parse(prefix + "[]").getSort());
            assertSame(sort, parse(prefix + c.one()).getSort());
            assertSame(Sort.INT, parse("size(" + c.two() + ")").getSort());
            assertSame(elem, parse("at(" + c.two() + ", 0)").getSort());
            assertSame(sort, parse("append(" + c.two() + ", at(" + c.one() + ", 0))").getSort());
            assertSame(sort,
                       parse("replace(" + c.two() + ", 0, at(" + c.one() + ", 0))").getSort());
            assertSame(sort, parse("concat(" + c.two() + ", " + c.one() + ")").getSort());
            assertSame(sort, parse(c.two() + " + " + c.one()).getSort());
            assertSame(Sort.BOOL, parse(c.two() + " == " + c.one()).getSort());
            assertSame(Sort.BOOL, parse(c.two() + " != " + c.one()).getSort());
            assertSame(sort, parse(prefix + "append(p, c)").getSort());
            // an empty sequence takes its sort from the context
            assertSame(sort, parse("[] + " + c.one()).getSort());
            assertSame(Sort.BOOL, parse(c.one() + " == []").getSort());
            assertSame(sort, parse("append([], at(" + c.one() + ", 0))").getSort());
        }
        assertSame(Sort.REALSEQ, parse("append([], 2.0)").getSort());
        assertSame(Sort.STRINGSEQ, parse("append([], \"a\")").getSort());
        assertSame(Sort.BOOLSEQ, parse("append([], true)").getSort());
        assertSame(Sort.INTSEQ, parse("append([], 2)").getSort());
    }

    /** Ill-typed expressions over the other sequence sorts are rejected. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherTypingErrors() {
        for (var text : List
            .of("realseq:[1]", "intseq:[1.0]", "stringseq:[true]", "boolseq:[\"a\"]", "[1, 2.0]",
                "[\"a\", true]", "[true, 1]", "realseq:[1.0, 2]", "append([1.0], 1)",
                "append([\"a\"], true)", "append([true], \"a\")", "[1.0] + [1]", "[true] == [1]",
                "[\"a\"] + \"b\"", "at([true], true)", "[1.0] < [2.0]", "realseq:intseq:[]",
                "-[1.0]")) {
            assertThrows(FormatException.class, () -> parse(text),
                         () -> "Expression '%s' should not be typeable".formatted(text));
        }
        // with four sequence sorts, the context does not always decide the sort of []
        for (var text : List.of("[]", "size([])", "[] == []", "[] + []")) {
            assertThrows(FormatException.class, () -> parse(text),
                         () -> "Expression '%s' should not be typeable".formatted(text));
        }
    }

    /** An expression over the other sequence sorts is printed in a form that parses back to it. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherPrinting() throws FormatException {
        for (var c : CASES) {
            for (var text : List
                .of(c.two(), c.sort().getName() + ":[]", "append(" + c.two() + ", at(" + c.one()
                    + ", 0))", c.two() + " + " + c.one(), "size(" + c.one() + ") + 1",
                    c.two() + " == " + c.one())) {
                var expr = parse(text);
                assertEquals(expr,
                             Expression.parse(expr.toParseString()).toExpression(expr.getSort()),
                             text);
                assertEquals(expr,
                             Expression.parse(expr.toDisplayString()).toExpression(expr.getSort()),
                             text);
            }
            assertEquals(c.two(), parse(c.two()).toDisplayString());
        }
    }

    /** The operators of the other sequence sorts work in the default and big families. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherDefaultAndBigFamilies() throws Exception {
        for (var c : CASES) {
            var sort = c.sort();
            var defaultFamily = AlgebraFamily.DEFAULT;
            var algebra = defaultFamily.getAlgebra(sort);
            var two = defaultFamily.toValue(parse(c.two()));
            assertEquals(c.twoValue(), two);
            assertTrue(algebra.isValidValue(two));
            assertFalse(algebra.isValidValue(IntSeq.of()));
            assertEquals(c.twoValue().value(1),
                         defaultFamily.toValue(parse("at(" + c.two() + ", 1)")));
            assertEquals(c.two(), algebra.toSymbol(two));
            assertEquals(parse(c.two()), algebra.toTerm(two));
            assertSame(two, algebra.toValueFromJava(two));
            assertThrows(IllegalArgumentException.class,
                         () -> algebra.toValueFromJava(IntSeq.of(1)));
            for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
                var familyAlgebra = family.getAlgebra(sort);
                var value = family.toValue(parse(c.two()));
                assertTrue(familyAlgebra.isValidValue(value), family + " " + c.two());
                assertEquals(c.twoValue(), familyAlgebra.toJavaValue(value));
                assertEquals(value, familyAlgebra.toValueFromJava(c.twoValue()));
                var size = (Number) family.toValue(parse("size(" + c.two() + ")"));
                assertEquals(2, size.intValue());
                // the two elements of c.two(), taken apart and put together again
                var rebuilt = "append(" + c.sort().getName() + ":[], at(" + c.two() + ", 0)) + []"
                    + " + replace(" + c.one() + ", 0, at(" + c.two() + ", 1))";
                assertEquals(value, family.toValue(parse(rebuilt)));
                assertEquals(true, family.toValue(parse(c.two() + " == " + c.two())));
                assertEquals(false, family.toValue(parse(c.two() + " == " + c.one())));
                assertEquals(true, family.toValue(parse(c.two() + " != " + c.one())));
                // sequences of different length are not equal
                assertEquals(false,
                             family.toValue(parse(c.two() + " == " + c.two() + " + " + c.two())));
                assertEquals(c.two(), familyAlgebra.toSymbol(value));
                checkError(family, c.elementSort(), "at(" + c.one() + ", 1)");
                checkError(family, sort, "replace(" + c.one() + ", -1, at(" + c.one() + ", 0))");
            }
        }
        // the values of the big family
        var big = AlgebraFamily.BIG;
        assertEquals(new BigDecimal("1.5"), big.toValue(parse("at([1.5, -2.0], 0)")));
        assertEquals("b", big.toValue(parse("at([\"a\", \"b\"], 1)")));
        assertEquals(false, big.toValue(parse("at([true, false], 1)")));
    }

    /**
     * Equality on sequences of reals has the tolerance of equality on reals,
     * whereas the values themselves are compared exactly.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testRealSeqTolerance() throws FormatException {
        // per family, a number that differs from 1.0 by less than the tolerance of that family
        var nearOne = Map
            .of(AlgebraFamily.DEFAULT, "1.00000001", AlgebraFamily.BIG,
                "1.0000000000000000000000000000001");
        for (var e : nearOne.entrySet()) {
            var family = e.getKey();
            var near = e.getValue();
            var name = family.name();
            assertEquals(true, family.toValue(parse("1.0 == " + near)), name);
            assertEquals(true, family.toValue(parse("[1.0, 2.0] == [" + near + ", 2.0]")), name);
            assertEquals(false, family.toValue(parse("[1.0, 2.0] != [" + near + ", 2.0]")), name);
            assertEquals(false, family.toValue(parse("[1.0, 2.0] == [1.1, 2.0]")), name);
            assertEquals(true, family.toValue(parse("[1.0, 2.0] != [1.1, 2.0]")), name);
            // sequences of different length are not equal
            assertEquals(false, family.toValue(parse("[1.0] == [" + near + ", 2.0]")), name);
            assertEquals(true, family.toValue(parse("[1.0] != [" + near + ", 2.0]")), name);
            assertEquals(false, family.toValue(parse("realseq:[] == [1.0]")), name);
            // the values themselves are compared exactly
            assertNotEquals(family.toValue(parse("[1.0]")), family.toValue(parse("[" + near + "]")),
                            name);
        }
    }

    /** In the point and term families the other sequence sorts behave like {@code intseq}. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherPointAndTermFamilies() throws Exception {
        for (var c : CASES) {
            var sort = c.sort();
            var point = AlgebraFamily.POINT;
            var pointAlgebra = (PointAlgebra<?>) point.getAlgebra(sort);
            var pointValue = pointAlgebra.getPointValue();
            assertEquals(0, ((Seq<?>) pointValue).size());
            assertTrue(c.seqType().isInstance(pointValue));
            assertSame(pointValue, point.toValue(parse(c.two())));
            assertSame(((PointAlgebra<?>) point.getAlgebra(c.elementSort())).getPointValue(),
                       point.toValue(parse("at(" + c.two() + ", 7)")));
            for (var op : sort.getOpValues()) {
                var operator = op.getOperator();
                if (operator.isEnumerator()) {
                    // elems is not computed by the algebra, see SequenceElemsTest
                    continue;
                }
                var args = operator
                    .getParamSorts()
                    .stream()
                    .map(s -> (Object) ((PointAlgebra<?>) point.getAlgebra(s)).getPointValue())
                    .toList();
                var result = ((PointAlgebra<?>) point.getAlgebra(operator.getResultSort()))
                    .getPointValue();
                assertSame(result, point.getOperation(operator).apply(args), operator.toString());
            }
            assertEquals(sort.getDefaultValue(), pointAlgebra.toTerm(pointValue));

            var term = AlgebraFamily.TERM;
            var termAlgebra = term.getAlgebra(sort);
            for (var text : List
                .of(c.two(), c.two() + " + " + c.one(), "append(" + c.one() + ", at(" + c.two()
                    + ", 0))")) {
                var expr = parse(text);
                var value = term.toValue(expr);
                assertEquals(expr, value, text);
                assertTrue(termAlgebra.isValidValue(value), text);
                assertEquals(AlgebraFamily.DEFAULT.toValue(expr), termAlgebra.toJavaValue(value),
                             text);
            }
            assertEquals(parse(c.two()), termAlgebra.toValueFromJava(c.twoValue()));
        }
    }

    /** Every family converts a constant of the other sequence sorts to a value and back. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherConstantRoundTrip() throws FormatException {
        for (var c : CASES) {
            var sort = c.sort();
            for (var family : List
                .of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG, AlgebraFamily.TERM)) {
                var algebra = family.getAlgebra(sort);
                for (var symbol : List.of("[]", c.one(), c.two())) {
                    var constant = sort.createConstant(symbol);
                    var value = family.toValue(constant);
                    assertTrue(algebra.isValidValue(value), symbol);
                    assertEquals(constant, algebra.toTerm(value), symbol);
                    assertEquals(symbol, algebra.toSymbol(value), symbol);
                }
                var error = family.toValue(Constant.error(sort));
                assertTrue(algebra.isErrorValue(error));
                assertEquals(Constant.error(sort), algebra.toTerm(error));
                assertEquals(c.error(), algebra.toSymbol(error));
            }
        }
    }

    /** A sequence constant is a bracketed list of constants of the element sort. */
    @Test
    public void testConstants() throws FormatException {
        var c123 = Sort.INTSEQ.createConstant("[1, 2, 3]");
        assertSame(Sort.INTSEQ, c123.getSort());
        assertEquals(List.of(Constant.instance(1), Constant.instance(2), Constant.instance(3)),
                     c123.getSeqRepr());
        assertEquals("[1, 2, 3]", c123.getSymbol());
        assertFalse(c123.isError());
        // spacing does not matter, and is not kept
        assertEquals(c123, Sort.INTSEQ.createConstant("[1,2,  3 ]"));
        assertEquals(c123.hashCode(), Sort.INTSEQ.createConstant("[1,2,3]").hashCode());
        assertEquals("[1, 2, 3]", Sort.INTSEQ.createConstant(" [1,2,3]").getSymbol());
        assertNotEquals(c123, Sort.INTSEQ.createConstant("[1, 3, 2]"));
        // negative elements
        assertEquals(List.of(Constant.instance(-1), Constant.instance(0)),
                     Sort.INTSEQ.createConstant("[-1, 0]").getSeqRepr());
        // the empty sequence
        var empty = Sort.INTSEQ.createConstant("[]");
        assertEquals(IntSeqSignature.EMPTY, empty);
        assertEquals("[]", empty.getSymbol());
        assertFalse(empty.isError());
        assertEquals(empty, Sort.INTSEQ.getDefaultValue());
        // the error value
        var error = Sort.INTSEQ.createConstant("NaIS");
        assertTrue(error.isError());
        assertSame(Constant.error(Sort.INTSEQ), error);
        assertTrue(Sort.INTSEQ.denotesValue("[1]"));
        assertTrue(Sort.INTSEQ.denotesValue("NaIS"));
    }

    /** Symbols that do not denote a sequence constant are rejected. */
    @Test
    public void testConstantErrors() {
        for (var symbol : List
            .of("1", "", "[1", "1]", "[1,]", "[,1]", "[1 2]", "[1, 2.0]", "[1.0]", "[true]",
                "[\"a\"]", "[x]", "[1+1]", "[NaI]", "[[1]]", "intseq:[1]", "append([1], 2)",
                "[1] + [2]", "[1], [2]", "NaI")) {
            assertThrows(FormatException.class, () -> Sort.INTSEQ.createConstant(symbol),
                         () -> "Symbol '%s' should not denote a sequence".formatted(symbol));
            assertFalse(Sort.INTSEQ.denotesValue(symbol), symbol);
        }
        // the constants of the other sorts are not affected by the brackets
        assertThrows(FormatException.class, () -> Sort.INT.createConstant("[1]"));
        assertThrows(FormatException.class, () -> Sort.STRING.createConstant("[]"));
    }

    /** Expressions over sequences are typed by the sorts of their operators. */
    @Test
    public void testTyping() throws FormatException {
        assertSame(Sort.INTSEQ, parse("[1, 2, 3]").getSort());
        assertInstanceOf(Constant.class, parse("[1, 2, 3]"));
        assertSame(Sort.INTSEQ, parse("intseq:[]").getSort());
        assertSame(Sort.INTSEQ, parse("intseq:[4]").getSort());
        assertSame(Sort.INT, parse("size([1, 2, 3])").getSort());
        assertSame(Sort.INT, parse("at([1, 2, 3], 0)").getSort());
        assertSame(Sort.INTSEQ, parse("append([1], 2)").getSort());
        assertSame(Sort.INTSEQ, parse("replace([1], 0, 2)").getSort());
        assertSame(Sort.INTSEQ, parse("concat([1], [2])").getSort());
        assertSame(Sort.INTSEQ, parse("[1] + [2]").getSort());
        assertSame(Sort.BOOL, parse("[1] == [2]").getSort());
        assertSame(Sort.BOOL, parse("[1] != [2]").getSort());
        assertSame(Sort.INTSEQ, parse("intseq:append([1], 2)").getSort());
        // arguments of unknown sort take the sorts of the operator, which is ambiguous
        // between the sequence sorts without a prefix
        assertThrows(FormatException.class, () -> parse("append(p, c)"));
        assertSame(Sort.INTSEQ, parse("intseq:append(p, c)").getSort());
        // an empty sequence takes its sort from the context
        assertSame(Sort.INTSEQ, parse("append([], 2)").getSort());
        assertSame(Sort.INTSEQ, parse("[] + [1]").getSort());
        assertSame(Sort.BOOL, parse("[1] == []").getSort());
        // nested operators
        assertSame(Sort.INT, parse("at(append([1], 2), size([1]))").getSort());
        assertSame(Sort.INT, parse("at([1, 2], 0) + size([1])").getSort());
        // the string operators with the same name or symbol are still there
        assertSame(Sort.STRING, parse("\"a\" + \"b\"").getSort());
        assertSame(Sort.STRING, parse("concat(\"a\", \"b\")").getSort());
        assertSame(Sort.INT, parse("1 + 2").getSort());
    }

    /** Ill-typed expressions over sequences are rejected. */
    @Test
    public void testTypingErrors() {
        for (var text : List
            .of("int:[]", "int:[1]", "string:[]", "at([1], [1])", "append([1], \"a\")",
                "append([1], 1.0)", "append(1, [1])", "replace([1], 0)", "size(1)", "size([1], 2)",
                "[1] + 2", "[1] + \"a\"", "[1] == 1", "[1] < [2]", "[1, x + 1.0]", "[1, 2.0]",
                "intseq:[true]", "intseq:intseq:[]", "[1", "-[1]")) {
            assertThrows(FormatException.class, () -> parse(text),
                         () -> "Expression '%s' should not be typeable".formatted(text));
        }
    }

    /** A sequence expression is printed in a form that parses back to it. */
    @Test
    public void testPrinting() throws FormatException {
        for (var text : List
            .of("[1, 2, 3]", "[]", "[-1]", "append([1], 2)", "at([1, 2], 0)", "[1] + [2]",
                "replace([1, 2], 1, 5)", "size([1]) + 1", "[1] == [1, 2]")) {
            // the empty sequence on its own needs its sort
            var expr = text.equals("[]")
                ? parse("intseq:[]")
                : parse(text);
            assertEquals(expr, Expression.parse(expr.toParseString()).toExpression(expr.getSort()),
                         text);
            assertEquals(expr,
                         Expression.parse(expr.toDisplayString()).toExpression(expr.getSort()),
                         text);
        }
        assertEquals("[1, 2, 3]", parse("[1,2,3]").toDisplayString());
        assertEquals("[]", parse("intseq:[]").toDisplayString());
    }

    /** The operators yield the expected sequences in the default family. */
    @Test
    public void testDefaultFamily() throws Exception {
        var family = AlgebraFamily.DEFAULT;
        assertEquals(IntSeq.of(1, 2, 3), family.toValue(parse("[1, 2, 3]")));
        assertEquals(IntSeq.of(), family.toValue(parse("intseq:[]")));
        assertEquals(3, family.toValue(parse("size([1, 2, 3])")));
        assertEquals(0, family.toValue(parse("size(intseq:[])")));
        assertEquals(2, family.toValue(parse("at([1, 2, 3], 1)")));
        assertEquals(IntSeq.of(1, 2), family.toValue(parse("append([1], 2)")));
        assertEquals(IntSeq.of(2), family.toValue(parse("append([], 2)")));
        assertEquals(IntSeq.of(5, 2, 3), family.toValue(parse("replace([1, 2, 3], 0, 5)")));
        assertEquals(IntSeq.of(1, 2, 5), family.toValue(parse("replace([1, 2, 3], 2, 5)")));
        assertEquals(IntSeq.of(1, 2, 3), family.toValue(parse("[1] + [2, 3]")));
        assertEquals(IntSeq.of(1), family.toValue(parse("concat([1], [])")));
        assertEquals(true, family.toValue(parse("[1, 2] == append([1], 2)")));
        assertEquals(false, family.toValue(parse("[1, 2] == [2, 1]")));
        assertEquals(true, family.toValue(parse("[1, 2] != [1]")));
        assertEquals(false, family.toValue(parse("append([], 1) != [1]")));
        // the operands are not modified
        var algebra = family.getAlgebra(Sort.INTSEQ);
        var seq = IntSeq.of(1, 2);
        assertEquals(IntSeq.of(1, 2, 3),
                     family.getOperation(IntSeqSignature.Op.APPEND.getOperator()).apply(List.of(seq, 3)));
        assertEquals(IntSeq.of(1, 2), seq);
        // conversions
        assertTrue(algebra.isValidValue(seq));
        assertFalse(algebra.isValidValue(List.of(1, 2)));
        assertFalse(algebra.isValidValue(1));
        assertEquals("[1, 2]", algebra.toSymbol(seq));
        assertEquals("[]", algebra.toSymbol(IntSeq.of()));
        assertEquals(parse("[1, 2]"), algebra.toTerm(seq));
        assertSame(seq, algebra.toValueFromJava(seq));
        assertSame(seq, algebra.toJavaValue(seq));
        assertThrows(IllegalArgumentException.class, () -> algebra.toValueFromJava(List.of(1)));
    }

    /**
     * A position out of range yields the error value of the result sort of the
     * operator, and an error among the arguments is passed on.
     */
    @Test
    public void testErrorValues() throws FormatException {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            checkError(family, Sort.INT, "at([1, 2], 2)");
            checkError(family, Sort.INT, "at([1, 2], -1)");
            checkError(family, Sort.INT, "at(intseq:[], 0)");
            checkError(family, Sort.INTSEQ, "replace([1, 2], 2, 0)");
            checkError(family, Sort.INTSEQ, "replace(intseq:[], 0, 0)");
            checkError(family, Sort.INTSEQ, "append([1], 1/0)");
            checkError(family, Sort.INT, "size(replace([1], 1, 1))");
            checkError(family, Sort.BOOL, "[1] == append([1], 1/0)");
        }
        // a position beyond the range of int, which only the big family can express
        checkError(AlgebraFamily.BIG, Sort.INT, "at([1, 2], 10000000000 * 10000000000)");
    }

    /** Checks that an expression evaluates to the error value of a given sort. */
    private void checkError(AlgebraFamily family, Sort sort, String text) throws FormatException {
        var value = family.toValue(parse(text));
        var error = assertInstanceOf(ErrorValue.class, value, text);
        assertSame(sort, error.getSort(), text);
    }

    /** In the big family a sequence holds the values of that family. */
    @Test
    public void testBigFamily() throws FormatException {
        var family = AlgebraFamily.BIG;
        var algebra = family.getAlgebra(Sort.INTSEQ);
        var seq = family.toValue(parse("[1, 2, 3]"));
        assertTrue(algebra.isValidValue(seq));
        assertFalse(algebra.isValidValue(IntSeq.of(1, 2, 3)));
        assertFalse(AlgebraFamily.DEFAULT.getAlgebra(Sort.INTSEQ).isValidValue(seq));
        assertEquals(seq, family.toValue(parse("append([1, 2], 3)")));
        assertEquals(seq.hashCode(), family.toValue(parse("[1] + [2, 3]")).hashCode());
        assertNotEquals(seq, family.toValue(parse("[1, 2]")));
        assertEquals(BigInteger.valueOf(3), family.toValue(parse("size([1, 2, 3])")));
        assertEquals(BigInteger.TWO, family.toValue(parse("at([1, 2, 3], 1)")));
        assertEquals(family.toValue(parse("[5, 2, 3]")),
                     family.toValue(parse("replace([1, 2, 3], 0, 5)")));
        assertEquals(true, family.toValue(parse("[1, 2] == append([1], 2)")));
        assertEquals(true, family.toValue(parse("[1, 2] != [1]")));
        // elements beyond the range of int
        var large = "[100000000000000000000, -1]";
        assertEquals(new BigInteger("100000000000000000000"),
                     family.toValue(parse("at(" + large + ", 0)")));
        assertEquals(large, algebra.toSymbol(family.toValue(parse(large))));
        // conversions
        assertEquals("[1, 2, 3]", algebra.toSymbol(seq));
        assertEquals(parse("[1, 2, 3]"), algebra.toTerm(seq));
        assertEquals(IntSeq.of(1, 2, 3), algebra.toJavaValue(seq));
        assertEquals(seq, algebra.toValueFromJava(IntSeq.of(1, 2, 3)));
        assertThrows(IllegalArgumentException.class, () -> algebra.toValueFromJava(List.of(1)));
    }

    /** In the point family every sequence expression has the same value. */
    @Test
    public void testPointFamily() throws Exception {
        var family = AlgebraFamily.POINT;
        var algebra = (PointAlgebra<?>) family.getAlgebra(Sort.INTSEQ);
        var point = algebra.getPointValue();
        assertEquals(IntSeq.of(), point);
        assertTrue(algebra.isValidValue(point));
        assertSame(point, family.toValue(parse("[1, 2, 3]")));
        assertSame(point, family.toValue(parse("append([1], 2)")));
        var intPoint = ((PointAlgebra<?>) family.getAlgebra(Sort.INT)).getPointValue();
        var boolPoint = ((PointAlgebra<?>) family.getAlgebra(Sort.BOOL)).getPointValue();
        assertSame(intPoint, family.toValue(parse("size([1, 2, 3])")));
        assertSame(intPoint, family.toValue(parse("at([1, 2, 3], 7)")));
        assertSame(boolPoint, family.toValue(parse("[1] == [2]")));
        // the operations themselves
        for (var op : IntSeqSignature.Op.values()) {
            var operator = op.getOperator();
            if (operator.isEnumerator()) {
                // elems is not computed by the algebra, see SequenceElemsTest
                continue;
            }
            var args = operator
                .getParamSorts()
                .stream()
                .map(s -> (Object) ((PointAlgebra<?>) family.getAlgebra(s)).getPointValue())
                .toList();
            var result = ((PointAlgebra<?>) family.getAlgebra(operator.getResultSort()))
                .getPointValue();
            assertSame(result, family.getOperation(operator).apply(args), operator.toString());
        }
        assertEquals(IntSeqSignature.EMPTY, algebra.toTerm(point));
        assertEquals("[]", algebra.toSymbol(point));
        assertSame(point, algebra.toValueFromJava(IntSeq.of(1)));
        assertSame(point, algebra.toJavaValue(point));
    }

    /** In the term family the operators build terms. */
    @Test
    public void testTermFamily() throws FormatException {
        var family = AlgebraFamily.TERM;
        var algebra = family.getAlgebra(Sort.INTSEQ);
        for (var text : List
            .of("[1, 2, 3]", "append([1], 2)", "replace([1, 2], 0, 3)", "[1] + [2]",
                "concat(append([1], 2), [3])")) {
            var expr = parse(text);
            var value = family.toValue(expr);
            assertEquals(expr, value, text);
            assertTrue(algebra.isValidValue(value), text);
            assertEquals(expr, algebra.toTerm(value), text);
            assertEquals(AlgebraFamily.DEFAULT.toValue(expr), algebra.toJavaValue(value), text);
        }
        assertEquals(parse("size([1, 2])"), family.toValue(parse("size([1, 2])")));
        assertEquals(parse("at([1, 2], 0)"), family.toValue(parse("at([1, 2], 0)")));
        assertEquals(parse("[1] == [2]"), family.toValue(parse("[1] == [2]")));
        assertEquals(parse("[1] != [2]"), family.toValue(parse("[1] != [2]")));
        assertFalse(algebra.isValidValue(parse("size([1, 2])")));
        assertFalse(algebra.isValidValue(IntSeq.of(1)));
        assertEquals(parse("[1, 2]"), algebra.toValueFromJava(IntSeq.of(1, 2)));
        assertEquals("append([1], 2)", algebra.toSymbol(parse("append([1], 2)")));
    }

    /**
     * A user operation with the name of a built-in operation on sequences hides it in
     * a call that both can type, which is one with arguments of unknown sort, and is
     * given a warning for that when the user classes are checked.
     */
    @Test
    public void testHidingUserOperation() throws FormatException {
        // this user type has an operation append, and no other one with such a name
        var names = List.of(QualName.parse("nl.utwente.groove.test.algebra.user.UserTypePoly"));
        var check = UserSignature.checkUserClass(names);
        var warnings = new ArrayList<String>();
        for (var error : check.getErrors()) {
            assertEquals(Severity.WARNING, error.getSeverity(), error.toString());
            warnings.add(error.toString());
        }
        assertEquals(1, warnings.size(), warnings.toString());
        var warning = warnings.get(0);
        assertTrue(warning.contains("'append'"), warning);
        assertTrue(warning.contains("'intseq:append'"), warning);
        UserSignature.setUserClass(names);
        try {
            assertSame(Sort.USER, parse("append(p, c)").getSort());
            // a prefix asks for the built-in operator, and known sorts decide as ever
            assertSame(Sort.INTSEQ, parse("intseq:append(p, c)").getSort());
            assertSame(Sort.INTSEQ, parse("append([1], c)").getSort());
            assertSame(Sort.USER, parse("user:append(p, c)").getSort());
            // a sort that the context requires decides as the prefix does:
            // the user operation does not yield a sequence, so it hides nothing there
            var tree = Expression.parse("append(p, c)");
            assertSame(Sort.INTSEQ, tree.toExpression(Sort.INTSEQ).getSort());
            assertSame(Sort.USER, tree.toExpression(Sort.USER).getSort());
            assertSame(Sort.USERSEQ,
                       Expression.parse("append(ps, p)").toExpression(Sort.USERSEQ).getSort());
        } finally {
            UserSignature.setUserClass(Collections.emptyList());
        }
    }

    /**
     * The test of an expression of which the context is not known yet asks that
     * there is a typing of the required sort, not that there is one only: the sorts
     * of the fields decide that later. A user operation hides nothing in that test.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testCheckSort() throws FormatException {
        var names = List.of(QualName.parse("nl.utwente.groove.test.algebra.user.UserTypePoly"));
        for (boolean loaded : new boolean[] {false, true}) {
            UserSignature.setUserClass(loaded
                ? names
                : Collections.emptyList());
            try {
                // one typing for every sequence sort, all of sort int
                Expression.parse("size(a.xs)").checkSort(Sort.INT);
                Expression.parse("a.x == a.y").checkSort(Sort.BOOL);
                // an operator that a user operation of that name would hide
                Expression.parse("append(a.xs, a.x)").checkSort(Sort.USERSEQ);
                Expression.parse("append(a.xs, a.x)").checkSort(Sort.INTSEQ);
                Expression.parse("size(append(a.xs, a.x))").checkSort(Sort.INT);
                // what no sorts of the fields can repair is an error
                for (var text : List.of("size(a.xs)", "append(a.xs, 1)", "a.x + \"a\"")) {
                    assertThrows(FormatException.class,
                                 () -> Expression.parse(text).checkSort(Sort.STRINGSEQ), text);
                }
                assertThrows(FormatException.class,
                             () -> Expression.parse("append(a.xs, 1)").checkSort(Sort.USERSEQ));
                // the unique typing is asked where the context is known, as ever
                assertThrows(FormatException.class,
                             () -> Expression.parse("size(a.xs)").toExpression(Sort.INT));
            } finally {
                UserSignature.setUserClass(Collections.emptyList());
            }
        }
    }

    /** Every family converts a sequence constant to a value and back. */
    @Test
    public void testConstantRoundTrip() throws FormatException {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG, AlgebraFamily.TERM)) {
            var algebra = family.getAlgebra(Sort.INTSEQ);
            for (var symbol : List.of("[]", "[0]", "[1, -2, 3]")) {
                var constant = Sort.INTSEQ.createConstant(symbol);
                var value = family.toValue(constant);
                assertTrue(algebra.isValidValue(value), symbol);
                assertEquals(constant, algebra.toTerm(value), symbol);
                assertEquals(symbol, algebra.toSymbol(value), symbol);
            }
            var error = family.toValue(Constant.error(Sort.INTSEQ));
            assertTrue(algebra.isErrorValue(error));
            assertEquals(Constant.error(Sort.INTSEQ), algebra.toTerm(error));
            assertEquals("NaIS", algebra.toSymbol(error));
        }
    }

    /** Parses an expression without free variables. */
    private Expression parse(String text) throws FormatException {
        return Expression.parse(text).toExpression();
    }
}
