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

import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserType;
import nl.utwente.groove.util.AIGenerated;

/**
 * User type with operations that are wrongly declared a field (gh #951): one that
 * has a parameter, one that is indeterminate, one that is static, and one that
 * implements an operation of {@link UserSized} that is not a field.
 * @param weight the weight, which implements the field of the user interface
 * @author Arend Rensink
 * @version $Revision$
 */
@UserType
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public record UserTypeFieldErrors(int weight) implements UserSized {
    /** A field cannot have a parameter. */
    @UserOperation(field = true)
    public int scaled(int factor) {
        return weight() * factor;
    }

    /** A field cannot be indeterminate. */
    @UserOperation(field = true, indeterminate = true)
    public int guessed() {
        return weight();
    }

    /** A field cannot be static. */
    @UserOperation(field = true)
    static public int fixed() {
        return 0;
    }

    /** The operation of the user interface is not a field. */
    @Override
    @UserOperation(field = true)
    public int volume() {
        return 1;
    }
}
