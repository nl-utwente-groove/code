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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;

/**
 * Implementation of the algebras of the sequence sorts for the families in which a
 * sequence consists of the values of its elements.
 * The subclasses say how a sequence is represented and how positions are; the operators
 * are implemented here in terms of that.
 * An operator that is given a position out of range throws an exception, which makes
 * the outcome of the operation the error value of its result sort.
 * @param <SEQ> The representation type of the sequences
 * @param <ELEM> The representation type of the elements
 * @param <INT> The representation type of the integer algebra
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public abstract sealed class AbstractSeqAlgebra<SEQ,ELEM,INT>
    extends SeqAlgebra<SEQ,ELEM,INT,Boolean> permits JavaSeqAlgebra, BigSeqAlgebra, UserSeqAlgebra {
    /**
     * Constructs the algebra of a given sequence sort.
     * @param sort the sequence sort
     * @param prefix the prefix that turns the name of the sort into the name of the algebra
     */
    AbstractSeqAlgebra(Sort sort, String prefix) {
        super(sort, prefix);
    }

    @Override
    public INT size(SEQ arg) {
        return intOf(lengthOf(arg));
    }

    @Override
    public ELEM at(SEQ arg0, INT arg1) {
        return elemOf(arg0, toIndex(arg0, arg1));
    }

    @Override
    public SEQ append(SEQ arg0, ELEM arg1) {
        var elems = toList(arg0);
        elems.add(arg1);
        return seqOf(elems);
    }

    @Override
    public SEQ replace(SEQ arg0, INT arg1, ELEM arg2) {
        int index = toIndex(arg0, arg1);
        var elems = toList(arg0);
        elems.set(index, arg2);
        return seqOf(elems);
    }

    @Override
    public SEQ concat(SEQ arg0, SEQ arg1) {
        var elems = toList(arg0);
        elems.addAll(toList(arg1));
        return seqOf(elems);
    }

    @Override
    public Boolean eq(SEQ arg0, SEQ arg1) {
        int length = lengthOf(arg0);
        if (length != lengthOf(arg1)) {
            return false;
        }
        for (int i = 0; i < length; i++) {
            if (!sameElem(elemOf(arg0, i), elemOf(arg1, i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Boolean neq(SEQ arg0, SEQ arg1) {
        return !eq(arg0, arg1);
    }

    /**
     * Tests if two elements are equal in the sense of {@code ==} on the element sort.
     * This is used for {@link #eq(Object, Object)}; it is equality of the representations
     * unless that differs from {@code ==}, as it does for reals.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    protected boolean sameElem(ELEM e1, ELEM e2) {
        return e1.equals(e2);
    }

    /** Returns the number of elements of a sequence. */
    abstract protected int lengthOf(SEQ seq);

    /**
     * Returns the element of a sequence at a given position.
     * @param index the position, which is in the range of the sequence
     */
    abstract protected ELEM elemOf(SEQ seq, int index);

    /** Returns the value of the integer algebra for a given number. */
    abstract protected INT intOf(int value);

    /**
     * Returns the number that a given value of the integer algebra stands for.
     * @throws ArithmeticException if the value is too large or too small to be a position
     */
    abstract protected int numberOf(INT value) throws ArithmeticException;

    /** Returns the elements of a sequence, as a fresh modifiable list. */
    private List<ELEM> toList(SEQ seq) {
        int length = lengthOf(seq);
        var result = new ArrayList<ELEM>(length + 1);
        for (int i = 0; i < length; i++) {
            result.add(elemOf(seq, i));
        }
        return result;
    }

    /**
     * Converts a value of the integer algebra to a position in a given sequence.
     * @throws IllegalArgumentException if the position is out of range
     */
    private int toIndex(SEQ seq, INT index) throws IllegalArgumentException {
        int length = lengthOf(seq);
        int result;
        try {
            result = numberOf(index);
        } catch (ArithmeticException exc) {
            result = -1;
        }
        if (result < 0 || result >= length) {
            throw Exceptions
                .illegalArg("Position %s is out of range for a sequence of length %s", index,
                            length);
        }
        return result;
    }

    @Override
    public Expression toValidTerm(Object value) {
        @SuppressWarnings("unchecked")
        var elems = toList((SEQ) value);
        var elementAlgebra = getElementAlgebra();
        // in these families the term for an element of a system sort is a constant;
        // that for a user value is the constructor call, of which the user constant is made
        return Constant
            .instance(getSort(), elems
                .stream()
                .map(e -> elementAlgebra instanceof JavaUserAlgebra user
                    ? user.toConstant(e)
                    : (Constant) elementAlgebra.toValidTerm(e))
                .toList());
    }

    @Override
    public String toValidSymbol(Object value) {
        @SuppressWarnings("unchecked")
        var elems = toList((SEQ) value);
        var elementAlgebra = getElementAlgebra();
        return elems
            .stream()
            .map(elementAlgebra::toValidSymbol)
            .collect(Collectors.joining(Sort.SEQ_SEPARATOR + " ", Sort.SEQ_START, Sort.SEQ_END));
    }

    @Override
    public SEQ toValueFromConstant(Constant constant) {
        var elementAlgebra = getElementAlgebra();
        var elems = new ArrayList<ELEM>();
        for (var elem : constant.getSeqRepr()) {
            @SuppressWarnings("unchecked")
            var value = (ELEM) elementAlgebra.toValueFromConstant(elem);
            elems.add(value);
        }
        return seqOf(elems);
    }
}
