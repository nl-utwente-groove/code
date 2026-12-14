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

import static nl.utwente.groove.util.Factory.lazy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.TypeVariable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import nl.utwente.groove.annotation.Help;
import nl.utwente.groove.annotation.HelpMap;
import nl.utwente.groove.annotation.OpSymbol;
import nl.utwente.groove.annotation.ToolTipBody;
import nl.utwente.groove.annotation.ToolTipHeader;
import nl.utwente.groove.annotation.ToolTipPars;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserType;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.Factory;
import nl.utwente.groove.util.HTMLConverter;
import nl.utwente.groove.util.Keywords;
import nl.utwente.groove.util.Strings;
import nl.utwente.groove.util.parse.OpKind.Placement;

/**
 * Helper class for algebra manipulation.
 * @author Arend Rensink
 * @version $Revision$
 */
public class Algebras {
    /** Private constructor to prevent this class from being instantiated. */
    private Algebras() {
        // empty
    }

    /**
     * Checks if all generic types used in the signature declaration
     * are actually themselves signatures.
     */
    private static void checkSignatureConsistency() {
        for (Sort sigKind : Sort.values()) {
            for (TypeVariable<?> type : sigKind.getSignatureClass().getTypeParameters()) {
                String typeName = type.getName().toLowerCase();
                if (Sort.toSort(typeName) == null) {
                    throw Exceptions
                        .illegalArg("Type '%s' not declared by any signature", typeName);
                }
            }
        }
    }

    static {
        checkSignatureConsistency();
    }

    /**
     * Returns a syntax helper mapping for all operators.
     */
    public static HelpMap getOpDocMap() {
        return opDocMap.get();
    }

    private static HelpMap computeOpDocMap() {
        var result = new HelpMap();
        Map<String,String> sigMap = new HashMap<>(tokenMap);
        for (Method method : GSignature.class.getMethods()) {
            sigMap.put("Q" + method.getName(), method.getName());
            Help help = Help.createHelp(method, sigMap);
            if (help != null) {
                if (method.getGenericReturnType() instanceof ParameterizedType set
                    && set.getRawType() == Set.class) {
                    // an enumerator yields each of the values in the set
                    help.setResultsort(set.getActualTypeArguments()[0].getTypeName());
                }
                // add a message about the signatures that implement this method
                var forSorts = getSorts(method);
                var plural = forSorts.size() > 1
                    ? "s "
                    : " ";
                var ending = forSorts.size() > 1
                    ? "; may be optionally prefixed by its intended sort to resolve type ambiguity."
                    : ".";
                help
                    .addBody(Strings
                        .toString(forSorts.toArray(),
                                  "<p style=\"margin-top:5;\"/>Available for %1$s value" + plural,
                                  ending, ",", " and "));
                // add a message about prefix or infix notation
                @SuppressWarnings("cast")
                var op = method.getAnnotation((Class<OpSymbol>) OpSymbol.class);
                if (op != null) {
                    var body = switch (op.kind().getPlace()) {
                    case INFIX -> "Alternative (infix) notation: %%2$s %s %%3$s.";
                    case PREFIX -> "Alternative (prefix) notation: %s %%2$s.";
                    default -> throw Exceptions.unreachable();
                    };
                    help
                        .addBody("<p style=\"margin-top:5;\"/>"
                            + String.format(body, convert(op.symbol(), true)));
                }
                // parameter documentation
                help.addPar("the sort to which the operator belongs");
                for (var param : method.getGenericParameterTypes()) {
                    if (param instanceof ParameterizedType list
                        && list.getActualTypeArguments()[0].getTypeName().equals(ELEM_NAME)) {
                        // the listed elements of a bracket expression
                        help.addPar("comma-separated expressions of the element type of %1$s");
                        continue;
                    }
                    var sortName = param.getTypeName();
                    if (param instanceof ParameterizedType list && list.getRawType() == List.class) {
                        // the quantified values of a collection operator
                        sortName = "%1$s";
                    }
                    help
                        .addPar(sortName.equals(ELEM_NAME)
                            ? "expression of the type of the elements of %1$s"
                            : sortName + "-typed expression");
                }
                result.add(help);
            }
        }
        for (var e : UserSignature.getImplementations().entrySet()) {
            var name = e.getKey().getName();
            sigMap.put("Q" + name, name);
            var impl = e.getValue();
            var exec = impl.executable();
            Help help = createUserHelp(exec, UserSignature.isField(e.getKey()), sigMap);
            if (help != null) {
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
                help.addBody("<p style=\"margin-top:5;\"/>" + sources);
                // parameter documentation, for the operands rather than the
                // Java parameters: a non-static operation has its receiving
                // object as additional first operand
                var parSorts = e.getKey().getParamSorts();
                // the lines provided by the user are for the Java parameters;
                // they may be too few or too many, which should not be fatal
                var pars = exec.getAnnotation(ToolTipPars.class);
                var userDocs = pars == null
                    ? new String[0]
                    : pars.value();
                int receiverCount = parSorts.size() - exec.getParameterCount();
                for (int i = 0; i < parSorts.size(); i++) {
                    int userIx = i - receiverCount;
                    boolean isTail = e.getKey().hasTail() && i == parSorts.size() - 1;
                    // a tail of system values may also be given as one sequence
                    var seqSort = e.getKey().getTailSeqSort();
                    help
                        .addPar(0 <= userIx && userIx < userDocs.length
                            ? userDocs[userIx]
                            : isTail
                                ? "any number of " + parSorts.get(i).name() + "-typed expressions"
                                    + (seqSort == null
                                        ? ""
                                        : ", or one " + seqSort.name() + "-typed expression")
                                : parSorts.get(i).name() + "-typed expression");
                }
                result.add(help);
            }
        }
        return result;
    }

