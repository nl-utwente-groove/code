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

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.graph.EdgeRole;
import nl.utwente.groove.graph.Label;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Keywords;
import nl.utwente.groove.util.NoNonNull;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.parse.DefaultOp;
import nl.utwente.groove.util.parse.FormatException;
import nl.utwente.groove.util.parse.OpKind;

/**
 * Expression tree, with functionality to convert to an {@link Expression} or {@link Assignment}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
public class ExprTree extends AExprTree<ExprTree.ExprOp,ExprTree> {
    /**
     * Constructs a new expression with a given top-level operator.
     */
    public ExprTree(ExprOp op) {
        super(op);
        assert op.getKind() != OpKind.NONE;
        if (op.isConstructor()) {
            this.userConstArgs = new ArrayList<>();
        }
    }

    /** Sets an explicit (non-{@code null}) sort declaration for this expression. */
    public void setDeclaredSort(Sort sort) {
        assert !isFixed();
        assert sort != null;
        this.declaredSort = sort;
        if (this.emptySeq) {
            if (sort.isSequence()) {
                // the prefix determines of which sort the empty sequence is
                setConstant(Constant.instance(sort, List.of()));
            } else {
                getErrors().add("Invalid sorted expression '%s:%s'", sort.getName(), EMPTY_SEQ);
            }
        }
        if (this.seqElems != null && !sort.isSequence()) {
            getErrors().add("Invalid sorted expression '%s:%s'", sort.getName(), toAtomString());
        }
        var constant = super.getConstant();
        if (constant != null && sort != constant.getSort()) {
            getErrors()
                .add("Invalid sorted expression '%s:%s'", sort.getName(), constant.getSymbol());
        }
    }

    /** Indicates if this expression contains an explicit sort declaration. */
    public boolean hasDeclaredSort() {
        return getDeclaredSort() != null;
    }

    /** Returns the sort declaration wrapped in this expression, if any. */
    public @Nullable Sort getDeclaredSort() {
        return this.declaredSort;
    }

    private @Nullable Sort declaredSort;

    /** Makes this tree a call in method form (gh #951): its first argument is
     * the receiver, which is written in front of the operator, as in {@code s.pop()}.
     * Only a user operation with a receiver can be called in that form
     * (see {@link #getCandidates()}).
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void setMethodCall() {
        assert !isFixed();
        assert getOp().getKind() == OpKind.CALL;
        this.methodCall = true;
    }

    /** Indicates if this tree is a call in method form (gh #951). */
    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isMethodCall() {
        return this.methodCall;
    }

    /** Flag indicating that this tree is a call in method form. */
    private boolean methodCall;

    /** Makes this tree the access of a field of a user value (gh #951): a call in
     * method form without an argument list, as in {@code Point(1,2).x}.
     * Only a field of a user type can be written like that (see {@link #getCandidates()}).
     * This is the tree for a field of a term that is no identifier; the fields in a qualified
     * identifier such as {@code n.p.x} are found when the identifier is typed.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void setFieldAccess() {
        setMethodCall();
        this.fieldAccess = true;
    }

    /** Indicates if this tree is the access of a field of a user value (gh #951). */
    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isFieldAccess() {
        return this.fieldAccess;
    }

    /** Flag indicating that this tree is the access of a field of a user value. */
    private boolean fieldAccess;

    /** Returns the operators that the operator of this tree can stand for:
     * all operators of its name or symbol, and for a call in method form
     * those among them that are user operations with a receiver (gh #951).
     * In that form, a user operation is therefore never confused with
     * a built-in operator of its name. For the access of a field, they are
     * the fields of user types.
     * @see UserSignature#hasReceiver(Operator)
     * @see UserSignature#isField(Operator)
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    Collection<Operator> getCandidates() {
        var result = getOp().getOperators();
        if (isFieldAccess()) {
            return result.stream().filter(UserSignature::isField).toList();
        }
        return isMethodCall()
            ? result.stream().filter(UserSignature::hasReceiver).toList()
            : result;
    }

    /** Returns the sort of this {@link ExprTree}, if it can be uniquely determined. */
    public @Nullable Sort getDerivedSort() {
        if (getOp().getKind() == OpKind.ATOM) {
            var c = getConstant();
            return c == null
                ? null
                : c.getSort();
        } else {
            return getOp().getSort();
        }
    }

    /**
     * Converts this parse tree into an {@link Assignment}.
     */
    public Assignment toAssignment() throws FormatException {
        return toAssignment(SortMap.newInstance());
    }

    /**
     * Converts this parse tree into an {@link Assignment}.
     * @param sortMap mapping from known variables to types. Only variables in this map are
     * allowed to occur in the term.
     */
    public Assignment toAssignment(SortMap sortMap) throws FormatException {
        assert isFixed();
        getErrors().throwException();
        if (getOp() != ASSIGN) {
            throw new FormatException("'%s' is not an assignment", getParseString());
        }
        var lhs = getArg(0).getId();
        var sort = sortMap.getSort(lhs.nest(Keywords.SELF));
        Expression rhs = sort.isEmpty()
            ? getArg(1).toExpression(sortMap)
            : getArg(1).toExpression(sort.get(), sortMap);
        Assignment result = new Assignment(lhs.toString(), rhs);
        result.setParseString(getParseString());
        return result;
    }

    /**
     * Returns the expression object corresponding to this tree.
     * All free variables in the tree must be type-derivable.
     */
    public Expression toExpression() throws FormatException {
        return toExpression(SortMap.newInstance());
    }

    /**
     * Returns the expression object corresponding to this tree, provided
     * it can be typed as a given sort.
     * All free variables in the tree must be type-derivable.
     * @param sort the required sort
     */
    public Expression toExpression(Sort sort) throws FormatException {
        return toExpression(sort, SortMap.newInstance());
    }

    /**
     * Returns the unique expression object corresponding to this tree,
     * based on a given set of typed variables
     * @param sortMap mapping from known variables to types. Variables not occurring in this
     * map are assumed to be self-fields
     */
    public Expression toExpression(SortMap sortMap) throws FormatException {
        assert isFixed();
        getErrors().throwException();
        var choice = toExpressions(sortMap, null, false);
        if (choice.size() > 1) {
            throw new FormatException(
                "Expression '%s' does not have a unique type; add type prefix", getParseString());
        }
        Expression result = choice.value();
        assert result != null;
        result.setParseString(getParseString());
        return result;
    }

    /**
     * Returns the unique expression object corresponding to this tree, provided it can be
     * typed as a given sort.
     * @param sort the required sort
     * @param sortMap mapping from known variables to types. Variables not occurring in this
     * map are assumed to be self-fields
     */
    public Expression toExpression(Sort sort, SortMap sortMap) throws FormatException {
        assert isFixed();
        getErrors().throwException();
        var choice = toExpressions(sortMap, sort, false);
        Expression result = choice.get(sort);
        if (result == null) {
            throw new FormatException("Expression '%s' is not of required type %s",
                getParseString(), sort);
        }
        result.setParseString(getParseString());
        return result;
    }

    /**
     * Checks that this tree can be typed as a given sort for some choice of the
     * sorts of its identifiers. This is the test for an expression of which the
     * context is not known yet, such as a node label while it is parsed: the sorts of
     * the fields are those of the type graph, which come in later
     * (see {@link #toExpression(Sort, SortMap)}). The test therefore does not ask
     * for a unique typing, and no operator hides another: both are decided by sorts
     * that are not known here.
     * @param sort the required sort
     * @throws FormatException if this tree has errors, or no typing of the required sort
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void checkSort(Sort sort) throws FormatException {
        assert isFixed();
        getErrors().throwException();
        if (!toExpressions(SortMap.newInstance(), sort, true).containsKey(sort)) {
            throw new FormatException("Expression '%s' is not of required type %s",
                getParseString(), sort);
        }
    }

    /**
     * Returns the multi-expression derived from this tree.
     * @param sortMap mapping from known variables to types. Only variables in this map are
     * allowed to occur in the term.
     * @param required the sort that the expression is required to have, or {@code null}
     * if any sort will do; a typing of another sort may be in the result
     * @param lenient if {@code true}, the result has one typing for every sort that
     * this tree can be typed as, also if there are more and if a user operator
     * hides the one that is used (see {@link #checkSort(Sort)})
     */
    private MultiExpression toExpressions(SortMap sortMap, @Nullable Sort required,
                                          boolean lenient) throws FormatException {
        MultiExpression result;
        if (hasConstant()) {
            Constant constant = toConstant();
            result = new MultiExpression(constant.getSort(), constant);
        } else if (this.emptySeq) {
            // without a sort prefix this is the empty sequence of any sequence sort
            result = new MultiExpression();
            for (Sort sort : Sort.values()) {
                if (sort.isSequence()) {
                    result.put(sort, Constant.instance(sort, List.of()));
                }
            }
        } else if (this.seqElems != null) {
            result = toSeqExprs(sortMap, lenient);
        } else if (getOp().getKind() == OpKind.ATOM) {
            result = toAtomExprs(sortMap);
        } else {
            result = toCallExprs(sortMap, required, lenient);
        }
        return result;
    }

    /**
     * Returns the set of derivable expressions in case this tree is a bracket expression:
     * a sequence given by its elements, not all of which are constants (gh #942).
     * There is one for every sequence sort that all elements can be typed as an
     * element of; a declared sort restricts that to the declared one.
     * @see CallExpr#newSeq(boolean, Sort, List)
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private MultiExpression toSeqExprs(SortMap sortMap,
                                       boolean lenient) throws FormatException {
        var seqElems = this.seqElems;
        assert seqElems != null;
        var elemExprs = new ArrayList<MultiExpression>();
        for (var elem : seqElems) {
            elemExprs.add(elem.toExpressions(sortMap, null, lenient));
        }
        var result = new MultiExpression();
        // a sort that all elements have, for the error message
        @Nullable Sort commonSort = null;
        for (Sort elemSort : Sort.values()) {
            var elems = new ArrayList<Expression>();
            for (var elemExpr : elemExprs) {
                var elem = elemExpr.get(elemSort);
                if (elem != null) {
                    elems.add(elem);
                }
            }
            if (elems.size() < elemExprs.size()) {
                continue;
            }
            if (commonSort == null) {
                commonSort = elemSort;
            }
            var seqSort = elemSort.getSeqSort();
            if (seqSort != null && (!hasDeclaredSort() || getDeclaredSort() == seqSort)) {
                result.put(seqSort, CallExpr.newSeq(hasDeclaredSort(), seqSort, elems));
            }
        }
        if (result.isEmpty()) {
            if (commonSort == null) {
                throw new FormatException("Sequence elements of '%s' are not of one sort",
                    getParseString());
            } else if (commonSort.getSeqSort() == null) {
                throw new FormatException("There are no sequences of %s values", commonSort);
            } else {
                throw new FormatException("Sequence elements of '%s' are not of the declared sort",
                    getParseString());
            }
        }
        return result;
    }

    @Override
    public @Nullable Constant getConstant() {
        var result = super.getConstant();
        var userConstArgs = this.userConstArgs;
        if (result == null && userConstArgs != null) {
            var op = getOp().getOperator(Sort.USER);
            int argCount = userConstArgs.size();
            var args = new Constant[argCount];
            for (int i = 0; i < argCount; i++) {
                var arg = userConstArgs.get(i);
                if (arg == null) {
                    // the empty sequence, of the sort that the constructor takes here
                    var sort = getEmptySeqSort(op, i, argCount);
                    if (sort == null) {
                        // not a constant after all
                        this.userConstArgs = null;
                        return null;
                    }
                    arg = Constant.instance(sort, List.of());
                }
                args[i] = arg;
            }
            setConstant(result = Constant.instance(op, args), true);
        }
        return result;
    }

    /**
     * Returns the sequence sort that a given operator takes at a given position
     * of a call with a given number of arguments: the sort of the empty sequence there,
     * which has no sort of its own (gh #942).
     * @return the sequence sort, or {@code null} if the operator takes no sequence
     * at the position or does not allow the number of arguments
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static @Nullable Sort getEmptySeqSort(Operator op, int index, int argCount) {
        if (!op.allowsArgCount(argCount)) {
            return null;
        }
        if (op.isWholeTail(index, argCount)) {
            return op.getTailSeqSort();
        }
        var result = op.getParamSort(index);
        return result.isSequence()
            ? result
            : null;
    }

    @Override
    public void addArg(ExprTree arg) {
        assert super.getConstant() == null;
        var userConstArgs = this.userConstArgs;
        if (userConstArgs != null) {
            var constArg = arg.getConstant();
            // a user constant has constants of system sorts as arguments only
            if (constArg != null && constArg.getSort().isSystem()) {
                userConstArgs.add(constArg);
            } else if (constArg == null && arg.emptySeq) {
                // typed by its position, once all arguments are there
                userConstArgs.add(null);
            } else {
                this.userConstArgs = null;
            }
        }
        super.addArg(arg);
    }

    /** List of constructor arguments, if this expression tree represents a user type constant.
     * An empty sequence without a sort of its own is {@code null} in this list.
     */
    private @Nullable List<@Nullable Constant> userConstArgs;

    /**
     * Makes this tree a sequence with given elements (gh #942).
     * If all elements are constants, this tree is a sequence constant, of the sort
     * of sequences of its elements. The empty sequence has no
     * sort of its own, and is a value of every sequence sort unless this tree
     * gets a declared sort.
     * If some element is not a constant, this tree is a bracket expression, the sort
     * of which is found when it is typed (see {@link #toExpression(SortMap)}).
     * @param elems the trees for the elements
     * @throws FormatException if an element is an error value, or all elements are
     * constants and they are not of the same sort or there are no sequences of that sort
     * @see #setDeclaredSort(Sort)
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void setSeqElems(List<ExprTree> elems) throws FormatException {
        assert !isFixed();
        assert getOp().getKind() == OpKind.ATOM && !hasId() && !hasConstant();
        if (elems.isEmpty()) {
            this.emptySeq = true;
            return;
        }
        boolean allConstants = true;
        for (var elem : elems) {
            elem.getErrors().throwException();
            var constant = elem.getConstant();
            if (constant == null) {
                allConstants = false;
            } else if (constant.isError()) {
                throw new FormatException("Sequence element '%s' is an error value",
                    constant.getSymbol());
            } else if (constant.isUserPoint()) {
                // the point family has the empty sequence as its only value
                throw new FormatException(SEQ_USER_POINT_ERROR, constant.getSymbol());
            }
        }
        if (!allConstants) {
            // a bracket expression, which is typed with its elements
            this.seqElems = new ArrayList<>(elems);
            return;
        }
        var constants = new ArrayList<Constant>();
        for (var elem : elems) {
            var constant = elem.getConstant();
            assert constant != null; // just tested
            if (!constants.isEmpty() && constant.getSort() != constants.get(0).getSort()) {
                throw new FormatException("Sequence elements '%s' and '%s' are of different sorts",
                    constants.get(0).getSymbol(), constant.getSymbol());
            }
            constants.add(constant);
        }
        var elemSort = constants.get(0).getSort();
        var seqSort = elemSort.getSeqSort();
        if (seqSort == null) {
            throw new FormatException("There are no sequences of %s values", elemSort);
        }
        setConstant(Constant.instance(seqSort, constants));
    }

    @Override
    protected String toAtomString() {
        var seqElems = this.seqElems;
        if (seqElems != null) {
            var result = new StringBuilder(Sort.SEQ_START);
            for (int i = 0; i < seqElems.size(); i++) {
                if (i > 0) {
                    result.append(Sort.SEQ_SEPARATOR + " ");
                }
                result.append(seqElems.get(i).toString());
            }
            result.append(Sort.SEQ_END);
            return result.toString();
        }
        return this.emptySeq && !hasConstant()
            ? EMPTY_SEQ
            : super.toAtomString();
    }

    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    protected Line toAtomLine(boolean spaces) {
        var seqElems = this.seqElems;
        if (seqElems == null) {
            return super.toAtomLine(spaces);
        }
        // the separator is that of the symbol of a sequence constant
        var result = new ArrayList<Line>();
        result.add(Line.atom(Sort.SEQ_START));
        for (int i = 0; i < seqElems.size(); i++) {
            if (i > 0) {
                result.add(Line.atom(Sort.SEQ_SEPARATOR + " "));
            }
            result.add(seqElems.get(i).toLine(spaces));
        }
        result.add(Line.atom(Sort.SEQ_END));
        return Line.composed(result);
    }

    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean setFixed() {
        var seqElems = this.seqElems;
        if (seqElems != null && !isFixed()) {
            // the elements are no arguments of this tree, so they are not fixed with those
            for (var elem : seqElems) {
                elem.setFixed();
                getErrors().addAll(elem.getErrors());
            }
        }
        return super.setFixed();
    }

    /** Flag indicating that this tree is the empty sequence. */
    private boolean emptySeq;

    /** The element trees, if this tree is a bracket expression:
     * a sequence given by its elements, not all of which are constants. */
    private @Nullable List<ExprTree> seqElems;

    /** The text of the empty sequence. */
    private static final String EMPTY_SEQ = Sort.SEQ_START + Sort.SEQ_END;

    /**
     * Message format for the user point constant as an element of a sequence, which is
     * never correct: the only sequence of user values of the point family, the one
     * family that has the constant as a value, is the empty one (gh #942).
     * The parameter is the symbol of the constant.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final String SEQ_USER_POINT_ERROR = "User value '%s' cannot be a sequence "
        + "element: the only sequence of the point algebra family is " + EMPTY_SEQ;

    /**
     * Returns the constant expression this tree represents, if any.
     * @return the constant expression this tree represents
     * @throws FormatException if this tree does not represent a constant
     */
    public Constant toConstant() throws FormatException {
        assert isFixed();
        getErrors().throwException();
        var result = getConstant();
        if (result == null) {
            throw new FormatException("'%s' does not represent a constant", getParseString());
        }
        return result;
    }

    /**
     * Converts this tree to a multi-sorted {@link Variable} or a {@link FieldExpr}.
     * Chained field expressions are currently unsupported.
     * @param sortMap variable typing
     */
    private MultiExpression toAtomExprs(SortMap sortMap) throws FormatException {
        assert getOp().getKind() == OpKind.ATOM;
        int baseSize = getBaseSize(sortMap);
        if (baseSize < getId().size()) {
            return toFieldExprs(sortMap, baseSize);
        }
        MultiExpression result = new MultiExpression();
        // flag determining if this is a variable
        // if not, it must be a (possibly qualified) field
        boolean isVar = getId().size() == 1 && sortMap.contains(getId());
        if (hasDeclaredSort()) {
            // the expression has a sort prefix
            Sort sort = getDeclaredSort();
            assert sort != null;
            if (isSorted(sortMap) && getSort(sortMap) != sort) {
                throw new FormatException(
                    "Declared sort '%s' of '%s' distinct from derived sort '%s'", sort, getId(),
                    getSort(sortMap));
            }
            result.put(sort, toAtomExpr(sort, isVar));
        } else if (isSorted(sortMap)) {
            // the identifier has a derived sort
            Sort sort = getSort(sortMap);
            assert sort != null;
            result.put(sort, toAtomExpr(sort, isVar));
        } else {
            // we have to guess; try out multiple sorts
            for (Sort sort : Sort.values()) {
                result.put(sort, toAtomExpr(sort, isVar));
            }
        }
        return result;
    }

    /**
     * Converts this tree to a {@link Variable} or a {@link FieldExpr}.
     * Chained field expressions are currently unsupported.
     * @param sort expected type of the expression
     * @param isVar flag indicating that this is a variable, not a field name
     */
    private Expression toAtomExpr(Sort sort, boolean isVar) throws FormatException {
        Expression result;
        assert hasId();
        QualName id = getId();
        if (id.size() > 2) {
            throw new FormatException("Nested field expression '%s' not supported", id);
        } else if (id.size() > 1) {
            result = new FieldExpr(hasDeclaredSort(), id.get(0), id.get(1), sort);
        } else if (isVar) {
            result = toVarExpr(id.get(0), sort);
        } else {
            // this is a self-field
            result = new FieldExpr(hasDeclaredSort(), null, id.get(0), sort);
        }
        return result;
    }

    /**
     * Returns the number of names at the start of the identifier of this tree that
     * stand for a variable or for a field of a node; the names after those are
     * fields of the user value that this is (gh #951).
     * <ul>
     * <li> {@code x.f}, for a variable {@code x}: one name, so {@code f} is a field of
     * the value of {@code x}.
     * <li> {@code n.a.f}, for a node {@code n} (or {@code self}): two names,
     * so {@code f} is a field of the value of field {@code a} of the node.
     * <li> {@code a.f}, where {@code a} is neither: one name, for the field {@code a}
     * of the node on which the expression stands, if the nodes are known
     * (see {@link SortMap#hasNodeIds()}) and {@code f} is a user operation that
     * can be called on a value. Otherwise two names, as it always was, so that an
     * unknown node is reported as such.
     * </ul>
     * A node therefore hides a field of its name; that field is written with
     * {@code self} in front.
     * @return the number of names, which is at least 1 and at most 2
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private int getBaseSize(SortMap sortMap) {
        var names = getId().tokens();
        if (names.size() == 1) {
            return 1;
        }
        var first = names.get(0);
        if (first.equals(Keywords.SELF) || sortMap.isNodeId(first)) {
            return 2;
        }
        if (sortMap.contains(first)) {
            return 1;
        }
        if (!sortMap.hasNodeIds()) {
            return 2;
        }
        var op = Operator.getOp(Sort.USER, names.get(1));
        return op != null && UserSignature.hasReceiver(op)
            ? 1
            : 2;
    }

    /**
     * Converts this tree to the access of a field of a user value (gh #951):
     * the tree is an identifier in which a variable or a field of a node is
     * followed by the names of fields of its value, as in {@code x.f} or {@code n.a.f}.
     * The result is the call of the field as an operator, as for {@code f(n.a)}.
     * A sort prefix declares the sort of the field, as it does for a field of a node.
     * @param sortMap variable typing
     * @param baseSize the number of names that stand for the variable or the field
     * of a node (see {@link #getBaseSize(SortMap)}), which is smaller than the number
     * of names in the identifier
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private MultiExpression toFieldExprs(SortMap sortMap, int baseSize) throws FormatException {
        var id = getId();
        var names = id.tokens();
        // the variable or field of a node, which has to be a user value
        var first = names.get(0);
        boolean isVar = baseSize == 1 && sortMap.contains(first);
        var baseId = new QualName(names.subList(0, baseSize));
        var baseSort = sortMap.getSort(baseId);
        if (baseSort.isEmpty() && baseSize == 1) {
            baseSort = sortMap.getSort(baseId.nest(Keywords.SELF));
        }
        if (baseSort.isPresent() && baseSort.get() != Sort.USER) {
            throw new FormatException(
                "'%s' in '%s' is of sort %s, which has no fields: only a user value has",
                baseId, id, baseSort.get());
        }
        Expression result = isVar
            ? new Variable(false, first, Sort.USER)
            : baseSize == 1
                ? new FieldExpr(false, null, first, Sort.USER)
                : new FieldExpr(false, first, names.get(1), Sort.USER);
        for (int i = baseSize; i < names.size(); i++) {
            var name = names.get(i);
            if (result.getSort() != Sort.USER) {
                throw new FormatException(
                    "'%s' in '%s' is a field of a %s value, which has no fields: only a user value has",
                    name, id, result.getSort());
            }
            var op = Operator.getOp(Sort.USER, name);
            if (op == null || !UserSignature.isField(op)) {
                var hint = op != null && UserSignature.hasReceiver(op)
                    ? String.format("; write '%s()' for the operation of that name", name)
                    : "";
                throw new FormatException("'%s' in '%s' is not a field of a user type%s", name, id,
                    hint);
            }
            var call = new CallExpr(false, op, List.of(result));
            UserSignature.checkCall(call, sortMap);
            result = call;
        }
        var sort = getDeclaredSort();
        if (sort != null && sort != result.getSort()) {
            throw new FormatException("Declared sort '%s' of '%s' distinct from derived sort '%s'",
                sort, id, result.getSort());
        }
        return new MultiExpression(result.getSort(), result);
    }

    /** Checks if this expression is a qualified name present in the given sort map. */
    private boolean isSorted(SortMap sortMap) {
        var result = false;
        if (getOp().getKind() == OpKind.ATOM) {
            result = sortMap.contains(getId());
            if (!result && getId().size() == 1) {
                result = sortMap.contains(getId().nest(Keywords.SELF));
            }
        }
        return result;
    }

    /** Returns the declared type of this expression, if it is a qualified name in
     * the given sort map.
     */
    private @Nullable Sort getSort(SortMap sortMap) {
        var result = sortMap.getSort(getId());
        if (!result.isPresent() && getId().size() == 1) {
            result = sortMap.getSort(getId().nest(Keywords.SELF));
        }
        return NoNonNull.orElse(result, null);
    }

    /**
     * Converts this tree to a {@link Variable}.
     * @param name variable name
     * @param sort expected type of the expression
     */
    private Expression toVarExpr(String name, Sort sort) {
        return new Variable(hasDeclaredSort(), name, sort);
    }

    /**
     * Returns the set of derivable expressions in case the top level is
     * a non-atomic operator.
     * @param required the sort that the call is required to have, or {@code null}
     * if any sort will do
     * @param lenient if {@code true}, no operator hides another and a second typing
     * with the same result sort is no error
     * @see #toExpressions(SortMap, Sort, boolean)
     */
    private MultiExpression toCallExprs(SortMap sortMap, @Nullable Sort required,
                                        boolean lenient) throws FormatException {
        MultiExpression result = new MultiExpression();
        List<MultiExpression> resultArgs = new ArrayList<>();
        // all children are arguments
        for (ExprTree arg : getArgs()) {
            resultArgs.add(arg.toExpressions(sortMap, null, lenient));
        }
        // the error of a correctly sorted call of a user operator that
        // none of the implementations of that operator can be invoked with
        @Nullable FormatException userError = null;
        // flag indicating that the call has a typing as a user operator
        boolean userTyped = false;
        for (Operator op : getCandidates()) {
            if (hasDeclaredSort() && getDeclaredSort() != (isFieldAccess()
                ? op.getResultSort()
                : op.getDeclaringSort())) {
                // the type of op does not correspond to the known operator type;
                // for a field, that is the sort of its value, as for a field of a node
                continue;
            }
            if (userTyped && op.getDeclaringSort().isSequence()) {
                // a user operator hides the operators of its name on sequences (gh #942),
                // so that a call that had one typing before there were such operators keeps it;
                // this relies on the user operators coming first, which they do because
                // the operators are ordered by sort and the sequence sorts are the last ones.
                // A user operator whose result is not of the required sort does not hide:
                // that call was not typed by it before either
                assert Sort.USER.compareTo(op.getDeclaringSort()) < 0;
                continue;
            }
            boolean duplicate = false;
            try {
                var expr = newCallExpr(op, resultArgs);
                if (expr instanceof CallExpr call) {
                    try {
                        UserSignature.checkCall(call, sortMap);
                    } catch (FormatException e) {
                        // this says more than that the operator is not applicable
                        userError = e;
                        throw e;
                    }
                }
                duplicate = (result.put(op.getResultSort(), expr) != null) && !lenient;
                userTyped |= !lenient && op.getDeclaringSort() == Sort.USER
                    && (required == null || required == op.getResultSort());
            } catch (FormatException e) {
                // this candidate did not work out; proceed
            }
            if (duplicate) {
                throw new FormatException("Typing of '%s' is ambiguous: add type prefixes",
                    getParseString());
            }
        }
        if (result.isEmpty()) {
            if (userError != null) {
                throw userError;
            }
            throw new FormatException("Operator '%s' not applicable to arguments in '%s'",
                getOp().getSymbol(), getParseString());
        }
        return result;
    }

    /**
     * Factory method for a new operator expression.
     * @param op the operator of the new expression
     * @param args operator arguments. Each argument is a map from
     * possible types to corresponding expressions
     * For an operator with a variable argument tail, a single argument in the position
     * of the tail is an element of the tail if it can be typed as one, and otherwise
     * the tail as a whole, if it can be typed as a sequence (gh #942): the element reading wins,
     * so that an argument of unknown sort is typed as it was before sequences were values.
     * @throws FormatException if {@code args} does not have values
     * for the required operator types
     */
    private Expression newCallExpr(Operator op, List<MultiExpression> args) throws FormatException {
        if (!op.allowsArgCount(args.size())) {
            if (op.isVarArgs()) {
                throw new FormatException("Operator '%s' must have arguments", op.toString());
            } else if (op.hasTail()) {
                throw new FormatException("Operator '%s' expects at least %s parameters but has %s",
                    op.toString(), op.getArity() - 1, args.size());
            } else {
                throw new FormatException("Operator '%s' expects %s parameters but has %s",
                    op.toString(), op.getArity(), args.size());
            }
        }
        List<Sort> parTypes = op.getParamSorts();
        List<Expression> selectedArgs = new ArrayList<>();
        for (int i = 0; i < args.size(); i++) {
            var sort = op.isVarArgs()
                ? parTypes.get(0)
                : op.getParamSort(i);
            Expression arg = args.get(i).get(sort);
            if (arg == null && op.isWholeTail(i, args.size())) {
                // there is no element typing, so the argument may be the tail as a whole
                arg = args.get(i).get(op.getTailSeqSort());
            }
            if (arg == null) {
                throw new FormatException("Parameter %s of '%s' should have type %s", i,
                    getParseString(), sort);
            }
            selectedArgs.add(arg);
        }
        // we distinguish negated constants, to make sure that
        // int:-1 parses to the same expression as -1
        if (op.isInverse() && selectedArgs.get(0) instanceof Constant) {
            return op
                .getResultSort()
                .createConstant(op.getSymbol() + selectedArgs.get(0).toDisplayString());
        } else {
            // the sort prefix of a field is not that of the operator
            return new CallExpr(hasDeclaredSort() && !isFieldAccess(), op, selectedArgs);
        }
    }

    @Override
    public ExprTree createTree(ExprOp op) {
        return new ExprTree(op);
    }

    /**
     * Returns an expression tree obtained from this one by changing all
     * occurrences of a certain label into another.
     * In particular, this concerns field names.
     * @param oldLabel the label to be changed
     * @param newLabel the new value for {@code oldLabel}
     * @param sortMap map from variables and qualified fields to sorts
     * @return a clone of this object with changed labels, or this object
     *         if {@code oldLabel} did not occur
     */
    public ExprTree relabel(Label oldLabel, Label newLabel, SortMap sortMap) {
        ExprTree result = this;
        QualName id = getId();
        var seqElems = this.seqElems;
        if (seqElems != null) {
            boolean changed = false;
            var newElems = new ArrayList<ExprTree>();
            for (var elem : seqElems) {
                var newElem = elem.relabel(oldLabel, newLabel, sortMap);
                changed |= elem != newElem;
                newElems.add(newElem);
            }
            if (changed) {
                result = new ExprTree(ExprOp.atom());
                result.seqElems = newElems;
                result.declaredSort = this.declaredSort;
                getErrors().forEach(result::addError);
                result.setFixed();
            }
        } else if (getOp().getKind() == OpKind.ATOM && oldLabel.hasRole(EdgeRole.BINARY)
            && id != null) {
            var tokens = id.tokens();
            boolean changed = false;
            // the name of the field of a node, if there is one: the names
            // after it are fields of a user value, which are no labels (gh #951)
            int i = getBaseSize(sortMap) - 1;
            // change if it is a self-field or qualified field
            if (!(i == 0 && sortMap.contains(tokens.get(0)))
                && tokens.get(i).equals(oldLabel.text())) {
                tokens = new ArrayList<>(tokens);
                tokens.set(i, newLabel.text());
                changed = true;
            }
            if (changed) {
                result = new ExprTree(ExprOp.atom());
                result.setId(new QualName(tokens));
                getErrors().forEach(result::addError);
                result.setFixed();
            }
        } else {
            boolean changed = false;
            var newArgs = new ArrayList<ExprTree>();
            for (var arg : getArgs()) {
                var newArg = arg.relabel(oldLabel, newLabel, sortMap);
                changed |= arg != newArg;
                newArgs.add(newArg);
            }
            if (changed) {
                result = new ExprTree(getOp());
                if (isFieldAccess()) {
                    result.setFieldAccess();
                } else if (isMethodCall()) {
                    result.setMethodCall();
                }
                newArgs.forEach(result::addArg);
                getErrors().forEach(result::addError);
                result.setFixed();
            }
        }
        return result;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = super.hashCode();
        result = prime * result + (this.declaredSort == null
            ? 0
            : this.declaredSort.ordinal());
        result = prime * result + (this.emptySeq
            ? 1
            : 0);
        result = prime * result + Objects.hashCode(this.seqElems);
        result = prime * result + (this.methodCall
            ? 1
            : 0) + (this.fieldAccess
                ? 2
                : 0);
        return result;
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) {
            return true;
        }
        if (!super.equals(obj)) {
            return false;
        }
        ExprTree other = (ExprTree) obj;
        assert other != null; // guaranteed by !super.equals
        if (!Objects.equals(this.declaredSort, other.declaredSort)) {
            return false;
        }
        if (!Objects.equals(this.seqElems, other.seqElems)) {
            return false;
        }
        return this.emptySeq == other.emptySeq && this.methodCall == other.methodCall
            && this.fieldAccess == other.fieldAccess;
    }

    @Override
    public String toString() {
        String result = super.toString();
        var sort = getDeclaredSort();
        if (sort != null) {
            result = sort + ":" + result;
        }
        return result;
    }

    /** Auxiliary operator to represent assignment. */
    public static final ExprOp ASSIGN = new ExprOp(OpKind.ASSIGN, "=", 2);

    /** Map from sorts to expressions if they may have that sort. */
    private static class MultiExpression extends EnumMap<Sort,@Nullable Expression> {
        /** Creates an empty instance. */
        MultiExpression() {
            super(Sort.class);
        }

        /** Creates a singleton instance. */
        MultiExpression(Sort sort, Expression expr) {
            this();
            put(sort, expr);
        }

        /** Returns the first expression value in this map, if any. */
        @Nullable
        Expression value() {
            return values().stream().findFirst().orElse(null);
        }
    }

    /**
     * Operator class collecting data operators with the same symbol.
     * @author Arend Rensink
     * @version $Revision$
     */
    static public class ExprOp extends DefaultOp {
        /**
         * Constructs the unique atomic operator, with empty symbol.
         */
        private ExprOp() {
            this.varArgs = false;
            this.zeroArgs = false;
            this.tail = false;
            this.constructor = false;
        }

        /**
         * Constructs a non-collection-based operator with a given kind, symbol and arity.
         * The arity should equal the kind's arity, unless the latter is unspecified.
         */
        public ExprOp(OpKind kind, String symbol, int arity) {
            this(kind, symbol, arity, false, false, false, false);
        }

        /**
         * Constructs a (possibly collection-based) operator with a given kind and symbol,
         * based on a given (sorted) operator.
         * The arity should equal the kind's arity, unless the latter is unspecified.
         */
        public ExprOp(OpKind kind, String symbol, Operator sortOp) {
            this(kind, symbol, sortOp.getArity(), sortOp.isVarArgs(), sortOp.isZeroArgs(),
                 sortOp.hasTail(), sortOp.isConstructor());
        }

        /**
         * Constructs a (possible collection-based) operator with a given kind, symbol and arity.
         * The arity should equal the kind's arity, unless the latter is unspecified.
         * @param varArgs if {@code true}, the operator allows a variable number of arguments
         * @param tail if {@code true}, the operator has a variable argument tail
         */
        private ExprOp(OpKind kind, String symbol, int arity, boolean varArgs, boolean zeroArgs,
                       boolean tail, boolean constructor) {
            super(kind, symbol, arity);
            this.varArgs = varArgs;
            this.zeroArgs = zeroArgs;
            this.tail = tail;
            this.constructor = constructor;
            assert !varArgs || arity == 1;
        }

        /** Adds an algebra operator to the operators wrapped in this object. */
        public void add(Operator sortOp) {
            assert sortOp.getArity() == getArity();
            assert sortOp.isVarArgs() == isVarArgs();
            assert sortOp.isZeroArgs() == isZeroArgs();
            assert sortOp.hasTail() == hasTail();
            Operator old = this.sortOps.put(sortOp.getDeclaringSort(), sortOp);
            assert old == null;
        }

        /** Returns the algebra operator of a given sort wrapped into this object,
         * if any.
         * @param sort the non-{@code null} sort for which the operator is requested
         */
        public Operator getOperator(Sort sort) {
            assert sort != null;
            var result = this.sortOps.get(sort);
            assert result != null; // operators are only requested for sorts they are defined for
            return result;
        }

        /** Returns the collection of algebra operators wrapped in this object. */
        public Collection<Operator> getOperators() {
            return this.sortOps.values();
        }

        private final Map<Sort,Operator> sortOps = new EnumMap<>(Sort.class);

        @Override
        public boolean isVarArgs() {
            return this.varArgs;
        }

        /** Flag indicating whether this is a collection-based operator. */
        private final boolean varArgs;

        @Override
        public boolean isZeroArgs() {
            return this.zeroArgs;
        }

        /** Flag indicating whether this is a collection-based operator that supports zero arguments. */
        private final boolean zeroArgs;

        @Override
        public boolean hasTail() {
            return this.tail;
        }

        /** Flag indicating whether this operator has a variable argument tail. */
        private final boolean tail;

        @Override
        public boolean isConstructor() {
            return this.constructor;
        }

        /** Flag indicating whether this is user type constructor. */
        private final boolean constructor;

        /** Returns the (common) sort of all algebra operators collected in this object. */
        public @Nullable Sort getSort() {
            Sort result = null;
            for (var op : getOperators()) {
                if (result == null) {
                    result = op.getResultSort();
                } else if (result != op.getResultSort()) {
                    result = null;
                    break;
                }
            }
            return result;
        }

        @Override
        public String toString() {
            return "ExprOp[" + this.sortOps + "]";
        }

        /** Returns the unique atom operator. */
        public static ExprOp atom() {
            return ATOM;
        }

        private static ExprOp ATOM = new ExprOp();
    }
}