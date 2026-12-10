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
package nl.utwente.groove.algebra;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Operator.SeqAccessor;
import nl.utwente.groove.algebra.UserSignature.Impl;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.Expression.Kind;
import nl.utwente.groove.algebra.syntax.Variable;
import nl.utwente.groove.annotation.BoolSeq;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.RealSeq;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.annotation.StringSeq;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.DocumentedEnum;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.Properties.ValueType;

/**
 * Register for the currently used algebras.
 * @author Arend Rensink
 * @version $Revision$
 */
public enum AlgebraFamily implements DocumentedEnum {
    /** Default algebra family:
     * {@link Integer} for {@code int},
     * {@link Boolean} for {@code bool},
     * {@link String} for {@code string},
     * {@link Double} for {@code real},
     */
    DEFAULT("default",
        "Java-based values (<tt>int</tt>, <tt>boolean</tt>, <tt>String</tt>, <tt>double</tt>)",
        JavaIntAlgebra.instance, JavaBoolAlgebra.instance, JavaStringAlgebra.instance,
        JavaRealAlgebra.instance, JavaUserAlgebra.DEFAULT, JavaSeqAlgebra.INTSEQ,
        JavaSeqAlgebra.REALSEQ, JavaSeqAlgebra.STRINGSEQ, JavaSeqAlgebra.BOOLSEQ,
        UserSeqAlgebra.DEFAULT),
    /** Point algebra family: every sort has a single value. */
    POINT("point", "A single value for every type (so all values are equal)",
        PointIntAlgebra.instance, PointBoolAlgebra.instance, PointStringAlgebra.instance,
        PointRealAlgebra.instance, PointUserAlgebra.instance, PointSeqAlgebra.INTSEQ,
        PointSeqAlgebra.REALSEQ, PointSeqAlgebra.STRINGSEQ, PointSeqAlgebra.BOOLSEQ,
        PointSeqAlgebra.USERSEQ),
    /** High-precision algebra family:
     * {@link BigInteger} for {@code int},
     * {@link Boolean} for {@code bool},
     * {@link String} for {@code string},
     * {@link BigDecimal} for {@code real},
     */
    BIG("big",
        "High-precision values (<tt>BigInteger</tt>, <tt>boolean</tt>, <tt>String</tt>, <tt>BigDecimal</tt>)",
        BigIntAlgebra.instance, BigBoolAlgebra.instance, BigStringAlgebra.instance,
        BigRealAlgebra.instance, JavaUserAlgebra.BIG, BigSeqAlgebra.INTSEQ,
        BigSeqAlgebra.REALSEQ, BigSeqAlgebra.STRINGSEQ, BigSeqAlgebra.BOOLSEQ,
        UserSeqAlgebra.BIG),
    /** Term algebra: symbolic representations for all values. */
    TERM("term", "Symbolic term representations", TermIntAlgebra.instance, TermBoolAlgebra.instance,
        TermStringAlgebra.instance, TermRealAlgebra.instance, TermUserAlgebra.instance,
        TermSeqAlgebra.INTSEQ, TermSeqAlgebra.REALSEQ, TermSeqAlgebra.STRINGSEQ,
        TermSeqAlgebra.BOOLSEQ, TermSeqAlgebra.USERSEQ);

    /**
     * Constructs a new register, loaded with a given set of algebras.
     * @throws IllegalArgumentException if there is an algebra for which there
     *         is no known signature, or more than one algebra for the same
     *         signature
     * @throws IllegalStateException if there are signatures without algebras
     */
    private AlgebraFamily(String name, String explanation,
                          Algebra<?>... algebras) throws IllegalArgumentException,
                                                  IllegalStateException {
        this.name = name;
        this.explanation = explanation;
        for (Algebra<?> algebra : algebras) {
            setImplementation(algebra);
        }
        checkCompleteness();
    }

    /**
     * Adds an algebra to the register. The algebra must implement an already
     * known signature.
     * @param algebra the algebra to be added
     */
    private void setImplementation(Algebra<?> algebra) {
        Sort sort = algebra.getSort();
        Algebra<?> oldAlgebra = this.algebraMap.put(sort, algebra);
        if (oldAlgebra != null) {
            throw Exceptions
                .illegalArg("Signature '%s' already implemented by '%s'", sort,
                            oldAlgebra.getName());
        }
    }

