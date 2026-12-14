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

/**
 * Annotation for a user-defined algebraic operation.
 * The method thus annotated should be public, and either static or a non-static method
 * of a {@link UserType}-annotated record or {@link UserInterface}-annotated interface;
 * in the latter cases the operation takes the record value as its first argument,
 * before the parameters of the method.
 * The name of an operation is unique among all user classes of a grammar. User types
 * share an operation by implementing a user interface that declares it; the method
 * of the user type that implements it need not be annotated.
 * The method should only have parameters
 * and return type int, double, boolean or String, a sequence of values of one of
 * those types (an {@link IntSeq}, {@link RealSeq}, {@link BoolSeq} or {@link StringSeq}),
 * or a {@link UserType}-annotated record class or {@link UserInterface}-annotated interface.
 * A collection return type is not allowed: an operation yields a single value.
 * If the last parameter is a sequence, the operation is called with the elements
 * of the sequence as trailing arguments, any number of them; or, for a sequence
 * of values of a system sort, with the sequence itself as the one argument in that position.
 * The last parameter may also be a {@link UserSeq} of a user type or user interface,
 * for which only the trailing arguments exist.
 * A sequence parameter in another position takes the sequence as one argument.
 * <p>
 * An operation of a user type or user interface is called on its value, as in
 * {@code s.push(1)}; one that is declared a {@linkplain #field() field} is written
 * without parentheses, as in {@code s.name} (gh #951).
 * @author Arend Rensink
 * @version $Revision$
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface UserOperation {
    /** Flag indicating if this is an indeterminate operation. */
    boolean indeterminate() default false;

    /** Flag indicating that this operation is a field of the value it is called
     * on, which is written without parentheses: {@code v.name} rather than
     * {@code v.name()}. This is for a non-static method without parameters of a
     * {@link UserType}-annotated record or {@link UserInterface}-annotated interface,
     * and is not combined with {@link #indeterminate()}.
     * <p>
     * A component of a user type is a field without this flag. The flag is meant for
     * an operation of a user interface that stands for a field of the user types that
     * implement it, which they may do by a component or by a method; and for a method
     * of a user type that computes what could have been a component.
     * A component or method that implements an operation of a user interface is a
     * field precisely if the user interface declares it to be one.
     */
    boolean field() default false;
}
