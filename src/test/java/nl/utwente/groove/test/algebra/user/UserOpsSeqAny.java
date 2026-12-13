/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2026 University of Twente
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
package nl.utwente.groove.test.algebra.user;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.annotation.BoolSeq;
import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.RealSeq;
import nl.utwente.groove.annotation.StringSeq;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.util.AIGenerated;

/**
 * User operations with sequences of a system sort in other positions than the last
 * parameter: as a parameter followed by others, and as the result (gh #942).
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public class UserOpsSeqAny {
    /** Returns the element of a sequence at a given position: a sequence as first parameter. */
    @UserOperation
    static public int pick(IntSeq values, int index) {
        return values.get(index);
    }

    /** Returns the first {@code n} even numbers, starting at 0: a sequence as result. */
    @UserOperation
    static public IntSeq evens(int n) {
        var result = new int[Math.max(n, 0)];
        for (int i = 0; i < result.length; i++) {
            result[i] = 2 * i;
        }
        return IntSeq.of(result);
    }

    /** Concatenates two sequences: a sequence parameter before a sequence tail,
     * and a sequence as result.
     */
    @UserOperation
    static public IntSeq merge(IntSeq first, IntSeq second) {
        var result = new int[first.size() + second.size()];
        System.arraycopy(first.toArray(), 0, result, 0, first.size());
        System.arraycopy(second.toArray(), 0, result, first.size(), second.size());
        return IntSeq.of(result);
    }

    /** Halves every element of a sequence of reals. */
    @UserOperation
    static public RealSeq halves(RealSeq values) {
        var result = values.toArray();
        for (int i = 0; i < result.length; i++) {
            result[i] = result[i] / 2;
        }
        return RealSeq.of(result);
    }

    /** Splits a text at its commas. */
    @UserOperation
    static public StringSeq split(String text) {
        return StringSeq.of(text.split(",", -1));
    }

    /** Negates every element of a sequence of booleans. */
    @UserOperation
    static public BoolSeq flip(BoolSeq flags) {
        var result = flags.toArray();
        for (int i = 0; i < result.length; i++) {
            result[i] = !result[i];
        }
        return BoolSeq.of(result);
    }
}
