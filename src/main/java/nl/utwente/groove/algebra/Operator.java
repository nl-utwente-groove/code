package nl.utwente.groove.algebra;

import static nl.utwente.groove.util.Factory.lazy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Signature.OpValue;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.ExprTreeParser;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.BoolSeq;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.OpSymbol;
import nl.utwente.groove.annotation.RealSeq;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.annotation.StringSeq;
import nl.utwente.groove.annotation.ToolTipHeader;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.Factory;
import nl.utwente.groove.util.Strings;
import nl.utwente.groove.util.parse.OpKind;

/**
 * Class encoding an operator declaration in a {@link Signature}.
 */
public class Operator implements Comparable<Operator> {
    /** Constructs an operator based on a user-defined method. */
    Operator(Executable executable) {
        Type[] parTypes = executable.getParameterTypes();
        this.declaringSort = Sort.USER;
        this.inverse = false;
        this.varArgs = false;
        this.bracket = false;
        this.zeroArgs = false;
        this.constructor = executable instanceof Constructor;
        this.name = switch (executable) {
        case Method m -> m.getName();
        case Constructor<?> c -> c.getDeclaringClass().getSimpleName();
        };
        this.parameterSorts = new ArrayList<>();
        if (!this.constructor && !Modifier.isStatic(executable.getModifiers())) {
            this.parameterSorts.add(Sort.USER);
        }
        var tailType = getTailType(executable);
        this.tail = tailType != null;
        // the sort of the last parameter itself, which is a sequence sort
        this.tailSeqSort = tailType == null
            ? null
            : Sort.toSort(parTypes[parTypes.length - 1]);
        for (int i = 0; i < parTypes.length; i++) {
            this.parameterSorts
                .add(toParSort(tailType != null && i == parTypes.length - 1
                    ? tailType
                    : parTypes[i]));
        }
        this.arity = this.parameterSorts.size();
        Class<?> returnType = switch (executable) {
        case Method m -> m.getReturnType();
        case Constructor<?> c -> c.getDeclaringClass();
        };
        if (executable instanceof Method m && returnType == UserSeq.class) {
            // a sequence of user values (gh #942); this checks its element type
            getUserSeqElementType(m.getGenericReturnType());
        } else if (Seq.class.isAssignableFrom(returnType)
            && getSeqElementType(returnType) == null) {
            throw Exceptions
                .illegalArg("Return type %s has no known element type", returnType.getSimpleName());
        }
        if (executable instanceof Method && Collection.class.isAssignableFrom(returnType)) {
            throw Exceptions
                .illegalArg("Return type %s is a collection: a user operation yields a single value",
                            returnType.getSimpleName());
        }
        this.enumerator = false;
        this.returnSort = toReturnSort(returnType);
        this.symbol = null;
        this.kind = OpKind.CALL;
        this.methodName = this.name;
        this.description = "User-defined method '" + this.name + "'";

        var annotation = executable.getAnnotation(UserOperation.class);
        this.indeterminate = annotation == null
            ? false
            : annotation.indeterminate();
    }

