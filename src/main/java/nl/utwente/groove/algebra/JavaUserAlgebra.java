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

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.annotation.UserType;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.parse.StringHandler;

/**
 * User algebra of the families that compute with Java values: the
 * {@link AlgebraFamily#DEFAULT} family and the {@link AlgebraFamily#BIG} family.
 * A user value is an instance of a user type in both. Such an instance holds
 * Java values in its components whatever the family, and the user operations
 * are Java methods, so the high precision of the {@link AlgebraFamily#BIG} family
 * ends where a value is passed to a user operation: the arguments are converted
 * to Java values and the result is converted back, and an argument without a
 * Java value, such as an integer that is out of range, makes the outcome an error value
 * (see {@link Algebra#toJavaValueExact(Object)}).
 */
@NonNullByDefault
public final class JavaUserAlgebra extends UserAlgebra<Object> {
    /**
     * Constructs the user algebra of the default family or of the big family.
     * @param big if {@code true}, this is the algebra of the big family
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private JavaUserAlgebra(boolean big) {
        this.big = big;
    }

    /** Flag indicating that this is the algebra of the big family. */
    private final boolean big;

    @Override
    public boolean isValidValue(Object value) {
        Class<?> claz = value.getClass();
        return claz.getAnnotation(UserType.class) != null;
    }

    /**
     * The user point constant has no value in this algebra: it yields an error value.
     * @see Constant#isUserPoint()
     */
    @Override
    public Object toValueFromConstant(Constant constant) {
        if (constant.isUserPoint()) {
            return errorValue(Exceptions
                .illegalArg("User value '%s' has no value in the %s algebra family",
                            constant.getSymbol(), getFamily().getName()));
        }
        // the constructor call is evaluated in the family of this algebra, in which
        // the constants for the components need not have a Java value
        return getFamily().toValue(constant.getUserRepr());
    }

    @Override
    public Expression toValidTerm(Object value) {
        Class<?> claz = value.getClass();
        assert claz.getAnnotation(UserType.class) != null : "Object type '%s' is not user-defined"
            .formatted(claz);
        var op = UserSignature.getOperators().get(claz.getSimpleName());
        assert op != null; // every user type has a constructor operator of the same name
        var rc = claz.getRecordComponents();
        assert rc != null : "User type '%s' is not a record".formatted(claz);
        var args = new ArrayList<Expression>();
        for (int i = 0; i < rc.length; i++) {
            try {
                var field = rc[i].getAccessor().invoke(value);
                // user values from user code are checked when they come in (see #checkValue)
                assert field != null;
                // the components are Java values, whatever the family of this algebra
                var algebra = AlgebraFamily.DEFAULT.getAlgebra(op.getParamSorts().get(i));
                if (field instanceof Seq<?> seq && i == rc.length - 1) {
                    // the elements of a sequence in last position are the tail
                    // of the constructor arguments; elsewhere it is one argument
                    for (int j = 0; j < seq.size(); j++) {
                        args.add(algebra.toTerm(seq.value(j)));
                    }
                } else {
                    args.add(algebra.toTerm(field));
                }
            } catch (IllegalAccessException | InvocationTargetException exc) {
                throw Exceptions.unreachable();
            }
        }
        return new CallExpr(op, args.toArray(new Expression[0]));
    }