    /**
     * Checks for the completeness of the register.
     * @throws IllegalStateException if there is an implementation missing for
     *         some signature.
     */
    private void checkCompleteness() throws IllegalStateException {
        for (Sort sort : Sort.values()) {
            if (!this.algebraMap.containsKey(sort)) {
                throw Exceptions.illegalState("Implementation of signature '%s' is missing", sort);
            }
        }
    }

    /** Returns the name of this algebra family. */
    @Override
    public final String getName() {
        return this.name;
    }

    /** The algebra family name. */
    private final String name;

    /** Returns a one-line explanation of this algebra family. */
    @Override
    public String getExplanation() {
        return this.explanation;
    }

    private final String explanation;

    /**
     * Returns the algebra class registered for a given named signature, if any.
     */
    public Algebra<?> getAlgebra(Sort sigKind) {
        return this.algebraMap.get(sigKind);
    }

    /** A map from signature kinds to algebras registered for that name. */
    private final Map<Sort,Algebra<?>> algebraMap = new EnumMap<>(Sort.class);

    /** Indicates if this algebra family can assign definite values to variables. */
    public boolean supportsSymbolic() {
        return this == POINT;
    }

    /**
     * Returns the value for a given expression, not containing {@link Kind#FIELD} sub-expressions,
     * using a valuation for the free variables. Throws an {@link ErrorValue} if the value cannot
     * be computed.
     * @param expr the expression to be evaluated
     * @param valuation mapping from free variables in {@code expr} to
     * their corresponding values (assumed to be elements of this algebra
     * family). May be {@code null}, in which case either this should be
     * the {@link #POINT} algebra family or {@code term} should be cloased.
     * @return the value {@code term} (in the appropriate algebra)
     * @throws ErrorValue if the computation involves any operation that cannot be applied
     */
    public Object compute(Expression expr,
                          @Nullable Function<Variable,Object> valuation) throws ErrorValue {
        if (this == POINT) {
            return ((PointAlgebra<?>) getAlgebra(expr.getSort())).getPointValue();
        }
        switch (expr.getKind()) {
        case CONST:
            return toValue((Constant) expr);
        case VAR:
            assert valuation != null;
            return valuation.apply((Variable) expr);
        case CALL:
            CallExpr call = (CallExpr) expr;
            List<Object> args = new ArrayList<>();
            for (Expression arg : call.getArgs()) {
                args.add(computeStrict(arg, valuation));
            }
            if (call.getOperator().isEnumerator()) {
                // an enumerator only has a value in the context of a match
                throw getAlgebra(expr.getSort())
                    .errorValue(Exceptions
                        .unsupportedOp("Enumerator '%s' cannot be evaluated",
                                       call.getOperator().getName()));
            }
            return getOperation(call.getOperator()).apply(args);
        default:
            throw Exceptions.illegalArg("Field expression %s cannot be evaluated", expr);
        }
    }

    /**
     * Returns the value for a given expression, not containing {@link Kind#FIELD} sub-expressions,
     * using a valuation for the free variables.
     * @param expr the expression to be evaluated
     * @param valuation mapping from free variables in {@code expr} to
     * their corresponding values (assumed to be elements of this algebra
     * family). May be {@code null}, in which case either this should be
     * the {@link #POINT} algebra family or {@code term} should be cloased.
     * @return the value {@code term} (in the appropriate algebra); may be an {@link ErrorValue}.
     */
    public Object computeStrict(Expression expr, @Nullable Function<Variable,Object> valuation) {
        try {
            return compute(expr, valuation);
        } catch (ErrorValue error) {
            return error;
        }
    }

    /**
     * Returns the value for a given constant.
     * @return the value of {@code term} (in the appropriate algebra)
     */
    public Object toValue(Constant constant) {
        if (constant.isError()) {
            return ErrorValue.instance(constant.getSort());
        } else {
            return getAlgebra(constant.getSort()).toValueFromConstant(constant);
        }
    }

    /**
     * Returns the value for a given term, not containing {@link Kind#FIELD} sub-expressions,
     * returning an error value if the term cannot be evaluated.
     * Either the term has to be closed or this should be the {@link #POINT} algebra family.
     * @return the value of {@code term} (in the appropriate algebra)
     * @see #toValidValue(Expression)
     */
    public Object toValue(Expression term) {
        try {
            return toValidValue(term);
        } catch (ErrorValue error) {
            return error;
        }
    }

