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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Algebras;
import nl.utwente.groove.algebra.ErrorValue;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.PointAlgebra;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSeqAlgebra;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.SortMap;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.test.algebra.user.UserTypeIntBool;
import nl.utwente.groove.test.algebra.user.UserTypePoly;
import nl.utwente.groove.test.algebra.user.UserTypeRoster;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests user operations with sequences of user values (sort {@code userseq}, gh #942):
 * as a parameter that is not the last, as a result, and as a single argument for
 * the variable argument tail as a whole; the conversion between the values of the
 * algebra families and the {@code UserSeq}s of user code; and the operation of a user
 * interface without parameters that yields such a sequence.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public class UserSeqOpsTest {
    /** Loads the user classes of this test. */
    @BeforeEach
    public void setUp() {
        UserSignature
            .setUserClass(Stream
                .of("UserTypePoly", "UserTypeIntBool", "UserNamed", "UserGroup", "UserTypeRoster",
                    "UserOpsUserSeq", "UserOpsInterfaceSeq", "UserContainer", "UserTypeStack",
                    "UserTypeChecked")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /**
     * A sequence of user values that is not the last parameter is a parameter of sort
     * {@code userseq}, and a result of that type gives the operator that sort; a tail
     * of user values can be given as a whole by a single argument of that sort.
     */
    @Test
    public void testOperators() {
        var coeffCountAt = operator("coeffCountAt");
        assertEquals(List.of(Sort.USERSEQ, Sort.INT), coeffCountAt.getParamSorts());
        assertEquals(Sort.INT, coeffCountAt.getResultSort());
        assertFalse(coeffCountAt.hasTail());
        assertNull(coeffCountAt.getTailSeqSort());
        assertTrue(coeffCountAt.takesSort(0, 2, Sort.USERSEQ));
        assertFalse(coeffCountAt.takesSort(0, 2, Sort.USER));
        var polys = operator("polys");
        assertEquals(Sort.USERSEQ, polys.getResultSort());
        // the tail as a whole
        var reversed = operator("reversed");
        assertEquals(Sort.USERSEQ, reversed.getResultSort());
        assertTrue(reversed.hasTail());
        assertEquals(Sort.USERSEQ, reversed.getTailSeqSort());
        assertTrue(reversed.isWholeTail(0, 1));
        assertFalse(reversed.isWholeTail(0, 2));
        assertTrue(reversed.takesSort(0, 1, Sort.USER));
        assertTrue(reversed.takesSort(0, 1, Sort.USERSEQ));
        assertFalse(reversed.takesSort(0, 2, Sort.USERSEQ));
        assertFalse(reversed.takesSort(0, 1, Sort.INTSEQ));
        var extend = operator("extend");
        assertEquals(List.of(Sort.USERSEQ, Sort.USER), extend.getParamSorts());
        assertTrue(extend.isWholeTail(1, 2));
        // a receiving object before a sequence of user values
        var indexIn = operator("indexIn");
        assertEquals(List.of(Sort.USER, Sort.USERSEQ, Sort.INT), indexIn.getParamSorts());
        // an operation of a user interface without parameters, which is no field
        var members = operator("members");
        assertEquals(List.of(Sort.USER), members.getParamSorts());
        assertEquals(Sort.USERSEQ, members.getResultSort());
        assertNull(UserSignature.getOperators().get("membersAt"));
        assertNull(UserSignature.getOperators().get("membersSize"));
        // the tail of an existing operation (B3) is now one that can be given as a whole
        assertEquals(Sort.USERSEQ, operator("names").getTailSeqSort());
    }

    /** User operations on sequences of user values in the default family. */
    @Test
    public void testDefault() throws FormatException {
        var family = AlgebraFamily.DEFAULT;
        assertEquals(seq(new UserTypePoly("p0", IntSeq.of()), new UserTypePoly("p1", IntSeq.of())),
                     value(family, "polys(2)"));
        assertEquals(seq(), value(family, "polys(0)"));
        assertEquals(3, value(family, "coeffCountAt([" + P + ", " + Q + "], 1)"));
        assertEquals(0, value(family, "coeffCountAt(polys(2), 1)"));
        // the tail listed and as a whole
        assertEquals(seq(Q_VALUE, P_VALUE), value(family, "reversed(" + P + ", " + Q + ")"));
        assertEquals(seq(Q_VALUE, P_VALUE), value(family, "reversed([" + P + ", " + Q + "])"));
        assertEquals(seq(P_VALUE), value(family, "reversed(" + P + ")"));
        assertEquals(seq(), value(family, "reversed()"));
        assertEquals(seq(), value(family, "reversed([])"));
        assertEquals(seq(Q_VALUE, P_VALUE),
                     value(family, "reversed(append([" + P + "], " + Q + "))"));
        assertEquals(value(family, "polys(2)"), value(family, "reversed(reversed(polys(2)))"));
        // the result is a value of the sort, to which its operators apply
        assertEquals(2, value(family, "size(reversed(" + P + ", " + Q + "))"));
        assertEquals(Q_VALUE, value(family, "at(reversed(" + P + ", " + Q + "), 0)"));
        assertEquals(true,
                     value(family, "reversed(" + P + ", " + Q + ") == [" + Q + ", " + P + "]"));
        // values of different user types that implement a user interface
        var stack = "UserTypeStack(\"s\", 1)";
        var roster = "UserTypeRoster(\"r\")";
        assertEquals(seq(P_VALUE, new UserTypeRoster("r"), Q_VALUE),
                     value(family, "extend([" + P + "], " + roster + ", " + Q + ")"));
        assertEquals(seq(P_VALUE, new UserTypeRoster("r")),
                     value(family, "extend([" + P + "], [" + roster + "])"));
        assertEquals("p,s,r", value(family, "names([" + P + ", " + stack + ", " + roster + "])"));
        // a receiving object before the sequence
        assertEquals(2, value(family, "indexIn(" + roster + ", [" + P + ", " + stack + ", "
            + roster + "], 0)"));
        assertEquals(-1, value(family, "indexIn(" + roster + ", [" + roster + "], 1)"));
        // the operation of a user interface without parameters
        assertEquals(seq(new UserTypeRoster("r")), value(family, "members(" + roster + ")"));
    }

    /**
     * An element of a sequence that is not of the element type of the parameter makes
     * the outcome an error value, as an argument of the wrong type does elsewhere.
     * A call that shows such an element is refused by the typing (see
     * {@code UserSeqElementTypeTest}), so the operations are applied to values here.
     */
    @Test
    public void testWrongElements() throws FormatException {
        var intBoolText = "UserTypeIntBool(1, true)";
        var intBool = new UserTypeIntBool(1, true);
        var family = AlgebraFamily.DEFAULT;
        assertInstanceOf(ErrorValue.class, apply(family, "coeffCountAt", seq(intBool), 0));
        assertInstanceOf(ErrorValue.class,
                         apply(family, "coeffCountAt", seq(P_VALUE, intBool), 0));
        var error = apply(family, "reversed", seq(P_VALUE, intBool));
        assertInstanceOf(ErrorValue.class, error);
        assertEquals("NaUS", family.getAlgebra(Sort.USERSEQ).toSymbol(error));
        assertInstanceOf(ErrorValue.class, apply(AlgebraFamily.BIG, "reversed",
                                                 UserSeqAlgebra.BIG.seqOf(List.of(intBool))));
        // an exception of the operation itself
        assertInstanceOf(ErrorValue.class, value(family, "coeffCountAt([" + P + "], 1)"));
        // the typing refuses an element of another type, listed or in a sequence
        assertThrows(FormatException.class, () -> value(family, "reversed(" + intBoolText + ")"));
        assertThrows(FormatException.class,
                     () -> value(family, "reversed([" + P + ", " + intBoolText + "])"));
        assertThrows(FormatException.class,
                     () -> value(family, "coeffCountAt([" + intBoolText + "], 0)"));
    }

    /** Applies the user operation of a given name to given values of a given family,
     * and returns the outcome, which may be an error value.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Object apply(AlgebraFamily family, String name, Object... args) {
        return family.getOperation(operator(name)).applyStrict(List.of(args));
    }

    /**
     * A sequence of user values that user code returns is checked in the families that
     * invoke it: an element that is not of a user type, or that has a {@code null}
     * component, makes the outcome an error value.
     */
    @Test
    public void testImproperResults() throws FormatException {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            assertInstanceOf(ErrorValue.class, value(family, "stranger()"), family.getName());
            // a value of a user type that is not loaded
            assertInstanceOf(ErrorValue.class, value(family, "outsider()"), family.getName());
            assertInstanceOf(ErrorValue.class, value(family, "outsiders()"), family.getName());
            assertInstanceOf(ErrorValue.class,
                             value(family, "withNullComponent(UserTypeChecked(\"a\"))"),
                             family.getName());
        }
    }

    /** The element reading of the single argument of a tail wins, and the sorts decide. */
    @Test
    public void testTyping() throws FormatException {
        var sortMap = SortMap.newInstance();
        sortMap.add("p", Sort.USER);
        sortMap.add("ps", Sort.USERSEQ);
        assertEquals(List.of(Sort.USER), argSorts("reversed(p)", sortMap));
        assertEquals(List.of(Sort.USERSEQ), argSorts("reversed(ps)", sortMap));
        assertEquals(List.of(Sort.USERSEQ, Sort.USER), argSorts("extend(ps, p)", sortMap));
        assertEquals(List.of(Sort.USERSEQ, Sort.USERSEQ), argSorts("extend(ps, ps)", sortMap));
        // on identifiers of unknown sort, the element reading
        var call = assertInstanceOf(CallExpr.class,
                                    Expression.parse("reversed(x)").toExpression());
        assertEquals(List.of(Sort.USER), call.getArgs().stream().map(Expression::getSort).toList());
        assertEquals(Sort.USERSEQ, call.getSort());
        // errors
        for (var text : List
            .of("reversed([" + P + "], " + Q + ")", "reversed([1])", "coeffCountAt(" + P + ", 0)",
                "extend(" + P + ", " + Q + ")", "size(polys(1), 2)")) {
            assertThrows(FormatException.class, () -> Expression.parse(text).toExpression(),
                         text);
        }
    }

    /** The big family has the user values of the default family, and big integers. */
    @Test
    public void testBig() throws FormatException {
        var family = AlgebraFamily.BIG;
        assertEquals(BigInteger.valueOf(3), value(family, "coeffCountAt([" + P + ", " + Q + "], 1)"));
        assertEquals(UserSeqAlgebra.BIG.seqOf(List.of(Q_VALUE, P_VALUE)),
                     value(family, "reversed([" + P + ", " + Q + "])"));
        assertEquals(UserSeqAlgebra.BIG.seqOf(List.of(Q_VALUE, P_VALUE)),
                     value(family, "reversed(" + P + ", " + Q + ")"));
        assertEquals(BigInteger.valueOf(2), value(family, "size(polys(2))"));
        // an integer out of the range of the Java type
        assertInstanceOf(ErrorValue.class,
                         value(family, "coeffCountAt([" + P + "], 99999999999999999999)"));
    }

    /** The point family yields the point value of the result sort without invoking anything. */
    @Test
    public void testPoint() throws FormatException {
        var family = AlgebraFamily.POINT;
        var seqPoint = ((PointAlgebra<?>) family.getAlgebra(Sort.USERSEQ)).getPointValue();
        var intPoint = ((PointAlgebra<?>) family.getAlgebra(Sort.INT)).getPointValue();
        assertEquals(seqPoint, value(family, "polys(2)"));
        assertEquals(seqPoint, value(family, "reversed([" + P + ", " + Q + "])"));
        assertEquals(intPoint, value(family, "coeffCountAt([" + P + "], 0)"));
    }

    /**
     * The term family yields a term for the application; a whole tail and the listed
     * elements are two terms, as for the tails of system values.
     */
    @Test
    public void testTerm() throws FormatException {
        var family = AlgebraFamily.TERM;
        var whole = assertInstanceOf(CallExpr.class,
                                     value(family, "reversed([" + P + ", " + Q + "])"));
        assertEquals(Sort.USERSEQ, whole.getSort());
        assertEquals(List.of(Sort.USERSEQ), whole.getArgs().stream().map(Expression::getSort).toList());
        var listed = value(family, "reversed(" + P + ", " + Q + ")");
        assertNotEquals(whole, listed);
        var count = assertInstanceOf(CallExpr.class, value(family, "coeffCountAt(polys(2), 1)"));
        assertEquals(Sort.INT, count.getSort());
    }

    /** The help text of a tail of user values mentions the sequence as a whole. */
    @Test
    public void testHelp() {
        var tips = Algebras
            .getOpDocMap()
            .entrySet()
            .stream()
            .filter(e -> e.getKey().contains("reversed</"))
            .map(e -> String.valueOf(e.getValue()))
            .toList();
        assertEquals(1, tips.size());
        var text = tips.get(0).replaceAll("<[^>]*>", "");
        assertTrue(text.contains("any number of user-typed expressions, or one userseq-typed expression"),
                   text);
    }

    /** Returns the sorts of the arguments of a call, typed with a given sort map. */
    private List<Sort> argSorts(String text, SortMap sortMap) throws FormatException {
        var call = assertInstanceOf(CallExpr.class, Expression.parse(text).toExpression(sortMap),
                                    text);
        return call.getArgs().stream().map(Expression::getSort).toList();
    }

    /** Returns the loaded user operator of a given name. */
    private Operator operator(String name) {
        var result = UserSignature.getOperators().get(name);
        assert result != null : "No user operator '%s'".formatted(name);
        return result;
    }

    /** Returns the value of the default family for the sequence of given user values. */
    private Object seq(Object... elems) {
        return UserSeqAlgebra.DEFAULT.seqOf(List.of(elems));
    }

    /** Returns the value in a given family of the expression of a given text. */
    private Object value(AlgebraFamily family, String text) throws FormatException {
        return family.toValue(Expression.parse(text).toExpression());
    }

    /** A user constant. */
    static private final String P = "UserTypePoly(\"p\", 1)";
    /** The value of {@link #P}. */
    static private final UserTypePoly P_VALUE = new UserTypePoly("p", IntSeq.of(1));
    /** Another user constant. */
    static private final String Q = "UserTypePoly(\"q\", 1, 2, 3)";
    /** The value of {@link #Q}. */
    static private final UserTypePoly Q_VALUE = new UserTypePoly("q", IntSeq.of(1, 2, 3));

    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
