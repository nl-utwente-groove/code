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
package nl.utwente.groove.algebra.syntax;

import static nl.utwente.groove.algebra.syntax.ATermTreeParser.TokenClaz.ASSIGN;
import static nl.utwente.groove.algebra.syntax.ATermTreeParser.TokenClaz.CONST;
import static nl.utwente.groove.algebra.syntax.ATermTreeParser.TokenClaz.NAME;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

import org.eclipse.jdt.annotation.NonNull;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.ExprTree.ExprOp;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Factory;
import nl.utwente.groove.util.Keywords;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatError;
import nl.utwente.groove.util.parse.FormatErrorSet;
import nl.utwente.groove.util.parse.FormatException;
import nl.utwente.groove.util.parse.OpKind;

/**
 * Parser specialisation that also parses optional sort prefixes,
 * and returns {@link ExprTree} objects.
 * @author Arend Rensink
 * @version $Revision$
 */
public class ExprTreeParser extends ATermTreeParser<ExprTree.ExprOp,ExprTree> {
    /** Constructs a parser, with optional flags for assignment and test mode.
     * {@code assign} and {@code test} may not be simultaneously true
     * @param assign if {@code true}, the parser expects a top-level assignment
     * @param test if {@code true}, the parser allows legacy test expressions
     * (having a "=" on the top level), which is converted to
     */
    private ExprTreeParser(boolean assign, boolean test) {
        super("Attribute expression", new ExprTree(getAtom()), getOpListSupplier());
        super.setQualIds(true);
        assert !assign || !test;
        this.assign = assign;
        this.test = test;
    }

    /** Indicates if this parser expects a top-level assignment. */
    public boolean isAssign() {
        return this.assign;
    }

    private final boolean assign;

    /** Indicates if this parser recognises the legacy test semantics. */
    public boolean isTest() {
        return this.test;
    }

    private final boolean test;

    @Override
    protected ExprTree parse() {
        ExprTree result = null;
        try {
            if (isTest() && has(TokenClaz.NAME)) {
                result = parseTest();
                if (result == null) {
                    result = super.parse();
                }
            } else if (isAssign()) {
                result = parseAssign();
            } else {
                result = super.parse();
            }
        } catch (FormatException exc) {
            result = createErrorTree(exc);
        }
        return result;
    }

    /**
     * Attempts to parse the input as a legacy test expression,
     * with a top-level operator '=' which is converted to equality ("==")
     * @return the resulting (converted) expression, or {@code null}
     * if the input was not shaped as a legacy test expression
     */
    private ExprTree parseTest() throws FormatException {
        ExprTree result = null;
        Token nameToken = consume(NAME);
        if (nameToken != null) {
            if (consume(ASSIGN) == null) {
                // this was not a legacy test expression after all
                rollBack();
            } else {
                // replace the top-level "=" by "=="
                ExprTree lhs = createTree(ExprOp.atom());
                lhs.setId(QualName.name(nameToken.substring()));
                result = createTree(getEquality());
                result.addArg(lhs);
                result.addArg(super.parse());
            }
        }
        setParseString(result, nameToken);
        return result;
    }

    /**
     * Attempts to parse the input as an assignment expression,
     * with a top-level operator '='.
     * If {@link #isAssign()} is {@code true}, this throws an
     * exception if there is no to-level assignment.
     * The assignment is encoded as equality ("==")
     */
    private ExprTree parseAssign() throws FormatException {
        ExprTree result;
        Token nameToken = consume(NAME);
        if (nameToken == null) {
            throw expectedToken(NAME, next());
        } else if (consume(ASSIGN) == null) {
            throw expectedToken(ASSIGN, next());
        } else {
            ExprTree lhs = createTree(ExprOp.atom());
            lhs.setId(QualName.name(nameToken.substring()));
            result = createTree(ExprTree.ASSIGN);
            result.addArg(lhs);
            result.addArg(super.parse());
        }
        setParseString(result, nameToken);
        return result;
    }

    @Override
    protected ExprTree parseName() throws FormatException {
        assert has(NAME);
        ExprTree result;
        Token firstToken = next();
        // check if the name is a sort name
        Sort sort = parseSortPrefix();
        if (sort == null) {
            // no, it's a simple name: create an ID expression
            result = createTree(ExprOp.atom());
            result.setId(parseId());
        } else {
            // yes, it's a sort-prefixed expression: parse the sorted sub-expression
            result = super.parse(OpKind.ATOM);
            if (result.hasDeclaredSort()) {
                throw new FormatException("Repeated sort prefix '%s' and '%s' at index '%s'", sort,
                    result.getDeclaredSort(), firstToken.start());
            }
            result.setDeclaredSort(sort);
        }
        setParseString(result, firstToken);
        return result;
    }