    /**
     * Creates a syntax help object for a user-defined operation, being either
     * a {@link UserType}-annotated record constructor or a
     * {@link UserOperation}-annotated method. The syntax line is derived from
     * the signature, with the {@link Sort#USER} sort as optional prefix.
     * An operation that has a receiving object is shown in method form, which is
     * how a call of it is displayed (gh #951); the call form, with the receiving
     * object as first argument, is named in the body. A field of a user type is
     * an operation of that kind without arguments, shown without parentheses and
     * with its own sort as optional prefix.
     * Returns {@code null} if the executable is neither of the above.
     * @param exec the constructor or method that implements the operation
     * @param isField flag indicating that the operation is a field of a user type
     */
    private static Help createUserHelp(Executable exec, boolean isField,
                                       Map<String,String> tokenMap) {
        String opName = null;
        String resultSort = null;
        var parNames = new LinkedList<String>();
        switch (exec) {
        case Constructor<?> c:
            var claz = c.getDeclaringClass();
            if (claz.getAnnotation(UserType.class) != null) {
                opName = claz.getSimpleName();
                resultSort = Sort.USER.name();
            }
            break;
        case Method m:
            if (isField || m.getAnnotation(UserOperation.class) != null) {
                opName = m.getName();
                if (!Modifier.isStatic(m.getModifiers())) {
                    parNames.add(SELF_NAME);
                }
                var sort = Sort.toSort(m.getReturnType());
                assert sort != null; // guaranteed by the UserSignature validation
                resultSort = sort.name();
            }
        }
        Help result = null;
        if (opName != null) {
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
            boolean hasReceiver = SELF_NAME.equals(parNames.peekFirst())
                && exec instanceof Method m && !Modifier.isStatic(m.getModifiers());
            if (hasReceiver) {
                var argNames = parNames.subList(1, parNames.size());
                syntaxText += SELF_NAME + ".DOT.Q" + opName;
                if (!isField) {
                    syntaxText += Strings.toString(argNames.toArray(), "(", ")", ",");
                }
            } else {
                syntaxText += callText;
            }
            result = Help.createOpHelp(exec, opName, syntaxText, resultSort, tokenMap);
            if (isField && exec.getAnnotation(ToolTipHeader.class) == null) {
                result.setHeader("Field " + Help.source(opName));
            }
            if (hasReceiver) {
                result.addBody("Can also be written " + Help.source(callText) + ".");
            }
        }
        return result;
    }

    /** Name of the type variable of {@link GSignature} for the elements of a sequence. */
    static private final String ELEM_NAME = "ELEM";

    /** Parameter name for the receiving object of a non-static user operation. */
    static private final String SELF_NAME = "self";

