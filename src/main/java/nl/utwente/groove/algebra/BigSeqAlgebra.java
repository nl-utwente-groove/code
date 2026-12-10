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
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;

/**
 * Algebra of a sequence sort in the {@link AlgebraFamily#BIG} family.
 * The values are sequences of the values of that family, which the sequence types of
 * the default family cannot hold.
 * @param <ELEM> The representation type of the elements
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public final class BigSeqAlgebra<ELEM> extends AbstractSeqAlgebra<ValueSeq,ELEM,BigInteger> {
    /** Constructs the algebra of a given sequence sort. */
    private BigSeqAlgebra(Sort sort) {
        super(sort, "b");
    }

    @Override
    protected int lengthOf(ValueSeq seq) {
        return seq.size();
    }

    @Override
    @SuppressWarnings("unchecked")
    protected ELEM elemOf(ValueSeq seq, int index) {
        return (ELEM) seq.getElems().get(index);
    }

    @Override
    public ValueSeq seqOf(List<ELEM> elems) {
        return new ValueSeq(getSort(), elems);
    }

    @Override
    protected BigInteger intOf(int value) {
        return BigInteger.valueOf(value);
    }

    @Override
    protected int numberOf(BigInteger value) throws ArithmeticException {
        return value.intValueExact();
    }

    @Override
    public boolean isValidValue(Object value) {
        return value instanceof ValueSeq seq && seq.getSort() == getSort();
    }

    @Override
    public ValueSeq toValueFromJava(Object value) throws IllegalArgumentException {
        if (!(value instanceof Seq<?> seq) || !JavaSeqAlgebra.isSeq(getSort(), value)) {
            throw Exceptions
                .illegalArg("Native %s type is not %s", getSort(),
                            value.getClass().getSimpleName());
        }
        var elementAlgebra = getElementAlgebra();
        var elems = new ArrayList<>();
        for (int i = 0; i < seq.size(); i++) {
            elems.add(elementAlgebra.toValueFromJava(seq.value(i)));
        }
        return new ValueSeq(getSort(), elems);
    }

    @Override
    public Object toJavaValue(Object value) {
        if (value instanceof ValueSeq seq) {
            var elementAlgebra = getElementAlgebra();
            return JavaSeqAlgebra
                .newSeq(getSort(), seq.getElems().stream().map(elementAlgebra::toJavaValue).toList());
        } else {
            assert value instanceof ErrorValue;
            return value;
        }
    }

    @Override
    public Object toJavaValueExact(Object value) throws IllegalArgumentException {
        if (value instanceof ValueSeq seq) {
            var elementAlgebra = getElementAlgebra();
            return JavaSeqAlgebra
                .newSeq(getSort(),
                        seq.getElems().stream().map(elementAlgebra::toJavaValueExact).toList());
        } else {
            assert value instanceof ErrorValue;
            return value;
        }
    }

    @Override
    public AlgebraFamily getFamily() {
        return AlgebraFamily.BIG;
    }

    /**
     * Compares two elements with the tolerance of {@code ==} on reals,
     * if this is the algebra of the sequences of reals.
     */
    @Override
    @AIGenerated("Claude Opus 5.5, 2026-12")
    protected boolean sameElem(ELEM e1, ELEM e2) {
        if (getSort() == Sort.REALSEQ) {
            return BigRealAlgebra.approximatelyEquals((BigDecimal) e1, (BigDecimal) e2);
        } else {
            return super.sameElem(e1, e2);
        }
    }

    /** The algebra of the sequences of integers. */
    public static final BigSeqAlgebra<BigInteger> INTSEQ = new BigSeqAlgebra<>(Sort.INTSEQ);

    /** The algebra of the sequences of reals. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final BigSeqAlgebra<BigDecimal> REALSEQ = new BigSeqAlgebra<>(Sort.REALSEQ);

    /** The algebra of the sequences of strings. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final BigSeqAlgebra<String> STRINGSEQ = new BigSeqAlgebra<>(Sort.STRINGSEQ);

    /** The algebra of the sequences of booleans. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final BigSeqAlgebra<Boolean> BOOLSEQ = new BigSeqAlgebra<>(Sort.BOOLSEQ);
}
