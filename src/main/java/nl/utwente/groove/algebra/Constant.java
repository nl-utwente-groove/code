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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.Variable;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Keywords;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.parse.OpKind;
import nl.utwente.groove.util.parse.StringHandler;

/** A constant symbol for a particular signature. */
public final class Constant extends Expression {
    /**
     * Constructs a new string constant from a given (non-{@code null}) string value.
     */
    Constant(String value) {
        super(true);
        assert value != null;
        this.sort = Sort.STRING;
        this.stringRepr = value;
        this.boolRepr = null;
        this.intRepr = null;
        this.realRepr = null;
        this.userRepr = null;
        this.seqRepr = null;
    }

    /**
     * Constructs a new boolean constant from a given (non-{@code null}) boolean value.
     */
    Constant(Boolean value) {
        super(true);
        assert value != null;
        this.sort = Sort.BOOL;
        this.boolRepr = value;
        this.stringRepr = null;
        this.intRepr = null;
        this.realRepr = null;
        this.userRepr = null;
        this.seqRepr = null;
    }

    /**
     * Constructs a new real constant from a given (non-{@code null}) {@link BigDecimal} value.
     */
    Constant(BigDecimal value) {
        super(true);
        this.sort = Sort.REAL;
        var symbol = value.toString();
        if (value.scale() <= 0) {
            symbol += StringHandler.PERIOD;
        }
        this.symbol = symbol;
        this.realRepr = value;
        this.boolRepr = null;
        this.intRepr = null;
        this.stringRepr = null;
        this.userRepr = null;
        this.seqRepr = null;
    }

    /**
     * Constructs a new integer constant from a given (non-{@code null}) {@link BigInteger} value.
     */
    Constant(BigInteger value) {
        super(true);
        this.sort = Sort.INT;
        this.symbol = value.toString();
        this.intRepr = value;
        this.boolRepr = null;
        this.stringRepr = null;
        this.realRepr = null;
        this.userRepr = null;
        this.seqRepr = null;
    }

    /**
     * Constructs a new user type constant from a given constructor operator and constant arguments.
     */
    Constant(Operator op, Constant[] args) {
        super(true);
        this.sort = Sort.USER;
        var expr = new CallExpr(op, args);
        this.symbol = expr.toParseString();
        this.intRepr = null;
        this.boolRepr = null;
        this.stringRepr = null;
        this.realRepr = null;
        this.userRepr = expr;
        this.seqRepr = null;
    }

    /**
     * Constructs a new constant of a sequence sort from the constants for its elements.
     * @param sort the sequence sort
     * @param elems the elements, which are valid constants of the element sort of {@code sort}
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    Constant(Sort sort, List<Constant> elems) {
        super(true);
        assert sort.isSequence();
        assert elems
            .stream()
            .allMatch(e -> e.getSort() == sort.getElementSort() && !e.isError());
        this.sort = sort;
        this.intRepr = null;
        this.boolRepr = null;
        this.stringRepr = null;
        this.realRepr = null;
        this.userRepr = null;
        this.seqRepr = List.copyOf(elems);
    }

    /** Constructs a new error constant for a given sort. */
    Constant(Sort sort) {
        super(true);
        this.sort = sort;
        this.symbol = sort.getErrorSymbol();
        this.intRepr = null;
        this.boolRepr = null;
        this.stringRepr = null;
        this.realRepr = null;
        this.userRepr = null;
        this.seqRepr = null;
    }

    /** Constructs the user point constant. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private Constant() {
        super(true);
        this.sort = Sort.USER;
        this.symbol = Keywords.ANYU;
        this.intRepr = null;
        this.boolRepr = null;
        this.stringRepr = null;
        this.realRepr = null;
        this.userRepr = null;
        this.seqRepr = null;
    }

    @Override
    public boolean isTerm() {
        return true;
    }

    @Override
    public boolean isClosed() {
        return true;
    }

    @Override
    public @NonNull Expression bind(Function<Variable,Object> bindMap) {
        return this;
    }

    @Override
    public final Sort getSort() {
        return this.sort;
    }

    private final Sort sort;

    /** Indicates if this constants represents an error value. */
    public boolean isError() {
        return getRepr() == null;
    }

