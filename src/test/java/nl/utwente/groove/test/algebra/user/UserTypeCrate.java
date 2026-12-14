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
 * User type that implements both operations of {@link UserSized} by a method
 * (gh #951), and has a computed field of its own.
 * @param load the load of the crate
 * @author Arend Rensink
 * @version $Revision$
 */
@UserType
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public record UserTypeCrate(int load) implements UserSized {
    /** The weight is that of the load and the crate itself. */
    @Override
    public int weight() {
        return load() + 1;
    }

    /** The volume does not depend on the load. */
    @Override
    @UserOperation
    public int volume() {
        return 8;
    }

    /** Returns half the load: a field that is computed. */
    @UserOperation(field = true)
    public int halfLoad() {
        return load() / 2;
    }
}
