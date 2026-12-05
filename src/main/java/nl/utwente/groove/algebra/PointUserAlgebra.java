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

import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.Variable;
import nl.utwente.groove.util.AIGenerated;

/**
 * User algebra of the {@link AlgebraFamily#POINT} family: there is a single user value,
 * which stands for the values of all user types.
 * <p>
 * Unlike the point values of the system sorts, this value is not one of the values of the
 * default family: which user types there are depends on the grammar, and none of them has
 * a value that could stand for the others. So the point value has no constant either.
 * Its symbol is {@link #POINT_SYMBOL}, which does not parse as a user constant,
 * and its term is a variable of that name, which the point family evaluates to the
 * point value like every other expression of the sort.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
public final class PointUserAlgebra extends UserAlgebra<PointUserAlgebra.Point>
    implements PointAlgebra<PointUserAlgebra.Point> {
    /** Private constructor for the singleton instance. */
    private PointUserAlgebra() {
        // empty
    }

    @Override
    public boolean isValidValue(Object value) {
        return value instanceof Point;
    }

    @Override
    public Point toValueFromConstant(Constant constant) {
        return POINT;
    }

    @Override
    public Point toValueFromJava(Object value) {
        return POINT;
    }

    /** The point value has no Java value: it is returned as it is. */
    @Override
    public Object toJavaValue(Object value) {
        return value;
    }

    @Override
    public Expression toValidTerm(Object value) {
        return POINT_TERM;
    }

    @Override
    public String toValidSymbol(Object value) {
        return POINT_SYMBOL;
    }

    @Override
    public Point getPointValue() {
        return POINT;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public AlgebraFamily getFamily() {
        return AlgebraFamily.POINT;
    }

    /**
     * The type of the single user value of the point family.
     * A record without components: all its instances are equal,
     * and its hash code is the same in every run.
     */
    public static record Point() {
        @Override
        public String toString() {
            return POINT_SYMBOL;
        }
    }

    /** The symbol of the single value of this algebra. */
    public static final String POINT_SYMBOL = "_";
    /** The single value of this algebra. */
    public static final Point POINT = new Point();
    /** The term for the single value of this algebra. */
    private static final Expression POINT_TERM = new Variable(POINT_SYMBOL, Sort.USER);
    /** The name of this algebra. */
    public static final String NAME = "puser";
    /** Singleton instance of this algebra. */
    public static final PointUserAlgebra instance = new PointUserAlgebra();
}
