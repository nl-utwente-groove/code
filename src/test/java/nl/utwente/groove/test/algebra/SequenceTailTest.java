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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.JavaUserAlgebra;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.test.algebra.user.UserTypeBag;
import nl.utwente.groove.test.algebra.user.UserTypePoly;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the parsing, printing and evaluation of user operators with a variable
 * argument tail: constructors of user types whose last field is a sequence,
 * and user operations whose last parameter is one; and the evaluation of the
 * accessors generated for such a field.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-11")
public class SequenceTailTest {
    /** Loads the user classes of this test. */
    @BeforeEach
    public void setUp() {
        UserSignature
            .setUserClass(Stream
                .of("UserTypePoly", "UserTypeBag", "UserTypeTags", "UserOpsSeq", "UserTypeIntString")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /** A user constant lists the elements of its sequence as trailing arguments. */
    @Test
    public void testConstants() throws FormatException {
        checkConstant("UserTypePoly(\"p\",1,2,3)", new UserTypePoly("p", IntSeq.of(1, 2, 3)));
        checkConstant("UserTypePoly(\"p\")", new UserTypePoly("p", IntSeq.of()));
        checkConstant("UserTypeBag(4,4)", new UserTypeBag(IntSeq.of(4, 4)));
        checkConstant("UserTypeBag()", new UserTypeBag(IntSeq.of()));
    }

    /** Tests that a symbol and a value stand for one another. */
    private void checkConstant(String symbol, Object value) throws FormatException {
        assertEquals(value, AlgebraFamily.DEFAULT.toValue(Sort.USER.createConstant(symbol)));
        assertEquals(symbol, JavaUserAlgebra.DEFAULT.toSymbol(value));
        var term = JavaUserAlgebra.DEFAULT.toTerm(value);
        assertEquals(value, eval(term.toParseString()));
    }

    /** A constructor call with the wrong number or sorts of arguments is not a constant. */
    @Test
    public void testConstantErrors() {
        // the fixed part is missing
        assertNoConstant("UserTypePoly()");
        // the fixed part and the tail each have their own sort
        assertNoConstant("UserTypePoly(1,2)");
        assertNoConstant("UserTypePoly(\"p\",1,true)");
        // without a tail, too many constant arguments used to overrun the argument array
        assertNoConstant("UserTypeIntString(1,\"a\",3)");
        assertThrows(FormatException.class, () -> Expression.parse("UserTypeIntString(1,\"a\",3)"));
    }

    /** Tests that a given symbol is rejected as a user constant. */
    private void assertNoConstant(String symbol) {
        assertThrows(FormatException.class, () -> Sort.USER.createConstant(symbol));
    }

    /** The tail arguments of a call reach the operation as one sequence, for every sequence type. */
    @Test
    public void testEvaluation() throws FormatException {
        // 1 + 2*2 + 3*2*2
        assertEquals(17, eval("horner(2,1,2,3)"));
        assertEquals(0, eval("horner(2)"));
        assertEquals(4.0, eval("total(1.5,2.5)"));
        assertEquals(0.0, eval("total()"));
        assertEquals(false, eval("all(true,false)"));
        assertEquals(true, eval("all()"));
        assertEquals("a-b-c", eval("join(\"-\",\"a\",\"b\",\"c\")"));
        assertEquals("", eval("join(\"-\")"));
        assertEquals(3, eval("countCoeffs(UserTypePoly(\"p\",1),UserTypePoly(\"q\",2,3))"));
        assertEquals(0, eval("countCoeffs()"));
        // the tail arguments may be expressions themselves: 1 + 0*2 + 2*4 + 3*8
        assertEquals(33, eval("horner(1+1,1,horner(2),1+1,3)"));
    }

    /** An operation of a user type has the receiving object in front of its other arguments. */
    @Test
    public void testInstanceOperation() throws FormatException {
        assertEquals(2, eval("degree(UserTypePoly(\"p\",1,2,3))"));
        // the polynomial 1 + x at the points 0, 1 and 2
        assertEquals(6, eval("sumAt(UserTypePoly(\"p\",1,1),0,1,2)"));
        assertEquals(0, eval("sumAt(UserTypePoly(\"p\",1,1))"));
    }

    /** The elements and the length of a sequence-valued field are read by generated accessors. */
    @Test
    public void testAccessors() throws FormatException {
        assertEquals(3, eval("coeffsSize(UserTypePoly(\"p\",1,2,3))"));
        assertEquals(0, eval("coeffsSize(UserTypePoly(\"p\"))"));
        assertEquals(1, eval("coeffsAt(UserTypePoly(\"p\",1,2,3),0)"));
        assertEquals(3, eval("coeffsAt(UserTypePoly(\"p\",1,2,3),2)"));
        assertEquals(4, eval("elemsAt(UserTypeBag(4,5),0)"));
        // the position may be an expression, such as the last position
        assertEquals(3,
                     eval("coeffsAt(UserTypePoly(\"p\",1,2,3),coeffsSize(UserTypePoly(\"p\",1,2,3))-1)"));
        // the elements have the sort of the sequence
        assertEquals("b", eval("tagsAt(UserTypeTags(\"a\",\"b\"),1)"));
        assertEquals("ab", eval("concat(tagsAt(UserTypeTags(\"a\",\"b\"),0),\"b\")"));
    }

    /** A position outside the sequence yields an error value, as does a value of another user type
     * if that type is not known when the call is parsed.
     */
    @Test
    public void testAccessorErrors() throws FormatException {
        assertInstanceOf(ErrorValue.class, eval("coeffsAt(UserTypePoly(\"p\",1,2,3),3)"));
        assertInstanceOf(ErrorValue.class, eval("coeffsAt(UserTypePoly(\"p\",1,2,3),-1)"));
        assertInstanceOf(ErrorValue.class, eval("coeffsAt(UserTypePoly(\"p\"),0)"));
        // all user types have the same sort
        var bag = new UserTypeBag(IntSeq.of(1));
        assertInstanceOf(ErrorValue.class, apply("coeffsSize", bag));
        assertInstanceOf(ErrorValue.class, apply("coeffsAt", bag, 0));
        // but the type of a constant is known
        assertThrows(FormatException.class, () -> eval("coeffsSize(UserTypeBag(1))"));
        assertThrows(FormatException.class, () -> eval("coeffsAt(UserTypeBag(1),0)"));
        // the accessors are operators like any other, with their own arguments
        assertThrows(FormatException.class, () -> eval("coeffsAt(UserTypePoly(\"p\",1))"));
        assertThrows(FormatException.class, () -> eval("coeffsAt(UserTypePoly(\"p\",1),true)"));
        assertThrows(FormatException.class, () -> eval("coeffsSize(UserTypePoly(\"p\",1),0)"));
        // the field itself is an operator, which yields the sequence (gh #942)
        assertEquals(IntSeq.of(1), eval("coeffs(UserTypePoly(\"p\",1))"));
    }

    /** Arguments of the wrong sort are found when the expression is parsed. */
    @Test
    public void testCallErrors() {
        assertThrows(FormatException.class, () -> eval("horner()"));
        assertThrows(FormatException.class, () -> eval("horner(2,1,true)"));
        assertThrows(FormatException.class, () -> eval("join(\"-\",\"a\",1)"));
        assertThrows(FormatException.class, () -> eval("sumAt()"));
    }

    /**
     * All user types have the same sort, so a user value of another type than the elements of
     * the sequence is in general only found when the operation is applied; the outcome is
     * an error value. Where the type is known when the call is parsed, as for a constant,
     * it is found then (gh #933).
     */
    @Test
    public void testUserElementError() {
        var poly = new UserTypePoly("p", IntSeq.of(1));
        var bag = new UserTypeBag(IntSeq.of(1));
        assertInstanceOf(ErrorValue.class, apply("countCoeffs", bag));
        assertInstanceOf(ErrorValue.class, apply("countCoeffs", poly, bag));
        assertThrows(FormatException.class, () -> eval("countCoeffs(UserTypeBag(1))"));
        assertThrows(FormatException.class,
                     () -> eval("countCoeffs(UserTypePoly(\"p\",1),UserTypeBag(1))"));
    }

    /**
     * An argument whose sort is not known otherwise, as in a grammar without type graph,
     * gets the sort that the operator has at its position, which in the tail is the sort
     * of the elements; and the call has one typing only.
     * This pins the typing for the sake of gh #942, where a sequence becomes a sort and
     * an operator with a tail also accepts a sequence as a whole: an argument that can be
     * read as an element then has to stay one, and a built-in operator on sequences that
     * shares its name with one of these should not make the call ambiguous unnoticed.
     */
    @Test
    public void testUnsortedArguments() throws FormatException {
        // operations with a tail, for every sequence type
        assertTyping("horner(n,x)", Sort.INT, Sort.INT, Sort.INT);
        assertTyping("horner(a.n,a.x,b.y)", Sort.INT, Sort.INT, Sort.INT, Sort.INT);
        assertTyping("total(x)", Sort.REAL, Sort.REAL);
        assertTyping("all(x,y)", Sort.BOOL, Sort.BOOL, Sort.BOOL);
        assertTyping("join(s,t)", Sort.STRING, Sort.STRING, Sort.STRING);
        assertTyping("countCoeffs(p,q)", Sort.INT, Sort.USER, Sort.USER);
        // a constructor with a tail, and an operation of the user type with one
        assertTyping("UserTypePoly(name,x,y)", Sort.USER, Sort.STRING, Sort.INT, Sort.INT);
        assertTyping("sumAt(p,x)", Sort.INT, Sort.USER, Sort.INT);
        // the generated accessors
        assertTyping("coeffsAt(p,i)", Sort.INT, Sort.USER, Sort.INT);
        assertTyping("coeffsSize(p)", Sort.INT, Sort.USER);
        // a user operation of a name that suits a built-in operator on sequences
        assertTyping("append(p,c)", Sort.USER, Sort.USER, Sort.INT);
        // a tail call gives its sort to the other side of a comparison
        assertTyping("x == horner(n,y)", Sort.BOOL, Sort.INT, Sort.INT);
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

    /** Applies the user operator of a given name to given values,
     * and returns the outcome, which may be an error value.
     */
    private Object apply(String opName, Object... args) {
        var op = UserSignature.getOperators().get(opName);
        assertNotNull(op);
        return AlgebraFamily.DEFAULT.getOperation(op).applyStrict(Arrays.asList(args));
    }

    /** Parses and evaluates a closed expression in the default algebra family. */
    private Object eval(String text) throws FormatException {
        return AlgebraFamily.DEFAULT.toValue(Expression.parse(text).toExpression());
    }

    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