    /**
     * Checks that a value returned by user code is a proper user value: an instance of
     * a loaded user type of which every component is a valid value of its sort in the default
     * family, as for the values that the rules and graphs give rise to. User code can
     * break this, for instance by returning a record with a {@code null} component;
     * the rest of GROOVE relies on it (see {@link #toValidTerm(Object)}).
     * The components are taken as {@link #toValidTerm(Object)} takes them.
     * @throws IllegalArgumentException if the value is not a proper user value
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void checkValue(Object value) throws IllegalArgumentException {
        Class<?> claz = value.getClass();
        if (!isValidValue(value)) {
            throw Exceptions
                .illegalArg("Value '%s' of class %s is not an instance of a user type", value,
                            claz.getName());
        }
        // the user type has to be a loaded one: user code can return a value of
        // another user type, for an operation that yields a user interface
        if (UserSignature.getValueSet(value) == null) {
            throw Exceptions
                .illegalArg("Value '%s' is of user type %s, which is not loaded", value,
                            claz.getName());
        }
        var op = UserSignature.getOperators().get(claz.getSimpleName());
        assert op != null; // every user type has a constructor operator of the same name
        var rc = claz.getRecordComponents();
        assert rc != null : "User type '%s' is not a record".formatted(claz);
        for (int i = 0; i < rc.length; i++) {
            Object field;
            try {
                field = rc[i].getAccessor().invoke(value);
            } catch (IllegalAccessException exc) {
                throw Exceptions.unreachable();
            } catch (InvocationTargetException exc) {
                throw Exceptions
                    .illegalArg("Accessor of component '%s' of %s failed: %s", rc[i].getName(),
                                claz.getSimpleName(), exc.getCause());
            }
            List<@Nullable Object> elems = new ArrayList<>();
            if (field instanceof Seq<?> seq && i == rc.length - 1) {
                for (int j = 0; j < seq.size(); j++) {
                    elems.add(seq.value(j));
                }
            } else {
                elems.add(field);
            }
            var algebra = AlgebraFamily.DEFAULT.getAlgebra(op.getParamSorts().get(i));
            for (var elem : elems) {
                if (elem == null || !algebra.isValidValue(elem)) {
                    throw Exceptions
                        .illegalArg("Component '%s' of %s has %s, which is not a %s value",
                                    rc[i].getName(), claz.getSimpleName(), elem,
                                    algebra.getSort());
                }
            }
        }
    }

    /**
     * Returns the user constant for a given user value: the constant of the constructor
     * call that {@link #toValidTerm(Object)} gives. Its arguments are constants, since
     * the components of a user type are of system sorts.
     * This is the term of the value as an element of a sequence constant (gh #942).
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public Constant toConstant(Object value) {
        var call = (CallExpr) toValidTerm(value);
        return Constant
            .instance(call.getOperator(),
                      call.getArgs().stream().map(a -> (Constant) a).toArray(Constant[]::new));
    }

    @Override
    public String toValidSymbol(Object value) {
        StringBuffer result = new StringBuffer();
        Class<?> claz = value.getClass();
        assert claz.getAnnotation(UserType.class) != null : "Object type '%s' is not user-defined"
            .formatted(claz);
        result.append(claz.getSimpleName());
        result.append('(');
        var rc = claz.getRecordComponents();
        assert rc != null : "User type '%s' is not a record".formatted(claz);
        // the symbols of the arguments of the constructor call; a sequence in last position
        // contributes one for each element, and elsewhere its symbol as a sequence
        var args = new ArrayList<String>();
        for (int i = 0; i < rc.length; i++) {
            try {
                var field = rc[i].getAccessor().invoke(value);
                // user values from user code are checked when they come in (see #checkValue)
                assert field != null;
                if (!(field instanceof Seq<?> seq)) {
                    args.add(toArgSymbol(field));
                } else if (i == rc.length - 1) {
                    for (int j = 0; j < seq.size(); j++) {
                        args.add(toArgSymbol(seq.value(j)));
                    }
                } else {
                    var sort = Sort.toSort(rc[i].getType());
                    assert sort != null; // otherwise the type would not be a user type
                    args.add(AlgebraFamily.DEFAULT.getAlgebra(sort).toSymbol(seq));
                }
            } catch (IllegalAccessException | InvocationTargetException exc) {
                throw Exceptions.unreachable();
            }
        }
        result.append(String.join(",", args));
        result.append(')');
        return result.toString();
    }

    /** Returns the symbol of a component of a user value that is not a sequence,
     * or of an element of a sequence in last position.
     */
    private static String toArgSymbol(Object arg) {
        return arg instanceof String string
            ? StringHandler.toQuoted(string, StringHandler.DOUBLE_QUOTE)
            : String.valueOf(arg);
    }

    @Override
    public String getName() {
        return this.big
            ? BIG_NAME
            : NAME;
    }

    @Override
    public AlgebraFamily getFamily() {
        // looked up at run time: the families are initialised with these algebras
        return this.big
            ? AlgebraFamily.BIG
            : AlgebraFamily.DEFAULT;
    }

    @Override
    public final Object toValueFromJava(Object value) {
        return value;
    }

    /** The name of the algebra of the default family. */
    public static final String NAME = "user";
    /** The name of the algebra of the big family. */
    public static final String BIG_NAME = "buser";
    /** The algebra of the default family. */
    public static final JavaUserAlgebra DEFAULT = new JavaUserAlgebra(false);
    /** The algebra of the big family. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static final JavaUserAlgebra BIG = new JavaUserAlgebra(true);
}