    /** Attempts to parse the input as a sort prefix.
     * Rolls back if this does not succeed.
     * @return the parsed sort, or {@code null} if the input does not start with a sort prefix
     */
    private Sort parseSortPrefix() throws ScanException {
        Sort result = null;
        if (has(TokenClaz.SORT)) {
            Token sortToken = consume(TokenClaz.SORT);
            if (consume(TokenClaz.SORT_SEP) == null) {
                // this wasn't meant to be a sort prefix after all
                rollBack();
            } else {
                result = sortToken.type(TokenClaz.SORT).sort();
            }
        }
        return result;
    }

    @Override
    protected @NonNull ExprTree parsePrefixed(Token opToken) throws FormatException {
        var result = super.parsePrefixed(opToken);
        // contract unary minus followed by a constant into a negated constant
        if (opToken.has(TokenClaz.MINUS)) {
            var constant = result.getArg(0).getConstant();
            // a constant of another sort, such as a sequence, is left for the typing to reject
            if (constant != null && constant.getSort() == Sort.INT) {
                result = createTree(getAtomOp());
                result.setConstant(Constant.instance(constant.getIntRepr().negate()));
            } else if (constant != null && constant.getSort() == Sort.REAL) {
                result = createTree(getAtomOp());
                result.setConstant(Constant.instance(constant.getRealRepr().negate()));
            }
        }
        return result;
    }

    @Override
    protected ExprTree parseConst() throws FormatException {
        ExprTree result = createTree(ExprOp.atom());
        Token constToken = consume(CONST);
        result.setConstant(constToken.createConstant());
        setParseString(result, constToken);
        return result;
    }

    /**
     * Parses a sequence: a comma-separated list of elements between
     * square brackets (gh #942). The outcome is a sequence constant if all
     * elements are constants, and a bracket expression otherwise.
     */
    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    protected @NonNull ExprTree parseSequence() throws FormatException {
        Token startToken = consume(TokenClaz.LSQUARE);
        assert startToken != null;
        var elems = new ArrayList<ExprTree>();
        if (consume(TokenClaz.RSQUARE) == null) {
            elems.add(parse(OpKind.NONE));
            while (consume(TokenClaz.COMMA) != null) {
                elems.add(parse(OpKind.NONE));
            }
            if (consume(TokenClaz.RSQUARE) == null) {
                throw expectedToken(TokenClaz.RSQUARE, next());
            }
        }
        ExprTree result = createTree(ExprOp.atom());
        result.setSeqElems(elems);
        setParseString(result, startToken);
        return result;
    }

    /**
     * Parses the call of a qualified identifier as a call in method form (gh #951):
     * the last name of the identifier is the operation, and the names before it
     * are the receiver, as in {@code s.pop()} or {@code n.stack.push(1)}.
     * The name of a user class is no receiver: it is kept for qualifying
     * the name of an operation (gh #940).
     */
    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    protected @NonNull ExprTree parseNameCall(ExprTree name, Token token) throws FormatException {
        var id = name.getId();
        if (id == null || id.size() < 2 || name.hasDeclaredSort()) {
            // an unqualified name is not a known operator, or it would not have been parsed as a name
            return super.parseNameCall(name, token);
        }
        var names = id.tokens();
        int last = names.size() - 1;
        if (last == 1 && UserSignature.isUserClassName(names.get(0))) {
            throw new ParseException(
                "'%s' in '%s' is the name of a user class, which cannot be called upon"
                    + " (write '%s.%s' for the field of that name)",
                names.get(0), id, Keywords.SELF, names.get(0));
        }
        var receiverId = new QualName(names.subList(0, last));
        ExprTree receiver = createTree(ExprOp.atom());
        receiver.setId(receiverId);
        receiver.setParseString(receiverId.toString());
        return parseMethodCall(receiver, names.get(last), token);
    }