    /**
     * Returns the value for a given term, not containing {@link Kind#FIELD} sub-expressions,
     * throwing an exception if the term cannot be evaluated.
     * Either the term has to be closed or this should be the {@link #POINT} algebra family.
     * @return the value of {@code term} (in the appropriate algebra)
     * @throws ErrorValue if the computation involves any operation that cannot be applied
     * @see #toValue(Expression)
     */
    public Object toValidValue(Expression term) throws ErrorValue {
        return compute(term, null);
    }

    /**
     * Returns the method associated with a certain operator.
     */
    public Operation getOperation(Operator operator) {
        var ops = getOpsMap().get(operator.getDeclaringSort());
        assert ops != null; // all sorts are pre-populated
        return ops.get().get(operator);
    }

    /**
     * Returns a mapping from sorts to operation maps.
     */
    private Map<Sort,Supplier<Map<Operator,Operation>>> getOpsMap() {
        var result = this.opsMap;
        if (result.isEmpty()) {
            for (Sort sort : Sort.values()) {
                Supplier<Map<Operator,Operation>> ops = switch (sort) {
                case USER -> {
                    var userOps = nl.utwente.groove.util.Factory.lazy(this::computeUserOperations);
                    // the user operations are based on UserSignature#getMethods, which is
                    // not itself factory-tracked, so the cached map must be explicitly
                    // invalidated whenever a new user class is loaded
                    UserSignature.addUser(userOps::reset);
                    yield userOps;
                }
                default -> nl.utwente.groove.util.Factory.value(computeSystemOperations(sort));
                };
                result.put(sort, ops);
            }
        }
        return result;
    }

    /**
     * Returns a mapping from operator names to operations for a given system sort.
     */
    private Map<Operator,Operation> computeSystemOperations(Sort sort) {
        Map<Operator,Operation> result = new HashMap<>();
        // by the name of the method, which is not that of the bracket operator
        var ops = new HashMap<String,Operator>();
        for (var op : sort.getOperatorMap().values()) {
            ops.put(op.getMethodName(), op);
        }
        // now create an operation for all those declared methods
        // including those from superclasses
        Class<?> myClass = getAlgebra(sort).getClass();
        while (!ops.isEmpty()) {
            assert myClass != null; // all operations are declared somewhere in the class hierarchy
            for (Method method : myClass.getDeclaredMethods()) {
                var name = method.getName();
                var op = ops.remove(name);
                if (op != null) {
                    result.put(op, new SystemOperation(sort, op, method));
                }
            }
            myClass = myClass.getSuperclass();
        }
        return result;
    }

    /**
     * Returns a mapping from operation names to user operations.
     */
    private Map<Operator,Operation> computeUserOperations() {
        Map<Operator,Operation> result = new HashMap<>();
        for (var impl : UserSignature.getImplementations().entrySet()) {
            var op = impl.getKey();
            var operation = new UserOperation(op, impl.getValue());
            result.put(op, operation);
        }
        return result;
    }

    /** Store of operations created from the algebras. */
    private final Map<Sort,Supplier<Map<Operator,Operation>>> opsMap = new EnumMap<>(Sort.class);

    @Override
    public String toString() {
        return this.algebraMap.toString();
    }

    /** Returns the algebra register with the family of default algebras. */
    public static AlgebraFamily getInstance() {
        return DEFAULT;
    }

    /**
     * Returns the algebra register with a given name.
     */
    public static AlgebraFamily getInstance(String instanceName) {
        return familyMap.get(instanceName);
    }

    /** Mapping from names to algebra families. */
    private static Map<String,AlgebraFamily> familyMap = new HashMap<>();
    static {
        for (AlgebraFamily family : values()) {
            familyMap.put(family.getName(), family);
        }
    }

    /** Value type of {@link AlgebraFamily}-valued property keys
     * (see {@link nl.utwente.groove.util.Properties.Key}). */
    public static final ValueType<AlgebraFamily> VALUE_TYPE = ValueType.of(AlgebraFamily.class);

    /** Implementation of a system-provided operator. */
    private class SystemOperation extends Operation {
        SystemOperation(Sort declaringSort, Operator op, Method method) {
            super(AlgebraFamily.this, op);
            this.method = method;
        }

        /** Invokes the executable in this operation with the given list of argument. */
        @Override
        protected Object invoke(List<Object> args) throws ReflectiveOperationException {
            var m = this.method;
            if (getOperator().isBracket()) {
                // the listed arguments are the one list that the method takes
                return m.invoke(getDeclaringAlgebra(), args);
            } else if (getOperator().isVarArgs()
                && !(args.size() == 1 && args.get(0) instanceof List)) {
                return m.invoke(getDeclaringAlgebra(), args);
            } else {
                var argsArray = args.toArray();
                return m.invoke(getDeclaringAlgebra(), argsArray);
            }
        }

