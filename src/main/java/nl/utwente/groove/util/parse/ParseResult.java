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
package nl.utwente.groove.util.parse;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.util.AIGenerated;

/**
 * Result of parsing a prefix of an input string:
 * the parsed content together with the part of the input that is left.
 * @param <C> type of the parsed content
 * @param content the content parsed from the prefix of the input
 * @param rest the remainder of the input, after the parsed prefix
 * @author Arend Rensink
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public record ParseResult<C>(C content, String rest) {
    // no members beyond the components
}
