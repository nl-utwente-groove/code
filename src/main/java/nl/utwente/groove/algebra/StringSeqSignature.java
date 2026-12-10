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
 * Signature of the sequences of strings (gh #942).
 * Like {@link IntSeqSignature}, this is an interface that no algebra implements:
 * the algebras of the sequence sorts are instances of one class per algebra
 * family (see {@link SeqAlgebra}), which cannot extend a signature per sort.
 * The operators are found here by reflection, as they are for the other sorts
 * (see {@link Operator}).
 * @param <INT> The representation type of the integer algebra
 * @param <BOOL> The representation type of the boolean algebra
 * @param <STRING> The representation type of the string algebra
 * @param <STRINGSEQ> The representation type of the algebra of string sequences
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public interface StringSeqSignature<INT,BOOL,STRING,STRINGSEQ>
    extends GSignature<STRINGSEQ,STRING,INT,Void,BOOL,STRING> {
    @Override
    public abstract INT size(STRINGSEQ arg);

    @Override
    public abstract STRING at(STRINGSEQ arg0, INT arg1);

    @Override
    public abstract Set<STRING> elems(STRINGSEQ arg);

    @Override
    public abstract STRINGSEQ seqOf(List<STRING> arg);

    @Override
    public abstract STRINGSEQ append(STRINGSEQ arg0, STRING arg1);

    @Override
    public abstract STRINGSEQ replace(STRINGSEQ arg0, INT arg1, STRING arg2);

    @Override
    public abstract STRINGSEQ concat(STRINGSEQ arg0, STRINGSEQ arg1);

    @Override
    public abstract BOOL eq(STRINGSEQ arg0, STRINGSEQ arg1);

    @Override
    public abstract BOOL neq(STRINGSEQ arg0, STRINGSEQ arg1);

    @Override
    public default Sort getSort() {
        return Sort.STRINGSEQ;
    }

    /** Constant for the empty sequence of strings. */
    public static final Constant EMPTY = Constant.instance(Sort.STRINGSEQ, List.of());

    /** Enumeration of all operators defined in this signature. */
    public enum Op implements Signature.OpValue {
        /** Value for {@link StringSeqSignature#size(Object)}. */
        SIZE,
        /** Value for {@link StringSeqSignature#at(Object, Object)}. */
        AT,
        /** Value for {@link StringSeqSignature#append(Object, Object)}. */
        APPEND,
        /** Value for {@link StringSeqSignature#replace(Object, Object, Object)}. */
        REPLACE,
        /** Value for {@link StringSeqSignature#concat(Object, Object)}. */
        CONCAT,
        /** Value for {@link StringSeqSignature#eq(Object, Object)}. */
        EQ,
        /** Value for {@link StringSeqSignature#neq(Object, Object)}. */
        NEQ,
        /** Value for {@link StringSeqSignature#elems(Object)}. */
        ELEMS,
        /** Value for {@link StringSeqSignature#seqOf(List)}. */
        SEQ_OF,;

        @Override
        public Operator getOperator() {
            Operator result = this.operator;
            if (result == null) {
                this.operator = result = Operator.newInstance(Sort.STRINGSEQ, this);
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
