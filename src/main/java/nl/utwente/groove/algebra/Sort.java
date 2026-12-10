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

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Signature.OpValue;
import nl.utwente.groove.algebra.syntax.ExprTreeParser;
import nl.utwente.groove.annotation.BoolSeq;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.RealSeq;
import nl.utwente.groove.annotation.StringSeq;
import nl.utwente.groove.annotation.Syntax;
import nl.utwente.groove.annotation.ToolTipBody;
import nl.utwente.groove.annotation.ToolTipHeader;
import nl.utwente.groove.annotation.ToolTipPars;
import nl.utwente.groove.annotation.UserInterface;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.annotation.UserType;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.Factory;
import nl.utwente.groove.util.Keywords;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.line.Line.Style;
import nl.utwente.groove.util.parse.FormatException;
import nl.utwente.groove.util.parse.StringHandler;

/**
 * Enumeration of the currently supported signatures sorts.
 * @author Arend Rensink
 * @version $Revision$
 */
public enum Sort {
    /** Boolean sort. */
    @Syntax("TRUE.BAR.FALSE")
    @ToolTipHeader("Boolean literal")
    @ToolTipBody({"Representation of a BOOL constant.", "Only lowercase is valid."})
    BOOL(Keywords.BOOL, BoolSignature.class, EnumSet.allOf(BoolSignature.Op.class), Keywords.NAB) {
        @Override
        public Constant getDefaultValue() {
            return BoolSignature.FALSE;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            Constant result;
            if (symbol.equals(Keywords.TRUE)) {
                result = BoolSignature.TRUE;
            } else if (symbol.equals(Keywords.FALSE)) {
                result = BoolSignature.FALSE;
            } else {
                throw new FormatException("'%s' is not a valid Boolean constant", symbol);
            }
            result.setSymbol(symbol);
            return result;
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            return symbol.equals(Keywords.TRUE) || symbol.equals(Keywords.FALSE);
        }
    },
    /** Integer sort. */
    @Syntax("nr")
    @ToolTipHeader("Integer literal")
    @ToolTipBody("Representation of an INT constant.")
    @ToolTipPars("non-empty sequence of digits")
    INT(Keywords.INT, IntSignature.class, EnumSet.allOf(IntSignature.Op.class), Keywords.NAI) {
        @Override
        public Constant getDefaultValue() {
            return IntSignature.ZERO;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            try {
                Constant result = Constant.instance(new BigInteger(symbol));
                result.setSymbol(symbol);
                return result;
            } catch (NumberFormatException exc) {
                throw new FormatException("'%s' does not denote an integer number", symbol);
            }
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            try {
                // Test that the symbol is a correct integer
                Integer.parseInt(symbol);
                return true;
            } catch (NumberFormatException exc) {
                return false;
            }
        }
    },
    /** Real number sort. */
    @Syntax("[nr1].DOT.[nr2]")
    @ToolTipHeader("Real literal")
    @ToolTipBody({"Representation of a REAL constant.", "Either %1$s or %2$s must be provided."})
    @ToolTipPars({"optional whole-number part of the REAL: a non-empty sequence of digits",
            "optional fractional part of the REAL: a non-empty sequence of digits"})
    REAL(Keywords.REAL, RealSignature.class, EnumSet.allOf(RealSignature.Op.class), Keywords.NAR) {
        @Override
        public Constant getDefaultValue() {
            return RealSignature.ZERO;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            try {
                Constant result = Constant.instance(new BigDecimal(symbol));
                result.setSymbol(symbol);
                return result;
            } catch (NumberFormatException exc) {
                throw new FormatException("'%s' does not denote a real-valued number", symbol);
            }
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            try {
                // Test whether the symbol correctly represents a double
                Double.parseDouble(symbol);
                return true;
            } catch (NumberFormatException exc) {
                return false;
            }
        }
    },
    /** User-defined sort. */
    USER(Keywords.USER, UserSignature.class, Collections.emptySet(), Keywords.NAU) {
        @Override
        public Constant getDefaultValue() {
            throw Exceptions.unsupportedOp();
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            if (Keywords.ANYU.equals(symbol)) {
                return Constant.userPoint();
            }
            var expr = ExprTreeParser.parseExpr(symbol, false);
            return expr.toConstant();
        }

        /**
         * The only name that denotes a user value by itself is the one of the user
         * point constant (gh #942); any other user constant is a constructor call.
         */
        @Override
        public boolean denotesValidValue(String symbol) {
            return Keywords.ANYU.equals(symbol);
            //            try {
            //                var expr = ExprTreeParser.parseExpr(symbol, false);
            //                return expr.hasConstant();
            //            } catch (FormatException exc) {
            //                return false;
            //            }
        }
    },
    /** String sort. */
    @Syntax("QUOTE.text.QUOTE")
    @ToolTipHeader("String literal")
    @ToolTipBody("Representation of a STRING constant.")
    @ToolTipPars("text of the literal. Follows the java rules for escaping special characters")
    STRING(Keywords.STRING, StringSignature.class, EnumSet.allOf(StringSignature.Op.class),
        Keywords.NAS) {
        @Override
        public Constant getDefaultValue() {
            return StringSignature.EMPTY;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            Constant result = Constant.instance(StringHandler.toUnquoted(symbol));
            result.setSymbol(symbol);
            return result;
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            try {
                createConstant(symbol);
                return true;
            } catch (FormatException exc) {
                return denotesError(symbol);
            }
        }
    },
    /** Sort of the sequences of integers. */
    @Syntax("LSQUARE.elems.RSQUARE")
    @ToolTipHeader("Integer sequence literal")
    @ToolTipBody({"Representation of an INTSEQ constant.",
        "In a rule or a control program the elements may be other INT-typed expressions",
        "as well; the sequence then consists of their values."})
    @ToolTipPars("comma-separated list of INT literals, which may be empty")
    INTSEQ(Keywords.INTSEQ, IntSeqSignature.class, EnumSet.allOf(IntSeqSignature.Op.class),
        Keywords.NAIS, INT) {
        @Override
        public Constant getDefaultValue() {
            return IntSeqSignature.EMPTY;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            return createSeqConstant(symbol);
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            return denotesSeq(symbol);
        }
    },
    /** Sort of the sequences of reals. */
    @Syntax("LSQUARE.elems.RSQUARE")
    @ToolTipHeader("Real sequence literal")
    @ToolTipBody({"Representation of a REALSEQ constant.",
        "In a rule or a control program the elements may be other REAL-typed expressions",
        "as well; the sequence then consists of their values."})
    @ToolTipPars("comma-separated list of REAL literals, which may be empty")
    REALSEQ(Keywords.REALSEQ, RealSeqSignature.class, EnumSet.allOf(RealSeqSignature.Op.class),
        Keywords.NARS, REAL) {
        @Override
        public Constant getDefaultValue() {
            return RealSeqSignature.EMPTY;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            return createSeqConstant(symbol);
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            return denotesSeq(symbol);
        }
    },
    /** Sort of the sequences of strings. */
    @Syntax("LSQUARE.elems.RSQUARE")
    @ToolTipHeader("String sequence literal")
    @ToolTipBody({"Representation of a STRINGSEQ constant.",
        "In a rule or a control program the elements may be other STRING-typed expressions",
        "as well; the sequence then consists of their values."})
    @ToolTipPars("comma-separated list of STRING literals, which may be empty")
    STRINGSEQ(Keywords.STRINGSEQ, StringSeqSignature.class,
        EnumSet.allOf(StringSeqSignature.Op.class), Keywords.NASS, STRING) {
        @Override
        public Constant getDefaultValue() {
            return StringSeqSignature.EMPTY;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            return createSeqConstant(symbol);
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            return denotesSeq(symbol);
        }
    },
    /** Sort of the sequences of booleans. */
    @Syntax("LSQUARE.elems.RSQUARE")
    @ToolTipHeader("Boolean sequence literal")
    @ToolTipBody({"Representation of a BOOLSEQ constant.",
        "In a rule or a control program the elements may be other BOOL-typed expressions",
        "as well; the sequence then consists of their values."})
    @ToolTipPars("comma-separated list of BOOL literals, which may be empty")
    BOOLSEQ(Keywords.BOOLSEQ, BoolSeqSignature.class, EnumSet.allOf(BoolSeqSignature.Op.class),
        Keywords.NABS, BOOL) {
        @Override
        public Constant getDefaultValue() {
            return BoolSeqSignature.EMPTY;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            return createSeqConstant(symbol);
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            return denotesSeq(symbol);
        }
    },
    /** Sort of the sequences of user-defined values (gh #942). */
    @Syntax("LSQUARE.elems.RSQUARE")
    @ToolTipHeader("User sequence literal")
    @ToolTipBody({"Representation of a USERSEQ constant.",
        "In a rule or a control program the elements may be other USER-typed expressions",
        "as well; the sequence then consists of their values."})
    @ToolTipPars("comma-separated list of USER constants, which may be empty")
    USERSEQ(Keywords.USERSEQ, UserSeqSignature.class, EnumSet.allOf(UserSeqSignature.Op.class),
        Keywords.NAUS, USER) {
        @Override
        public Constant getDefaultValue() {
            return UserSeqSignature.EMPTY;
        }

        @Override
        public Constant createValidConstant(String symbol) throws FormatException {
            return createSeqConstant(symbol);
        }

        @Override
        public boolean denotesValidValue(String symbol) {
            return denotesSeq(symbol);
        }
    };

