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

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.BoolSeq;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.RealSeq;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.annotation.StringSeq;
import nl.utwente.groove.util.AIGenerated;

/**
 * Algebra of a sequence sort in the {@link AlgebraFamily#POINT} family:
 * the sort has a single value, which is the empty sequence of its sequence type.
 * @param <SEQ> The sequence type of the point value: a {@link Seq} for the sequences
 * of a system sort, and a {@link List} for those of user values
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public final class PointSeqAlgebra<SEQ>
    extends SeqAlgebra<SEQ,Object,Integer,Boolean> implements PointAlgebra<SEQ> {
    /**
     * Constructs the algebra of a given sequence sort.
     * @param sort the sequence sort
     * @param pointValue the single value of the algebra
     */
    private PointSeqAlgebra(Sort sort, SEQ pointValue) {
        super(sort, "p");
        this.pointValue = pointValue;
    }

    @Override
    public Integer size(SEQ arg) {
        return PointIntAlgebra.singleInt;
    }

    @Override
    public Object at(SEQ arg0, Integer arg1) {
        return ((PointAlgebra<?>) getElementAlgebra()).getPointValue();
    }

    @Override
    public SEQ seqOf(List<Object> arg) {
        return this.pointValue;
    }

    @Override
    public SEQ append(SEQ arg0, Object arg1) {
        return this.pointValue;
    }

    @Override
    public SEQ replace(SEQ arg0, Integer arg1, Object arg2) {
        return this.pointValue;
    }

    @Override
    public SEQ concat(SEQ arg0, SEQ arg1) {
        return this.pointValue;
    }

    @Override
    public Boolean eq(SEQ arg0, SEQ arg1) {
        return PointBoolAlgebra.singleBool;
    }

    @Override
    public Boolean neq(SEQ arg0, SEQ arg1) {
        return PointBoolAlgebra.singleBool;
    }

    @Override
    public AlgebraFamily getFamily() {
        return AlgebraFamily.POINT;
    }

    @Override
    public boolean isValidValue(Object value) {
        return value == this.pointValue;
    }

    @Override
    public Expression toValidTerm(Object value) {
        // the default value of a sequence sort is the empty sequence
        return getSort().getDefaultValue();
    }

    @Override
    public String toValidSymbol(Object value) {
        return getSort().getDefaultValue().getSymbol();
    }

    @Override
    public Object toJavaValue(Object value) {
        return this.pointValue;
    }

    @Override
    public SEQ toValueFromConstant(Constant constant) {
        return this.pointValue;
    }

    @Override
    public SEQ toValueFromJava(Object value) {
        return this.pointValue;
    }

    @Override
    public SEQ getPointValue() {
        return this.pointValue;
    }

    /** The single value of this algebra. */
    private final SEQ pointValue;

    /** The algebra of the sequences of integers. */
    public static final PointSeqAlgebra<IntSeq> INTSEQ
        = new PointSeqAlgebra<>(Sort.INTSEQ, IntSeq.of());

    /** The algebra of the sequences of reals. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final PointSeqAlgebra<RealSeq> REALSEQ
        = new PointSeqAlgebra<>(Sort.REALSEQ, RealSeq.of());

    /** The algebra of the sequences of strings. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final PointSeqAlgebra<StringSeq> STRINGSEQ
        = new PointSeqAlgebra<>(Sort.STRINGSEQ, StringSeq.of());

    /** The algebra of the sequences of booleans. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final PointSeqAlgebra<BoolSeq> BOOLSEQ
        = new PointSeqAlgebra<>(Sort.BOOLSEQ, BoolSeq.of());

    /** The algebra of the sequences of user values, whose value is a list, as in the
     * other families, which have no sequence type for them (see {@link UserSeqAlgebra}). */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final PointSeqAlgebra<List<Object>> USERSEQ
        = new PointSeqAlgebra<>(Sort.USERSEQ, List.of());
}
