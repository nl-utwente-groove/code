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

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
import nl.utwente.groove.annotation.IntSeq;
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
        assertNull(Sort.USER.getSeqSort());
        assertSame(Sort.INTSEQ, Sort.toSort("intseq"));
        assertSame(Sort.INTSEQ, Sort.toSort(IntSeq.class));
        // the new sorts come after the existing ones, whose ordinals feed hash codes
        assertEquals(5, Sort.INTSEQ.ordinal());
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
        // arguments of unknown sort take the sorts of the operator
        assertSame(Sort.INTSEQ, parse("append(p, c)").getSort());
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
                "[1] + 2", "[1] + \"a\"", "[1] == 1", "[1] < [2]", "[1, x]", "[1, 2.0]", "[true]",
                "intseq:intseq:[]", "[1", "-[1]")) {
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
        } finally {
            UserSignature.setUserClass(Collections.emptyList());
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
