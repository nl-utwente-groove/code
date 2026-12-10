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

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;

/**
 * Algebra of the sequences of user values (sort {@link Sort#USERSEQ}) for the
 * {@link AlgebraFamily#DEFAULT} and {@link AlgebraFamily#BIG} families (gh #942).
 * A sequence is a {@link ValueSeq} of the user values, which are the same objects in
 * both families (see {@link JavaUserAlgebra}); the families differ in their integers
 * only, so there is one class with an instance for each, as for the user values.
 * <p>
 * A sequence is not represented by a {@link UserSeq}: the equality of that class takes
 * the element type into account, which is the type of a parameter of a user operation
 * rather than a property of the value. A {@link UserSeq} is the form in which user code
 * receives and returns a sequence.
 * <p>
 * The representation type is {@link Object} rather than {@link ValueSeq}, so that a
 * constant of which an element has no value here can yield the error value.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
public final class UserSeqAlgebra extends AbstractSeqAlgebra<Object,Object,Object> {
    /**
     * Constructs the algebra for the default or the big family.
     * @param big flag indicating that this is the algebra of the big family
     */
    private UserSeqAlgebra(boolean big) {
        super(Sort.USERSEQ, big
            ? "b"
            : "");
        this.big = big;
    }

    /** Flag indicating that this is the algebra of the big family. */
    private final boolean big;

    @Override
    protected int lengthOf(Object seq) {
        return ((ValueSeq) seq).size();
    }

    @Override
    protected Object elemOf(Object seq, int index) {
        return ((ValueSeq) seq).getElems().get(index);
    }

    @Override
    public Object seqOf(List<Object> elems) {
        return new ValueSeq(Sort.USERSEQ, elems);
    }

    @Override
    protected Object intOf(int value) {
        return this.big
            ? BigInteger.valueOf(value)
            : Integer.valueOf(value);
    }

    @Override
    protected int numberOf(Object value) throws ArithmeticException {
        return this.big
            ? ((BigInteger) value).intValueExact()
            : (Integer) value;
    }

    @Override
    public boolean isValidValue(Object value) {
        return value instanceof ValueSeq seq && seq.getSort() == Sort.USERSEQ;
    }

    /**
     * Returns the sequence of the values of the elements of a constant, or the error
     * value if an element has no value in this family, as the user point constant has not.
     */
    @Override
    public Object toValueFromConstant(Constant constant) {
        var elems = new ArrayList<>();
        for (var elem : constant.getSeqRepr()) {
            var value = getElementAlgebra().toValueFromConstant(elem);
            if (value instanceof ErrorValue) {
                return errorValue(Exceptions
                    .illegalArg("Element '%s' of '%s' has no value in the %s algebra family",
                                elem.getSymbol(), constant.getSymbol(), getFamily().getName()));
            }
            elems.add(value);
        }
        return seqOf(elems);
    }

    /**
     * Returns the sequence for a given Java value, which is either a sequence of this
     * algebra or a {@link UserSeq}, the form in which user code returns a sequence.
     */
    @Override
    public Object toValueFromJava(Object value) throws IllegalArgumentException {
        if (isValidValue(value)) {
            return value;
        } else if (value instanceof UserSeq<?> seq) {
            var elems = new ArrayList<>(seq.size());
            for (int i = 0; i < seq.size(); i++) {
                elems.add(seq.value(i));
            }
            return seqOf(elems);
        } else {
            throw Exceptions
                .illegalArg("Native %s type is not %s", getSort(),
                            value.getClass().getSimpleName());
        }
    }

    @Override
    public AlgebraFamily getFamily() {
        // looked up at run time: the families are initialised with these algebras
        return this.big
            ? AlgebraFamily.BIG
            : AlgebraFamily.DEFAULT;
    }

    /** The algebra of the default family. */
    public static final UserSeqAlgebra DEFAULT = new UserSeqAlgebra(false);
    /** The algebra of the big family. */
    public static final UserSeqAlgebra BIG = new UserSeqAlgebra(true);
}