    /**
     * Parses the calls in method form that follow a term (gh #951),
     * each of which has all that precedes it as its receiver:
     * {@code Stack().push(1).pop()}. A name without an argument list is
     * a field of the value: {@code Point(1,2).x}.
     */
    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    protected @NonNull ExprTree parseSuffixes(@NonNull ExprTree tree,
                                              Token start) throws FormatException {
        var result = tree;
        while (has(TokenClaz.QUAL_SEP)) {
            // the receiver is what was parsed up to here
            setParseString(result, start);
            consume(TokenClaz.QUAL_SEP);
            Token nameToken = consume(NAME);
            if (nameToken == null) {
                throw expectedToken(NAME, next());
            }
            result = has(TokenClaz.LPAR)
                ? parseMethodCall(result, nameToken.substring(), nameToken)
                : createFieldAccess(result, nameToken.substring());
        }
        return result;
    }

    /**
     * Returns the access of a field of a user value (gh #951): a name that follows
     * a term without an argument list, as in {@code Point(1,2).x}.
     * @param receiver the tree of the value that has the field
     * @param name the name of the field
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private @NonNull ExprTree createFieldAccess(ExprTree receiver,
                                                String name) throws FormatException {
        ExprOp op = getCallOp(name);
        ExprTree result = op == null
            ? null
            : createTree(op);
        if (result != null) {
            result.setFieldAccess();
        }
        if (result == null || result.getCandidates().isEmpty()) {
            var hint = op == null
                ? ""
                : op
                    .getOperators()
                    .stream()
                    .map(UserSignature::getNoFieldHint)
                    .filter(h -> !h.isEmpty())
                    .findFirst()
                    .orElse("");
            throw new ParseException("'%s' is not a field of a user type%s", name, hint);
        }
        result.addArg(receiver);
        return result;
    }

    /**
     * Parses the arguments of a call in method form (gh #951), and returns the call.
     * The operation has to be one with a receiver: an operation or field of
     * a user type or user interface.
     * The next token is known to be a left parenthesis.
     * @param receiver the tree of the value that the operation is called on
     * @param name the name of the operation
     * @param token the token at which the call is reported if it is in error
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private @NonNull ExprTree parseMethodCall(ExprTree receiver, String name,
                                              Token token) throws FormatException {
        ExprOp op = getCallOp(name);
        if (op == null) {
            throw new ParseException("'%s' is not a known operator", name);
        }
        ExprTree result = createTree(op);
        result.setMethodCall();
        if (result.getCandidates().isEmpty()) {
            throw new ParseException(
                "Operator '%1$s' is not an operation of a user type and cannot be called on a value:"
                    + " write '%1$s(...)'",
                name);
        }
        result.addArg(receiver);
        Token lparToken = consume(TokenClaz.LPAR);
        assert lparToken != null;
        if (consume(TokenClaz.RPAR) == null) {
            result.addArg(parse(OpKind.NONE));
            while (consume(TokenClaz.COMMA) != null) {
                result.addArg(parse(OpKind.NONE));
            }
            if (consume(TokenClaz.RPAR) == null) {
                throw expectedToken(TokenClaz.RPAR, next());
            }
        }
        checkCall(result, token);
        return result;
    }

    @Override
    protected void checkCall(ExprTree tree, Token token) throws FormatException {
        ExprOp exprOp = tree.getOp();
        int callArgCount = tree.getArgs().size();
        if (tree.isMethodCall() && !exprOp.allowsArgCount(callArgCount)) {
            // the receiver does not count as an argument in this form
            throw new ParseException(exprOp.hasTail()
                ? "Operation '%s' expects at least %s arguments but has %s at index %s"
                : "Operation '%s' expects %s arguments but has %s at index %s",
                exprOp.getSymbol(), exprOp.getArity() - (exprOp.hasTail()
                    ? 2
                    : 1),
                callArgCount - 1, token.start());
        }
        super.checkCall(tree, token);
        // now that the super check was passed, we know that the number of arguments is correct
        Operator matchingOp = null;
        var sig = tree.getArgs().stream().map(ExprTree::getDerivedSort).toList();
        for (var op : tree.getCandidates()) {
            matchingOp = op;
            // with a variable argument tail there may be fewer or more arguments than parameters
            int argCount = exprOp.hasTail()
                ? sig.size()
                : exprOp.getArity();
            for (int i = 0; i < argCount; i++) {
                var argSort = sig.get(i);
                if (argSort != null && !op.takesSort(i, sig.size(), argSort)) {
                    matchingOp = null;
                    break;
                }
            }
            if (matchingOp != null) {
                break;
            }
        }
        if (matchingOp == null) {
            throw new ParseException(
                "Operator '%s' not compatible with call signature %s at index %s",
                exprOp.getSymbol(), sig, token.start());
        }
    }

    /** Returns the collection of operators to be recognised by the parser. */
    public static List<ExprOp> getOpList() {
        return opList.get();
    }

