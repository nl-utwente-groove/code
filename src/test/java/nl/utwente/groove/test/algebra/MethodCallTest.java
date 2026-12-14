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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.SortMap;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the method form of a call of a user operation (gh #951):
 * {@code s.push(1)} for {@code push(s,1)}, for an operation that has a receiver.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class MethodCallTest {
    /** Loads the user classes of this test. */
    @BeforeEach
    public void setUp() {
        UserSignature
            .setUserClass(Stream
                .of("UserTypeStack", "UserTypeQueue", "UserTypeCounter", "UserTypePoly",
                    "UserOpsSeq")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /** A call in method form is the same expression as the call with the receiver
     * as its first argument.
     */
    @Test
    public void testSameExpression() throws FormatException {
        assertEquals(parse("push(x,1)"), parse("x.push(1)"));
        assertEquals(parse("next(x)"), parse("x.next()"));
        assertEquals(parse("sameItems(x,push(y,1))"), parse("x.sameItems(y.push(1))"));
        assertEquals(parse("next(push(push(x,1),2))"), parse("x.push(1).push(2).next()"));
        // the forms can be mixed
        assertEquals(parse("next(push(x,1))"), parse("push(x,1).next()"));
        assertEquals(parse("next(push(x,1))"), parse("next(x.push(1))"));
        // a receiver in parentheses
        assertEquals(parse("next(x)"), parse("(x).next()"));
        // spaces are allowed around the dot
        assertEquals(parse("push(x,1)"), parse("x . push ( 1 )"));
        // an argument can be any expression
        assertEquals(parse("push(x,1+next(x))"), parse("x.push(1 + x.next())"));
        // the call can be an operand
        assertEquals(parse("next(x)+1"), parse("x.next() + 1"));
        assertEquals(parse("-next(x)"), parse("-x.next()"));
        assertEquals(parse("size(items(x))"), parse("size(x.items())"));
    }

    /** The receiver can be the field of a node, also of the node itself. */
    @Test
    public void testFieldReceiver() throws FormatException {
        assertEquals(parse("push(n.stack,1)"), parse("n.stack.push(1)"));
        assertEquals(parse("next(self.stack)"), parse("self.stack.next()"));
        assertEquals(parse("next(stack)"), parse("stack.next()"));
    }

    /** The receiver can be a constant, and the call is evaluated as the other form is. */
    @Test
    public void testEvaluation() throws FormatException {
        assertEquals(2, eval("UserTypeStack(\"s\",1).push(2).next()"));
        assertEquals(1, eval("UserTypeQueue(\"q\",1).push(2).next()"));
        assertEquals(1, eval("UserTypePoly(\"p\",1).append(2).degree()"));
        // a field is an operation with its record as receiver
        assertEquals(5, eval("UserTypeCounter(\"c\",5).count()"));
        assertEquals("c", eval("UserTypeCounter(\"c\",5).name()"));
        assertEquals(2, eval("size(UserTypeStack(\"s\",1,2).items())"));
    }

    /** A sort prefix declares the signature of the call, as in the other form. */
    @Test
    public void testSortPrefix() throws FormatException {
        assertEquals(parse("user:push(x,1)"), parse("user:x.push(1)"));
        assertEquals(parse("user:next(x)+1"), parse("user:x.next() + 1"));
        assertError("int:x.next()", "not applicable");
    }

    /** The tree of a call in method form is displayed in that form, and is not the tree
     * of the other form.
     */
    @Test
    public void testTree() throws FormatException {
        var tree = Expression.parse("x.push(1).next()");
        assertEquals("x.push(1).next()", tree.toLine().toFlatString());
        assertEquals("x.push(1).next()", tree.getParseString());
        assertNotEquals(Expression.parse("next(push(x,1))"), tree);
        assertEquals(Expression.parse("x . push(1) . next()"), tree);
        assertEquals("x.sameItems(y.push(1+2))",
                     Expression.parse("x.sameItems(y.push(1 + 2))").toLine().toFlatString());
        assertEquals("(x).next()", Expression.parse("(x).next()").getParseString());
        // the parse string of a receiver is its own text
        assertEquals("x.push(1)", Expression.parse("x.push(1).next()").getArg(0).getParseString());
        assertEquals("n.stack", Expression.parse("n.stack.next()").getArg(0).getParseString());
    }

    /** Only a user operation with a receiver can be called in method form. */
    @Test
    public void testNoReceiver() {
        // a static user operation
        assertError("x.countCoeffs()", "cannot be called on a value");
        // a constructor
        assertError("x.UserTypeCounter(\"c\",5)", "cannot be called on a value");
        // built-in operators
        assertError("x.max(1)", "cannot be called on a value");
        assertError("x.items().size()", "cannot be called on a value");
        // unknown operators, in either form
        assertError("x.foo()", "'foo' is not a known operator");
        assertError("foo(x)", "'foo' is not a known operator");
        assertError("x.push(1).foo()", "'foo' is not a known operator");
    }

    /** The receiver has to be a user value, of a type that has the operation. */
    @Test
    public void testWrongReceiver() {
        assertError("n.next()", "next");
        assertError("\"a\".next()", "next");
        assertError("UserTypeCounter(\"c\",5).next()", "UserTypeCounter");
        assertError("x.next().next()", "next");
    }

    /** The receiver does not count as an argument in the message about their number. */
    @Test
    public void testArgCount() {
        assertError("x.push()", "expects 1 arguments but has 0");
        assertError("x.next(1)", "expects 0 arguments but has 1");
    }

    /** The name of a user class is no receiver; a field of that name is written with
     * {@code self}.
     */
    @Test
    public void testClassNameReceiver() throws FormatException {
        assertError("UserTypeStack.next()", "name of a user class");
        assertError("UserOpsSeq.next()", "name of a user class");
        assertError("UserNamed.name()", "name of a user class");
        assertEquals(parse("next(self.UserTypeStack)"), parse("self.UserTypeStack.next()"));
        assertEquals(parse("next(n.UserTypeStack)"), parse("n.UserTypeStack.next()"));
    }

    /** Asserts that a given text is no expression, with an error that contains a given text. */
    private void assertError(String text, String message) {
        var exc = assertThrows(FormatException.class, () -> parse(text));
        assertTrue(exc.getMessage().contains(message), exc.getMessage());
    }

    private Object eval(String text) throws FormatException {
        return AlgebraFamily.DEFAULT.toValue(parse(text));
    }

    /** Parses an expression in which {@code x} and {@code y} are user-sorted variables
     * and {@code n} is a string variable.
     */
    private Expression parse(String text) throws FormatException {
        var sortMap = SortMap.newInstance();
        sortMap.add("x", Sort.USER);
        sortMap.add("y", Sort.USER);
        sortMap.add("n", Sort.STRING);
        return Expression.parse(text).toExpression(sortMap);
    }

    static private final QualName PACKAGE_NAME
        = QualName.name("nl.utwente.groove.test.algebra.user");
}