    /**
     * Constructs the operator for a generated accessor of a sequence-valued field
     * of a user type or user interface. The operator takes a value of the user type
     * as its first argument; its name is derived from the name of the field
     * (see {@link SeqAccessor#getName(String)}).
     * @param field the method that yields the sequence: the accessor method of the
     * field of a user type, or the method that declares the field in a user interface
     * @param accessor the kind of accessor
     * @throws IllegalArgumentException if the type of the field is not a sequence type
     * of a system sort
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    Operator(Method field, SeqAccessor accessor) throws IllegalArgumentException {
        var elementType = getSeqElementType(field.getReturnType());
        if (elementType == null) {
            throw Exceptions
                .illegalArg("Type %s of field '%s' is not a sequence type of a system sort",
                            field.getReturnType().getSimpleName(), field.getName());
        }
        this.declaringSort = Sort.USER;
        this.inverse = false;
        this.varArgs = false;
        this.bracket = false;
        this.zeroArgs = false;
        this.constructor = false;
        this.tail = false;
        this.tailSeqSort = null;
        this.enumerator = false;
        this.indeterminate = false;
        this.name = accessor.getName(field.getName());
        this.methodName = this.name;
        this.parameterSorts = new ArrayList<>();
        this.parameterSorts.add(Sort.USER);
        switch (accessor) {
        case AT -> {
            this.parameterSorts.add(Sort.INT);
            this.returnSort = toReturnSort(elementType);
            this.description = "Element of sequence-valued field '" + field.getName() + "'";
        }
        case SIZE -> {
            this.returnSort = Sort.INT;
            this.description = "Length of sequence-valued field '" + field.getName() + "'";
        }
        default -> throw Exceptions.unreachable();
        }
        this.arity = this.parameterSorts.size();
        this.symbol = null;
        this.kind = OpKind.CALL;
    }

    /**
     * Returns the type of the elements of the variable argument tail of a user-defined
     * constructor or method, or {@code null} if it has no such tail.
     * There is a tail if the last parameter is of one of the sequence types
     * (see {@link Seq}): the operator then takes any number of arguments in that position,
     * which are passed on as a single sequence.
     * For the sequence types of the system sorts, the type returned is the
     * corresponding Java type (for instance {@code int} for {@link IntSeq});
     * for a {@link UserSeq} it is the type argument, which is a user type or
     * a user interface (the raw one, if it is generic).
     * A parameter other than the last that is of a sequence type is no tail:
     * it is an ordinary parameter of the corresponding sequence sort (gh #942),
     * {@link Sort#USERSEQ} for a {@link UserSeq}.
     * @throws IllegalArgumentException if a parameter is a sequence type without
     * a known element type, or a {@link UserSeq} of a system sort
     * @see #hasTail()
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    static @Nullable Class<?> getTailType(Executable executable) throws IllegalArgumentException {
        var elemTypes = getSeqElementTypes(executable);
        int last = elemTypes.length - 1;
        return last < 0
            ? null
            : elemTypes[last];
    }

    /**
     * Returns the types of the elements of the sequence-typed parameters of a
     * user-defined constructor or method, one for each parameter: for the sequence types of
     * the system sorts the corresponding Java type (for instance {@code int} for {@link IntSeq}),
     * for a {@link UserSeq} its type argument (see {@link #getUserSeqElementType}),
     * and {@code null} for a parameter that is not of a sequence type.
     * @throws IllegalArgumentException if a parameter is a sequence type without
     * a known element type, or a {@link UserSeq} of a system sort
     * @see #getTailType(Executable)
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    static @Nullable Class<?>[] getSeqElementTypes(Executable executable) throws IllegalArgumentException {
        Class<?>[] parTypes = executable.getParameterTypes();
        // the generic types can only fall short of the parameters for constructors
        // of inner classes, which do not occur here
        Type[] genTypes = executable.getGenericParameterTypes();
        var result = new @Nullable Class<?>[parTypes.length];
        for (int i = 0; i < parTypes.length; i++) {
            var parType = parTypes[i];
            if (parType == UserSeq.class) {
                result[i] = getUserSeqElementType(genTypes.length == parTypes.length
                    ? genTypes[i]
                    : parType);
            } else if (Seq.class.isAssignableFrom(parType)) {
                result[i] = getSeqElementType(parType);
                if (result[i] == null) {
                    throw Exceptions
                        .illegalArg("Sequence type %s has no known element type",
                                    parType.getSimpleName());
                }
            }
        }
        return result;
    }

    /**
     * Returns the type of the elements of a {@link UserSeq} type, being the type argument,
     * which is a user type or a user interface (the raw one, if it is generic).
     * @param type the generic type of a parameter or a result that is a {@link UserSeq}
     * @throws IllegalArgumentException if the type does not specify the type of its elements,
     * or specifies a type of a system sort
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    static Class<?> getUserSeqElementType(Type type) throws IllegalArgumentException {
        if (type instanceof ParameterizedType parType) {
            Type argType = parType.getActualTypeArguments()[0];
            if (argType instanceof ParameterizedType genArgType) {
                // a generic user interface, of which only the raw type matters
                argType = genArgType.getRawType();
            }
            if (argType instanceof Class<?> result) {
                var sort = Sort.toSort(result);
                if (sort != null && sort != Sort.USER) {
                    // the system sorts have sequence types of their own
                    throw Exceptions
                        .illegalArg("Sequence type %s is for user values, not for elements of type %s",
                                    UserSeq.class.getSimpleName(), result.getSimpleName());
                }
                return result;
            }
        }
        throw Exceptions
            .illegalArg("Sequence type %s does not specify the type of its elements",
                        UserSeq.class.getSimpleName());
    }

    /**
     * Returns the Java type of the elements of a sequence type of a system sort
     * (for instance {@code int} for {@link IntSeq}), or {@code null} if a given type
     * is not such a sequence type.
     * This is the one place that knows the element types of those sequence types.
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    static @Nullable Class<?> getSeqElementType(Class<?> type) {
        if (type == IntSeq.class) {
            return int.class;
        } else if (type == RealSeq.class) {
            return double.class;
        } else if (type == BoolSeq.class) {
            return boolean.class;
        } else if (type == StringSeq.class) {
            return String.class;
        } else {
            return null;
        }
    }

    /**
     * Constructs an operator from a given {@link Signature} method.
     * It is assumed that the method has only generic type variables as
     * parameter and result types, and that for each such type variable <code>Xxx</code>
     * there is a corresponding signature <code>XxxSignature</code>.
     * @param method the method to be converted into an operator
     * @throws IllegalArgumentException if the method parameter or return types
     * are not type variables.
     */
    @SuppressWarnings("null")
    private Operator(Sort declaringSort, OpValue opValue,
                     Method method) throws IllegalArgumentException {
        Type[] methodParameterTypes = method.getGenericParameterTypes();
        this.declaringSort = declaringSort;
        this.inverse = opValue == IntSignature.Op.NEG || opValue == RealSignature.Op.NEG;
        this.arity = methodParameterTypes.length;
        // a list is either the collection of a collection operator
        // or the listed elements of the bracket operator
        boolean listPar = this.arity == 1 && methodParameterTypes[0] instanceof ParameterizedType;
        this.bracket = opValue.isBracket();
        assert !this.bracket || listPar;
        this.varArgs = listPar && !this.bracket;
        this.zeroArgs = opValue.isZeroArgs();
        this.methodName = method.getName();
        this.name = this.bracket
            ? BRACKET_NAME
            : this.methodName;
        this.parameterSorts = new ArrayList<>();
        for (int i = 0; i < this.arity; i++) {
            Type type = methodParameterTypes[i];
            if (listPar) {
                if (((ParameterizedType) type).getRawType() != List.class) {
                    throw Exceptions
                        .illegalArg("Method '%s' does not represent collection operator");
                }
                type = ((ParameterizedType) type).getActualTypeArguments()[0];
            }
            this.parameterSorts.add(toParSort(type));
        }
        Type returnType = method.getGenericReturnType();
        this.enumerator = returnType instanceof ParameterizedType;
        if (returnType instanceof ParameterizedType parType) {
            if (parType.getRawType() != Set.class) {
                throw Exceptions.illegalArg("Method '%s' is not an enumerator", this.name);
            }
            if (this.varArgs) {
                throw Exceptions
                    .illegalArg("Collection operator '%s' cannot be an enumerator", this.name);
            }
            returnType = parType.getActualTypeArguments()[0];
        }
        this.returnSort = toReturnSort(returnType);
        // look up the corresponding method declaration in GSignature, to find the annotations
        Method superMethod;
        try {
            superMethod = GSignature.class.getMethod(this.methodName, method.getParameterTypes());
        } catch (NoSuchMethodException exc) {
            throw Exceptions
                .illegalState("Method %s does not override annotated operation", this.name);
        }
        OpSymbol op = superMethod.getAnnotation(OpSymbol.class);
        this.symbol = op == null
            ? null
            : op.symbol();
        this.kind = op == null
            ? OpKind.CALL
            : op.kind();
        this.description = superMethod.getAnnotation(ToolTipHeader.class).value();
        this.indeterminate = false;
        this.constructor = false;
        this.tail = this.bracket;
        this.tailSeqSort = null;
    }