        /** The method on which this operation is based. */
        private final Method method;
    }

    /** Implementation of a user-defined operator. */
    private class UserOperation extends Operation {
        UserOperation(Operator op, Impl impl) {
            super(AlgebraFamily.this, op);
            this.impl = impl;
            this.seqElemTypes = Operator.getSeqElementTypes(impl.executable());
        }

        /**
         * Applies this operation to the given list of arguments, in the way of the
         * algebra family:
         * <ul>
         * <li>the default family invokes the implementation (see {@link #invokeJava}),
         * and checks its outcome (see {@link #checkResult});
         * <li>the big family does so on the Java values of the arguments, and converts
         * the outcome back. An argument that is out of the range of its Java type makes
         * the outcome an error value (see {@link Algebra#toJavaValueExact});
         * <li>the point family yields the point value of the result sort, without
         * invoking anything;
         * <li>the term family yields the term for the application
         * (see {@link TermUserAlgebra#newTerm}), without invoking anything either.
         * </ul>
         */
        @Override
        @AIGenerated("Claude Fable 5.2, 2026-12")
        protected Object invoke(List<Object> args) throws ReflectiveOperationException {
            return switch (AlgebraFamily.this) {
            case DEFAULT -> unpackSeq(checkResult(invokeJava(args)));
            case BIG -> invokeBig(args);
            case POINT -> ((PointAlgebra<?>) getResultAlgebra()).getPointValue();
            case TERM -> TermUserAlgebra.instance.newTerm(getOperator(), args);
            };
        }

        /**
         * Invokes the implementation of this operation on the Java values of the given
         * list of arguments, which are values of the big family, and converts the
         * outcome to a value of that family.
         * @throws IllegalArgumentException if an argument is out of the range of its
         * Java type, or the outcome does not pass {@link #checkResult};
         * either makes the outcome of the operation an error value
         */
        @AIGenerated("Claude Fable 5.2, 2026-12")
        private Object invokeBig(List<Object> args) throws ReflectiveOperationException {
            var op = getOperator();
            var javaArgs = new ArrayList<>(args.size());
            for (int i = 0; i < args.size(); i++) {
                var algebra = getAlgebra(op.getParamSort(i));
                var seqSort = op.getTailSeqSort();
                if (seqSort != null && op.isWholeTail(i, args.size())
                    && getAlgebra(seqSort).isValidValue(args.get(i))) {
                    // the tail as a whole rather than its only element
                    algebra = getAlgebra(seqSort);
                }
                javaArgs.add(algebra.toJavaValueExact(args.get(i)));
            }
            return getResultAlgebra().toValueFromJava(checkResult(invokeJava(javaArgs)));
        }

        /**
         * Checks the outcome of the implementation of this operation, which is user code:
         * it may not be {@code null}, and a user value must be a proper one
         * (see {@link JavaUserAlgebra#checkValue(Object)}), as must every element of
         * a sequence of user values (gh #942).
         * @return the outcome, if it passes the check
         * @throws IllegalArgumentException if the outcome does not pass the check,
         * which makes the outcome of the operation an error value
         */
        @AIGenerated("Claude Opus 5.5, 2026-12")
        private Object checkResult(@Nullable Object result) throws IllegalArgumentException {
            if (result == null) {
                throw Exceptions
                    .illegalArg("User operation '%s' returned null", getOperator().getName());
            }
            if (getOperator().getResultSort() == Sort.USER) {
                JavaUserAlgebra.DEFAULT.checkValue(result);
            } else if (getOperator().getResultSort() == Sort.USERSEQ) {
                // a UserSeq has no null elements, and elements of its element type;
                // that is a user type or a user interface, which classes can implement
                // that are no user types
                if (!(result instanceof UserSeq<?> seq)) {
                    throw Exceptions
                        .illegalArg("User operation '%s' returned %s, which is not a sequence of user values",
                                    getOperator().getName(), result);
                }
                for (int i = 0; i < seq.size(); i++) {
                    JavaUserAlgebra.DEFAULT.checkValue(seq.get(i));
                }
            }
            return result;
        }

