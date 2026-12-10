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
package nl.utwente.groove.test.algebra.user;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.util.AIGenerated;

/**
 * User operations that use a sequence type where it is not allowed. A sequence of
 * a system sort is allowed in any position (gh #942; see {@link UserOpsSeqAny}), and so
 * is a sequence of user values (see {@link UserOpsUserSeq}), if it states the type of its
 * elements and that is a user type or user interface.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-11")
public class UserOpsSeqErrors {
    /** A sequence of user values as the result, with a system sort as element type. */
    @UserOperation
    static public UserSeq<String> stringsResult(int count) {
        return UserSeq.of(String.class, "x".repeat(count));
    }

    /** A sequence of user values as the result, without the type of its elements. */
    @UserOperation
    @SuppressWarnings("rawtypes")
    static public UserSeq untypedResult(int count) {
        return UserSeq.of(String.class, "x".repeat(count));
    }

    /** A sequence of user values as a parameter that is not the last,
     * with a system sort as element type. */
    @UserOperation
    static public int stringsFirst(UserSeq<String> values, int index) {
        return values.get(index).length();
    }

    /** A sequence that is not one of a system sort as the result. */
    @UserOperation
    static public Seq<Integer> rawResult(IntSeq values) {
        return values;
    }

    /** A sequence of user values that does not state the type of its elements. */
    @UserOperation
    @SuppressWarnings("rawtypes")
    static public int untyped(UserSeq values) {
        return values.size();
    }

    /** A sequence of user values whose element type is a type variable. */
    @UserOperation
    static public <T extends UserNamed> int generic(UserSeq<T> values) {
        return values.size();
    }

    /** A sequence of user values with a system sort as element type. */
    @UserOperation
    static public int strings(UserSeq<String> values) {
        return values.size();
    }
}
