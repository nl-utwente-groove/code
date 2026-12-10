/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 *
 * $Id$
 */
package nl.utwente.groove.algebra;

import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.util.AIGenerated;

/**
 * User algebra of the {@link AlgebraFamily#TERM} family: a user value is
 * a term of sort {@link Sort#USER}, and the application of a user operator is the term
 * for that application (see {@link #newTerm}).
 * The operations in the user classes are not invoked, and neither are the constructors
 * of the user types.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public final class TermUserAlgebra extends UserAlgebra<Expression> {
    /** Private constructor for the singleton instance. */
    private TermUserAlgebra() {
        // empty
    }

    /**
     * Returns the term for the application of a user operator to given arguments.
     * The application of the constructor of a user type to constants is the user constant
     * for it, so that the value in a host graph and the one that a rule builds from
     * the same components are one value; any other application is a call expression.
     * @param op the user operator
     * @param args the arguments, which are values of the term family
     */
    Expression newTerm(Operator op, List<Object> args) {
        if (op.isConstructor()
            && args.stream().allMatch(a -> a instanceof Constant c && !c.isError())) {
            return Constant.instance(op, args.toArray(new Constant[0]));
        } else {
            return op.newTerm(args.toArray(new Expression[0]));
        }
    }

    @Override
    public boolean isValidValue(Object value) {
        return value instanceof Expression expr && expr.getSort() == getSort();
    }

    /**
     * The symbol of a user constant is the one that the user algebra of the default
     * family has for the value of the constant (see {@link JavaUserAlgebra#toValidSymbol}),
     * with its arguments separated by commas only, so that a user value in a start graph
     * prints the same way in every family. It is built from the constant, without
     * constructing the value. Any other term prints as it is displayed, and so
     * does the user point constant.
     */
    @Override
    public String toValidSymbol(Object value) {
        if (value instanceof Constant constant && !constant.isError()
            && !constant.isUserPoint()) {
            var call = constant.getUserRepr();
            return call
                .getArgs()
                .stream()
                .map(a -> ((Constant) a).getSymbol())
                .collect(Collectors.joining(",", call.getOperator().getName() + "(", ")"));
        } else {
            return ((Expression) value).toDisplayString();
        }
    }

    @Override
    public Expression toValidTerm(Object value) {
        return (Expression) value;
    }

    @Override
    public Expression toValueFromConstant(Constant constant) {
        return constant;
    }

    /** The term for an instance of a user type is the term that the
     * user algebra of the default family has for it. */
    @Override
    public Expression toValueFromJava(Object value) {
        return JavaUserAlgebra.DEFAULT.toTerm(value);
    }

    @Override
    public Object toJavaValue(Object value) {
        if (value instanceof Expression expr) {
            return AlgebraFamily.DEFAULT.toValue(expr);
        } else {
            assert value instanceof ErrorValue;
            return value;
        }
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public AlgebraFamily getFamily() {
        return AlgebraFamily.TERM;
    }

    /** The name of this algebra. */
    public static final String NAME = "tuser";
    /** Singleton instance of this algebra. */
    public static final TermUserAlgebra instance = new TermUserAlgebra();
}
