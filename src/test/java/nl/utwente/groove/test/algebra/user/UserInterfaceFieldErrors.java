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

import nl.utwente.groove.annotation.UserField;
import nl.utwente.groove.annotation.UserInterface;
import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.util.AIGenerated;

/**
 * Erroneous user interface: it declares operations a field that cannot be one
 * (gh #951): one with a parameter, one that is annotated with {@link UserOperation}
 * as well, one with a default implementation, a static one, and one that re-declares an operation of
 * {@link UserSized} that is not a field.
 * @author Arend Rensink
 * @version $Revision$
 */
@UserInterface
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public interface UserInterfaceFieldErrors extends UserSized {
    /** A field cannot have a parameter. */
    @UserField
    int scaled(int factor);

    /** A field is not annotated with {@link UserOperation} as well. */
    @UserField
    @UserOperation(indeterminate = true)
    int guessed();

    /** A field cannot be computed. */
    @UserField
    default int computed() {
        return 0;
    }

    /** A field cannot be static. */
    @UserField
    static int fixed() {
        return 0;
    }

    /** The operation of the user interface it extends is not a field. */
    @Override
    @UserField
    int volume();
}