    /** Syntax helper map for operators, from syntax items to associated tool tips. */
    private static final Factory<HelpMap> opDocMap = lazy(Algebras::computeOpDocMap);
    static {
        // the operator documentation includes the user operations. The reset is
        // registered once, here, rather than upon every computation
        UserSignature.addUser(() -> opDocMap.reset());
    }

    /**
     * Returns a syntax helper mapping for all operators.
     */
    public static HelpMap getExprDocMap() {
        return exprDocMap.get();
    }

    /** Syntax helper map for expressions, from syntax items to associated tool tips. */
    private static final Factory<HelpMap> exprDocMap = lazy(Algebras::computeExprDocMap);

    private static HelpMap computeExprDocMap() {
        var result = new HelpMap();
        Map<String,String> sigMap = new HashMap<>(tokenMap);
        Map<OpSymbol,List<Method>> opMap = new HashMap<>();
        // collect operators
        for (Method method : GSignature.class.getMethods()) {
            sigMap.put("Q" + method.getName(), method.getName());
            @SuppressWarnings("cast")
            var op = method.getAnnotation((Class<OpSymbol>) OpSymbol.class);
            if (op != null) {
                var opMethods = opMap.get(op);
                if (opMethods == null) {
                    opMap.put(op, opMethods = new ArrayList<>());
                }
                opMethods.add(method);
            }
        }
        // create help for operators
        for (var opEntry : opMap.entrySet()) {
            // create a help item for this infix symbol
            var op = opEntry.getKey();
            var methods = opEntry.getValue();
            Help help = new Help(sigMap);
            help.setSyntax(createSyntax(op));
            help.setHeader(createHeader(methods));
            help.setBody(createBody(methods));
            help
                .addPar("expression of sort "
                    + Strings.toString(getSorts(methods).toArray(), ",", " or "));
            if (op.kind().getPlace() == Placement.INFIX) {
                help.addPar("expression of the same sort as %1$s");
            }
            result.add(help);
        }
        // other expressions
        for (var sort : Sort.values()) {
            result.add(getLiteralHelp(sort));
        }
        result.add(getSeqLiteralHelp());
        result.add(getUserPointHelp());
        result.add(getParenthesisHelp());
        result.add(getOperatorHelp());
        return result;
    }

    static private Help getLiteralHelp(Sort sort) {
        try {
            return Help.createHelp(sort.getClass().getField(sort.name()), tokenMap);
        } catch (NoSuchFieldException exc) {
            throw Exceptions.unreachable();
        }
    }

    /**
     * Returns the help item for the constants of the sequence sorts.
     * There is one item for all of them, since they share their syntax
     * (and a syntax help map has one item per syntax line).
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    static private Help getSeqLiteralHelp() {
        var seqSorts = Arrays.stream(Sort.values()).filter(Sort::isSequence).toList();
        var elemSorts = seqSorts.stream().map(Sort::getElementSort).toList();
        var result = new Help(tokenMap);
        result.setSyntax("LSQUARE.elems.RSQUARE");
        result.setHeader("Sequence literal");
        result
            .addBody("Representation of a constant of a sequence sort ("
                + Strings.toString(seqSorts.toArray(), "", "", ", ", " or ")
                + "), determined by the sort of its elements.");
        result
            .addBody("In a rule or a control program the elements may be other expressions "
                + "of the element sort as well; the sequence then consists of their values.");
        result
            .addBody("The empty sequence [] has no sort of its own: where its context "
                + "does not determine one, prefix it by its sort, as in INTSEQ:[]");
        result
            .addPar("comma-separated list of literals of one sort ("
                + Strings.toString(elemSorts.toArray(), "", "", ", ", " or ")
                + "), which may be empty");
        return result;
    }

    /**
     * Returns the help item for the constant that stands for the
     * one value of sort {@link Sort#USER} in the point algebra family.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    static private Help getUserPointHelp() {
        var result = new Help(tokenMap);
        result.setSyntax("ANYU");
        result.setHeader("User point value");
        result
            .addBody("Representation of the single USER value of the point algebra family, "
                + "as shown in a state that is explored under that family.");
        result
            .addBody("Only allowed in a host graph of a grammar that has the point algebra family: "
                + "not in a rule or a control program, and not as an element of a sequence.");
        return result;
    }

    static private Help getParenthesisHelp() {
        var result = new Help(tokenMap);
        result.setSyntax("LPAR. expr .RPAR");
        result.setHeader("Parenthesised expression");
        result.addBody("Parenthesis can be used to circumvent operator priority.");
        return result;
    }

    static private Help getOperatorHelp() {
        var result = new Help(tokenMap);
        result.setSyntax("[sort.COLON].name.LPAR.pars.RPAR");
        result.setHeader("operator invocation");
        result.addBody("Call of an algebraic operator; for further information see the Ops tab");
        result.addPar("Optional sort to which the operator belongs");
        result.addPar("Name of the operator");
        result.addPar("List of operand expressions");
        return result;
    }

    /** Constructs a collective help header for a set of methods. */
    static private String createHeader(List<Method> methods) {
        var headers = new ArrayList<String>();
        methods
            .stream()
            .map(m -> {
                var header = m.getAnnotation(ToolTipHeader.class);
                assert header != null; // every operator method has a tool tip header
                return header.value();
            })
            .map(Strings::toLower)
            .forEach(headers::add);
        var header = Strings.toString(headers.toArray(), ", ", " or ");
        return Strings.toUpper(header);
    }

