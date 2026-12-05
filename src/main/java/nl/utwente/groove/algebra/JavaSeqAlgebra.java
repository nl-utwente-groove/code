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

import java.util.List;

import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;

/**
 * Algebra of a sequence sort in the default family.
 * The values are those of the sequence type for the sort in
 * {@link nl.utwente.groove.annotation}, such as {@link IntSeq}, which are also what a
 * user operation is given and returns.
 * @param <SEQ> The sequence type
 * @param <ELEM> The Java type of the elements, boxed if it is primitive
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
public final class JavaSeqAlgebra<SEQ extends Seq<ELEM>,ELEM>
    extends AbstractSeqAlgebra<SEQ,ELEM,Integer> {
    /**
     * Constructs the algebra of a given sequence sort.
     * @param sort the sequence sort
     * @param seqType the sequence type for that sort
     */
    private JavaSeqAlgebra(Sort sort, Class<SEQ> seqType) {
        super(sort, "");
        this.seqType = seqType;
    }

    /** The sequence type of the values. */
    private final Class<SEQ> seqType;

    @Override
    protected int lengthOf(SEQ seq) {
        return seq.size();
    }

    @Override
    protected ELEM elemOf(SEQ seq, int index) {
        return seq.value(index);
    }

    @Override
    protected SEQ seqOf(List<ELEM> elems) {
        return this.seqType.cast(newSeq(getSort(), elems));
    }

    @Override
    protected Integer intOf(int value) {
        return value;
    }

    @Override
    protected int numberOf(Integer value) {
        return value;
    }

    @Override
    public boolean isValidValue(Object value) {
        return this.seqType.isInstance(value);
    }

    @Override
    public SEQ toValueFromJava(Object value) throws IllegalArgumentException {
        if (!this.seqType.isInstance(value)) {
            throw Exceptions
                .illegalArg("Native %s type is %s, not %s", getSort(),
                            this.seqType.getSimpleName(), value.getClass().getSimpleName());
        }
        return this.seqType.cast(value);
    }

    @Override
    public AlgebraFamily getFamily() {
        return AlgebraFamily.DEFAULT;
    }

    /**
     * Returns the Java value of a given sequence sort that holds given elements.
     * This is the one place that knows which sequence type belongs to which sort.
     * @param sort the sequence sort
     * @param elems the Java values of the elements, in their boxed form
     * @throws ClassCastException if the elements are not Java values of the element sort
     */
    static Seq<?> newSeq(Sort sort, List<?> elems) throws ClassCastException {
        return switch (sort) {
        case INTSEQ -> IntSeq.of(elems.stream().mapToInt(e -> (Integer) e).toArray());
        default -> throw Exceptions.unreachable();
        };
    }

    /**
     * Tests if an object is a Java value of a given sequence sort.
     * @param sort the sequence sort
     */
    static boolean isSeq(Sort sort, Object value) {
        return switch (sort) {
        case INTSEQ -> value instanceof IntSeq;
        default -> throw Exceptions.unreachable();
        };
    }

    /** The algebra of the sequences of integers. */
    public static final JavaSeqAlgebra<IntSeq,Integer> INTSEQ
        = new JavaSeqAlgebra<>(Sort.INTSEQ, IntSeq.class);
}
