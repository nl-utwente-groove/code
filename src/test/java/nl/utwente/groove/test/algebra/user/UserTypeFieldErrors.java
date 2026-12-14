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
 * User type with members that are wrongly declared a field, which only an
 * operation of a user interface can be (gh #951): a method, a static method,
 * a component through its annotation and a component through its explicitly
 * declared accessor, which implements an operation of {@link UserSized};
 * and it implements the field {@code weight} of {@link UserSized} by a method
 * rather than by a component.
 * @param load the load, whose accessor is annotated as a field
 * @param volume the volume, whose explicitly declared accessor is annotated as a field
 * @author Arend Rensink
 * @version $Revision$
 */
@UserType
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public record UserTypeFieldErrors(@UserOperation(field = true) int load, int volume)
    implements UserSized {
    /** A method of a user type cannot be declared a field. */
    @UserOperation(field = true)
    public int doubled() {
        return 2 * load();
    }

    /** A static method cannot be declared a field. */
    @UserOperation(field = true)
    static public int fixed() {
        return 0;
    }

    /** The accessor of a component cannot be declared a field. */
    @Override
    @UserOperation(field = true)
    public int volume() {
        return this.volume;
    }

    /** The field of the user interface has to be a component. */
    @Override
    public int weight() {
        return load() + 1;
    }
}
