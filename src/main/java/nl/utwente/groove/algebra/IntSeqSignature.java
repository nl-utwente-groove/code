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
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.util.AIGenerated;

/**
 * Signature of the sequences of integers (gh #942).
 * Unlike the signatures of the other system sorts, this is an interface that no algebra
 * implements: the algebras of the sequence sorts are instances of one class per algebra
 * family (see {@link SeqAlgebra}), which cannot extend a signature per sort.
 * The operators are found here by reflection, as they are for the other sorts
 * (see {@link Operator}).
 * @param <INT> The representation type of the integer algebra
 * @param <BOOL> The representation type of the boolean algebra
 * @param <INTSEQ> The representation type of the algebra of integer sequences
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public interface IntSeqSignature<INT,BOOL,INTSEQ>
    extends GSignature<INTSEQ,INT,INT,Void,BOOL,Void> {
    @Override
    public abstract INT size(INTSEQ arg);

    @Override
    public abstract INT at(INTSEQ arg0, INT arg1);

    @Override
    public abstract Set<INT> elems(INTSEQ arg);

    @Override
    public abstract INTSEQ seqOf(List<INT> arg);

    @Override
    public abstract INTSEQ append(INTSEQ arg0, INT arg1);

    @Override
    public abstract INTSEQ replace(INTSEQ arg0, INT arg1, INT arg2);

    @Override
    public abstract INTSEQ concat(INTSEQ arg0, INTSEQ arg1);

    @Override
    public abstract BOOL eq(INTSEQ arg0, INTSEQ arg1);

    @Override
    public abstract BOOL neq(INTSEQ arg0, INTSEQ arg1);

    @Override
    public default Sort getSort() {
        return Sort.INTSEQ;
    }

    /** Constant for the empty sequence of integers. */
    public static final Constant EMPTY = Constant.instance(Sort.INTSEQ, List.of());

    /** Enumeration of all operators defined in this signature. */
    public enum Op implements Signature.OpValue {
        /** Value for {@link IntSeqSignature#size(Object)}. */
        SIZE,
        /** Value for {@link IntSeqSignature#at(Object, Object)}. */
        AT,
        /** Value for {@link IntSeqSignature#append(Object, Object)}. */
        APPEND,
        /** Value for {@link IntSeqSignature#replace(Object, Object, Object)}. */
        REPLACE,
        /** Value for {@link IntSeqSignature#concat(Object, Object)}. */
        CONCAT,
        /** Value for {@link IntSeqSignature#eq(Object, Object)}. */
        EQ,
        /** Value for {@link IntSeqSignature#neq(Object, Object)}. */
        NEQ,
        /** Value for {@link IntSeqSignature#elems(Object)}. */
        ELEMS,
        /** Value for {@link IntSeqSignature#seqOf(List)}. */
        SEQ_OF,;

        @Override
        public Operator getOperator() {
            Operator result = this.operator;
            if (result == null) {
                this.operator = result = Operator.newInstance(Sort.INTSEQ, this);
            }
            return result;
        }

        /** Corresponding operator object. */
        private @Nullable Operator operator;

        @Override
        public boolean isBracket() {
            return this == SEQ_OF;
        }
    }
}
