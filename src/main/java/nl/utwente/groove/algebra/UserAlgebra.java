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

import java.util.ArrayList;
import java.util.stream.Collectors;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.annotation.UserDisplay;
import nl.utwente.groove.util.AIGenerated;

/**
 * Algebra of the user-defined sort in one of the algebra families.
 * What a user value is depends on the family:
 * <ul>
 * <li>in the {@link AlgebraFamily#DEFAULT} and {@link AlgebraFamily#BIG} families
 * it is an instance of a user type, which holds Java values in its components
 * whatever the family (see {@link JavaUserAlgebra});
 * <li>in the {@link AlgebraFamily#POINT} family there is one user value
 * (see {@link PointUserAlgebra});
 * <li>in the {@link AlgebraFamily#TERM} family it is a term of sort {@link Sort#USER}
 * (see {@link TermUserAlgebra}).
 * </ul>
 * The user-defined operators have no methods in these algebras, unlike the operators
 * of the system sorts: how they are applied in each of the families is in
 * {@link AlgebraFamily#getOperation(Operator)}.
 * @param <T> the Java type used as carrier set for this algebra
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public sealed abstract class UserAlgebra<T> extends UserSignature implements Algebra<T>
    permits JavaUserAlgebra, PointUserAlgebra, TermUserAlgebra {
    @Override
    public Sort getSort() {
        return Sort.USER;
    }

    /** Returns the custom display string of a given instance of a user type: the string
     * that the {@link UserDisplay}-annotated method of its type returns for the value.
     * The display string is for showing the value only; unlike the symbol
     * (see {@link #toValidSymbol(Object)}) it need not determine the value
     * and cannot be parsed back.
     * @param value a value of the user algebra of the default family, or an {@link ErrorValue}
     * @return the display string; {@code null} if the type of the value has no display
     * method, or the method throws an exception or returns {@code null} or the empty string
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public static @Nullable String toDisplayString(Object value) {
        var method = getDisplayMethod(value.getClass());
        if (method == null) {
            return null;
        }
        try {
            // the display method is user code: anything can go wrong in it
            var result = (String) method.invoke(value);
            // an empty string would show no value at all
            return result == null || result.isEmpty()
                ? null
                : result;
        } catch (ReflectiveOperationException | RuntimeException exc) {
            return null;
        }
    }

    /** Returns the custom display string of the value of a given user constant,
     * or of a given constant sequence of user values.
     * The display string of a sequence shows every element that has a display string
     * by that string and every other element by its symbol (gh #942).
     * @param constant a constant of sort {@link Sort#USER} or {@link Sort#USERSEQ}
     * @return the display string; {@code null} if the constant has no valid value,
     * or its value has no display string, or, for a sequence, none of its elements has one
     * @see #toDisplayString(Object)
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public static @Nullable String toDisplayString(Constant constant) {
        if (constant.getSort() == Sort.USERSEQ) {
            return toSeqDisplayString(constant);
        }
        assert constant.getSort() == Sort.USER;
        try {
            // the value is built by the record constructor, which is user code as well,
            // and the user classes may have been unloaded since the constant was created
            return toDisplayString(AlgebraFamily.DEFAULT.toValue(constant));
        } catch (RuntimeException exc) {
            return null;
        }
    }

    /** Returns the custom display string of a constant sequence of user values,
     * as {@link #toDisplayString(Constant)} describes it. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static @Nullable String toSeqDisplayString(Constant constant) {
        if (constant.isError()) {
            return null;
        }
        boolean displayed = false;
        var elems = new ArrayList<String>();
        for (var elem : constant.getSeqRepr()) {
            var display = toDisplayString(elem);
            displayed |= display != null;
            elems.add(display == null
                ? elem.getSymbol()
                : display);
        }
        return displayed
            ? elems
                .stream()
                .collect(Collectors.joining(Sort.SEQ_SEPARATOR + " ", Sort.SEQ_START, Sort.SEQ_END))
            : null;
    }
}
