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

import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.annotation.UserSeq;
import nl.utwente.groove.annotation.UserType;
import nl.utwente.groove.util.AIGenerated;

/**
 * User type with operations whose outcomes are not proper values: user code can return
 * {@code null}, or a record with a {@code null} component, which the rules and graphs
 * never give rise to.
 * @param text the text of this value
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@UserType
public record UserTypeChecked(@Nullable String text) {
    /** Returns this value, which is a proper one. */
    @UserOperation
    public UserTypeChecked sameChecked() {
        return this;
    }

    /** Returns a value with a {@code null} component. */
    @UserOperation
    public UserTypeChecked nullComponent() {
        return new UserTypeChecked(null);
    }

    /** Returns a sequence of this value and one with a {@code null} component (gh #942). */
    @UserOperation
    public UserSeq<UserTypeChecked> withNullComponent() {
        return UserSeq.of(UserTypeChecked.class, this, new UserTypeChecked(null));
    }

    /** Returns {@code null} rather than a string. */
    @UserOperation
    public @Nullable String nullString() {
        return null;
    }
}