    /** Converts a reflected parameter type into a GROOVE sort. */
    private Sort toParSort(Type type) throws IllegalArgumentException {
        return toSort(type, "Parameter");
    }

    /** Converts a reflected return type into a GROOVE sort. */
    private Sort toReturnSort(Type type) throws IllegalArgumentException {
        return toSort(type, "Return");
    }

    /** Converts a reflected type into a GROOVE sort. */
    private Sort toSort(Type type, String kind) throws IllegalArgumentException {
        Sort result;
        if (type instanceof TypeVariable) {
            String typeName = ((TypeVariable<?>) type).getName();
            result = Sort.toSort(typeName.toLowerCase());
            if (result == null) {
                throw Exceptions.illegalArg("%s type '%s' is not an existing sort", kind, typeName);
            }
        } else {
            result = Sort.toSort(type);
            if (result == null) {
                throw Exceptions
                    .illegalArg("%s type %s cannot be converted to GROOVE sort", kind,
                                type.getTypeName());
            }
        }
        return result;
    }

    /** Returns the sort to which this operator belongs. */
    public Sort getDeclaringSort() {
        return this.declaringSort;
    }

    private final Sort declaringSort;

    /** Indicates if this operator is a numeric inverse,
     * which can alternatively be regarded as part of a constant.
     */
    public boolean isInverse() {
        return this.inverse;
    }