    /** Returns the collection of operators to be recognised by the parser. */
    private static Supplier<List<ExprOp>> getOpListSupplier() {
        return opList;
    }

    private static Supplier<List<ExprOp>> opList = Factory.lazy(ExprTreeParser::createOpList);

    /** Returns the mapping from operator symbols to arity-indexed lists of operators. */
    private static List<ExprOp> createOpList() {
        List<ExprOp> result = new ArrayList<>();
        // register all operators
        Map<String,Map<OpKind,ExprOp>> opMapMap = new TreeMap<>();
        for (Operator sortOp : Operator.getOps()) {
            if (sortOp.isBracket()) {
                // not called by name: this is a sequence given by its elements
                continue;
            }
            // register the operator by name, as a call operator
            registerOp(opMapMap, result, sortOp, OpKind.CALL, sortOp.getName());
            // register the operator by symbol, if it is not only usable as call operator
            OpKind opKind = sortOp.getKind();
            if (opKind != OpKind.CALL && sortOp.hasSymbol()) {
                registerOp(opMapMap, result, sortOp, opKind, sortOp.getSymbol());
            }
        }
        result.add(ExprOp.atom());
        return result;
    }

    private static void registerOp(Map<String,Map<OpKind,ExprOp>> mapMap, List<ExprOp> opList,
                                   Operator sortOp, OpKind opKind, String symbol) {
        Map<OpKind,ExprOp> opMap = mapMap.get(symbol);
        if (opMap == null) {
            opMap = new EnumMap<>(OpKind.class);
            mapMap.put(symbol, opMap);
        }
        ExprOp result = opMap.get(opKind);
        if (result == null) {
            result = new ExprOp(opKind, symbol, sortOp);
            opMap.put(opKind, result);
            opList.add(result);
        }
        result.add(sortOp);
    }

    /** Parses a given input as assignment.
     * @throws FormatException if there is a parse error.
     */
    public static ExprTree parseAssign(String input) throws FormatException {
        return parse(ASSIGN_PARSER, input);
    }

    /** Parses a given input as an expression, with or without legacy test syntax.
     * @throws FormatException if there is a parse error.
     */
    public static @NonNull ExprTree parseExpr(String input, boolean test) throws FormatException {
        return parse(test
            ? TEST_PARSER
            : EXPR_PARSER, input);
    }

    /** Parses a given input with a given parser.
     * @throws FormatException if there is a parse error.
     */
    private static @NonNull ExprTree parse(ExprTreeParser parser,
                                           String input) throws FormatException {
        ExprTree result = parser.parse(input);
        FormatErrorSet errors = new FormatErrorSet();
        for (FormatError error : result.getErrors()) {
            errors.add("Can't parse %s: %s", input, error);
        }
        errors.throwException();
        return result;
    }

    /** Expression parser. */
    public static final ExprTreeParser EXPR_PARSER = new ExprTreeParser(false, false);
    /** Assignment statement parser. */
    public static final ExprTreeParser ASSIGN_PARSER = new ExprTreeParser(true, false);
    /** Expression parser allowing legacy test syntax (top-level "="). */
    public static final ExprTreeParser TEST_PARSER = new ExprTreeParser(false, true);

    /** Retrieves the atom operator from the list of predefined operators. */
    private static ExprOp getAtom() {
        ExprOp result = null;
        for (ExprOp op : getOpList()) {
            if (op.getKind() == OpKind.ATOM) {
                result = op;
                break;
            }
        }
        assert result != null;
        return result;
    }

    /** Retrieves the equality operator from the list of predefined operators. */
    private static ExprOp getEquality() {
        ExprOp result = null;
        for (ExprOp op : getOpList()) {
            if (op.getKind() == OpKind.EQUAL && op.getSymbol().equals(EQUALS_SYMBOL)
                && op.getArity() == 2) {
                result = op;
                break;
            }
        }
        assert result != null;
        return result;
    }

    /**
     * Symbol for the equality operator.
     */
    public static final String EQUALS_SYMBOL = "==";
}