    /** Constructs a sort with a given name, whose values are not sequences. */
    private Sort(String name, Class<? extends Signature> sigClass, Set<? extends OpValue> opValues,
                 String errorSymbol) {
        this(name, sigClass, opValues, errorSymbol, null);
    }

    /** Constructs a sort with a given name.
     * @param elementSort the sort of the elements, if this is a sequence sort, and {@code null} otherwise
     */
    private Sort(String name, Class<? extends Signature> sigClass, Set<? extends OpValue> opValues,
                 String errorSymbol, @Nullable Sort elementSort) {
        assert name != null;
        this.name = name;
        this.sigClass = sigClass;
        this.opValues = opValues;
        this.errorSymbol = errorSymbol;
        this.elementSort = elementSort;
    }

    /** Returns the name of this sort. */
    public final String getName() {
        return this.name;
    }

    private final String name;

    /**
     * Returns the line by which this sort is shown as the type of a value in the
     * views of a grammar: the name of the sort in bold, followed for a value with
     * a declared user type by that type in angle brackets, as in {@code user<Stack>}
     * (gh #944). That is how a control program writes the type. The name of the user
     * type is not in bold, as the names of node types are, since it is not one.
     * Every view that shows the type of a value takes it from here, so that
     * a declared user type looks the same in all of them.
     * @param userType the declared user type of the value, as the simple name of a user
     * type or user interface, or {@code null} if it has none
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public Line toLine(@Nullable String userType) {
        var result = Line.atom(getName()).style(Style.BOLD);
        return userType == null
            ? result
            : result.append("<" + userType + ">");
    }

    /** Returns a symbolic representation of the default value for this sort. */
    public abstract Constant getDefaultValue();