        /**
         * Converts the outcome of the implementation of this operation into a value
         * of the default family. This is the outcome itself, except for a sequence of
         * user values, which user code returns as a {@link UserSeq} and the default family
         * represents as a list (see {@link UserSeqAlgebra}).
         */
        @AIGenerated("Claude Opus 5.5, 2026-12")
        private Object unpackSeq(Object result) {
            return result instanceof UserSeq<?> seq
                ? UserSeqAlgebra.DEFAULT.toValueFromJava(seq)
                : result;
        }

        /** Invokes the implementation of this operation on the given list of arguments,
         * which are values of the default family.
         * For an operation of a user interface, this is the method of the interface,
         * so that the user type of the first argument determines what is executed (gh #933).
         */
        private Object invokeJava(List<Object> args) throws ReflectiveOperationException {
            var impl = this.impl;
            checkReceiver(args);
            var accessor = impl.accessor();
            if (accessor != null) {
                return accessSeq((Method) impl.executable(), accessor, args);
            }
            var argsArray = getOperator().hasTail()
                ? packTail(impl.executable(), args)
                : args.toArray();
            packSeqs(argsArray);
            switch (impl.executable()) {
            case Method m:
                if (Modifier.isStatic(m.getModifiers())) {
                    return m.invoke(getDeclaringAlgebra(), argsArray);
                } else {
                    var self = argsArray[0];
                    var others = Arrays.copyOfRange(argsArray, 1, argsArray.length);
                    return m.invoke(self, others);
                }
            case Constructor<?> c:
                return c.newInstance(argsArray);
            }
        }

        /**
         * Checks that the first of a given list of arguments is a value that the
         * implementation of this operation applies to, if that is an instance method:
         * a value of the user type that has the method, or of a user type that
         * implements the user interface that has it.
         * @throws IllegalArgumentException if the first argument is not such a value,
         * which makes the outcome of the operation an error value
         */
        @AIGenerated("Claude Fable 5.2, 2026-11")
        private void checkReceiver(List<Object> args) throws IllegalArgumentException {
            var receiver = this.impl.receiver();
            if (receiver == null) {
                // a constructor or static method
                return;
            }
            if (args.isEmpty()) {
                throw Exceptions.illegalArg("Too few arguments for %s: %s", getOperator(), args);
            }
            var type = args.get(0).getClass();
            if (!receiver.isAssignableFrom(type)) {
                throw Exceptions
                    .illegalArg("User operation '%s' is not implemented for a value of type %s, only for %s",
                                getOperator().getName(), type.getSimpleName(),
                                UserSignature.describeType(receiver));
            }
        }

        /**
         * Applies a generated accessor of a sequence-valued field to the
         * accessor method of the field, whose result is the sequence to inspect.
         * @throws IllegalArgumentException if the position is out of range,
         * which makes the outcome of the operation an error value
         * @see Impl#accessor()
         */
        @AIGenerated("Claude Fable 5.2, 2026-11")
        private Object accessSeq(Method field, SeqAccessor accessor,
                                 List<Object> args) throws ReflectiveOperationException {
            if (!(field.invoke(args.get(0)) instanceof Seq<?> seq)) {
                // user code can construct a record without a value for the field
                throw Exceptions.illegalArg("Field '%s' has no value", field.getName());
            }
            switch (accessor) {
            case AT:
                if (!(args.get(1) instanceof Integer index)) {
                    throw Exceptions.illegalArg("Position %s is not an integer", args.get(1));
                }
                if (index < 0 || index >= seq.size()) {
                    throw Exceptions
                        .illegalArg("Position %s is out of range for field '%s' of length %s",
                                    index, field.getName(), seq.size());
                }
                return seq.value(index);
            case SIZE:
                return seq.size();
            default:
                throw Exceptions.unreachable();
            }
        }

