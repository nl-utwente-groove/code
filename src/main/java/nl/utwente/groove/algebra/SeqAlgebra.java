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
import nl.utwente.groove.util.Exceptions;

/**
 * Abstract superclass of the algebras of the sequence sorts (gh #942).
 * There is one subclass per algebra family, of which there is an instance per
 * sequence sort: the algebra is written over the algebra of the elements in its family,
 * so that nothing in it depends on the sort of the elements.
 * For that reason the algebra of a sequence sort does not extend the signature of that
 * sort, as the algebras of the other sorts do; the operators it has to implement,
 * which are the same for every sequence sort, are declared here instead.
 * @param <SEQ> The representation type of the sequences
 * @param <ELEM> The representation type of the elements
 * @param <INT> The representation type of the integer algebra
 * @param <BOOL> The representation type of the boolean algebra
 * @see Sort#isSequence()
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public abstract sealed class SeqAlgebra<SEQ,ELEM,INT,BOOL>
    implements GSignature<SEQ,ELEM,INT,Void,BOOL,Void>, Algebra<SEQ>
    permits AbstractSeqAlgebra, PointSeqAlgebra, TermSeqAlgebra {
    /**
     * Constructs the algebra of a given sequence sort.
     * @param sort the sequence sort
     * @param prefix the prefix that turns the name of the sort into the name of the algebra
     */
    SeqAlgebra(Sort sort, String prefix) {
        assert sort.isSequence();
        this.sort = sort;
        this.name = prefix + sort.getName();
    }

    @Override
    public abstract INT size(SEQ arg);

    @Override
    public abstract ELEM at(SEQ arg0, INT arg1);

    @Override
    public abstract SEQ append(SEQ arg0, ELEM arg1);

    @Override
    public abstract SEQ seqOf(List<ELEM> arg);

    @Override
    public abstract SEQ replace(SEQ arg0, INT arg1, ELEM arg2);

    @Override
    public abstract SEQ concat(SEQ arg0, SEQ arg1);

    @Override
    public abstract BOOL eq(SEQ arg0, SEQ arg1);

    @Override
    public abstract BOOL neq(SEQ arg0, SEQ arg1);

    /**
     * This enumerator is not computed by the algebra, in any family.
     * An enumerator yields a set of values to the matcher, which would lose the
     * elements that occur more than once; a call is instead replaced, when the rule
     * is normalised, by {@link #at(Object, Object)} over the range of the positions
     * (see {@link nl.utwente.groove.grammar.aspect.NormalAspectGraph}).
     * The method is here because every operator of a signature has one.
     * @throws UnsupportedOperationException always
     */
    @Override
    public final Set<ELEM> elems(SEQ arg) throws UnsupportedOperationException {
        throw Exceptions
            .unsupportedOp("Enumerator 'elems' of sort %s is matched per position, not computed",
                           getSort());
    }

    @Override
    public final Sort getSort() {
        return this.sort;
    }

    /** The sequence sort of this algebra. */
    private final Sort sort;

    @Override
    public final String getName() {
        return this.name;
    }

    /** The name of this algebra. */
    private final String name;

    /** Returns the sort of the elements of the sequences. */
    public final Sort getElementSort() {
        var result = this.sort.getElementSort();
        assert result != null; // this is the algebra of a sequence sort
        return result;
    }

    /**
     * Returns the algebra of the elements, which is the one for the element sort
     * in the family of this algebra.
     * It is looked up when first needed, since the algebras are created while their
     * family is.
     */
    protected final Algebra<?> getElementAlgebra() {
        var result = this.elementAlgebra;
        if (result == null) {
            this.elementAlgebra = result = getFamily().getAlgebra(getElementSort());
        }
        return result;
    }

    /** The algebra of the elements, once it has been looked up. */
    private @Nullable Algebra<?> elementAlgebra;

    @Override
    public String toString() {
        return getName();
    }
}