    @Override
    public String toString() {
        return getName();
    }

    /** Returns the signature class defining this sort. */
    Class<? extends Signature> getSignatureClass() {
        return this.sigClass;
    }

    private final Class<? extends Signature> sigClass;

    /** Returns all the operators defined by this sort. */
    public Set<? extends OpValue> getOpValues() {
        return this.opValues;
    }

    private final Set<? extends OpValue> opValues;

    /** Returns the operator corresponding to a given operator name of this sort.
     * @param name the name of the expected operator
     * @return the operator of this sort called {@code name},
     * or {@code null} if such an operator does not exist
     */
    public @Nullable Operator getOperator(String name) {
        return this.operatorMap.get().get(name);
    }

    /** Checks if this sort has an operator with a given name.
     * @param name the name of the expected operator
     */
    public boolean hasOperator(String name) {
        return this.operatorMap.get().containsKey(name);
    }

    /** Returns the map from names to operators of this sort. */
    public Map<String,Operator> getOperatorMap() {
        return this.operatorMap.get();
    }

    private Factory<? extends Map<String,Operator>> operatorMap
        = Factory.lazy(this::computeOperatorMap);

    /** Creates content for {@link #operatorMap}. */
    private SortedMap<String,Operator> computeOperatorMap() {
        SortedMap<String,Operator> result = new TreeMap<>();
        var opStream = switch (this) {
        case USER -> UserSignature.getOperators().values().stream();
        default -> this.opValues.stream().map(OpValue::getOperator);
        };
        opStream.forEach(o -> result.put(o.getName(), o));
        return result;
    }

