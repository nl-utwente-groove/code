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
package nl.utwente.groove.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import nl.utwente.groove.util.AIGenerated;

/**
 * Annotation declaring an operation of a {@link UserInterface}-annotated interface
 * a field (gh #951): a promise that every user type implementing the interface has the
 * value as a component (a record component of that name). That is why it can be
 * written as a field, {@code v.name}, for any value {@code v} of the interface;
 * an operation annotated with {@link UserOperation} instead is written {@code v.name()}.
 * The method thus annotated is a user operation without also being annotated with
 * {@link UserOperation}; the two annotations are not combined, so a field is never
 * indeterminate.
 * The annotation is only for an abstract, non-static method of a user interface without
 * parameters. A component of a {@link UserType} is a field without it.
 * @author Arend Rensink
 * @version $Revision$
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@AIGenerated("Claude Opus 5.5, 2026-12")
public @interface UserField {
    // empty
}
