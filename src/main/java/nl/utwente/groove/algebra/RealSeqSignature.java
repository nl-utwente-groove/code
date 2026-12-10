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
 * Signature of the sequences of reals (gh #942).
 * Like {@link IntSeqSignature}, this is an interface that no algebra implements:
 * the algebras of the sequence sorts are instances of one class per algebra
 * family (see {@link SeqAlgebra}), which cannot extend a signature per sort.
 * The operators are found here by reflection, as they are for the other sorts
 * (see {@link Operator}).
 * @param <INT> The representation type of the integer algebra
 * @param <REAL> The representation type of the real algebra
 * @param <BOOL> The representation type of the boolean algebra
 * @param <REALSEQ> The representation type of the algebra of real sequences
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public interface RealSeqSignature<INT,REAL,BOOL,REALSEQ>
    extends GSignature<REALSEQ,REAL,INT,REAL,BOOL,Void> {
    @Override
    public abstract INT size(REALSEQ arg);

    @Override
    public abstract REAL at(REALSEQ arg0, INT arg1);

    @Override
    public abstract Set<REAL> elems(REALSEQ arg);

    @Override
    public abstract REALSEQ seqOf(List<REAL> arg);

    @Override
    public abstract REALSEQ append(REALSEQ arg0, REAL arg1);

    @Override
    public abstract REALSEQ replace(REALSEQ arg0, INT arg1, REAL arg2);

    @Override
    public abstract REALSEQ concat(REALSEQ arg0, REALSEQ arg1);

    @Override
    public abstract BOOL eq(REALSEQ arg0, REALSEQ arg1);

    @Override
    public abstract BOOL neq(REALSEQ arg0, REALSEQ arg1);

    @Override
    public default Sort getSort() {
        return Sort.REALSEQ;
    }

    /** Constant for the empty sequence of reals. */
    public static final Constant EMPTY = Constant.instance(Sort.REALSEQ, List.of());

    /** Enumeration of all operators defined in this signature. */
    public enum Op implements Signature.OpValue {
        /** Value for {@link RealSeqSignature#size(Object)}. */
        SIZE,
        /** Value for {@link RealSeqSignature#at(Object, Object)}. */
        AT,
        /** Value for {@link RealSeqSignature#append(Object, Object)}. */
        APPEND,
        /** Value for {@link RealSeqSignature#replace(Object, Object, Object)}. */
        REPLACE,
        /** Value for {@link RealSeqSignature#concat(Object, Object)}. */
        CONCAT,
        /** Value for {@link RealSeqSignature#eq(Object, Object)}. */
        EQ,
        /** Value for {@link RealSeqSignature#neq(Object, Object)}. */
        NEQ,
        /** Value for {@link RealSeqSignature#elems(Object)}. */
        ELEMS,
        /** Value for {@link RealSeqSignature#seqOf(List)}. */
        SEQ_OF,;

        @Override
        public Operator getOperator() {
            Operator result = this.operator;
            if (result == null) {
                this.operator = result = Operator.newInstance(Sort.REALSEQ, this);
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
