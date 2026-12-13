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

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;

/**
 * Term algebra of a sequence sort.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public final class TermSeqAlgebra
    extends SeqAlgebra<Expression,Expression,Expression,Expression> {
    /** Constructs the algebra of a given sequence sort. */
    private TermSeqAlgebra(Sort sort) {
        super(sort, "t");
    }

    @Override
    public Expression size(Expression arg) {
        return newTerm("size", arg);
    }

    @Override
    public Expression at(Expression arg0, Expression arg1) {
        return newTerm("at", arg0, arg1);
    }

    /**
     * Yields the bracket expression of the given terms, which is the constant
     * if all of them are constants: a sequence constant is the sequence of its elements.
     */
    @Override
    public Expression seqOf(List<Expression> arg) {
        return CallExpr.newSeq(false, getSort(), arg);
    }

    @Override
    public Expression append(Expression arg0, Expression arg1) {
        return newTerm("append", arg0, arg1);
    }

    @Override
    public Expression replace(Expression arg0, Expression arg1, Expression arg2) {
        return newTerm("replace", arg0, arg1, arg2);
    }

    @Override
    public Expression concat(Expression arg0, Expression arg1) {
        return newTerm("concat", arg0, arg1);
    }

    @Override
    public Expression eq(Expression arg0, Expression arg1) {
        return newTerm("eq", arg0, arg1);
    }

    @Override
    public Expression neq(Expression arg0, Expression arg1) {
        return newTerm("neq", arg0, arg1);
    }

    /** Returns the application of the operator of this sort with a given name to given arguments. */
    private Expression newTerm(String opName, Expression... args) {
        var op = getSort().getOperator(opName);
        assert op != null; // the names are those of the operators of every sequence sort
        return op.newTerm(args);
    }

    @Override
    public AlgebraFamily getFamily() {
        return AlgebraFamily.TERM;
    }

    @Override
    public boolean isValidValue(Object value) {
        return value instanceof Expression expr && expr.getSort() == getSort();
    }

    @Override
    public String toValidSymbol(Object value) {
        return ((Expression) value).toDisplayString();
    }

    @Override
    public Expression toValidTerm(Object value) {
        return (Expression) value;
    }

    @Override
    public Expression toValueFromConstant(Constant constant) {
        return constant;
    }

    /**
     * Returns the constant for a Java value of the sequence sort. For the sequences of
     * user values, that is either a value of the default family (see {@link UserSeqAlgebra})
     * or a {@link UserSeq}, and the elements are user constants
     * (see {@link JavaUserAlgebra#toConstant(Object)}).
     */
    @Override
    public Expression toValueFromJava(Object value) throws IllegalArgumentException {
        if (getSort() == Sort.USERSEQ) {
            var elems = new ArrayList<Constant>();
            for (var elem : UserSeqAlgebra.DEFAULT.toValueFromJava(value)) {
                elems.add(JavaUserAlgebra.DEFAULT.toConstant(elem));
            }
            return Constant.instance(getSort(), elems);
        }
        if (!(value instanceof Seq<?> seq) || !JavaSeqAlgebra.isSeq(getSort(), value)) {
            throw Exceptions
                .illegalArg("Native %s type is not %s", getSort(),
                            value.getClass().getSimpleName());
        }
        var elementAlgebra = getElementAlgebra();
        var elems = new ArrayList<Constant>();
        for (int i = 0; i < seq.size(); i++) {
            // the term for a Java value of a system sort is a constant
            elems.add((Constant) elementAlgebra.toValueFromJava(seq.value(i)));
        }
        return Constant.instance(getSort(), elems);
    }

    @Override
    public Object toJavaValue(Object value) {
        if (value instanceof Expression expr) {
            return AlgebraFamily.DEFAULT.toValue(expr);
        } else {
            assert value instanceof ErrorValue;
            return value;
        }
    }

    /** The algebra of the sequences of integers. */
    public static final TermSeqAlgebra INTSEQ = new TermSeqAlgebra(Sort.INTSEQ);

    /** The algebra of the sequences of reals. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final TermSeqAlgebra REALSEQ = new TermSeqAlgebra(Sort.REALSEQ);

    /** The algebra of the sequences of strings. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final TermSeqAlgebra STRINGSEQ = new TermSeqAlgebra(Sort.STRINGSEQ);

    /** The algebra of the sequences of booleans. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final TermSeqAlgebra BOOLSEQ = new TermSeqAlgebra(Sort.BOOLSEQ);

    /** The algebra of the sequences of user values. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static final TermSeqAlgebra USERSEQ = new TermSeqAlgebra(Sort.USERSEQ);
}
