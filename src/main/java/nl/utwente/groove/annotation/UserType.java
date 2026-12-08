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

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Annotation for records that serve as user types.
 * The record thus annotated should be public, and its components should be of type
 * int, double, boolean or String, or a sequence of values of one of those types:
 * an {@link IntSeq}, {@link RealSeq}, {@link BoolSeq} or {@link StringSeq}.
 * The record gives rise to a constructor operation
 * named after the record, and for each component an accessor operation named after
 * the component.
 * <p>
 * For a sequence-valued component {@code c},
 * <ul>
 * <li> if it is the last component, the constructor operation takes the elements
 * of the sequence as trailing arguments, any number of them, or the sequence itself
 * as the one argument in that position; a constant of the type is written and
 * printed with the elements as trailing arguments;
 * <li> if it is not the last component, the constructor operation takes the sequence
 * as one argument;
 * <li> next to the accessor {@code c}, which yields the sequence, there are two
 * more operations: {@code cAt}, which takes
 * a value of the user type and a position (counting from 0) and yields the element
 * at that position, or an error value if there is none; and {@code cSize}, which
 * yields the number of elements.
 * </ul>
 * Methods of the record annotated with {@link UserOperation} are operations as well.
 * <p>
 * The names of these operations are unique among all user classes of a grammar,
 * with one exception: user types that implement a {@link UserInterface}-annotated
 * interface share the operations declared there, which they implement by a component
 * or method of that name.
 * <p>
 * A value of the type is written, saved and shown as a call of the constructor operation
 * with constant arguments. A method of the record annotated with {@link UserDisplay}
 * yields a shorter string by which the state display shows the value instead.
 * @author Arend Rensink
 * @version $Revision$
 */
@Retention(RUNTIME)
@Target(TYPE)
public @interface UserType {
    // empty
}