    @Override
    protected Line toLine(OpKind context) {
        return Line.atom(getSymbol());
    }

    @Override
    protected String createParseString() {
        String result = toDisplayString();
        //        if (isPrefixed()) {
        //            result = getSort() + ":" + result;
        //        }
        return result;
    }

    /**
     * Returns the internal string representation, if this is a {@link Sort#STRING} constant.
     * This is the unquoted version of the constant symbol.
     */
    public String getStringRepr() {
        assert getSort() == Sort.STRING;
        return this.stringRepr;
    }

    /** Internal representation in case this is a {@link Sort#STRING} constant. */
    private final String stringRepr;

    /**
     * Returns the internal integer representation, if this is a {@link Sort#INT} constant.
     */
    public BigInteger getIntRepr() {
        assert getSort() == Sort.INT;
        return this.intRepr;
    }

    /** Internal representation in case this is a {@link Sort#INT} constant. */
    private final BigInteger intRepr;

    /**
     * Returns the internal decimal representation, if this is a {@link Sort#REAL} constant.
     */
    public BigDecimal getRealRepr() {
        assert getSort() == Sort.REAL;
        return this.realRepr;
    }

    /** Internal representation in case this is a {@link Sort#REAL} constant. */
    private final BigDecimal realRepr;

    /**
     * Returns the internal boolean representation, if this is a {@link Sort#BOOL} constant.
     */
    public Boolean getBoolRepr() {
        assert getSort() == Sort.BOOL;
        return this.boolRepr;
    }

    /** Internal representation in case this is a {@link Sort#BOOL} constant. */
    private final Boolean boolRepr;

    /**
     * Returns the constructor call, if this is a {@link Sort#USER} constant.
     * @return the constructor call, or {@code null} if this is the error constant
     * or the user point constant
     * @see #isUserPoint()
     */
    public CallExpr getUserRepr() {
        assert getSort() == Sort.USER;
        return this.userRepr;
    }

    /** Internal representation in case this is a {@link Sort#USER} constant. */
    private final CallExpr userRepr;

    /**
     * Indicates if this is the user point constant (gh #942): the constant
     * {@link Keywords#ANYU} for the single user value of the point algebra family.
     * It is not an error constant, but has no constructor call and so stands for
     * no value of any user type.
     * <p>
     * The constant is the term and the symbol of the user values in the states of
     * an exploration under the point family, so that such a state can be displayed
     * and saved. A host graph can hold it if the grammar has the point family, which
     * makes a saved state a start graph; it is not allowed in a host graph under
     * another family, nor in a rule or control program (see {@link #USER_POINT_ERROR}).
     * @see #userPoint()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isUserPoint() {
        return this == USER_POINT;
    }

    /**
     * Indicates if this is the user point constant, or a user constant that
     * has it among the (nested) arguments of its constructor call,
     * or a sequence of user values that has such a constant among its elements.
     * @see #isUserPoint()
     */
    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean hasUserPoint() {
        if (getSort() == Sort.USERSEQ) {
            return !isError() && getSeqRepr().stream().anyMatch(Constant::hasUserPoint);
        }
        if (getSort() != Sort.USER) {
            return false;
        }
        var call = this.userRepr;
        return call == null
            ? isUserPoint()
            : call.hasUserPoint();
    }

    /**
     * Returns the constants for the elements, if this is a constant of a sequence sort.
     * @see Sort#isSequence()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public List<Constant> getSeqRepr() {
        assert getSort().isSequence();
        return this.seqRepr;
    }

    /** Internal representation in case this is a constant of a sequence sort. */
    private final List<Constant> seqRepr;

    /** Returns the representational object of this constant. */
    private Object getRepr() {
        return switch (getSort()) {
        case BOOL -> getBoolRepr();
        case INT -> getIntRepr();
        case REAL -> getRealRepr();
        case STRING -> getStringRepr();
        // the user point constant is represented by its symbol
        case USER -> isUserPoint()
            ? Keywords.ANYU
            : getUserRepr();
        case INTSEQ, REALSEQ, STRINGSEQ, BOOLSEQ, USERSEQ -> getSeqRepr();
        };
    }

