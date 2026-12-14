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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.FieldExpr;
import nl.utwente.groove.algebra.syntax.SortMap;
import nl.utwente.groove.grammar.type.TypeLabel;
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
                    "UserOpsSeq", "UserTypeBox", "UserTypeCrate")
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
        assertEquals(parse("push(m.stack,1)"), parse("m.stack.push(1)"));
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
        assertEquals("m.stack", Expression.parse("m.stack.next()").getArg(0).getParseString());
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
        assertEquals(parse("next(m.UserTypeStack)"), parse("m.UserTypeStack.next()"));
    }

    /** A field of a user type is written without parentheses, after a variable,
     * a field of a node or any other term.
     */
    @Test
    public void testField() throws FormatException {
        assertEquals(parse("count(x)"), parse("x.count"));
        assertEquals(parse("count(x)+1"), parse("x.count + 1"));
        assertEquals(parse("size(coeffs(x))"), parse("size(x.coeffs)"));
        // the parentheses are still allowed
        assertEquals(parse("x.count()"), parse("x.count"));
        // after a call or a term in parentheses
        assertEquals(parse("coeffs(append(x,1))"), parse("x.append(1).coeffs"));
        assertEquals(parse("count(x)"), parse("(x).count"));
        assertEquals(5, eval("UserTypeCounter(\"c\",5).count"));
        assertEquals(2, eval("size(UserTypePoly(\"p\",1).append(2).coeffs)"));
        // after a field of a node, where the nodes are not known
        assertEquals(parse("count(m.a)"), parse("m.a.count"));
        assertEquals(parse("count(self.a)"), parse("self.a.count"));
        // two names are a field of a node, as they were
        assertTrue(parse("int:m.count") instanceof FieldExpr);
        assertTrue(parse("int:self.count") instanceof FieldExpr);
    }

    /** An operation that is declared a field is written as one, whether it belongs
     * to a user type or to a user interface, and however the user types implement
     * the latter: by a component or by a method. An operation of a user interface
     * that is not declared a field is none, also where a component implements it.
     */
    @Test
    public void testDeclaredField() throws FormatException {
        // declared in the user interface: the type of x is not known
        assertEquals(parse("weight(x)"), parse("x.weight"));
        assertEquals(parse("x.weight()"), parse("x.weight"));
        assertEquals(parse("items(x)"), parse("x.items"));
        assertEquals(4, eval("UserTypeBox(4, 5, 6).weight"));
        assertEquals(4, eval("UserTypeCrate(3).weight"));
        assertEquals(2, eval("size(UserTypeStack(\"s\", 1, 2).items)"));
        // declared in the user type, and computed
        assertEquals(1, eval("UserTypeCrate(3).halfLoad"));
        // a component of the user type only
        assertEquals(6, eval("UserTypeBox(4, 5, 6).label"));
        // displayed and generated as a field
        assertEquals("x.weight", parse("weight(x)").toDisplayString());
        assertEquals("x.items", parse("items(x)").toDisplayString());
        assertEquals("x.weight", generate("weight(x)"));
        assertEquals("x.halfLoad", generate("halfLoad(x)"));
        // not declared a field
        assertEquals(5, eval("UserTypeBox(4, 5, 6).volume()"));
        assertEquals("x.volume()", parse("volume(x)").toDisplayString());
        assertError("x.volume", "write 'volume()' for the operation of that name, or declare it a field");
        assertError("UserTypeBox(4, 5, 6).volume", "write 'volume()'");
        // an operation with arguments cannot be declared one
        var exc = assertThrows(FormatException.class, () -> parse("x.push"));
        assertFalse(String.valueOf(exc.getMessage()).contains("declare it a field"));
    }

    /** Where the nodes are known, a name that is neither a node nor a variable
     * is a field of the node itself, and a node hides a field of its name.
     */
    @Test
    public void testFieldOfSelfField() throws FormatException {
        // m is a node, a is not
        assertEquals(parse("count(a)", "m"), parse("a.count", "m"));
        assertEquals(parse("count(m.a)", "m"), parse("m.a.count", "m"));
        assertEquals(parse("count(self.m)", "m"), parse("self.m.count", "m"));
        assertTrue(parse("int:m.count", "m") instanceof FieldExpr);
        // an unknown node is still reported as a field of a node
        assertTrue(parse("int:a.b", "m") instanceof FieldExpr);
        // an operation without parentheses is recognised as such
        assertError("a.degree", "write 'degree()'", "m");
    }

    /** A sort prefix of a field declares the sort of its value. */
    @Test
    public void testFieldSortPrefix() throws FormatException {
        assertEquals(parse("count(x)"), parse("int:x.count"));
        assertEquals(parse("count(m.a)"), parse("int:m.a.count"));
        assertEquals(parse("count(x)"), parse("int:(x).count"));
        assertError("string:x.count", "distinct from derived sort");
        assertError("string:(x).count", "not applicable");
    }

    /** Only a field of a user type is written without parentheses, on a user value
     * of a type that has it.
     */
    @Test
    public void testNoField() {
        // an operation that is not a field
        assertError("x.degree", "write 'degree()'");
        assertError("(x).degree", "write 'degree()'");
        // a field that implements an operation of a user interface is that operation
        assertError("x.name", "write 'name()'");
        assertError("x.foo", "'foo' in 'x.foo' is not a field of a user type");
        assertError("(x).foo", "'foo' is not a field of a user type");
        assertError("x.max", "not a field of a user type");
        // not a user value
        assertError("n.count", "is of sort string");
        assertError("x.count.count", "which has no fields");
        assertError("m.a.count.count", "which has no fields");
        // a user value of another type
        assertError("UserTypeStack(\"s\",1).count", "UserTypeCounter");
        assertError("x.", "Unexpected");
        assertError("(x).", "Expected an identifier");
    }

    /** The tree of a field is displayed as it was written, and relabelling an edge
     * changes the name of a field of a node but not that of a field of a user value.
     */
    @Test
    public void testFieldTree() throws FormatException {
        var tree = Expression.parse("x.append(1).coeffs");
        assertEquals("x.append(1).coeffs", tree.toLine().toFlatString());
        assertNotEquals(Expression.parse("x.append(1).coeffs()"), tree);
        assertEquals("m.a.count", Expression.parse("m.a.count").toLine().toFlatString());
        var sortMap = sortMap();
        var a = TypeLabel.createBinaryLabel("a");
        var b = TypeLabel.createBinaryLabel("b");
        var count = TypeLabel.createBinaryLabel("count");
        assertEquals("m.b.count",
                     Expression.parse("m.a.count").relabel(a, b, sortMap).getParseString());
        tree = Expression.parse("m.a.count");
        assertSame(tree, tree.relabel(count, b, sortMap));
        tree = Expression.parse("x.count");
        assertSame(tree, tree.relabel(count, b, sortMap));
        // two names are a field of a node
        assertEquals("m.b", Expression.parse("m.count").relabel(count, b, sortMap).getParseString());
        // with the nodes known, the first name can be a field of the node itself
        sortMap.addNodeIds(List.of("m"));
        assertEquals("b.count",
                     Expression.parse("a.count").relabel(a, b, sortMap).getParseString());
        assertEquals("m.b", Expression.parse("m.count").relabel(count, b, sortMap).getParseString());
        assertEquals("b.count+1",
                     Expression.parse("a.count+1").relabel(a, b, sortMap).getParseString());
    }

    /** A call of an operation with a receiver is displayed in method form and a field
     * without parentheses, whichever way it was written.
     */
    @Test
    public void testDisplay() throws FormatException {
        assertEquals("x.push(1)", parse("push(x,1)").toDisplayString());
        assertEquals("x.push(1)", parse("x.push(1)").toDisplayString());
        assertEquals("x.push(1).push(2).next()",
                     parse("next(push(push(x,1),2))").toDisplayString());
        assertEquals("x.sameItems(y.push(1 + 2))",
                     parse("sameItems(x,push(y,1+2))").toDisplayString());
        assertEquals("x.count", parse("count(x)").toDisplayString());
        assertEquals("x.count", parse("x.count()").toDisplayString());
        assertEquals("m.a.count + 1", parse("count(m.a)+1").toDisplayString());
        assertEquals("size(x.append(1).coeffs)",
                     parse("size(coeffs(append(x,1)))").toDisplayString());
        // a field that implements an operation of a user interface is that operation
        assertEquals("x.name()", parse("name(x)").toDisplayString());
        // operations without a receiver are displayed as they were
        assertEquals("countCoeffs(x, y)", parse("countCoeffs(x,y)").toDisplayString());
        assertEquals("UserTypeCounter(n, x.count)",
                     parse("UserTypeCounter(n,count(x))").toDisplayString());
    }

    /** The text that is generated for an expression is in method form as well,
     * and is parsed back to that expression.
     */
    @Test
    public void testGeneratedText() throws FormatException {
        assertEquals("x.push(1)", generate("push(x,1)"));
        assertEquals("x.push(x.next())", generate("push(x,next(x))"));
        assertEquals("x.count", generate("count(x)"));
        assertEquals("m.a.count", generate("count(m.a)"));
        assertEquals("self.a.count", generate("count(self.a)"));
        assertEquals("countCoeffs(x)", generate("countCoeffs(x)"));
        // a sort prefix of a call is not one of a field
        assertEquals("user:x.count()", generate("user:count(x)"));
        assertEquals("user:x.push(1)", generate("user:push(x,1)"));
        // a sort prefix of the receiver is not one of the call
        assertEquals("(user:x).count", generate("count(user:x)"));
        assertEquals("(user:x.push(1)).next()", generate("next(user:push(x,1))"));
        // a field of the node itself would be taken for a node
        assertEquals("a.count()", generate("count(a)"));
        assertEquals("a.next()", generate("next(a)"));
    }

    /** Returns the text that is generated for the expression parsed from a given text,
     * after testing that it is parsed back to the same expression.
     */
    private String generate(String text) throws FormatException {
        // the element of a sequence has no text of its own yet
        var expr = ((CallExpr) parse("[" + text + "]")).getArgs().get(0);
        var result = expr.toParseString();
        assertEquals(expr, parse(result));
        return result;
    }

    /** Asserts that a given text is no expression, with an error that contains a given text. */
    private void assertError(String text, String message, String... nodeIds) {
        var exc = assertThrows(FormatException.class, () -> parse(text, nodeIds));
        var actual = String.valueOf(exc.getMessage());
        assertTrue(actual.contains(message), actual);
    }

    private Object eval(String text) throws FormatException {
        return AlgebraFamily.DEFAULT.toValue(parse(text));
    }

    /** Parses an expression in which {@code x} and {@code y} are user-sorted variables
     * and {@code n} is a string variable.
     */
    private Expression parse(String text) throws FormatException {
        return Expression.parse(text).toExpression(sortMap());
    }

    /** Parses an expression as {@link #parse(String)} does, in a context
     * in which the nodes that have fields are known.
     * @param nodeIds the identifiers of those nodes
     */
    private Expression parse(String text, String... nodeIds) throws FormatException {
        var sortMap = sortMap();
        if (nodeIds.length > 0) {
            sortMap.addNodeIds(List.of(nodeIds));
        }
        return Expression.parse(text).toExpression(sortMap);
    }

    /** Returns a sort map in which {@code x} and {@code y} are user-sorted variables
     * and {@code n} is a string variable, and the nodes are not known.
     */
    private SortMap sortMap() {
        var result = SortMap.newInstance();
        result.add("x", Sort.USER);
        result.add("y", Sort.USER);
        result.add("n", Sort.STRING);
        return result;
    }

    static private final QualName PACKAGE_NAME
        = QualName.name("nl.utwente.groove.test.algebra.user");
}
