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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.ErrorValue;
import nl.utwente.groove.algebra.JavaUserAlgebra;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.SortMap;
import nl.utwente.groove.annotation.BoolSeq;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.RealSeq;
import nl.utwente.groove.annotation.StringSeq;
import nl.utwente.groove.test.algebra.user.UserTypeBag;
import nl.utwente.groove.test.algebra.user.UserTypePoly;
import nl.utwente.groove.test.algebra.user.UserTypeSeqPair;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests user operations with sequences of a system sort in any position (gh #942):
 * as a parameter that is not the last, as a result, as a field of a user type that is
 * not the last, as the operator of the name of a sequence-valued field, and as a single
 * argument for the variable argument tail of an operator as a whole.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public class SequencePositionTest {
    /** Loads the user classes of this test. */
    @BeforeEach
    public void setUp() {
        UserSignature
            .setUserClass(Stream
                .of("UserTypePoly", "UserTypeBag", "UserOpsSeq", "UserTypeSeqPair",
                    "UserOpsSeqAny", "UserTypeStack", "UserTypeQueue")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /**
     * A sequence in another position than the last parameter is a parameter of the
     * sequence sort, and a sequence result gives the operator the sequence sort;
     * an operator with a tail of system values takes the sequence sort in the position
     * of the tail, if the argument there is the only one.
     */
    @Test
    public void testOperators() {
        var pick = operator("pick");
        assertEquals(Sort.INT, pick.getResultSort());
        assertEquals(List.of(Sort.INTSEQ, Sort.INT), pick.getParamSorts());
        assertFalse(pick.hasTail());
        assertNull(pick.getTailSeqSort());
        var evens = operator("evens");
        assertEquals(Sort.INTSEQ, evens.getResultSort());
        assertEquals(List.of(Sort.INT), evens.getParamSorts());
        assertFalse(evens.hasTail());
        var merge = operator("merge");
        assertEquals(Sort.INTSEQ, merge.getResultSort());
        assertEquals(List.of(Sort.INTSEQ, Sort.INT), merge.getParamSorts());
        assertTrue(merge.hasTail());
        assertEquals(Sort.INTSEQ, merge.getTailSeqSort());
        // the sequence results of the other system sorts
        assertEquals(Sort.REALSEQ, operator("halves").getResultSort());
        assertEquals(Sort.STRINGSEQ, operator("split").getResultSort());
        assertEquals(Sort.BOOLSEQ, operator("flip").getResultSort());
        // a constructor with a sequence-valued field that is not the last
        var pair = operator("UserTypeSeqPair");
        assertEquals(Sort.USER, pair.getResultSort());
        assertEquals(List.of(Sort.INTSEQ, Sort.INT), pair.getParamSorts());
        assertTrue(pair.hasTail());
        assertEquals(Sort.INTSEQ, pair.getTailSeqSort());
        assertEquals(Sort.INT, pair.getParamSort(3));
        // the tail as a whole
        var horner = operator("horner");
        assertEquals(Sort.INTSEQ, horner.getTailSeqSort());
        assertTrue(horner.isWholeTail(1, 2));
        assertFalse(horner.isWholeTail(0, 2));
        assertFalse(horner.isWholeTail(1, 3));
        assertFalse(horner.isWholeTail(2, 3));
        assertEquals(Sort.REALSEQ, operator("total").getTailSeqSort());
        assertEquals(Sort.BOOLSEQ, operator("all").getTailSeqSort());
        assertEquals(Sort.STRINGSEQ, operator("join").getTailSeqSort());
        // the element sort at any position of the tail
        assertTrue(horner.takesSort(1, 2, Sort.INT));
        assertTrue(horner.takesSort(1, 3, Sort.INT));
        assertTrue(horner.takesSort(2, 3, Sort.INT));
        // the sequence sort only for the single tail argument
        assertTrue(horner.takesSort(1, 2, Sort.INTSEQ));
        assertFalse(horner.takesSort(1, 3, Sort.INTSEQ));
        assertFalse(horner.takesSort(2, 3, Sort.INTSEQ));
        assertFalse(horner.takesSort(0, 2, Sort.INTSEQ));
        assertTrue(horner.takesSort(0, 2, Sort.INT));
        assertFalse(horner.takesSort(1, 2, Sort.REALSEQ));
        // a parameter of a sequence sort that is not the tail
        assertTrue(pick.takesSort(0, 2, Sort.INTSEQ));
        assertFalse(pick.takesSort(0, 2, Sort.INT));
        assertFalse(pick.isWholeTail(1, 2));
        // a tail of user values has the sort of the sequences of user values (see UserSeqOpsTest)
        var countCoeffs = operator("countCoeffs");
        assertTrue(countCoeffs.hasTail());
        assertEquals(Sort.USERSEQ, countCoeffs.getTailSeqSort());
        assertTrue(countCoeffs.isWholeTail(0, 1));
        assertTrue(countCoeffs.takesSort(0, 1, Sort.USER));
        assertFalse(countCoeffs.takesSort(0, 1, Sort.INTSEQ));
    }

    /** A single argument of the sequence sort in the position of the tail is the tail as a whole. */
    @Test
    public void testWholeTail() throws FormatException {
        assertEquals(17, eval("horner(2,[1,2,3])"));
        assertEquals(eval("horner(2,1,2,3)"), eval("horner(2,[1,2,3])"));
        assertEquals(0, eval("horner(2,[])"));
        assertEquals(4.0, eval("total([1.5,2.5])"));
        assertEquals(false, eval("all([true,false])"));
        assertEquals("a-b-c", eval("join(\"-\",[\"a\",\"b\",\"c\"])"));
        assertEquals(6, eval("sumAt(UserTypePoly(\"p\",1,1),[0,1,2])"));
        // a computed sequence
        assertEquals(17, eval("horner(2,append([1,2],3))"));
        // 0 + 2*2 + 4*2*2
        assertEquals(20, eval("horner(2,evens(3))"));
        assertEquals(17, eval("horner(2,coeffs(UserTypePoly(\"p\",1,2,3)))"));
    }

    /**
     * An argument that can be typed as an element of the tail is an element, also if it
     * could be the tail as a whole; only an argument of the sequence sort is the tail as a whole.
     * Mixing elements and sequences, or sequences of another sort, is an error.
     */
    @Test
    public void testTyping() throws FormatException {
        // the element reading wins
        assertTyping("horner(n,x)", Sort.INT, Sort.INT, Sort.INT);
        var sortMap = SortMap.newInstance();
        sortMap.add("n", Sort.INT);
        sortMap.add("x", Sort.INTSEQ);
        var call = assertInstanceOf(CallExpr.class,
                                    Expression.parse("horner(n,x)").toExpression(sortMap));
        assertEquals(Sort.INT, call.getSort());
        assertEquals(List.of(Sort.INT, Sort.INTSEQ),
                     call.getArgs().stream().map(Expression::getSort).toList());
        // errors
        for (var text : List
            .of("horner(2,[1],2)", "horner(2,[1.0])", "horner(2,[\"a\"])", "countCoeffs([1])",
                "pick(1,2)")) {
            assertThrows(FormatException.class, () -> eval(text), text);
        }
    }

    /** The operator of the name of a sequence-valued field yields the sequence. */
    @Test
    public void testFieldOperator() throws FormatException {
        var poly = "UserTypePoly(\"p\",1,2,3)";
        assertEquals(IntSeq.of(1, 2, 3), eval("coeffs(" + poly + ")"));
        assertEquals(3, eval("size(coeffs(" + poly + "))"));
        assertEquals(2, eval("at(coeffs(" + poly + "),1)"));
        // a sequence-valued field that is not the last
        var pair = "UserTypeSeqPair([1,2],3,4)";
        assertEquals(IntSeq.of(1, 2), eval("first(" + pair + ")"));
        assertEquals(IntSeq.of(3, 4), eval("second(" + pair + ")"));
        assertEquals(2, eval("at(first(" + pair + "),1)"));
        assertEquals(2, eval("size(first(" + pair + "))"));
        assertEquals(4, eval("at(second(" + pair + "),1)"));
        // an operation of a user interface that yields a sequence
        assertEquals(IntSeq.of(1, 2, 3), eval("items(UserTypeStack(\"s\",1,2,3))"));
        assertEquals(IntSeq.of(4, 5), eval("items(UserTypeQueue(\"q\",4,5))"));
        assertEquals(5, eval("at(items(UserTypeQueue(\"q\",4,5)),1)"));
        // a value of another user type
        assertInstanceOf(ErrorValue.class, apply("coeffs", new UserTypeBag(IntSeq.of(1))));
    }

    /** A user operation may yield a sequence of any system sort. */
    @Test
    public void testResults() throws FormatException {
        assertEquals(IntSeq.of(0, 2, 4), eval("evens(3)"));
        assertEquals(3, eval("size(evens(3))"));
        assertEquals(IntSeq.of(1, 2, 3), eval("merge([1],2,3)"));
        assertEquals(IntSeq.of(1, 2, 3), eval("merge([1],[2,3])"));
        assertEquals(RealSeq.of(0.5, 1.5), eval("halves([1.0,3.0])"));
        assertEquals(StringSeq.of("a", "b", "c"), eval("split(\"a,b,c\")"));
        assertEquals(BoolSeq.of(false, true), eval("flip([true,false])"));
        assertEquals(2, eval("pick(evens(3),1)"));
    }

    /**
     * A user constant with a sequence-valued field that is not the last writes that
     * sequence as a sequence constant; a constant that gives the tail as a whole is
     * the same as the one that lists its elements.
     */
    @Test
    public void testConstants() throws FormatException {
        var symbol = "UserTypeSeqPair([1, 2],3,4)";
        var value = new UserTypeSeqPair(IntSeq.of(1, 2), IntSeq.of(3, 4));
        assertEquals(value, AlgebraFamily.DEFAULT.toValue(Sort.USER.createConstant(symbol)));
        assertEquals(symbol, JavaUserAlgebra.DEFAULT.toSymbol(value));
        var term = JavaUserAlgebra.DEFAULT.toTerm(value);
        assertEquals(value, eval(term.toParseString()));
        // the tail as a whole
        // (the symbol of a constant is the display string of its call, with spaces after commas)
        var whole = Sort.USER.createConstant("UserTypeSeqPair([1,2],[3,4])");
        assertEquals(Sort.USER.createConstant(symbol), whole);
        assertEquals("UserTypeSeqPair([1, 2], 3, 4)", whole.getSymbol());
        assertEquals(symbol, JavaUserAlgebra.DEFAULT.toSymbol(AlgebraFamily.DEFAULT.toValue(whole)));
        var poly = Sort.USER.createConstant("UserTypePoly(\"p\",[1,2,3])");
        assertEquals(Sort.USER.createConstant("UserTypePoly(\"p\",1,2,3)"), poly);
        assertEquals("UserTypePoly(\"p\", 1, 2, 3)", poly.getSymbol());
        assertEquals(new UserTypePoly("p", IntSeq.of(1, 2, 3)), AlgebraFamily.DEFAULT.toValue(poly));
        assertEquals(Sort.USER.createConstant("UserTypePoly(\"p\")"),
                     Sort.USER.createConstant("UserTypePoly(\"p\",[])"));
        // the empty sequence has the sort of its position, also outside the tail,
        // so that the symbol of a value with an empty sequence is a constant
        var empty = new UserTypeSeqPair(IntSeq.of(), IntSeq.of(3));
        assertEquals("UserTypeSeqPair([],3)", JavaUserAlgebra.DEFAULT.toSymbol(empty));
        assertEquals(empty,
                     AlgebraFamily.DEFAULT.toValue(Sort.USER.createConstant("UserTypeSeqPair([],3)")));
        assertEquals(new UserTypeSeqPair(IntSeq.of(), IntSeq.of()),
                     AlgebraFamily.DEFAULT.toValue(Sort.USER.createConstant("UserTypeSeqPair([])")));
        // but not where the constructor takes no sequence
        assertThrows(FormatException.class, () -> Sort.USER.createConstant("UserTypePoly([],1)"));
    }

    /**
     * Asserts that an expression with identifiers of unknown sort has a unique typing,
     * which is a call with a given result sort and given sorts of its arguments.
     */
    private void assertTyping(String text, Sort result, Sort... args) throws FormatException {
        // the conversion fails if there is more than one typing
        var call = assertInstanceOf(CallExpr.class, Expression.parse(text).toExpression(), text);
        assertEquals(result, call.getSort(), text);
        assertEquals(List.of(args), call.getArgs().stream().map(Expression::getSort).toList(),
                     text);
    }

    /** Returns the loaded user operator of a given name. */
    private Operator operator(String name) {
        var result = UserSignature.getOperators().get(name);
        assert result != null : "No user operator '%s'".formatted(name);
        return result;
    }

    /** Applies the user operator of a given name to given values,
     * and returns the outcome, which may be an error value.
     */
    private Object apply(String opName, Object... args) {
        return AlgebraFamily.DEFAULT.getOperation(operator(opName)).applyStrict(Arrays.asList(args));
    }

    /** Parses and evaluates a closed expression in the default algebra family. */
    private Object eval(String text) throws FormatException {
        return AlgebraFamily.DEFAULT.toValue(Expression.parse(text).toExpression());
    }

    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