    /** Flag indicating if this is a numeric inverse operator. */
    private final boolean inverse;

    /** Returns the name of the operator. */
    public String getName() {
        return this.name;
    }

    private final String name;

    /**
     * Returns the name of the method that implements this operator in the algebras.
     * This is the name of the operator (see {@link #getName()}), except for the
     * bracket operator (see {@link #isBracket()}).
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public String getMethodName() {
        return this.methodName;
    }

    private final String methodName;

    /**
     * Indicates if this is the bracket operator of a sequence sort (gh #942):
     * the built-in operator that yields the sequence of its arguments, however many
     * there are, and that stands for a sequence given by its elements between square
     * brackets, as in {@code [x, y + 1]}. That is the only way to write it:
     * its name ({@link #BRACKET_NAME}) is no identifier, so the operator cannot be
     * called by name in an expression and no user operation can have that name.
     * The arguments are a variable argument tail (see {@link #hasTail()}),
     * which cannot be given as a whole.
     * A sequence of constants is a constant, not a call of this operator.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isBracket() {
        return this.bracket;
    }

    private final boolean bracket;

    /** Name of the bracket operator of every sequence sort.
     * @see #isBracket()
     */
    public static final String BRACKET_NAME = "[...]";

    /** Indicates if this is a collection-based operator, i.e.,
     * with a variable number of arguments
     */
    public boolean isVarArgs() {
        return this.varArgs;
    }

    private final boolean varArgs;

    /** Indicates if this collection operator supports zero arguments. */
    public boolean isZeroArgs() {
        return this.zeroArgs;
    }

    private final boolean zeroArgs;

