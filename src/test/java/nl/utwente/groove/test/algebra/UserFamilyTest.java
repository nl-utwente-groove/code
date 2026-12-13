/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2026 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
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
import nl.utwente.groove.algebra.ErrorValue;
import nl.utwente.groove.algebra.JavaUserAlgebra;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.PointAlgebra;
import nl.utwente.groove.algebra.PointUserAlgebra;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.TermUserAlgebra;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.ValueSeq;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.test.algebra.user.UserTypeChecked;
import nl.utwente.groove.test.algebra.user.UserTypeIntBool;
import nl.utwente.groove.test.algebra.user.UserTypePoly;
import nl.utwente.groove.test.algebra.user.UserTypeSeqPair;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the user values and user operations in each of the algebra families (gh #942):
 * instances of the user types in the default and the big family, a single value in the
 * point family, terms in the term family.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class UserFamilyTest {
    /** Loads the user classes of this test. */
    @BeforeEach
    public void setUp() {
        UserSignature
            .setUserClass(Stream
                .of("UserOpsExample", "UserTypeIntBool", "UserTypePoly")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /** Every family has a user algebra of its own. */
    @Test
    public void testAlgebras() {
        assertSame(JavaUserAlgebra.DEFAULT, AlgebraFamily.DEFAULT.getAlgebra(Sort.USER));
        assertSame(JavaUserAlgebra.BIG, AlgebraFamily.BIG.getAlgebra(Sort.USER));
        assertSame(PointUserAlgebra.instance, AlgebraFamily.POINT.getAlgebra(Sort.USER));
        assertSame(TermUserAlgebra.instance, AlgebraFamily.TERM.getAlgebra(Sort.USER));
        var names = new ArrayList<String>();
        for (var family : AlgebraFamily.values()) {
            var algebra = family.getAlgebra(Sort.USER);
            assertSame(family, algebra.getFamily());
            assertEquals(Sort.USER, algebra.getSort());
            names.add(algebra.getName());
        }
        assertEquals(List.of("user", "puser", "buser", "tuser"), names);
    }

    /** The default family invokes the user operations on Java values. */
    @Test
    public void testDefault() throws FormatException {
        var family = AlgebraFamily.DEFAULT;
        assertEquals(new UserTypeIntBool(3, true), value(family, INT_BOOL));
        assertEquals(3, value(family, "getInt(" + INT_BOOL + ")"));
        assertEquals(true, value(family, "isNeg(UserTypeIntBool(-3, true))"));
        assertEquals(2.0, value(family, "sqrt(4.0)"));
        assertEquals(2, value(family, "degree(" + POLY + ")"));
        assertEquals(20, value(family, "at(coeffs(" + POLY + "), 1)"));
    }

    /**
     * The big family has the user values of the default family, and invokes the user
     * operations on the Java values of their arguments; the outcome is a value of the big family.
     */
    @Test
    public void testBig() throws FormatException {
        var family = AlgebraFamily.BIG;
        var algebra = family.getAlgebra(Sort.USER);
        var value = value(family, INT_BOOL);
        assertEquals(new UserTypeIntBool(3, true), value);
        assertTrue(algebra.isValidValue(value));
        assertEquals(BigInteger.valueOf(3), value(family, "getInt(" + INT_BOOL + ")"));
        assertEquals(true, value(family, "isNeg(UserTypeIntBool(-3, true))"));
        assertEquals(0, new BigDecimal("2.0").compareTo((BigDecimal) value(family, "sqrt(4.0)")));
        // the tail of a constructor, and the elements of a sequence-valued component
        assertEquals(new UserTypePoly("p", IntSeq.of(10, 20, 30)), value(family, POLY));
        assertEquals(BigInteger.valueOf(2), value(family, "degree(" + POLY + ")"));
        assertEquals(BigInteger.valueOf(20), value(family, "at(coeffs(" + POLY + "), 1)"));
        assertEquals(BigInteger.valueOf(3), value(family, "size(coeffs(" + POLY + "))"));
        assertEquals(new UserTypePoly("p", IntSeq.of(10, 20, 30, 40)),
                     value(family, "append(" + POLY + ", 30 + 10)"));
        // the value prints and converts to a term as in the default family
        assertEquals("UserTypeIntBool(3,true)", algebra.toSymbol(value));
        assertEquals(value, family.toValue(algebra.toTerm(value)));
        assertEquals(value, algebra.toJavaValue(value));
    }

    /**
     * A value of the big family that is out of the range of its Java type cannot be passed
     * to a user operation: the outcome is the error value of the result sort.
     */
    @Test
    public void testBigOutOfRange() throws FormatException {
        var family = AlgebraFamily.BIG;
        var huge = "10000000000 * 10000000000";
        // within the big family the value exists
        assertEquals(new BigInteger("100000000000000000000"), value(family, huge));
        checkError(family, Sort.USER, "UserTypeIntBool(" + huge + ", true)");
        checkError(family, Sort.INT, "getInt(UserTypeIntBool(" + huge + ", true))");
        checkError(family, Sort.USER, "UserTypePoly(\"p\", 1, " + huge + ")");
        checkError(family, Sort.INT, "sumAt(" + POLY + ", " + huge + ")");
        // a real that is out of range has no literal: the operation is applied as the matcher does
        var hugeReal = new BigDecimal("1e400");
        var sqrt = family.getOperation(operator("sqrt")).applyStrict(List.of(hugeReal));
        assertEquals(Sort.REAL, assertInstanceOf(ErrorValue.class, sqrt).getSort());
        assertEquals(0, new BigDecimal("1e150")
            .compareTo((BigDecimal) family
                .getOperation(operator("sqrt"))
                .applyStrict(List.of(new BigDecimal("1e300")))));
        // a constant that is out of range, as in a host graph
        var constant = Sort.USER.createConstant("UserTypeIntBool(100000000000000000000, true)");
        assertInstanceOf(ErrorValue.class, family.toValue(constant));
        // the largest and the smallest integer are in range
        assertEquals(new UserTypeIntBool(Integer.MAX_VALUE, true),
                     value(family, "UserTypeIntBool(2147483647, true)"));
        assertEquals(new UserTypeIntBool(Integer.MIN_VALUE, true),
                     value(family, "UserTypeIntBool(-2147483647 - 1, true)"));
        checkError(family, Sort.USER, "UserTypeIntBool(2147483647 + 1, true)");
    }

    /**
     * The point family has a single user value, and a user operation yields the single
     * value of its result sort without being invoked.
     */
    @Test
    public void testPoint() throws FormatException {
        var family = AlgebraFamily.POINT;
        var algebra = PointUserAlgebra.instance;
        var point = algebra.getPointValue();
        assertTrue(algebra.isValidValue(point));
        assertFalse(algebra.isValidValue(new UserTypeIntBool(3, true)));
        assertEquals(point, value(family, INT_BOOL));
        assertEquals(point, value(family, POLY));
        assertEquals(point, family.toValue(Sort.USER.createConstant(INT_BOOL)));
        assertEquals(point, value(family, "append(" + POLY + ", 40)"));
        assertEquals(pointOf(Sort.INT), value(family, "getInt(" + INT_BOOL + ")"));
        assertEquals(pointOf(Sort.BOOL), value(family, "isNeg(" + INT_BOOL + ")"));
        assertEquals(pointOf(Sort.REAL), value(family, "sqrt(4.0)"));
        // the operations themselves, as the matcher applies them
        for (var name : List.of("UserTypeIntBool", "getInt", "append", "coeffs", "randomInt")) {
            var op = operator(name);
            var args = op.getParamSorts().stream().map(this::pointOf).toList();
            assertEquals(pointOf(op.getResultSort()), family.getOperation(op).applyStrict(args),
                         name);
        }
        // the point value has a symbol and a term, which evaluates to the value
        assertEquals(PointUserAlgebra.POINT_SYMBOL, algebra.toSymbol(point));
        assertEquals(point, family.toValue(algebra.toTerm(point)));
        // it is not of any user type
        assertNull(UserSignature.getValueSet(point));
    }

    /**
     * The term family has terms as user values: the constant for a constructor applied
     * to constants, and the call for any other application.
     */
    @Test
    public void testTerm() throws FormatException {
        var family = AlgebraFamily.TERM;
        var algebra = TermUserAlgebra.instance;
        var constant = Sort.USER.createConstant(INT_BOOL);
        assertEquals(constant, family.toValue(constant));
        assertTrue(algebra.isValidValue(constant));
        // a constructor applied to constants is the constant, as the matcher applies it
        var constructor = operator("UserTypeIntBool");
        var built = family
            .getOperation(constructor)
            .applyStrict(List.of(Constant.instance(3), Constant.instance(true)));
        assertEquals(constant, built);
        assertEquals(constant, value(family, INT_BOOL));
        // with the tail of the constructor
        assertEquals(Sort.USER.createConstant(POLY),
                     family
                         .getOperation(operator("UserTypePoly"))
                         .applyStrict(Stream
                             .of(Constant.instance("p"), Constant.instance(10),
                                 Constant.instance(20), Constant.instance(30))
                             .map(Object.class::cast)
                             .toList()));
        // any other application is a call
        var getInt = assertInstanceOf(CallExpr.class, value(family, "getInt(" + INT_BOOL + ")"));
        assertEquals(Sort.INT, getInt.getSort());
        assertEquals(operator("getInt"), getInt.getOperator());
        assertEquals(List.of(constant), getInt.getArgs());
        var append = assertInstanceOf(CallExpr.class, value(family, "append(" + POLY + ", 40)"));
        assertEquals(Sort.USER, append.getSort());
        assertTrue(algebra.isValidValue(append));
        // a constructor applied to a term that is not a constant
        var nested = family
            .getOperation(constructor)
            .applyStrict(List.of(getInt, Constant.instance(true)));
        assertInstanceOf(CallExpr.class, nested);
        // the symbol of a constant is that of its value in the default family
        var value = new UserTypeIntBool(3, true);
        assertEquals(JavaUserAlgebra.DEFAULT.toSymbol(value), algebra.toSymbol(constant));
        assertEquals("getInt(UserTypeIntBool(3, true))",
                     AlgebraFamily.TERM.getAlgebra(Sort.INT).toSymbol(getInt));
        // conversion to and from the value in the default family
        assertEquals(value, algebra.toJavaValue(constant));
        assertEquals(new UserTypePoly("p", IntSeq.of(10, 20, 30, 40)), algebra.toJavaValue(append));
        assertEquals(value, AlgebraFamily.DEFAULT.toValue(algebra.toValueFromJava(value)));
        // the user type of a constant is known, which the typing of a host graph relies on
        var set = UserSignature.getValueSet(constant);
        assertNotNull(set);
        assertEquals(UserSignature.getValueSet(value), set);
    }

    /**
     * Tests the user point constant: the constant for the single user value of the
     * point family, which stands for itself in the term family and has no value
     * in the default and big families.
     */
    @Test
    public void testUserPointConstant() throws FormatException {
        var constant = Sort.USER.createConstant("AnyU");
        assertSame(Constant.userPoint(), constant);
        assertTrue(constant.isUserPoint());
        assertTrue(constant.hasUserPoint());
        assertFalse(constant.isError());
        assertEquals("AnyU", constant.getSymbol());
        assertNotEquals(Constant.error(Sort.USER), constant);
        var other = Sort.USER.createConstant(INT_BOOL);
        assertNotEquals(other, constant);
        assertFalse(other.isUserPoint());
        assertFalse(other.hasUserPoint());
        // the symbol is an expression, with and without its sort
        assertSame(constant, Expression.parse("AnyU").toExpression());
        assertSame(constant, Expression.parse("user:AnyU").toExpression());
        // in the point family it is the constant of the point value
        var point = PointUserAlgebra.POINT;
        assertEquals(point, AlgebraFamily.POINT.toValue(constant));
        assertSame(constant, PointUserAlgebra.instance.toTerm(point));
        assertEquals("AnyU", PointUserAlgebra.instance.toSymbol(point));
        // in the term family it stands for itself, also as an argument
        assertSame(constant, AlgebraFamily.TERM.toValue(constant));
        assertEquals("AnyU", TermUserAlgebra.instance.toSymbol(constant));
        var call = assertInstanceOf(CallExpr.class, value(AlgebraFamily.TERM, "getInt(AnyU)"));
        assertEquals(List.of(constant), call.getArgs());
        // in the families with Java values it has no value
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            var value = assertInstanceOf(ErrorValue.class, family.toValue(constant));
            assertEquals(Sort.USER, value.getSort());
            checkError(family, Sort.USER, "AnyU");
            checkError(family, Sort.INT, "getInt(AnyU)");
        }
        // as a value it is of no user type, so that no declared type is checked against it
        assertNull(UserSignature.getValueSet(constant));
    }

    /**
     * The outcome of a user operation is checked in the families that invoke it: a
     * {@code null} outcome, or a user value with a {@code null} component, is an error value.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testImproperResults() throws FormatException {
        UserSignature.setUserClass(List.of(PACKAGE_NAME.extend("UserTypeChecked")));
        var checked = "UserTypeChecked(\"a\")";
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            assertEquals(new UserTypeChecked("a"), value(family, "sameChecked(" + checked + ")"));
            checkError(family, Sort.USER, "nullComponent(" + checked + ")");
            checkError(family, Sort.STRING, "nullString(" + checked + ")");
        }
        var exc = assertThrows(IllegalArgumentException.class,
                               () -> JavaUserAlgebra.DEFAULT.checkValue("a"));
        assertTrue(String.valueOf(exc.getMessage()).contains("not an instance of a user type"));
    }

    /** Tests that an expression has the error value of a given sort under a given family. */
    private void checkError(AlgebraFamily family, Sort sort, String text) throws FormatException {
        var value = assertInstanceOf(ErrorValue.class, value(family, text), text);
        assertEquals(sort, value.getSort(), text);
    }

    /** Returns the value of a closed expression under a given family, which may be an error value. */
    private Object value(AlgebraFamily family, String text) throws FormatException {
        return family.toValue(Expression.parse(text).toExpression());
    }

    /** Returns the single value of a sort in the point family. */
    private Object pointOf(Sort sort) {
        return ((PointAlgebra<?>) AlgebraFamily.POINT.getAlgebra(sort)).getPointValue();
    }

    /** Returns the loaded user operator of a given name. */
    private Operator operator(String name) {
        var result = UserSignature.getOperators().get(name);
        assert result != null : "No user operator '%s'".formatted(name);
        return result;
    }

    /**
     * In the big family, a sequence argument or a tail given as a whole is converted to
     * the Java sequence, and a sequence result to the sequence of big values (gh #942).
     */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testBigSequences() throws FormatException {
        loadSequenceClasses();
        var family = AlgebraFamily.BIG;
        assertEquals(BigInteger.valueOf(17), value(family, "horner(2,[1,2,3])"));
        var evens = assertInstanceOf(ValueSeq.class, value(family, "evens(3)"));
        assertEquals(family.toValue(Sort.INTSEQ.createConstant("[0, 2, 4]")), evens);
        assertInstanceOf(BigInteger.class, evens.getElems().get(0));
        assertEquals(family.toValue(Sort.INTSEQ.createConstant("[1, 2, 3]")),
                     value(family, "coeffs(UserTypePoly(\"p\",1,2,3))"));
        // an element out of the range of int
        checkError(family, Sort.INT, "pick([100000000000000000000],0)");
        assertEquals(new UserTypeSeqPair(IntSeq.of(1, 2), IntSeq.of(3, 4)),
                     value(family, "UserTypeSeqPair([1,2],3,4)"));
    }

    /** In the point family, a user operation with a sequence in any position yields
     * the point value of its result sort (gh #942).
     */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testPointSequences() throws FormatException {
        loadSequenceClasses();
        var family = AlgebraFamily.POINT;
        assertEquals(pointOf(Sort.INTSEQ), value(family, "evens(3)"));
        assertEquals(pointOf(Sort.INTSEQ), value(family, "coeffs(UserTypePoly(\"p\",1,2,3))"));
        assertEquals(pointOf(Sort.INT), value(family, "horner(2,[1,2,3])"));
    }

    /** In the term family, a constructor with its tail as a whole is the constant that lists
     * the elements, and any other application of a user operation with a sequence is a call (gh #942).
     */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testTermSequences() throws FormatException {
        loadSequenceClasses();
        var family = AlgebraFamily.TERM;
        var whole = assertInstanceOf(Constant.class, value(family, "UserTypePoly(\"p\",[1,2,3])"));
        assertEquals(value(family, "UserTypePoly(\"p\",1,2,3)"), whole);
        var evens = assertInstanceOf(CallExpr.class, value(family, "evens(3)"));
        assertEquals(Sort.INTSEQ, evens.getSort());
        var coeffs = assertInstanceOf(CallExpr.class,
                                      value(family, "coeffs(UserTypePoly(\"p\",1,2,3))"));
        assertEquals(Sort.INTSEQ, coeffs.getSort());
        var horner = assertInstanceOf(CallExpr.class, value(family, "horner(2,[1,2,3])"));
        assertEquals(Sort.INT, horner.getSort());
    }

    /** Loads the user classes of this test plus those with sequences in any position. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private void loadSequenceClasses() {
        UserSignature
            .setUserClass(Stream
                .of("UserOpsExample", "UserTypeIntBool", "UserTypePoly", "UserOpsSeq",
                    "UserTypeSeqPair", "UserOpsSeqAny")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** A user constant without a sequence. */
    static private final String INT_BOOL = "UserTypeIntBool(3, true)";
    /** A user constant with a sequence-valued component. */
    static private final String POLY = "UserTypePoly(\"p\", 10, 20, 30)";
    /** The package of the user classes of this test. */
    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
