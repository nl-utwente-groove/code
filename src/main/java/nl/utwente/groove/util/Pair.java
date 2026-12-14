/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2023
 * University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 *
 * $Id$
 */
package nl.utwente.groove.util;

import java.util.Objects;

import org.eclipse.jdt.annotation.NonNullByDefault;

/**
 * Implements a generic immutable pair of values.
 * @param <T> type of the first value
 * @param <U> type of the second value
 * @param one the first value of the pair
 * @param two the second value of the pair
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
public record Pair<T,U>(T one, U two) {
    /**
     * This implementation fixes the combination of the hash codes of the {@link #one()} and
     * {@link #two()} fields, which the generated method leaves unspecified.
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(this.one) ^ (Objects.hashCode(this.two) << 1);
    }

    @Override
    public String toString() {
        return String.format("<%s,%s>", this.one, this.two);
    }

    /**
     * Factory method for generically creating typed pairs.
     * @param <TT> type capture of the first parameter
     * @param <UU> type capture of the second parameter
     * @param one first element of the new pair
     * @param two second element of the new pair
     * @return a new typed pair for with the given values
     */
    public static <TT,UU> Pair<TT,UU> newPair(TT one, UU two) {
        return new Pair<>(one, two);
    }
}
