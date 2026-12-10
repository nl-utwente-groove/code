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

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.annotation.UserType;
import nl.utwente.groove.util.AIGenerated;

/**
 * User type with an operation that takes a sequence of user values in another
 * position than the last, after the receiving object, and one that implements an
 * operation of a user interface that yields such a sequence (gh #942).
 * @author Arend Rensink
 * @version $Revision$
 */
@UserType
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public record UserTypeRoster(@NonNull String name) implements UserNamed, UserGroup {
    /** A roster on its own has itself as its only member. */
    @Override
    @UserOperation
    public UserSeq<UserNamed> members() {
        return UserSeq.of(UserNamed.class, this);
    }

    /** Returns the first position, at or after a given one, of a value with the name
     * of this roster in a sequence of named values, or -1 if there is none. */
    @UserOperation
    public int indexIn(UserSeq<UserNamed> members, int from) {
        for (int i = Math.max(from, 0); i < members.size(); i++) {
            if (members.get(i).name().equals(name())) {
                return i;
            }
        }
        return -1;
    }
}