    /** Returns the symbolic representation of the error value. */
    public String getErrorSymbol() {
        return this.errorSymbol;
    }

    private final String errorSymbol;

    /** Tests is this is a primitive sort, i.e., neither the user sort
     * nor the sort of the sequences of user values. */
    public boolean isSystem() {
        return this != USER && this != USERSEQ;
    }

    /**
     * Tests if this is a sequence sort, of which every value is a finite sequence
     * of values of one other sort (gh #942).
     * @see #getElementSort()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isSequence() {
        return this.elementSort != null;
    }

    /**
     * Returns the sort of the elements of the values of this sort, if this is a sequence sort.
     * @return the element sort, or {@code null} if this is not a sequence sort
     * @see #isSequence()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public @Nullable Sort getElementSort() {
        return this.elementSort;
    }

    /** The sort of the elements, if this is a sequence sort. */
    private final @Nullable Sort elementSort;

    /**
     * Returns the sort of the sequences of values of this sort.
     * @return the sequence sort that has this sort as its element sort,
     * or {@code null} if there is none
     * @see #getElementSort()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public @Nullable Sort getSeqSort() {
        return seqSortMap.get(this);
    }

    /**
     * Creates a valid constant of this sequence sort from its symbolic representation,
     * which is a comma-separated list of constants of the element sort between square brackets.
     * The symbol is parsed as an expression with this sort as prefix, since the
     * empty sequence {@code []} has no sort of its own.
     * @throws FormatException if {@code symbol} does not represent a valid value of this sort
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    Constant createSeqConstant(String symbol) throws FormatException {
        assert isSequence();
        if (!symbol.stripLeading().startsWith(SEQ_START)) {
            throw new FormatException("'%s' does not denote a sequence: it should start with '%s'",
                symbol, SEQ_START);
        }
        return ExprTreeParser.parseExpr(getName() + ":" + symbol, false).toConstant();
    }

    /** Indicates if a given symbol represents a valid value of this sequence sort.
     * @see #createSeqConstant(String)
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    boolean denotesSeq(String symbol) {
        // the scanner asks this for every name it finds, which should not cost an exception
        if (!symbol.stripLeading().startsWith(SEQ_START)) {
            return false;
        }
        try {
            createSeqConstant(symbol);
            return true;
        } catch (FormatException exc) {
            return false;
        }
    }

    /**
     * Creates a (valid or error) constant of this sort
     * from a given symbolic string representation.
     * @param symbol the symbolic representation; non-{@code null}
     * @throws FormatException if {@code symbol} does not represent
     * a value of this sort
     */
    public Constant createConstant(String symbol) throws FormatException {
        try {
            return createErrorConstant(symbol);
        } catch (FormatException exc) {
            return createValidConstant(symbol);
        }
    }

