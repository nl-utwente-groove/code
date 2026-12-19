/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2023
 * University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 *
 * $Id$
 */
package nl.utwente.groove.test.algebra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.Algebras;
import nl.utwente.groove.annotation.Help;
import nl.utwente.groove.algebra.UserCatalog;
import nl.utwente.groove.algebra.UserCatalog.ClassKind;
import nl.utwente.groove.algebra.UserCatalog.Entry;
import nl.utwente.groove.algebra.UserCatalog.Op;
import nl.utwente.groove.algebra.UserCatalog.OpForm;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.test.algebra.user.UserContainer;
import nl.utwente.groove.test.algebra.user.UserNamed;
import nl.utwente.groove.test.algebra.user.UserOps;
import nl.utwente.groove.test.algebra.user.UserTypeStack;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.line.Line.Style;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the catalogue of the loaded user classes (gh #945): the kinds of the classes,
 * what is listed as a field and what as an operation, the lines by which
 * they are shown, their order and their documentation.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class UserCatalogTest {
    /** Unloads the user classes. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /** Without user classes the catalogue is empty. */
    @Test
    public void testEmpty() {
        UserSignature.setUserClass(Collections.emptyList());
        var catalog = UserSignature.getCatalog();
        assertTrue(catalog.isEmpty());
        assertEquals(List.of(), catalog.getEntries());
        assertNull(catalog.getEntry("UserTypeStack"));
        assertNull(catalog.getEntry(UserTypeStack.class));
    }

    /** The entries are the user types and user interfaces together by name, also the user
     * interfaces that were not named when loading, followed by the classes that only hold
     * static operations.
     */
    @Test
    public void testEntries() {
        load("UserTypeStack", "UserOpsStackSeq", "UserOps", "UserTypeIntString", "UserTypeQueue");
        var catalog = UserSignature.getCatalog();
        assertFalse(catalog.isEmpty());
        assertEquals(List
            .of("UserContainer", "UserNamed", "UserTypeIntString", "UserTypeQueue",
                "UserTypeStack", "UserOps", "UserOpsStackSeq"),
                     catalog.getEntries().stream().map(Entry::getName).toList());
        assertEquals(List
            .of(ClassKind.INTERFACE, ClassKind.INTERFACE, ClassKind.TYPE, ClassKind.TYPE,
                ClassKind.TYPE, ClassKind.HOLDER, ClassKind.HOLDER),
                     catalog.getEntries().stream().map(Entry::getKind).toList());
        // lookup by class and by name; a holder class has no name to declare a value by
        var stack = entry("UserTypeStack");
        assertSame(stack, catalog.getEntry(UserTypeStack.class));
        assertSame(UserTypeStack.class, stack.getUserClass());
        assertNull(catalog.getEntry("UserOps"));
        var ops = entry(UserOps.class);
        assertEquals(ClassKind.HOLDER, ops.getKind());
        // the lines of the classes: bold for a user type, bold italic for a user interface
        assertEquals(Line.atom("UserTypeStack").style(Style.BOLD).toHTMLString(),
                     stack.getLine().toHTMLString());
        assertEquals(Line.atom("UserContainer").style(Style.BOLD).style(Style.ITALIC).toHTMLString(),
                     entry("UserContainer").getLine().toHTMLString());
        assertEquals("UserOps", ops.getLine().toHTMLString());
    }

    /** A user interface with a declared field lists it as a field and its other
     * operations by name; the user types that implement it have the field as one
     * of their own, but a component that implements an operation which is not
     * declared a field is none, and stays with the user interface.
     */
    @Test
    public void testInterfaceWithField() {
        load("UserTypeStack", "UserTypeQueue");
        var container = entry("UserContainer");
        var named = entry("UserNamed");
        var stack = entry("UserTypeStack");
        var queue = entry("UserTypeQueue");
        // the user interfaces
        assertEquals(List.of("items: intseq"), lines(container.getFields()));
        assertEquals(List
            .of("isEmpty(): bool", "next(): int", "push(int): user<UserContainer>",
                "sameItems(user<UserContainer>): bool"),
                     lines(container.getOps()));
        assertNull(container.getConstructor());
        assertEquals(List.of(named), container.getInterfaces());
        assertEquals(List.of(queue, stack), container.getImplementers());
        assertEquals(List.of(), named.getFields());
        assertEquals(List.of("name(): string"), lines(named.getOps()));
        assertEquals(List.of(), named.getInterfaces());
        assertEquals(List.of(queue, stack), named.getImplementers());
        // the user types: the field is the operation of the user interface
        for (var type : List.of(stack, queue)) {
            assertEquals(container.getFields(), type.getFields());
            assertEquals(List.of(), type.getOps());
            assertEquals(List.of(container, named), type.getInterfaces());
            assertEquals(List.of(), type.getImplementers());
        }
        var constructor = stack.getConstructor();
        if (constructor == null) {
            throw new AssertionError("No constructor");
        }
        assertEquals(OpForm.CONSTRUCTOR, constructor.form());
        assertEquals("UserTypeStack(string, int*): user<UserTypeStack>", line(constructor));
        // kinds, against the tests of the signature
        var items = container.getFields().get(0);
        assertEquals(OpForm.FIELD, items.form());
        assertTrue(UserSignature.isField(items.operator()));
        assertFalse(items.isStatic());
        for (var op : container.getOps()) {
            assertEquals(OpForm.METHOD, op.form());
            assertFalse(UserSignature.isField(op.operator()));
            assertSame(UserContainer.class, op.impl().receiver());
        }
        var name = named.getOps().get(0);
        assertEquals(OpForm.METHOD, name.form());
        assertSame(UserNamed.class, name.impl().receiver());
    }

    /** A user type lists its components that are fields in the order of their declaration,
     * whether the field is its own or that of a user interface, and after them its own
     * operations: first the ones on a value and then the static ones, both by name.
     */
    @Test
    public void testTypeFieldsAndOps() {
        load("UserTypeBox", "UserTypeCrate", "UserTypeDocumented", "UserTypeIntString");
        var sized = entry("UserSized");
        assertEquals(List.of("weight: int"), lines(sized.getFields()));
        assertEquals(List.of("volume(): int"), lines(sized.getOps()));
        // the component volume implements an operation that is no field
        var box = entry("UserTypeBox");
        assertEquals(List.of("weight: int", "label: int"), lines(box.getFields()));
        assertSame(sized.getFields().get(0), box.getFields().get(0));
        assertEquals(List.of(), box.getOps());
        var crate = entry("UserTypeCrate");
        assertEquals(List.of("weight: int", "load: int"), lines(crate.getFields()));
        assertEquals(List.of(), crate.getOps());
        // declaration order rather than order by name
        var intString = entry("UserTypeIntString");
        assertEquals(List.of("intField: int", "stringField: string"),
                     lines(intString.getFields()));
        assertEquals(List.of("charAt(): string", "isPrefixOf(string): bool"),
                     lines(intString.getOps()));
        assertEquals(List.of(), intString.getInterfaces());
        // instance operations before static ones
        var documented = entry("UserTypeDocumented");
        assertEquals(List.of("value: int"), lines(documented.getFields()));
        assertEquals(List
            .of("plus(int): int", "scaledBy(int): int", "addUp(int, int): int",
                "isBetween(int, int, int): bool", "nought(): int", "whole(int): int"),
                     lines(documented.getOps()));
        assertEquals(List.of(false, false, true, true, true, true),
                     documented.getOps().stream().map(Op::isStatic).toList());
        assertEquals(List
            .of(OpForm.METHOD, OpForm.METHOD, OpForm.STATIC, OpForm.STATIC, OpForm.STATIC,
                OpForm.STATIC),
                     documented.getOps().stream().map(Op::form).toList());
        // every field is one in the sense of the signature, and no other operation is
        for (var entry : UserSignature.getCatalog().getEntries()) {
            for (var field : entry.getFields()) {
                assertEquals(OpForm.FIELD, field.form());
                assertTrue(UserSignature.isField(field.operator()), field.name());
            }
            for (var op : entry.getOps()) {
                assertFalse(UserSignature.isField(op.operator()), op.name());
            }
        }
    }

    /** A class that is neither user type nor user interface lists its static operations
     * by name. The type of a user value is shown by the name of its user type or user
     * interface, also for a sequence of user values; a variable argument tail is marked
     * by a star.
     */
    @Test
    public void testHolderAndTypes() {
        load("UserOps", "UserTypeIntString", "UserOpsStackSeq", "UserTypeStack", "UserOpsSeq",
             "UserTypePoly");
        var ops = entry(UserOps.class);
        assertEquals(List.of(), ops.getFields());
        assertNull(ops.getConstructor());
        assertEquals(List
            .of("get(int, string): user<UserTypeIntString>", "one(): int",
                "randomInt(int): int", "sqrt(real): real"),
                     lines(ops.getOps()));
        ops.getOps().forEach(o -> assertEquals(OpForm.STATIC, o.form()));
        assertEquals(List.of(), ops.getInterfaces());
        assertEquals(List.of(), ops.getImplementers());
        // sequences of user values, as a tail and elsewhere
        assertEquals(List
            .of("depth(user<UserTypeStack>*): int", "longNames(userseq<UserNamed>, int): int",
                "stackAt(userseq<UserTypeStack>, int): user<UserTypeStack>",
                "stacks(int): userseq<UserTypeStack>"),
                     lines(entry(UserSignature.getCatalog(), "UserOpsStackSeq").getOps()));
        // sequences of system values
        assertEquals(List
            .of("all(bool*): bool", "countCoeffs(user<UserTypePoly>*): int",
                "horner(int, int*): int", "join(string, string*): string",
                "total(real*): real"),
                     lines(entry(UserSignature.getCatalog(), "UserOpsSeq").getOps()));
        // the sort is in bold, as in the views of a grammar
        var get = ops.getOps().get(0);
        assertEquals("get(<strong>int</strong>, <strong>string</strong>): "
            + "<strong>user</strong>&#60;UserTypeIntString&#62;", get.line().toHTMLString());
    }

    /** Every user operation has exactly one description, found by its operator. */
    @Test
    public void testOpLookup() {
        load("UserTypeStack", "UserTypeQueue", "UserOps", "UserTypeIntString", "UserTypeBox",
             "UserTypeCrate", "UserTypeDocumented");
        var catalog = UserSignature.getCatalog();
        int count = 0;
        for (var entry : catalog.getEntries()) {
            var constructor = entry.getConstructor();
            if (constructor != null) {
                assertSame(constructor, catalog.getOp(constructor.operator()));
                assertSame(entry.getUserClass(),
                           constructor.impl().executable().getDeclaringClass());
                count++;
            }
            for (var op : entry.getOps()) {
                assertSame(op, catalog.getOp(op.operator()));
                assertSame(entry.getUserClass(), op.impl().executable().getDeclaringClass());
                count++;
            }
            for (var field : entry.getFields()) {
                assertSame(field, catalog.getOp(field.operator()));
                // the field of a user interface is listed by the implementing types as well
                if (entry.getUserClass() == field.impl().executable().getDeclaringClass()) {
                    count++;
                }
            }
        }
        assertEquals(UserSignature.getImplementations().size(), count);
        for (var e : UserSignature.getImplementations().entrySet()) {
            assertSame(e.getValue(), op(e.getKey().getName()).impl());
        }
    }

    /** Every operation has its documentation, with an addition for an indeterminate
     * operation and for one that hides a built-in operator on sequences;
     * the documentation of the built-in operators has none of the user operations.
     */
    @Test
    public void testOpToolTips() {
        load("UserOps", "UserTypeIntString", "UserTypeDocumented", "UserTypeStack");
        var catalog = UserSignature.getCatalog();
        var docMap = Algebras.getOpDocMap();
        for (var operator : UserSignature.getImplementations().keySet()) {
            var op = op(operator.getName());
            assertSame(op, catalog.getOp(operator));
            assertNull(op.hidden());
            assertFalse(docMap.containsValue(op.toolTip()), op.name());
        }
        var randomInt = op("randomInt");
        assertTrue(randomInt.operator().isIndeterminate());
        assertTrue(toText(randomInt.toolTip()).contains("Indeterminate: the outcome"));
        assertFalse(toText(op("one").toolTip()).contains("Indeterminate"));
        var push = toText(op("push").toolTip());
        assertTrue(push.startsWith("Operation push (yields user value)"), push);
        assertTrue(push.contains("Can also be written push(self,"), push);
        assertTrue(push.contains("implemented by " + UserTypeStack.class.getCanonicalName()),
                   push);
        var intField = toText(op("intField").toolTip());
        assertTrue(intField.startsWith("Field intField contains int-typed value"), intField);
        var constructor = toText(op("UserTypeIntString").toolTip());
        assertTrue(constructor.startsWith("Constructor UserTypeIntString (yields user value)"),
                   constructor);
        // an operation with the name of a built-in operator on sequences
        load("UserOpsSeqName");
        var elems = op("elems");
        var hidden = elems.hidden();
        if (hidden == null) {
            throw new AssertionError("No hidden operator");
        }
        assertTrue(hidden.isSequence());
        assertNotNull(hidden.getOperator("elems"));
        assertTrue(toText(elems.toolTip())
            .contains("Hides the built-in operation of that name on sequences"),
                   elems.toolTip());
        assertTrue(toText(elems.toolTip()).contains(hidden.getName() + ":elems"));
    }

    /** The documentation of a user type has the call of its constructor, the Java class,
     * the user interfaces and the display method; that of a user interface the user types
     * that implement it.
     */
    @Test
    public void testEntryToolTips() {
        load("UserTypeStack", "UserTypeDisplay", "UserOps", "UserTypeIntString", "UserSized");
        var stack = toText(entry("UserTypeStack").getToolTip());
        assertTrue(stack.startsWith("User type UserTypeStack"), stack);
        assertTrue(stack.contains("Constructed by UserTypeStack(name, items*)"), stack);
        assertTrue(stack.contains("Java class " + UserTypeStack.class.getCanonicalName()), stack);
        assertTrue(stack.contains("Implements UserContainer, UserNamed"), stack);
        assertFalse(stack.contains("Displayed"), stack);
        var display = toText(entry("UserTypeDisplay").getToolTip());
        assertTrue(display.contains("Constructed by UserTypeDisplay(archive, path, size)"),
                   display);
        assertTrue(display.contains("Displayed through show()"), display);
        assertFalse(display.contains("Implements"), display);
        var container = toText(entry("UserContainer").getToolTip());
        assertTrue(container.startsWith("User interface UserContainer"), container);
        assertTrue(container.contains("Extends UserNamed"), container);
        assertTrue(container.contains("Implemented by UserTypeStack"), container);
        assertFalse(container.contains("Constructed"), container);
        var sized = toText(entry("UserSized").getToolTip());
        assertTrue(sized.contains("Implemented by no user type"), sized);
        var ops = entry(UserOps.class);
        assertTrue(toText(ops.getToolTip()).startsWith("User operations of UserOps"));
    }

    /** The catalogue is kept as long as the user classes are, and is another object
     * after they have been loaded anew, also if they are the same classes.
     */
    @Test
    public void testReload() {
        load("UserOps", "UserTypeIntString");
        var old = UserSignature.getCatalog();
        assertSame(old, UserSignature.getCatalog());
        assertNull(old.getEntry("UserTypeDocumented"));
        load("UserTypeDocumented");
        var fresh = UserSignature.getCatalog();
        assertNotSame(old, fresh);
        assertNotNull(fresh.getEntry("UserTypeDocumented"));
        assertNull(fresh.getEntry("UserTypeIntString"));
        // the old catalogue still describes the classes it was built from
        assertNotNull(old.getEntry("UserTypeIntString"));
        load("UserTypeDocumented");
        var again = UserSignature.getCatalog();
        assertNotSame(fresh, again);
        assertEquals(lines(entry(fresh, "UserTypeDocumented").getOps()),
                     lines(entry(again, "UserTypeDocumented").getOps()));
    }

    /** The summary of a user type or user interface lists its own operations on a value
     * by name, followed by those it has through each of its user interfaces; fields,
     * constructors and static operations are left out. A class without operations
     * on a value and a holder class have none.
     */
    @Test
    public void testSummary() {
        load("UserTypeStack", "UserTypeCounter", "UserTypeIntString", "UserTypeDocumented",
             "UserTypeTags", "UserOps");
        // interface operations only
        assertEquals("Operations of UserTypeStack through UserContainer: "
            + "isEmpty(), next(), push(), sameItems(); through UserNamed: name()",
                     summary(entry("UserTypeStack")));
        assertEquals("Operations of UserTypeCounter through UserNamed: name()",
                     summary(entry("UserTypeCounter")));
        // a user interface that extends another
        assertEquals("Operations of UserContainer: isEmpty(), next(), push(), sameItems(); "
            + "through UserNamed: name()", summary(entry("UserContainer")));
        assertEquals("Operations of UserNamed: name()", summary(entry("UserNamed")));
        // own operations only
        assertEquals("Operations of UserTypeIntString: charAt(), isPrefixOf()",
                     summary(entry("UserTypeIntString")));
        // no static operations, no constructor, no fields
        var documented = summary(entry("UserTypeDocumented"));
        assertEquals("Operations of UserTypeDocumented: plus(), scaledBy()", documented);
        assertFalse(documented.contains("addUp"), documented);
        assertFalse(documented.contains("value"), documented);
        assertFalse(documented.contains("UserTypeDocumented()"), documented);
        var stack = summary(entry("UserTypeStack"));
        assertFalse(stack.contains("items"), stack);
        assertFalse(stack.contains("UserTypeStack()"), stack);
        // without operations on a value: fields only
        assertNull(entry("UserTypeTags").getSummary());
        // a holder class
        assertNull(entry(UserOps.class).getSummary());
        // the names are formatted as source text
        var html = entry("UserTypeStack").getSummary();
        assertNotNull(html);
        assertTrue(html.contains(Help.source("UserContainer")), html);
        assertFalse(html.contains("<html>"), html);
        // without operations on a value: static ones only (whose field names clash
        // with those of UserTypeIntString, hence a separate load)
        load("UserTypeIntBool");
        assertNull(entry("UserTypeIntBool").getSummary());
    }

    /** Returns the summary of an entry as flat text, failing if there is none. */
    private String summary(Entry entry) {
        var result = entry.getSummary();
        if (result == null) {
            throw new AssertionError("No summary for " + entry.getName());
        }
        return toText(result);
    }

    /** Returns the entry of the user type or user interface of a given name
     * in the current catalogue. */
    private Entry entry(String name) {
        return entry(UserSignature.getCatalog(), name);
    }

    /** Returns the entry of a given name in a catalogue; for a class that holds
     * static operations, this is the first of that name. */
    private Entry entry(UserCatalog catalog, String name) {
        var result = catalog
            .getEntries()
            .stream()
            .filter(e -> e.getName().equals(name))
            .findFirst()
            .orElseThrow(() -> new AssertionError("No entry for " + name));
        if (result.getKind() != ClassKind.HOLDER) {
            assertSame(result, catalog.getEntry(name));
        }
        return result;
    }

    /** Returns the entry of a given class in the current catalogue. */
    private Entry entry(Class<?> claz) {
        var result = UserSignature.getCatalog().getEntry(claz);
        if (result == null) {
            throw new AssertionError("No entry for " + claz);
        }
        return result;
    }

    /** Returns the description of the loaded user operation of a given name. */
    private Op op(String name) {
        var operator = UserSignature.getOperators().get(name);
        var result = operator == null
            ? null
            : UserSignature.getCatalog().getOp(operator);
        if (result == null) {
            throw new AssertionError("No operation " + name);
        }
        return result;
    }

    /** Returns the line of an operation as flat text. */
    private String line(Op op) {
        return op.line().toFlatString();
    }

    /** Returns the lines of given operations as flat text. */
    private List<String> lines(List<Op> ops) {
        return ops.stream().map(this::line).toList();
    }

    /** Returns a HTML text without its tags. */
    private String toText(String html) {
        return html.replaceAll("<[^>]*>", "");
    }

    private void load(String... classNames) {
        var qualClassNames = Arrays.stream(classNames).map(PACKAGE_NAME::extend).toList();
        try {
            UserSignature.checkUserClass(qualClassNames).throwException();
        } catch (FormatException exc) {
            throw new AssertionError(exc.getMessage(), exc);
        }
        UserSignature.setUserClass(qualClassNames);
    }

    static private final QualName PACKAGE_NAME
        = QualName.name("nl.utwente.groove.test.algebra.user");
}