    /** Indicates if this operator has a variable argument tail: it then takes
     * any number of arguments (including none) in the position of its last parameter,
     * all of the sort of that parameter, in addition to one argument for each
     * of its other parameters.
     * This is the case for the constructor of a user type whose last component is a
     * sequence, for a user operation whose last parameter is one, and for the bracket
     * operator of a sequence sort, which has no other parameters (see {@link #isBracket()}).
     * Unlike a collection-based operator (see {@link #isVarArgs()}),
     * the tail arguments are explicitly listed in the call.
     * In place of the listed arguments, the operator may take a single argument
     * for the tail as a whole (see {@link #getTailSeqSort()}).
     * @see #getParamSort(int)
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public boolean hasTail() {
        return this.tail;
    }

    private final boolean tail;

    /**
     * Returns the sequence sort of the variable argument tail of this operator, if it
     * has a tail of values of a system sort (gh #942). Such an operator can be called
     * with a single argument of that sort in the position of its last parameter,
     * which then is the tail as a whole, instead of with the elements of the tail listed.
     * The sort of an argument tells the two apart (see {@link #takesSort}).
     * @return the sequence sort, or {@code null} if this operator has no tail or
     * the tail consists of user values
     * @see #hasTail()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public @Nullable Sort getTailSeqSort() {
        return this.tailSeqSort;
    }

    private final @Nullable Sort tailSeqSort;

    /**
     * Tests if this operator takes the variable argument tail as a whole at a given
     * position of a call with a given number of arguments, as far as position and number go:
     * the operator has a tail of values of a system sort, the position is that of
     * its last parameter and no arguments follow.
     * The argument at such a position is either the only element of the tail
     * or the tail as a whole.
     * @param index the position of the argument, counting from 0
     * @param argCount the number of arguments of the call
     * @see #getTailSeqSort()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isWholeTail(int index, int argCount) {
        return this.tailSeqSort != null && index == getArity() - 1 && argCount == getArity();
    }

    /**
     * Tests if this operator takes an argument of a given sort at a given position
     * of a call with a given number of arguments. This is the case for the sort
     * that the operator expects there (see {@link #getParamSort(int)}), and for
     * the sequence sort of a variable argument tail in the position of the tail,
     * if the argument is the only one there (see {@link #isWholeTail}).
     * @param index the position of the argument, counting from 0
     * @param argCount the number of arguments of the call
     * @param sort the sort of the argument
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean takesSort(int index, int argCount, Sort sort) {
        var expected = isVarArgs()
            ? this.parameterSorts.get(0)
            : getParamSort(index);
        return sort == expected || isWholeTail(index, argCount) && sort == this.tailSeqSort;
    }

    /** Indicates if this is an enumerator, i.e., an operator that yields
     * a set of values of the result sort rather than a single one.
     * An enumerator is matched once for every value in the set.
     * The order of the values has no meaning, but the set has to iterate over them
     * in an order that is the same in every run, as exploration would otherwise
     * not be deterministic.
     * The enumerator of the elements of a sequence is the exception: it is matched
     * once for every position, which a set of values cannot express, so a rule
     * replaces a call of it by the element at a position that ranges over the size
     * of the sequence, and no set is computed for it (gh #942).
     * @see #getResultSort()
     */
    public boolean isEnumerator() {
        return this.enumerator;
    }

    private final boolean enumerator;

    /** If {@code true}, the outcome of this operation is not fully determined by its parameters.
     * This is true for, e.g., random number generation.
     */
    public boolean isIndeterminate() {
        return this.indeterminate;
    }

    private final boolean indeterminate;

    /** Returns the number of parameters of this operator.
     * For a collection-based operator, the arity is 1.
     * For an operator with a variable argument tail, the tail counts as one parameter.
     */
    public int getArity() {
        return this.arity;
    }

    private final int arity;

    /** Tests if this operator supports a given argument count. */
    public boolean allowsArgCount(int argCount) {
        if (isVarArgs()) {
            return argCount > 0 || isZeroArgs();
        } else if (hasTail()) {
            return argCount >= getArity() - 1;
        } else {
            return argCount == getArity();
        }
    }

    /**
     * Returns the parameter sorts of this operator.
     * For an operator with a variable argument tail, the last of these
     * is the sort of each of the tail arguments.
     * @see #getParamSort(int)
     */
    public List<Sort> getParamSorts() {
        return this.parameterSorts;
    }

    /**
     * Returns the sort that this operator expects for the argument at a given position.
     * This differs from the corresponding element of {@link #getParamSorts()}
     * for an operator with a variable argument tail, where every
     * position from the last parameter onwards has the sort of that parameter.
     * @param index the position of the argument, counting from 0
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public Sort getParamSort(int index) {
        return this.parameterSorts
            .get(hasTail()
                ? Math.min(index, getArity() - 1)
                : index);
    }

    /**
     * Returns the sorts that this operator expects for a given number of arguments.
     * This equals {@link #getParamSorts()} except for an operator with a variable
     * argument tail that allows the given number of arguments: the sort of the last parameter
     * is then left out or repeated as often as needed.
     * @param argCount the number of arguments
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public List<Sort> getParamSorts(int argCount) {
        if (!hasTail() || !allowsArgCount(argCount)) {
            return this.parameterSorts;
        }
        var result = new ArrayList<Sort>(argCount);
        for (int i = 0; i < argCount; i++) {
            result.add(getParamSort(i));
        }
        return result;
    }

    private final List<Sort> parameterSorts;

    /**
     * Returns the result type of this operator.
     * For an enumerator, this is the sort of the individual values.
     * @see #isEnumerator()
     */
    public Sort getResultSort() {
        return this.returnSort;
    }

    private final Sort returnSort;

    /** Indicates if this operator has a (non-<code>null</code>) symbol. */
    public boolean hasSymbol() {
        return getSymbol() != null;
    }