    /**
     * Creates a valid (i.e., non-error) constant of this sort
     * from a given symbolic string representation.
     * @param symbol the symbolic representation; non-{@code null}
     * @throws FormatException if {@code symbol} does not represent
     * a valid value of this sort
     * @see #denotesValidValue(String)
     */
    abstract public Constant createValidConstant(String symbol) throws FormatException;

    /**
     * Creates an error constant of this sort
     * from a given symbolic string representation.
     * @param symbol the symbolic representation; non-{@code null}
     * @throws FormatException if {@code symbol} does not represent
     * the error value of this sort
     * @see #denotesError(String)
     */
    public Constant createErrorConstant(String symbol) throws FormatException {
        if (denotesError(symbol)) {
            return Constant.error(this);
        } else {
            throw new FormatException("'%s' does not represent an error value of sort %s", symbol,
                this);
        }
    }

    /**
     * Indicates if a given string is a valid symbolic representation of
     * a constant of this sort.
     */
    public boolean denotesValue(String symbol) {
        return denotesError(symbol) || denotesValidValue(symbol);
    }

    /** Indicates if a given symbol represents the error symbol of this sort. */
    public boolean denotesError(String symbol) {
        return symbol.equals(getErrorSymbol());
    }

    /** Indicates if a given symbol represents a valid (non-error) value of this sort. */
    abstract public boolean denotesValidValue(String symbol);

    /** Returns the sort for a given sort name.
     * @return the sort for {@code name}, or {@code null} if {@code name} is not a sort name
     */
    public static @Nullable Sort toSort(String sortName) {
        return sortNameMap.get(sortName);
    }

    /** Returns the sort for a given Java type.
     * A user type has sort {@link #USER}, and so has a user interface,
     * which is a type for the values of the user types that implement it.
     * A {@link UserSeq}, of whatever element type, has sort {@link #USERSEQ}.
     * @return the sort for {@code javaType}, or {@code null} if {@code javaType} is not a sort name
     */
    public static @Nullable Sort toSort(Type javaType) {
        var result = sortTypeMap.get(javaType);
        if (result == null && javaType instanceof Class<?> claz
            && (claz.getAnnotation(UserType.class) != null
                || claz.getAnnotation(UserInterface.class) != null)) {
            return Sort.USER;
        }
        return result;
    }

    /** Returns the set of all known signature names. */
    public static Set<String> getNames() {
        return Collections.unmodifiableSet(sortNameMap.keySet());
    }

    /** Inverse mapping from signature names to sorts. */
    private static Map<String,Sort> sortNameMap = new HashMap<>();
    /** Inverse mapping from Java types to sorts. */
    private static Map<Type,Sort> sortTypeMap = new HashMap<>();
    /** Mapping from element sorts to the corresponding sequence sorts. */
    private static Map<Sort,@Nullable Sort> seqSortMap = new EnumMap<>(Sort.class);

    /** The text with which a sequence constant starts. */
    public static final String SEQ_START = "[";
    /** The text with which a sequence constant ends. */
    public static final String SEQ_END = "]";
    /** The text that separates the elements of a sequence constant. */
    public static final String SEQ_SEPARATOR = ",";

    static {
        for (Sort kind : Sort.values()) {
            sortNameMap.put(kind.getName(), kind);
            sortTypeMap.put(switch (kind) {
            case BOOL -> boolean.class;
            case INT -> int.class;
            case REAL -> double.class;
            case STRING -> String.class;
            case INTSEQ -> IntSeq.class;
            case REALSEQ -> RealSeq.class;
            case STRINGSEQ -> StringSeq.class;
            case BOOLSEQ -> BoolSeq.class;
            case USERSEQ -> UserSeq.class;
            default -> null;
            }, kind);
            var elementSort = kind.getElementSort();
            if (elementSort != null) {
                seqSortMap.put(elementSort, kind);
            }
        }
    }
}