        /**
         * Converts the arguments of an operator with a variable argument tail
         * into the arguments of its executable, by collecting the tail arguments
         * into a single sequence of the type of the last parameter.
         * A single tail argument that is itself a sequence of that type is the tail
         * as a whole (see {@link Operator#getTailSeqSort()}), and is passed on as it is.
         * @throws IllegalArgumentException if there are too few arguments, or
         * the tail arguments are not of the element type of the sequence
         * @see Operator#hasTail()
         */
        @AIGenerated("Claude Fable 5.2, 2026-11")
        private Object[] packTail(Executable executable,
                                  List<Object> args) throws IllegalArgumentException {
            // the number of arguments before the tail, including the receiving object if any
            int fixed = getOperator().getArity() - 1;
            if (args.size() < fixed) {
                throw Exceptions.illegalArg("Too few arguments for %s: %s", getOperator(), args);
            }
            var result = Arrays.copyOf(args.toArray(), fixed + 1);
            var tail = args.subList(fixed, args.size());
            var parTypes = executable.getParameterTypes();
            var seqType = parTypes[parTypes.length - 1];
            if (getOperator().getTailSeqSort() != null && tail.size() == 1) {
                var arg = tail.get(0);
                if (seqType.isInstance(arg)) {
                    // no element of a tail of system values is a sequence
                    return result;
                }
                if (seqType == UserSeq.class && arg instanceof List<?> list
                    && !JavaUserAlgebra.DEFAULT.isValidValue(arg)) {
                    // the tail as a whole: a sequence of user values is a list (gh #942)
                    result[fixed] = toUserSeq(parTypes.length - 1, list);
                    return result;
                }
            }
            try {
                Seq<?> seq;
                if (seqType == IntSeq.class) {
                    var elems = new int[tail.size()];
                    for (int i = 0; i < elems.length; i++) {
                        elems[i] = (Integer) tail.get(i);
                    }
                    seq = IntSeq.of(elems);
                } else if (seqType == RealSeq.class) {
                    var elems = new double[tail.size()];
                    for (int i = 0; i < elems.length; i++) {
                        elems[i] = (Double) tail.get(i);
                    }
                    seq = RealSeq.of(elems);
                } else if (seqType == BoolSeq.class) {
                    var elems = new boolean[tail.size()];
                    for (int i = 0; i < elems.length; i++) {
                        elems[i] = (Boolean) tail.get(i);
                    }
                    seq = BoolSeq.of(elems);
                } else if (seqType == StringSeq.class) {
                    var elems = new String[tail.size()];
                    for (int i = 0; i < elems.length; i++) {
                        elems[i] = (String) tail.get(i);
                    }
                    seq = StringSeq.of(elems);
                } else {
                    seq = toUserSeq(parTypes.length - 1, tail);
                }
                result[fixed] = seq;
            } catch (ClassCastException exc) {
                // report this like an argument of the wrong type for a parameter without a tail
                throw new IllegalArgumentException(exc);
            }
            return result;
        }

        /**
         * Converts the arguments for the parameters of the executable of this operation
         * that are sequences of user values (gh #942), other than a variable argument tail,
         * from the lists that the default family has for them into {@link UserSeq}s
         * of the element types of the parameters.
         * @param argsArray the arguments of the executable, preceded by the receiving
         * object if there is one; with a variable argument tail, the tail has been
         * packed already (see {@link #packTail})
         * @throws IllegalArgumentException if such an argument is not a list, or one
         * of its elements is not of the element type of the parameter
         */
        @AIGenerated("Claude Opus 5.5, 2026-12")
        private void packSeqs(Object[] argsArray) throws IllegalArgumentException {
            var op = getOperator();
            // the number of arguments before those of the parameters: the receiving object
            int offset = argsArray.length - this.seqElemTypes.length;
            if (offset < 0) {
                throw Exceptions.illegalArg("Too few arguments for %s", op);
            }
            for (int j = 0; j < this.seqElemTypes.length; j++) {
                int i = offset + j;
                // at the position of a tail, the parameter sort is that of the elements
                if (op.getParamSort(i) == Sort.USERSEQ) {
                    if (!(argsArray[i] instanceof List<?> list)) {
                        throw Exceptions
                            .illegalArg("Argument %s of user operation '%s' is not a sequence",
                                        argsArray[i], op.getName());
                    }
                    argsArray[i] = toUserSeq(j, list);
                }
            }
        }

        /**
         * Returns the sequence of given user values for a given parameter of the
         * executable of this operation, which is a {@link UserSeq}.
         * @param index the position of the parameter in the executable, counting from 0
         * @param elems the elements of the sequence
         * @throws IllegalArgumentException if one of the elements is not of the element type
         * of the parameter
         */
        @AIGenerated("Claude Opus 5.5, 2026-12")
        private UserSeq<?> toUserSeq(int index, List<?> elems) throws IllegalArgumentException {
            var elemType = this.seqElemTypes[index];
            assert elemType != null; // the parameter is a sequence
            return UserSeq.copyOf(elemType, elems);
        }

        /** The implementation of this operation. */
        private final Impl impl;
        /** The types of the elements of the sequence-typed parameters of the executable
         * of the implementation, one for each parameter, {@code null} for the others
         * (see {@link Operator#getSeqElementTypes}).
         */
        private final @Nullable Class<?>[] seqElemTypes;
    }
}
