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

import java.util.ArrayList;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.annotation.IntSeq;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.util.AIGenerated;

/**
 * User operations with sequences of user values in any position (gh #942): as a
 * parameter that is not the last, as the result, and as the variable argument tail,
 * which can also be given as a whole.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public class UserOpsUserSeq {
    /** Returns a given number of polynomials without coefficients, named {@code p0}, {@code p1}, and so on. */
    @UserOperation
    static public UserSeq<UserTypePoly> polys(int count) {
        var result = new ArrayList<UserTypePoly>();
        for (int i = 0; i < count; i++) {
            result.add(new UserTypePoly("p" + i, IntSeq.of()));
        }
        return UserSeq.copyOf(UserTypePoly.class, result);
    }

    /** Returns the number of coefficients of the polynomial at a given position of a sequence. */
    @UserOperation
    static public int coeffCountAt(UserSeq<UserTypePoly> polys, int index) {
        return polys.get(index).coeffs().size();
    }

    /** Returns any number of polynomials in reverse order. */
    @UserOperation
    static public UserSeq<UserTypePoly> reversed(UserSeq<UserTypePoly> polys) {
        var result = new ArrayList<UserTypePoly>();
        for (int i = polys.size() - 1; i >= 0; i--) {
            result.add(polys.get(i));
        }
        return UserSeq.copyOf(UserTypePoly.class, result);
    }

    /** Returns a sequence of a named value that is not of a user type, which the
     * sequence allows, since its element type is a user interface. */
    @UserOperation
    static public UserSeq<UserNamed> stranger() {
        UserNamed stranger = () -> "stranger";
        return UserSeq.of(UserNamed.class, stranger);
    }

    /** Returns a sequence of named values extended by any number of further ones. */
    @UserOperation
    static public UserSeq<UserNamed> extend(UserSeq<UserNamed> named, UserSeq<UserNamed> more) {
        var result = named;
        for (int i = 0; i < more.size(); i++) {
            result = result.append(more.get(i));
        }
        return result;
    }

    /** Returns a named value of a user type that is not among the user classes
     * which the tests load next to this one. */
    @UserOperation
    static public UserNamed outsider() {
        return new UserTypeCounter("c", 1);
    }

    /** Returns a sequence of a named value of a user type that is not among the
     * user classes which the tests load next to this one. */
    @UserOperation
    static public UserSeq<UserNamed> outsiders() {
        return UserSeq.of(UserNamed.class, new UserTypeCounter("c", 1));
    }
}