    /** Returns the in- or prefix symbol of this operator, or {@code null} if it has none. */
    public String getSymbol() {
        return this.symbol;
    }

    private final String symbol;

    /** Returns the kind of this operator. */
    public OpKind getKind() {
        return this.kind;
    }

    private final OpKind kind;

    /** Tests if this is an equality operator (i.e., a direct comparison). */
    public boolean isEquality() {
        return hasSymbol() && getSymbol().equals(ExprTreeParser.EQUALS_SYMBOL);
    }

    /**
     * Returns the description in the {@link ToolTipHeader} annotation of the method.
     */
    public String getDescription() {
        return this.description;
    }

    private final String description;

    /**
     * Indicates if this operator is the constructor of a user type.
     */
    public boolean isConstructor() {
        return this.constructor;
    }

    /** Flag indicating if this operator is the constructor of a user type. */
    private final boolean constructor;

    /**
     * The accessors that are generated for a sequence-valued field of a user type,
     * next to the operator of the name of the field itself, which yields the sequence
     * as a whole, as the operator for a field of another type yields its value.
     * The generated accessors are shorthand for the built-in operators of the sequence
     * sort applied to that sequence.
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public enum SeqAccessor {
        /** Yields the element at a given position, counting from 0. */
        AT("At"),
        /** Yields the number of elements. */
        SIZE("Size");

        private SeqAccessor(String suffix) {
            this.suffix = suffix;
        }

        /** Returns the name of the operator for this accessor of a field with a given name. */
        public String getName(String fieldName) {
            return fieldName + this.suffix;
        }

