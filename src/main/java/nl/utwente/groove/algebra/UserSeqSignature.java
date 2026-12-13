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
 * Signature of the sequences of user-defined values (gh #942).
 * Like {@link IntSeqSignature}, this is an interface that no algebra implements:
 * the algebras of the sequence sorts are instances of one class per algebra
 * family (see {@link SeqAlgebra}), which cannot extend a signature per sort.
 * The operators are found here by reflection, as they are for the other sorts
 * (see {@link Operator}); the type variable {@code USER} stands for {@link Sort#USER}
 * by its name, as the others stand for their sorts.
 * @param <INT> The representation type of the integer algebra
 * @param <BOOL> The representation type of the boolean algebra
 * @param <USER> The representation type of the user algebra
 * @param <USERSEQ> The representation type of the algebra of sequences of user values
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public interface UserSeqSignature<INT,BOOL,USER,USERSEQ>
    extends GSignature<USERSEQ,USER,INT,Void,BOOL,Void> {
    @Override
    public abstract INT size(USERSEQ arg);

    @Override
    public abstract USER at(USERSEQ arg0, INT arg1);

    @Override
    public abstract Set<USER> elems(USERSEQ arg);

    @Override
    public abstract USERSEQ seqOf(List<USER> arg);

    @Override
    public abstract USERSEQ append(USERSEQ arg0, USER arg1);

    @Override
    public abstract USERSEQ replace(USERSEQ arg0, INT arg1, USER arg2);

    @Override
    public abstract USERSEQ concat(USERSEQ arg0, USERSEQ arg1);

    @Override
    public abstract BOOL eq(USERSEQ arg0, USERSEQ arg1);

    @Override
    public abstract BOOL neq(USERSEQ arg0, USERSEQ arg1);

    @Override
    public default Sort getSort() {
        return Sort.USERSEQ;
    }

    /** Constant for the empty sequence of user values. */
    public static final Constant EMPTY = Constant.instance(Sort.USERSEQ, List.of());

    /** Enumeration of all operators defined in this signature. */
    public enum Op implements Signature.OpValue {
        /** Value for {@link UserSeqSignature#size(Object)}. */
        SIZE,
        /** Value for {@link UserSeqSignature#at(Object, Object)}. */
        AT,
        /** Value for {@link UserSeqSignature#append(Object, Object)}. */
        APPEND,
        /** Value for {@link UserSeqSignature#replace(Object, Object, Object)}. */
        REPLACE,
        /** Value for {@link UserSeqSignature#concat(Object, Object)}. */
        CONCAT,
        /** Value for {@link UserSeqSignature#eq(Object, Object)}. */
        EQ,
        /** Value for {@link UserSeqSignature#neq(Object, Object)}. */
        NEQ,
        /** Value for {@link UserSeqSignature#elems(Object)}. */
        ELEMS,
        /** Value for {@link UserSeqSignature#seqOf(List)}. */
        SEQ_OF,;

        @Override
        public Operator getOperator() {
            Operator result = this.operator;
            if (result == null) {
                this.operator = result = Operator.newInstance(Sort.USERSEQ, this);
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
