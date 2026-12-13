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

import java.util.ArrayList;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.util.AIGenerated;

/**
 * Fixture class for user operations on sequences of stacks and of named values,
 * on which the declared element types of sequences of user values are tested (gh #942).
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class UserOpsStackSeq {
    /** Returns a given number of stacks without items, named {@code s0}, {@code s1}, and so on. */
    @UserOperation
    static public UserSeq<UserTypeStack> stacks(int count) {
        var result = new ArrayList<UserTypeStack>();
        for (int i = 0; i < count; i++) {
            result.add(new UserTypeStack("s" + i, IntSeq.of()));
        }
        return UserSeq.copyOf(UserTypeStack.class, result);
    }

    /** Returns the number of items of any number of stacks, taken together. */
    @UserOperation
    static public int depth(UserSeq<UserTypeStack> stacks) {
        int result = 0;
        for (int i = 0; i < stacks.size(); i++) {
            result += stacks.get(i).items().size();
        }
        return result;
    }

    /** Returns the stack at a given position of a sequence of stacks. */
    @UserOperation
    static public UserTypeStack stackAt(UserSeq<UserTypeStack> stacks, int index) {
        return stacks.get(index);
    }

    /** Returns the number of named values of a sequence whose name has at least
     * a given length. */
    @UserOperation
    static public int longNames(UserSeq<UserNamed> named, int length) {
        int result = 0;
        for (int i = 0; i < named.size(); i++) {
            if (named.get(i).name().length() >= length) {
                result++;
            }
        }
        return result;
    }
}