        /** The suffix that turns the name of a field into the name of the operator. */
        private final String suffix;
    }

    /**
     * Indicates if there are more operators with the same name
     * and parameter count.
     */
    public boolean isAmbiguous() {
        List<Operator> ops = getOps(getName());
        boolean result = ops.size() > 1;
        if (result) {
            // there are more operators with the same name
            result = false;
            for (Operator op : ops) {
                if (op != this && op.getArity() == getArity() && op.isVarArgs() == isVarArgs()) {
                    result = true;
                    break;
                }
            }
        }
        return result;
    }

    /** Returns the name of the operator, preceded with its containing signature. */
    public String getFullName() {
        return getDeclaringSort() + ":" + getName();
    }

    @Override
    public String toString() {
        return getFullName() + Strings
            .toString(this.parameterSorts.toArray(), "(", hasTail()
                ? "...)"
                : ")", ",");
    }

    @Override
    public int compareTo(Operator o) {
        return getFullName().compareTo(o.getFullName());
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.declaringSort.ordinal(), this.name);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (!(obj instanceof Operator other)) {
            return false;
        }
        return this.declaringSort == other.declaringSort && Objects.equals(this.name, other.name);
    }

    /**
     * Constructs and returns a new composite term consisting of this
     * operator applied to a sequence of arguments.
     */
    public CallExpr newTerm(Expression... args) {
        return new CallExpr(this, args);
    }

    /**
     * Returns the method from a given signature class with a given name.
     * This method is supposed to implement an operator, and should therefore be
     * declared exactly once, as a public abstract method.
     */
    private static Method getOperatorMethod(Class<?> sigClass, java.lang.String name) {
        Method result = null;
        java.lang.String className = sigClass.getSimpleName();
        java.lang.String sigName
            = className.substring(0, className.indexOf("Signature")).toLowerCase();
        Method[] methods = sigClass.getDeclaredMethods();
        for (Method method : methods) {
            if (method.getName().equals(name)) {
                if (result != null) {
                    throw Exceptions
                        .illegalArg("Operator overloading for '%s:%s' not allowed", sigName, name);
                }
                result = method;
            }
        }
        if (result == null) {
            throw Exceptions.illegalArg("No method found for operator '%s:%s'", sigName, name);
        }
        if (!Modifier.isAbstract(result.getModifiers())) {
            throw Exceptions
                .illegalArg("Method for operator '%s:%s' should be abstract", sigName, name);
        }
        if (!Modifier.isPublic(result.getModifiers())) {
            throw Exceptions
                .illegalArg("Method for operator '%s:%s' should be public", sigName, name);
        }
        return result;
    }

    /** Computes the name of an (all-caps) enum-value and converts it to camel case. */
    private static String getOperatorName(OpValue enumValue) {
        StringBuilder result = new StringBuilder();
        result.append(enumValue.name().toLowerCase());
        // delete underscores and set next char as uppercase
        int i = 0;
        while (i < result.length()) {
            char c = result.charAt(i);
            if (c == '_') {
                result.delete(i, i + 1);
                result.setCharAt(i, Character.toUpperCase(result.charAt(i)));
            } else {
                i = i + 1;
            }
        }
        return result.toString();
    }

    /** Creates the operator for a given signature and operator value. */
    static Operator newInstance(Sort sigKind, OpValue opValue) {
        String opName = getOperatorName(opValue);
        Method opMethod = getOperatorMethod(opValue.getClass().getEnclosingClass(), opName);
        return new Operator(sigKind, opValue, opMethod);
    }

    /** Returns the list of all operators of all sorts. */
    public static List<Operator> getOps() {
        return ops.get();
    }

    /** Lazyly computed list of all operators of all sorts. */
    private static final Factory<List<Operator>> ops = lazy(Operator::computeOps);

    /** Computes the value of {@link #ops}. */
    private static List<Operator> computeOps() {
        List<Operator> result = new ArrayList<>();
        if (result.isEmpty()) {
            for (Sort sort : Sort.values()) {
                for (OpValue opValue : sort.getOpValues()) {
                    result.add(opValue.getOperator());
                }
            }
            result.addAll(UserSignature.getOperators().values());
        }
        return result;
    }

    /** Returns the operators for a given (prefix or infix) operator symbol or name. */
    public static List<Operator> getOps(String symbol) {
        return getOpsMap().get(symbol);
    }

    /** Returns a map from operator symbols and names to operators with that symbol/name. */
    public static Map<String,List<Operator>> getOpsMap() {
        return opLookupMap.get();
    }

    /** Mapping from operator names and symbols to lists of operators with that symbol. */
    private static final Supplier<Map<String,List<Operator>>> opLookupMap
        = lazy(Operator::computeOpLookupMap);

    /** Adds an operator to the store, both by symbol and by name. */
    private static Map<String,List<Operator>> computeOpLookupMap() {
        Map<String,List<Operator>> result = new HashMap<>();
        for (Operator op : getOps()) {
            String symbol = op.getSymbol();
            if (symbol != null) {
                List<Operator> ops = result.get(symbol);
                if (ops == null) {
                    ops = new ArrayList<>();
                    result.put(symbol, ops);
                }
                ops.add(op);
            }
            String opName = op.getName();
            List<Operator> ops = result.get(opName);
            if (ops == null) {
                ops = new ArrayList<>();
                result.put(opName, ops);
            }
            ops.add(op);
        }
        return result;
    }

    /** Returns, for a given sort and name, the (unique) operators defined
     * for that sort with that symbol/name; or {@code null} if there is no
     * such operator. */
    public static @Nullable Operator getOp(Sort sort, String name) {
        var sortOps = sortOpLookupMap.get().get(sort);
        assert sortOps != null; // all sorts are pre-populated
        return sortOps.get(name);
    }

    /** Mapping from sorts plus operator names and symbols to the (optional) operator
     * with that symbol defined in that sort. */
    private static final Supplier<Map<Sort,Map<String,Operator>>> sortOpLookupMap
        = lazy(Operator::computeSortOpLookupMap);

    /** Adds an operator to the store, both by symbol and by name. */
    private static Map<Sort,Map<String,Operator>> computeSortOpLookupMap() {
        Map<Sort,Map<String,Operator>> result = new HashMap<>();
        // pre-populate all sorts, so lookup does not fail for sorts without
        // operators (in particular USER when no user class is loaded)
        for (Sort sort : Sort.values()) {
            result.put(sort, new HashMap<>());
        }
        for (Operator op : getOps()) {
            var sortOps = result.get(op.getDeclaringSort());
            if (sortOps == null) {
                sortOps = new HashMap<>();
                result.put(op.getDeclaringSort(), sortOps);
            }
            String opName = op.getName();
            sortOps.put(opName, op);
            String symbol = op.getSymbol();
            if (symbol != null) {
                sortOps.put(symbol, op);
            }
        }
        return result;
    }
}