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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.PointAlgebra;
import nl.utwente.groove.algebra.PointUserAlgebra;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.TermSeqAlgebra;
import nl.utwente.groove.algebra.UserSeqAlgebra;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.test.algebra.user.UserTypeIntBool;
import nl.utwente.groove.test.algebra.user.UserTypePoly;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the sort {@code userseq} of the sequences of user values (gh #942, slice C1):
 * its constants, the typing of expressions over it, and its operators in the four
 * algebra families. User operations on sequences of user values come in slice C2,
 * declared element types in slice C3.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public class UserSeqSortTest {
    /** Loads the user classes of this test. */
    @BeforeEach
    public void setUp() {
        UserSignature
            .setUserClass(Stream
                .of("UserTypeIntBool", "UserTypePoly")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /** The sort, and its algebra in every family. */
    @Test
    public void testSortAndAlgebras() {
        assertTrue(Sort.USERSEQ.isSequence());
        assertSame(Sort.USER, Sort.USERSEQ.getElementSort());
        assertSame(Sort.USERSEQ, Sort.USER.getSeqSort());
        assertFalse(Sort.USERSEQ.isSystem());
        assertEquals("NaUS", Sort.USERSEQ.getErrorSymbol());
        assertEquals(Constant.instance(Sort.USERSEQ, List.of()), Sort.USERSEQ.getDefaultValue());
        assertSame(UserSeqAlgebra.DEFAULT, AlgebraFamily.DEFAULT.getAlgebra(Sort.USERSEQ));
        assertSame(UserSeqAlgebra.BIG, AlgebraFamily.BIG.getAlgebra(Sort.USERSEQ));
        var names = new ArrayList<String>();
        for (var family : AlgebraFamily.values()) {
            var algebra = family.getAlgebra(Sort.USERSEQ);
            assertSame(family, algebra.getFamily());
            assertEquals(Sort.USERSEQ, algebra.getSort());
            names.add(algebra.getName());
        }
        assertEquals(List.of("userseq", "puserseq", "buserseq", "tuserseq"), names);
        // the operators are those of every sequence sort
        for (var name : List.of("size", "at", "elems", "append", "replace", "concat", "eq",
                                "neq")) {
            assertTrue(Sort.USERSEQ.hasOperator(name), name);
        }
    }

    /**
     * A sequence of user constants is a constant of sort {@code userseq}, with or without
     * prefix; the symbol parses back to the constant, and elements of different user
     * types are allowed, since they are all of sort {@code user}.
     */
    @Test
    public void testConstants() throws FormatException {
        var c = constant(SEQ);
        assertEquals(Sort.USERSEQ, c.getSort());
        assertEquals(2, c.getSeqRepr().size());
        assertEquals(Sort.USER, c.getSeqRepr().get(0).getSort());
        assertEquals(c, constant("userseq:" + SEQ));
        assertEquals(c, Sort.USERSEQ.createConstant(c.getSymbol()));
        assertTrue(Sort.USERSEQ.denotesValue(c.getSymbol()));
        // the empty sequence needs its prefix
        assertEquals(Sort.USERSEQ.getDefaultValue(), constant("userseq:[]"));
        // elements of different user types
        var mixed = constant("[" + INT_BOOL_1 + ", " + POLY + "]");
        assertEquals(Sort.USERSEQ, mixed.getSort());
        // the error constant
        assertTrue(Sort.USERSEQ.createConstant("NaUS").isError());
        // a user constant cannot have a sequence of user values as argument
        assertFalse(Expression.parse("UserTypeIntBool(1, true)").toExpression() instanceof CallExpr);
        assertThrows(FormatException.class,
                     () -> Expression.parse("UserTypePoly(\"p\", " + SEQ + ")").toExpression());
        // elements of a user and a system sort
        assertThrows(FormatException.class,
                     () -> Expression.parse("[1, " + INT_BOOL_1 + "]").toExpression());
        // the user point constant cannot be an element: the point family has only []
        for (var text : List.of("userseq:[AnyU]", "[AnyU]", "[" + INT_BOOL_1 + ", AnyU]")) {
            var exc = assertThrows(FormatException.class, () -> constant(text), text);
            var message = String.valueOf(exc.getMessage());
            assertTrue(message.contains("'AnyU' cannot be a sequence element"), message);
        }
        assertThrows(FormatException.class, () -> Sort.USERSEQ.createConstant("[AnyU]"));
        assertFalse(c.hasUserPoint());
    }

    /**
     * A bracket expression of which an element is not a constant is typed as a
     * sequence of user values if all its elements are user values;
     * the operators of the sort type as for the other sequence sorts.
     */
    @Test
    public void testTyping() throws FormatException {
        var bracket = Expression.parse("[UserTypeIntBool(1 + 1, true)]").toExpression();
        assertEquals(Sort.USERSEQ, bracket.getSort());
        assertInstanceOf(CallExpr.class, bracket);
        assertTrue(((CallExpr) bracket).isBracket());
        assertEquals(Sort.INT, Expression.parse("size(" + SEQ + ")").toExpression().getSort());
        assertEquals(Sort.USER, Expression.parse("at(" + SEQ + ", 0)").toExpression().getSort());
        assertEquals(Sort.USERSEQ, Expression
            .parse("append(" + SEQ + ", " + POLY + ")")
            .toExpression()
            .getSort());
        assertEquals(Sort.USERSEQ,
                     Expression.parse("concat(" + SEQ + ", [])").toExpression().getSort());
        assertEquals(Sort.BOOL, Expression.parse(SEQ + " == []").toExpression().getSort());
        // an empty sequence on its own has five possible sorts
        assertThrows(FormatException.class, () -> Expression.parse("size([])").toExpression());
    }

    /** The default family: a sequence is a list of instances of user types. */
    @Test
    public void testDefault() throws FormatException {
        var family = AlgebraFamily.DEFAULT;
        var algebra = family.getAlgebra(Sort.USERSEQ);
        var seq = value(family, SEQ);
        assertEquals(UserSeqAlgebra.DEFAULT.seqOf(List.of(INT_BOOL_1_VALUE, INT_BOOL_2_VALUE)),
                     seq);
        assertTrue(algebra.isValidValue(seq));
        assertEquals(2, value(family, "size(" + SEQ + ")"));
        assertEquals(INT_BOOL_2_VALUE, value(family, "at(" + SEQ + ", 1)"));
        var outOfRange = value(family, "replace(" + SEQ + ", 2, " + POLY + ")");
        assertTrue(algebra.isErrorValue(outOfRange));
        assertEquals("NaUS", algebra.toSymbol(outOfRange));
        // an error element makes the sequence an error
        assertTrue(algebra.isErrorValue(value(family, "append(" + SEQ + ", at(" + SEQ + ", 2))")));
        assertTrue(algebra.isErrorValue(value(family, "[at(" + SEQ + ", 2)]")));
        assertEquals(UserSeqAlgebra.DEFAULT
            .seqOf(List.of(INT_BOOL_1_VALUE, INT_BOOL_2_VALUE, POLY_VALUE)),
                     value(family, "append(" + SEQ + ", " + POLY + ")"));
        assertEquals(UserSeqAlgebra.DEFAULT.seqOf(List.of(POLY_VALUE, INT_BOOL_2_VALUE)),
                     value(family, "replace(" + SEQ + ", 0, " + POLY + ")"));
        assertEquals(value(family, "[" + INT_BOOL_1 + ", " + INT_BOOL_2 + ", " + INT_BOOL_1
            + ", " + INT_BOOL_2 + "]"), value(family, "concat(" + SEQ + ", " + SEQ + ")"));
        // a bracket expression yields the sequence of the values of its elements
        assertEquals(UserSeqAlgebra.DEFAULT.seqOf(List.of(new UserTypeIntBool(2, true))),
                     value(family, "[UserTypeIntBool(1 + 1, true)]"));
        // equality is that of the user values
        assertEquals(true, value(family, SEQ + " == [" + INT_BOOL_1 + ", " + INT_BOOL_2 + "]"));
        assertEquals(false, value(family, SEQ + " == [" + INT_BOOL_2 + ", " + INT_BOOL_1 + "]"));
        assertEquals(true, value(family, SEQ + " != userseq:[]"));
        testRoundTrip(family, seq);
    }

    /** The big family has the user values of the default family, and big integers. */
    @Test
    public void testBig() throws FormatException {
        var family = AlgebraFamily.BIG;
        var seq = value(family, SEQ);
        assertEquals(UserSeqAlgebra.BIG.seqOf(List.of(INT_BOOL_1_VALUE, INT_BOOL_2_VALUE)), seq);
        assertEquals(BigInteger.valueOf(2), value(family, "size(" + SEQ + ")"));
        assertEquals(INT_BOOL_1_VALUE, value(family, "at(" + SEQ + ", 0)"));
        assertEquals(true, value(family, "append(" + SEQ + ", " + POLY + ") != " + SEQ));
        testRoundTrip(family, seq);
    }

    /** The point family has the empty sequence as its single value. */
    @Test
    public void testPoint() throws FormatException {
        var family = AlgebraFamily.POINT;
        var algebra = family.getAlgebra(Sort.USERSEQ);
        var point = ((PointAlgebra<?>) algebra).getPointValue();
        assertEquals(point, value(family, SEQ));
        assertEquals(point, value(family, "append(" + SEQ + ", " + POLY + ")"));
        assertEquals(PointUserAlgebra.POINT, value(family, "at(" + SEQ + ", 5)"));
        assertEquals("[]", algebra.toSymbol(point));
        assertEquals(Sort.USERSEQ.getDefaultValue(), algebra.toTerm(point));
    }

    /**
     * The term family: a sequence of constants is a constant, the bracket operator folds
     * constant elements into one, and the other operators build terms.
     */
    @Test
    public void testTerm() throws FormatException {
        var family = AlgebraFamily.TERM;
        var algebra = family.getAlgebra(Sort.USERSEQ);
        var seq = value(family, SEQ);
        assertEquals(constant(SEQ), seq);
        var appended = value(family, "append(" + SEQ + ", " + POLY + ")");
        assertInstanceOf(CallExpr.class, appended);
        assertEquals(Sort.USERSEQ, ((Expression) appended).getSort());
        // nothing is simplified, so an element that is a call stays one
        var bracket = value(family, "[UserTypeIntBool(1 + 1, true)]");
        assertInstanceOf(CallExpr.class, bracket);
        assertTrue(((CallExpr) bracket).isBracket());
        // constant elements are folded into the constant
        assertEquals(constant(SEQ), TermSeqAlgebra.USERSEQ
            .seqOf(List.of(constant(INT_BOOL_1), constant(INT_BOOL_2))));
        // the Java value of a term is that of the default family
        assertEquals(value(AlgebraFamily.DEFAULT, SEQ), algebra.toJavaValue(seq));
        // conversion from Java values: a sequence of the default family, or a user sequence
        assertEquals(seq, algebra.toValueFromJava(value(AlgebraFamily.DEFAULT, SEQ)));
        assertEquals(seq, algebra
            .toValueFromJava(UserSeq.of(Object.class, INT_BOOL_1_VALUE, INT_BOOL_2_VALUE)));
    }

    /**
     * The term of a value is a constant made of the user constants of its elements,
     * and evaluates to the value again; the symbol parses to that constant.
     */
    private void testRoundTrip(AlgebraFamily family, Object seq) throws FormatException {
        var algebra = family.getAlgebra(Sort.USERSEQ);
        var term = algebra.toTerm(seq);
        assertEquals(constant(SEQ), term);
        assertEquals(seq, family.toValue(term));
        assertEquals("[UserTypeIntBool(1,true), UserTypeIntBool(2,false)]", algebra.toSymbol(seq));
        assertEquals(term, Sort.USERSEQ.createConstant(algebra.toSymbol(seq)));
        assertEquals(seq, algebra.toValueFromJava(seq));
        assertNotEquals(seq, family.getAlgebra(Sort.USERSEQ).toValue(Sort.USERSEQ.getDefaultValue()));
    }

    /** Returns the constant of a given text. */
    private Constant constant(String text) throws FormatException {
        return (Constant) Expression.parse(text).toExpression();
    }

    /** Returns the value in a given family of the expression of a given text. */
    private Object value(AlgebraFamily family, String text) throws FormatException {
        return family.toValue(Expression.parse(text).toExpression());
    }

    /** A user constant. */
    static private final String INT_BOOL_1 = "UserTypeIntBool(1, true)";
    /** The value of {@link #INT_BOOL_1}. */
    static private final UserTypeIntBool INT_BOOL_1_VALUE = new UserTypeIntBool(1, true);
    /** Another user constant of the same type. */
    static private final String INT_BOOL_2 = "UserTypeIntBool(2, false)";
    /** The value of {@link #INT_BOOL_2}. */
    static private final UserTypeIntBool INT_BOOL_2_VALUE = new UserTypeIntBool(2, false);
    /** A user constant of another type. */
    static private final String POLY = "UserTypePoly(\"p\", 10, 20)";
    /** The value of {@link #POLY}. */
    static private final UserTypePoly POLY_VALUE = new UserTypePoly("p", IntSeq.of(10, 20));
    /** A sequence constant of two user values. */
    static private final String SEQ = "[" + INT_BOOL_1 + ", " + INT_BOOL_2 + "]";
    /** The package of the user classes of this test. */
    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
