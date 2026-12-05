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
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.util.AIGenerated;

/**
 * Immutable sequence of values of an algebra, tagged with the sequence sort it is a
 * value of (gh #942).
 * This is the value of a sequence sort in an algebra family whose values of the
 * element sorts are not the Java ones, so that the sequence types in
 * {@link nl.utwente.groove.annotation} cannot hold them.
 * Two sequences are equal if they are of the same sort and hold equal elements
 * in the same order; the sort keeps the empty sequences of the sorts apart.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public final class ValueSeq {
    /**
     * Constructs a sequence of a given sort with given elements.
     * @param sort the sequence sort
     * @param elems the elements, which are valid values of the element sort; they are copied
     */
    ValueSeq(Sort sort, List<?> elems) {
        assert sort.isSequence();
        this.sort = sort;
        this.elems = List.copyOf(elems);
    }

    /** Returns the sequence sort that this is a value of. */
    public Sort getSort() {
        return this.sort;
    }

    private final Sort sort;

    /** Returns the elements, as an unmodifiable list. */
    public List<Object> getElems() {
        return this.elems;
    }

    private final List<Object> elems;

    /** Returns the number of elements. */
    public int size() {
        return this.elems.size();
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        return this == obj || obj instanceof ValueSeq other && this.sort == other.sort
            && this.elems.equals(other.elems);
    }

    @Override
    public int hashCode() {
        if (this.hashCode == 0) {
            // the ordinal rather than the hash code of the sort, which differs from run to run
            int result = 31 * this.elems.hashCode() + this.sort.ordinal();
            this.hashCode = result == 0
                ? 1
                : result;
        }
        return this.hashCode;
    }

    /** The cached hash code, or 0 if it has not yet been computed. */
    private int hashCode;

    @Override
    public String toString() {
        return this.elems.toString();
    }
}
