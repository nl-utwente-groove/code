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
 * Signature of the sequences of booleans (gh #942).
 * Like {@link IntSeqSignature}, this is an interface that no algebra implements:
 * the algebras of the sequence sorts are instances of one class per algebra
 * family (see {@link SeqAlgebra}), which cannot extend a signature per sort.
 * The operators are found here by reflection, as they are for the other sorts
 * (see {@link Operator}).
 * @param <INT> The representation type of the integer algebra
 * @param <BOOL> The representation type of the boolean algebra
 * @param <BOOLSEQ> The representation type of the algebra of boolean sequences
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public interface BoolSeqSignature<INT,BOOL,BOOLSEQ>
    extends GSignature<BOOLSEQ,BOOL,INT,Void,BOOL,Void> {
    @Override
    public abstract INT size(BOOLSEQ arg);

    @Override
    public abstract BOOL at(BOOLSEQ arg0, INT arg1);

    @Override
    public abstract Set<BOOL> elems(BOOLSEQ arg);

    @Override
    public abstract BOOLSEQ seqOf(List<BOOL> arg);

    @Override
    public abstract BOOLSEQ append(BOOLSEQ arg0, BOOL arg1);

    @Override
    public abstract BOOLSEQ replace(BOOLSEQ arg0, INT arg1, BOOL arg2);

    @Override
    public abstract BOOLSEQ concat(BOOLSEQ arg0, BOOLSEQ arg1);

    @Override
    public abstract BOOL eq(BOOLSEQ arg0, BOOLSEQ arg1);

    @Override
    public abstract BOOL neq(BOOLSEQ arg0, BOOLSEQ arg1);

    @Override
    public default Sort getSort() {
        return Sort.BOOLSEQ;
    }

    /** Constant for the empty sequence of booleans. */
    public static final Constant EMPTY = Constant.instance(Sort.BOOLSEQ, List.of());

    /** Enumeration of all operators defined in this signature. */
    public enum Op implements Signature.OpValue {
        /** Value for {@link BoolSeqSignature#size(Object)}. */
        SIZE,
        /** Value for {@link BoolSeqSignature#at(Object, Object)}. */
        AT,
        /** Value for {@link BoolSeqSignature#append(Object, Object)}. */
        APPEND,
        /** Value for {@link BoolSeqSignature#replace(Object, Object, Object)}. */
        REPLACE,
        /** Value for {@link BoolSeqSignature#concat(Object, Object)}. */
        CONCAT,
        /** Value for {@link BoolSeqSignature#eq(Object, Object)}. */
        EQ,
        /** Value for {@link BoolSeqSignature#neq(Object, Object)}. */
        NEQ,
        /** Value for {@link BoolSeqSignature#elems(Object)}. */
        ELEMS,
        /** Value for {@link BoolSeqSignature#seqOf(List)}. */
        SEQ_OF,;

        @Override
        public Operator getOperator() {
            Operator result = this.operator;
            if (result == null) {
                this.operator = result = Operator.newInstance(Sort.BOOLSEQ, this);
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
