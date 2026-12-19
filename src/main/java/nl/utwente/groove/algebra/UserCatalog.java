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
package nl.utwente.groove.algebra;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.UserSignature.Impl;
import nl.utwente.groove.annotation.Help;
import nl.utwente.groove.annotation.ToolTipHeader;
import nl.utwente.groove.annotation.ToolTipPars;
import nl.utwente.groove.annotation.UserDisplay;
import nl.utwente.groove.annotation.UserInterface;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserType;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.HTMLConverter;
import nl.utwente.groove.util.Strings;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.line.Line.Style;

/**
 * Catalogue of the currently loaded user classes (gh #945): a description of the
 * user types, the user interfaces and the classes that hold static user operations,
 * each with its fields and operations as a display shows them.
 * A user type is described as a node type is: by its name, with its fields
 * as its attributes, followed by its operations.
 * Every user operation is listed with the class that declares it, and only there,
 * except that a field which a user interface declares is also a field of every
 * user type that implements the interface.
 * <p>
 * A catalogue is immutable and describes the user classes at the time it was built;
 * {@link UserSignature#getCatalog()} yields another object after the user classes
 * have been loaded anew, so that a catalogue is tested for being up to date
 * by identity.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public final class UserCatalog {
    /** Constructs a catalogue with given entries, in the order in which they are listed.
     * @param opMap the descriptions of the user operations in the entries, by their operators
     */
    private UserCatalog(List<Entry> entries, Map<Operator,@Nullable Op> opMap) {
        this.entries = List.copyOf(entries);
        this.opMap = opMap;
        for (var entry : entries) {
            this.classMap.put(entry.getUserClass(), entry);
            if (entry.getKind() != ClassKind.HOLDER) {
                this.nameMap.putIfAbsent(entry.getName(), entry);
            }
        }
    }

    /** Returns the entries of this catalogue: the user types and user interfaces
     * together, ordered by name, followed by the classes that hold static operations,
     * ordered by name.
     */
    public List<Entry> getEntries() {
        return this.entries;
    }

    private final List<Entry> entries;

    /** Tests if this catalogue has no entries, which is the case if no user classes are loaded. */
    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    /** Returns the entry of a given user class.
     * @return the entry, or {@code null} if the class is not among the user classes
     * of this catalogue
     */
    public @Nullable Entry getEntry(Class<?> userClass) {
        return this.classMap.get(userClass);
    }

    /** The entries by their classes. Only looked up. */
    private final Map<Class<?>,@Nullable Entry> classMap = new HashMap<>();

    /** Returns the entry of the user type or user interface of a given name,
     * which is the name by which a graph or control program declares the type
     * of a user value (as in {@code user<Stack>}).
     * @param name the simple name of a user type or user interface
     * @return the entry, or {@code null} if this catalogue has no user type
     * or user interface of that name
     */
    public @Nullable Entry getEntry(String name) {
        return this.nameMap.get(name);
    }

    /** The entries of the user types and user interfaces by their names. Only looked up. */
    private final Map<String,@Nullable Entry> nameMap = new HashMap<>();

    /** Returns the description of a given user operator.
     * @return the description, or {@code null} if the operator is not
     * among the user operations of this catalogue
     */
    public @Nullable Op getOp(Operator operator) {
        return this.opMap.get(operator);
    }

    /** The descriptions of the user operations by their operators. Only looked up. */
    private final Map<Operator,@Nullable Op> opMap;

    /** Kind of user class. */
    public enum ClassKind {
        /** A user type: a record type whose values are user values. */
        TYPE,
        /** A user interface: a type for the values of the user types that implement it. */
        INTERFACE,
        /** A class that is neither of the above and holds static user operations. */
        HOLDER;
    }

    /** Form of a user operation, which determines how a call of it is written. */
    public enum OpForm {
        /** The constructor of a user type, called by the name of the type. */
        CONSTRUCTOR,
        /** A field of a user value (see {@link UserSignature#isField}), written
         * without parentheses after the value. */
        FIELD,
        /** An operation on a user value that is no field, called in method form after the value. */
        METHOD,
        /** An operation without a receiving value. */
        STATIC;
    }

    /**
     * Description of a user operation.
     * @param operator the operator
     * @param impl the implementation of the operator
     * @param form the form of the operation
     * @param line the operation as a display shows it under its class: a field as an
     * attribute of a node type is shown, as in {@code items: intseq}, and another operation
     * by what is written to call it, without the receiving value and with the types of
     * the parameters in place of their names, as in {@code push(int): user<Stack>}.
     * A user value has the name of its user type or user interface, as in a graph or
     * a control program, and a variable argument tail is marked by a star.
     * The line does not show that an operation is static; that is left to the display.
     * @param toolTip HTML-formatted documentation of the operation
     * @param hidden a sequence sort that has a built-in operator of the name of this operation,
     * which this operation hides in a call with arguments of unknown sort;
     * {@code null} if there is none
     */
    public record Op(Operator operator, Impl impl, OpForm form, Line line, String toolTip,
        @Nullable Sort hidden) {
        /** Returns the name of the operation. */
        public String name() {
            return operator().getName();
        }

        /** Tests if the operation has no receiving value: a constructor or a static operation. */
        public boolean isStatic() {
            return impl().receiver() == null;
        }
    }

    /**
     * Description of a user class.
     * Entries are compared by identity: they belong to one catalogue.
     */
    public static final class Entry {
        /** Constructs the entry of a given class, without the entries it is related to. */
        private Entry(Class<?> userClass, ClassKind kind, @Nullable Op constructor,
                      List<Op> fields, List<Op> ops) {
            this.userClass = userClass;
            this.kind = kind;
            this.constructor = constructor;
            this.fields = List.copyOf(fields);
            this.ops = List.copyOf(ops);
        }

        /** Returns the user class that this entry describes. */
        public Class<?> getUserClass() {
            return this.userClass;
        }

        private final Class<?> userClass;

        /** Returns the name of the user class, which is its simple name. */
        public String getName() {
            return this.userClass.getSimpleName();
        }

        /** Returns the kind of the user class. */
        public ClassKind getKind() {
            return this.kind;
        }

        private final ClassKind kind;

        /** Returns the line by which a display shows the user class: its name,
         * in bold for a user type and in bold italic for a user interface,
         * as a node type and an abstract node type are shown.
         */
        public Line getLine() {
            var result = Line.atom(getName());
            return switch (getKind()) {
            case TYPE -> result.style(Style.BOLD);
            case INTERFACE -> result.style(Style.BOLD).style(Style.ITALIC);
            case HOLDER -> result;
            };
        }

        /** Returns the constructor of the user class.
         * @return the constructor; {@code null} if the class is not a user type,
         * or is one that has errors in its fields
         */
        public @Nullable Op getConstructor() {
            return this.constructor;
        }

        private final @Nullable Op constructor;

        /** Returns the fields of the user class: for a user type its components
         * that are written as a field, in the order of their declaration, and for
         * a user interface the operations that it declares a field, ordered by name.
         * A component of a user type that implements an operation of a user interface
         * which is not declared a field is none: it is written as that operation is,
         * and is listed with the user interface.
         * A field of a user type that implements a declared field of a user interface
         * is the operation of that user interface.
         */
        public List<Op> getFields() {
            return this.fields;
        }

        private final List<Op> fields;

        /** Returns the operations that the user class declares, apart from its constructor
         * and its fields: the ones with a receiving value, ordered by name,
         * followed by the static ones, ordered by name.
         * @see Op#isStatic()
         */
        public List<Op> getOps() {
            return this.ops;
        }

        private final List<Op> ops;

        /** Returns the entries of the user interfaces that the user class implements or
         * extends, directly or through other interfaces, ordered by name.
         * A value of the user class has the operations of those user interfaces as well.
         */
        public List<Entry> getInterfaces() {
            return Collections.unmodifiableList(this.interfaces);
        }

        private final List<Entry> interfaces = new ArrayList<>();

        /** Returns the entries of the user types that implement the user class,
         * ordered by name; empty if the user class is not a user interface.
         */
        public List<Entry> getImplementers() {
            return Collections.unmodifiableList(this.implementers);
        }

        private final List<Entry> implementers = new ArrayList<>();

        /** Returns the HTML-formatted documentation of the user class:
         * for a user type the call of its constructor, the Java class, the user interfaces
         * that it implements and its display method (see {@link UserDisplay}), if any;
         * for a user interface the Java class, the user interfaces that it extends
         * and the user types that implement it; for another class the Java class.
         */
        public String getToolTip() {
            var result = this.toolTip;
            if (result == null) {
                this.toolTip = result = computeToolTip();
            }
            return result;
        }

        private @Nullable String toolTip;

        private String computeToolTip() {
            var lines = new ArrayList<String>();
            lines.add(Help.bf(switch (getKind()) {
            case TYPE -> "User type ";
            case INTERFACE -> "User interface ";
            case HOLDER -> "User operations of ";
            } + Help.source(getName())));
            var constructor = getConstructor();
            if (constructor != null) {
                var components = this.userClass.getRecordComponents();
                assert components != null; // a user type is a record
                var names = new ArrayList<String>();
                Arrays.stream(components).map(c -> c.getName()).forEach(names::add);
                if (constructor.operator().hasTail()) {
                    // the last component takes any number of arguments
                    names.add(names.removeLast() + "*");
                }
                lines
                    .add("Constructed by "
                        + Help.source(getName() + "(" + String.join(", ", names) + ")"));
            }
            lines.add("Java class " + Help.source(this.userClass.getCanonicalName()));
            if (!this.interfaces.isEmpty()) {
                lines.add((getKind() == ClassKind.INTERFACE
                    ? "Extends "
                    : "Implements ") + toNames(this.interfaces));
            }
            if (getKind() == ClassKind.INTERFACE) {
                lines.add(this.implementers.isEmpty()
                    ? "Implemented by no user type"
                    : "Implemented by " + toNames(this.implementers));
            }
            var display = UserSignature.getDisplayMethod(this.userClass);
            if (display != null) {
                lines.add("Displayed through " + Help.source(display.getName() + "()"));
            }
            return Help.html(String.join(HTMLConverter.HTML_LINEBREAK, lines));
        }

        /** Returns a summary of what can be done with a value of the user class,
         * for a place where such a value is held or declared: one HTML-formatted line,
         * without the tags of a document, that lists the operations on a value by name.
         * The operations that the user class declares come first, followed for every
         * user interface that it implements or extends by the operations it has through
         * that interface, as in
         * {@code Operations of Stack: reverse(); through Container: isEmpty(), push()}.
         * The fields are left out, as the value shows them, and so are the constructor
         * and the static operations, which are not called on a value.
         * @return the summary; {@code null} if a value of the user class has no operations
         * but its fields, and for a class that has no values
         */
        public @Nullable String getSummary() {
            if (getKind() == ClassKind.HOLDER) {
                return null;
            }
            var result = new StringBuilder();
            var own = toCalls(this);
            if (!own.isEmpty()) {
                result.append(": ");
                result.append(own);
            }
            for (var inherited : this.interfaces) {
                var calls = toCalls(inherited);
                if (!calls.isEmpty()) {
                    result.append(result.isEmpty()
                        ? " "
                        : "; ");
                    result.append("through " + Help.source(inherited.getName()) + ": ");
                    result.append(calls);
                }
            }
            return result.isEmpty()
                ? null
                : result.insert(0, "Operations of " + Help.source(getName())).toString();
        }

        /** Returns the calls of the operations that a given entry declares on a value,
         * without arguments, formatted as source text and separated by commas.
         * @return the calls; the empty string if the entry declares no such operation
         */
        private static String toCalls(Entry entry) {
            var calls = entry
                .getOps()
                .stream()
                .filter(o -> !o.isStatic())
                .map(o -> o.name() + "()")
                .toList();
            return calls.isEmpty()
                ? ""
                : Help.source(String.join(", ", calls));
        }

        /** Returns the names of given entries, formatted as source text and separated by commas. */
        private static String toNames(List<Entry> entries) {
            return String.join(", ", entries.stream().map(e -> Help.source(e.getName())).toList());
        }

        @Override
        public String toString() {
            return getKind() + " " + getName();
        }
    }

    /** Computes the catalogue of the currently loaded user classes. */
    static UserCatalog compute() {
        var userTypes = UserSignature.getUserTypes();
        // the classes whose names stand for the type of a user value; only looked up
        Set<Class<?>> named = new HashSet<>(userTypes);
        for (var claz : UserSignature.getUserClasses()) {
            if (claz.getAnnotation(UserInterface.class) != null) {
                named.add(claz);
            }
        }
        // the operations, by the classes that declare them and by their operators
        var declared = new LinkedHashMap<Class<?>,List<Op>>();
        var opMap = new HashMap<Operator,@Nullable Op>();
        var tokenMap = Algebras.newOpTokenMap();
        for (var e : UserSignature.getImplementations().entrySet()) {
            var operator = e.getKey();
            var impl = e.getValue();
            // the tokens are those of the documentation of the built-in operators
            // (see Algebras#getOpDocMap), which had the user operations before gh #945
            tokenMap.put("Q" + operator.getName(), operator.getName());
            var help = createHelp(operator, impl, tokenMap);
            var hidden = UserSignature.getHiddenSeqSort(operator);
            if (operator.isIndeterminate()) {
                help
                    .addBody(PARAGRAPH
                        + "Indeterminate: the outcome is not fully determined by the arguments.");
            }
            if (hidden != null) {
                help
                    .addBody(PARAGRAPH + "Hides the built-in operation of that name on sequences"
                        + " in a call with arguments of unknown sort; write a sort prefix, such as "
                        + Help.source(hidden.getName() + ":" + operator.getName())
                        + ", for the built-in one.");
            }
            var form = operator.isConstructor()
                ? OpForm.CONSTRUCTOR
                : impl.receiver() == null
                    ? OpForm.STATIC
                    : UserSignature.isField(operator)
                        ? OpForm.FIELD
                        : OpForm.METHOD;
            var op = new Op(operator, impl, form, createLine(operator, impl, form, named),
                help.getTip(), hidden);
            declared
                .computeIfAbsent(impl.executable().getDeclaringClass(), c -> new ArrayList<>())
                .add(op);
            opMap.put(operator, op);
        }
        // the entries, without the relations between them
        var entries = new ArrayList<Entry>();
        for (var claz : UserSignature.getUserClasses()) {
            var ops = declared.get(claz);
            ClassKind kind;
            if (userTypes.contains(claz)) {
                kind = ClassKind.TYPE;
            } else if (claz.getAnnotation(UserInterface.class) != null) {
                kind = ClassKind.INTERFACE;
            } else if (ops != null) {
                kind = ClassKind.HOLDER;
            } else {
                // a class without any operation that could be installed
                continue;
            }
            entries.add(createEntry(claz, kind, ops == null
                ? List.of()
                : ops, opMap));
        }
        entries.sort(ENTRY_ORDER);
        // the relations between the entries
        for (var entry : entries) {
            if (entry.getKind() != ClassKind.INTERFACE) {
                continue;
            }
            for (var other : entries) {
                if (other == entry || other.getKind() == ClassKind.HOLDER
                    || !entry.getUserClass().isAssignableFrom(other.getUserClass())) {
                    continue;
                }
                other.interfaces.add(entry);
                if (other.getKind() == ClassKind.TYPE) {
                    entry.implementers.add(other);
                }
            }
        }
        return new UserCatalog(entries, opMap);
    }

    /** Creates the entry of a given user class, without the entries it is related to.
     * @param declared the operations that the class declares
     * @param opMap the descriptions of all user operations, by their operators
     */
    private static Entry createEntry(Class<?> claz, ClassKind kind, List<Op> declared,
                                     Map<Operator,@Nullable Op> opMap) {
        @Nullable Op constructor = null;
        var fields = new ArrayList<Op>();
        var ops = new ArrayList<Op>();
        for (var op : declared) {
            switch (op.form()) {
            case CONSTRUCTOR -> constructor = op;
            case FIELD -> fields.add(op);
            default -> ops.add(op);
            }
        }
        var components = claz.getRecordComponents();
        if (kind == ClassKind.TYPE && components != null) {
            // the components that are fields, in the order of their declaration: the field
            // is either an operator of its own or the field of a user interface
            var declaredFields = new ArrayList<>(fields);
            fields.clear();
            for (var component : components) {
                var operator = UserSignature.getOperators().get(component.getName());
                var op = operator == null
                    ? null
                    : opMap.get(operator);
                if (op == null || op.form() != OpForm.FIELD) {
                    continue;
                }
                var receiver = op.impl().receiver();
                if (op.impl().executable().equals(component.getAccessor())
                    || receiver != null && receiver != claz && receiver.isAssignableFrom(claz)) {
                    fields.add(op);
                }
            }
            // an operation of a user type that is wrongly declared a field is no component
            declaredFields.removeAll(fields);
            ops.addAll(declaredFields);
        } else {
            fields.sort(OP_ORDER);
        }
        ops.sort(Comparator.comparing(Op::isStatic).thenComparing(OP_ORDER));
        return new Entry(claz, kind, constructor, fields, ops);
    }

    /** Returns the line by which a given user operation is shown (see {@link Op#line()}).
     * @param named the user types and user interfaces, whose names are shown
     * as the type of a user value
     */
    private static Line createLine(Operator operator, Impl impl, OpForm form,
                                   Set<Class<?>> named) {
        var result = Line.atom(operator.getName());
        if (form != OpForm.FIELD) {
            result = result.append("(");
            var sorts = operator.getParamSorts();
            int first = impl.receiver() == null
                ? 0
                : 1;
            for (int i = first; i < sorts.size(); i++) {
                if (i > first) {
                    result = result.append(", ");
                }
                result = result.append(createTypeLine(sorts.get(i), impl.parClass(i), named));
                if (operator.hasTail() && i == sorts.size() - 1) {
                    result = result.append("*");
                }
            }
            result = result.append(")");
        }
        return result
            .append(": ")
            .append(createTypeLine(operator.getResultSort(), impl.returnClass(), named));
    }

    /** Returns the line by which the type of a parameter or result of a user operation
     * is shown: the sort, with the name of the user type or user interface for a user value
     * or a sequence of user values (see {@link Sort#toLine}).
     * @param sort the sort of the values
     * @param claz the Java class of the values, or of the elements of a sequence of user values
     * @param named the user types and user interfaces
     */
    private static Line createTypeLine(Sort sort, @Nullable Class<?> claz, Set<Class<?>> named) {
        var userType = UserSignature.isUserSort(sort) && claz != null && named.contains(claz)
            ? claz.getSimpleName()
            : null;
        return sort.toLine(userType);
    }

    /**
     * Creates the documentation of a user operation, being either the constructor of
     * a {@link UserType}-annotated record, a field of such a record or a
     * {@link UserOperation}-annotated method. The syntax line is derived from
     * the signature, with the {@link Sort#USER} sort as optional prefix.
     * An operation that has a receiving object is shown in method form, which is
     * how a call of it is displayed (gh #951); the call form, with the receiving
     * object as first argument, is named in the body. A field of a user type is
     * an operation of that kind without arguments, shown without parentheses and
     * with its own sort as optional prefix.
     * The body names the declaring class and, for an operation of a user interface,
     * the user types that implement it; the parameter documentation is for the operands
     * rather than the Java parameters.
     * @param op the user operator
     * @param impl the implementation of the operator
     * @param tokenMap mapping from the tokens in the syntax line and the texts to
     * what is shown for them, which has to hold the name of the operator
     * prefixed by {@code Q}
     */
    private static Help createHelp(Operator op, Impl impl, Map<String,String> tokenMap) {
        var exec = impl.executable();
        boolean isField = UserSignature.isField(op);
        boolean hasReceiver = exec instanceof Method m && !Modifier.isStatic(m.getModifiers());
        var opName = op.getName();
        var resultSort = op.getResultSort().name();
        var parNames = new LinkedList<String>();
        if (hasReceiver) {
            parNames.add(SELF_NAME);
        }
        Arrays.stream(exec.getParameters()).map(Parameter::getName).forEach(parNames::add);
        if (Operator.getTailType(exec) != null) {
            // the last parameter stands for any number of arguments; this is marked by
            // a star, as the syntax text of the help cannot hold dots
            parNames.add(parNames.removeLast() + "*");
        }
        String syntaxText = "[" + (isField
            ? resultSort
            : Sort.USER.name()) + ":]";
        // the syntax line of the call form; the dots are for the concatenation
        String callText = "Q" + opName + Strings.toString(parNames.toArray(), "(", ")", ",");
        if (hasReceiver) {
            var argNames = parNames.subList(1, parNames.size());
            syntaxText += SELF_NAME + ".DOT.Q" + opName;
            if (!isField) {
                syntaxText += Strings.toString(argNames.toArray(), "(", ")", ",");
            }
        } else {
            syntaxText += callText;
        }
        var result = Help.createOpHelp(exec, opName, syntaxText, resultSort, tokenMap);
        if (exec.getAnnotation(ToolTipHeader.class) == null) {
            // the header says what kind of operation this is
            if (isField) {
                result.setHeader("Field " + Help.source(opName));
                result.setResultFormat(FIELD_RESULT_FORMAT);
            } else if (op.isConstructor()) {
                result.setHeader("Constructor " + Help.source(opName));
            }
        }
        if (hasReceiver) {
            result.addBody("Can also be written " + Help.source(callText) + ".");
        }
        var sources = new StringBuilder("Declared in ");
        sources.append(Help.source(exec.getDeclaringClass().getCanonicalName()));
        // an operation of a user interface lists the user types that implement it
        var receiver = impl.receiver();
        if (receiver != null && receiver.isInterface()) {
            var userTypes = UserSignature.getUserTypes(receiver);
            for (int i = 0; i < userTypes.size(); i++) {
                sources.append(i == 0
                    ? "; implemented by "
                    : ", ");
                sources.append(Help.source(userTypes.get(i).getCanonicalName()));
            }
        }
        result.addBody(PARAGRAPH + sources);
        // parameter documentation, for the operands rather than the
        // Java parameters: a non-static operation has its receiving
        // object as additional first operand
        var parSorts = op.getParamSorts();
        // the lines provided by the user are for the Java parameters;
        // they may be too few or too many, which should not be fatal
        var pars = exec.getAnnotation(ToolTipPars.class);
        var userDocs = pars == null
            ? new String[0]
            : pars.value();
        int receiverCount = parSorts.size() - exec.getParameterCount();
        for (int i = 0; i < parSorts.size(); i++) {
            int userIx = i - receiverCount;
            boolean isTail = op.hasTail() && i == parSorts.size() - 1;
            // a tail of system values may also be given as one sequence
            var seqSort = op.getTailSeqSort();
            result
                .addPar(0 <= userIx && userIx < userDocs.length
                    ? userDocs[userIx]
                    : isTail
                        ? "any number of " + parSorts.get(i).name() + "-typed expressions"
                            + (seqSort == null
                                ? ""
                                : ", or one " + seqSort.name() + "-typed expression")
                        : parSorts.get(i).name() + "-typed expression");
        }
        return result;
    }

    /** Text after the header of the tool tip of a field, saying what the sort of the field is. */
    static private final String FIELD_RESULT_FORMAT = " contains %s-typed value";

    /** Parameter name for the receiving object of a non-static user operation. */
    static private final String SELF_NAME = "self";

    /** Start of a paragraph in the body of a tool tip. */
    static private final String PARAGRAPH = "<p style=\"margin-top:5;\"/>";

    /** Order of operations by name. */
    static private final Comparator<Op> OP_ORDER = Comparator
        .comparing(Op::name, String.CASE_INSENSITIVE_ORDER)
        .thenComparing(Op::name);

    /** Order of the entries: the user types and user interfaces before the other
     * classes, and by name within each of those groups.
     */
    static private final Comparator<Entry> ENTRY_ORDER = Comparator
        .comparing((Entry e) -> e.getKind() == ClassKind.HOLDER)
        .thenComparing(Entry::getName, String.CASE_INSENSITIVE_ORDER)
        .thenComparing(Entry::getName)
        .thenComparing(e -> e.getUserClass().getName());
}