    /** Returns the symbolic string representation of this constant. */
    public @NonNull String getSymbol() {
        String result = this.symbol;
        if (result == null) {
            this.symbol = result = switch (getSort()) {
            case STRING -> StringHandler.toQuoted(getStringRepr(), '"');
            case USER -> getUserRepr().toDisplayString();
            case INTSEQ, REALSEQ, STRINGSEQ, BOOLSEQ, USERSEQ -> getSeqRepr()
                .stream()
                .map(Constant::getSymbol)
                .collect(Collectors
                    .joining(Sort.SEQ_SEPARATOR + " ", Sort.SEQ_START, Sort.SEQ_END));
            default -> getRepr().toString();
            };
        }
        return result;
    }

    /** Sets the symbolic string representation of this constant. */
    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    private String symbol;

    @Override
    public int hashCode() {
        return Objects.hash(getSort().ordinal(), getRepr());
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Constant other)) {
            return false;
        }
        return Objects.equals(this.sort, other.sort) && Objects.equals(getRepr(), other.getRepr());
    }

    @Override
    public String toString() {
        return getSort() + ":" + toDisplayString();
    }

    /** Returns a string constant containing the given string representation. */
    public static Constant instance(String value) {
        return new Constant(value);
    }

    /** Returns a boolean constant containing the given boolean representation. */
    public static Constant instance(Boolean value) {
        return new Constant(value);
    }

    /** Returns a real constant containing the given real-number representation. */
    public static Constant instance(BigDecimal value) {
        return new Constant(value);
    }

    /** Returns a big real constant containing the given real-number representation. */
    public static Constant instance(double value) {
        return new Constant(BigDecimal.valueOf(value));
    }

    /** Returns a big integer constant containing the given integer representation. */
    public static Constant instance(BigInteger value) {
        return new Constant(value);
    }

    /** Returns an integer constant containing the given integer representation. */
    public static Constant instance(int value) {
        return new Constant(BigInteger.valueOf(value));
    }

    /** Returns a user constant containing the given constructor and constant arguments.
     * A sequence constant that is the variable argument tail of the constructor as a whole
     * (see {@link Operator#getTailSeqSort()}) is replaced by its elements, so that
     * a user value has one constant, whichever way its tail is written (gh #942).
     */
    public static Constant instance(Operator op, Constant... args) {
        int last = args.length - 1;
        if (last >= 0 && op.isWholeTail(last, args.length)
            && args[last].getSort() == op.getTailSeqSort() && !args[last].isError()) {
            var elems = args[last].getSeqRepr();
            var flatArgs = Arrays.copyOf(args, last + elems.size());
            for (int i = 0; i < elems.size(); i++) {
                flatArgs[last + i] = elems.get(i);
            }
            args = flatArgs;
        }
        return new Constant(op, args);
    }

    /**
     * Returns a constant of a given sequence sort with given elements.
     * @param sort the sequence sort
     * @param elems the elements, which are valid constants of the element sort of {@code sort}
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static Constant instance(Sort sort, List<Constant> elems) {
        return new Constant(sort, elems);
    }

    /**
     * Returns the (unique) user point constant (gh #942).
     * @see #isUserPoint()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static Constant userPoint() {
        return USER_POINT;
    }

    /** The user point constant. */
    private static final Constant USER_POINT = new Constant();

    /**
     * Message format for a constant in which the user point constant occurs, in a
     * rule, a control program or a host graph of a grammar that does not have the
     * point family; the parameter is the symbol of the constant.
     * @see #hasUserPoint()
     */
    public static final String USER_POINT_ERROR
        = "User value '%s' is not allowed here: '" + Keywords.ANYU
            + "' only occurs in graphs under the point algebra family";

    /** Returns a (unique) constant representing the error value of a given sort. */
    public static Constant error(Sort sort) {
        return errorMap.get(sort);
    }

    private static Map<Sort,Constant> errorMap = new EnumMap<>(Sort.class);

    static {
        Arrays.stream(Sort.values()).forEach(s -> errorMap.put(s, new Constant(s)));
    }
}