    /** Constructs a help syntax line for a given operator. */
    static private String createSyntax(OpSymbol op) {
        return switch (op.kind().getPlace()) {
        case INFIX -> "expr1 " + convert(op.symbol(), false) + " expr2";
        case PREFIX -> convert(op.symbol(), false) + " expr";
        default -> throw Exceptions.unreachable();
        };
    }

    /** Constructs a collective help body for a set of methods. */
    static private String createBody(List<Method> methods) {
        String result = "";
        for (var m : methods) {
            if (methods.size() > 1) {
                var sorts = getSorts(m);
                result += Strings.toString(sorts.toArray(), "<li> For ", ": ", ", ", " or ");
            }
            var body = m.getAnnotation(ToolTipBody.class);
            assert body != null; // every operator method has a tool tip body
            for (var line : body.value()) {
                result += line;
            }
        }
        return result.replaceAll("\\%2\\$s", "\\%1\\$s").replaceAll("\\%3\\$s", "\\%2\\$s");
    }

    /** Formats a string so that it is usable in a HTML context
     * as well as (optionally) as {@link String#format} parameter. */
    static private String convert(String text, boolean format) {
        if (format) {
            text = text.replace("%", "%%");
        }
        // convert keywords in the token map
        for (var e : tokenMap.entrySet()) {
            if (Character.isLowerCase(e.getValue().charAt(0))) {
                text = text.replaceAll(e.getValue(), e.getKey());
            }
        }
        text = HTMLConverter.toHtml(text);
        return text;
    }

    /** Returns the list of sort names that declare a given operator method. */
    static private Set<String> getSorts(Method method) {
        var result = new LinkedHashSet<String>();
        for (var sort : Sort.values()) {
            try {
                sort
                    .getSignatureClass()
                    .getDeclaredMethod(method.getName(), method.getParameterTypes());
                // when we get here, the method is (re)declared in the signature
                result.add(sort.name());
            } catch (NoSuchMethodException exc) {
                // the method does not exist in this signature
            }
        }
        return result;
    }

    /** Returns the list of sort names that declare one of a list of operator methods. */
    static private Set<String> getSorts(List<Method> methods) {
        var result = new LinkedHashSet<String>();
        methods.stream().map(Algebras::getSorts).forEach(result::addAll);
        return result;
    }

    /**
     * Mapping from keywords in syntax descriptions to corresponding text.
     */
    private static final Map<String,String> tokenMap;

    static {
        tokenMap = new HashMap<>();
        tokenMap.put("LPAR", "(");
        tokenMap.put("BAR", " | ");
        tokenMap.put("RPAR", ")");
        tokenMap.put("LSQUARE", Sort.SEQ_START);
        tokenMap.put("RSQUARE", Sort.SEQ_END);
        tokenMap.put("COMMA", ",");
        tokenMap.put("COLON", ":");
        tokenMap.put("QUOTE", "\"");
        tokenMap.put("DOT", ".");
        tokenMap.put("TRUE", "true");
        tokenMap.put("FALSE", "false");
        tokenMap.put("ANYU", Keywords.ANYU);
        tokenMap.put("MAIN", "%1$s");
        tokenMap.put(ELEM_NAME, "element");
        for (var sort : Sort.values()) {
            tokenMap.put(sort.name(), sort.getName());
        }
    }
}
