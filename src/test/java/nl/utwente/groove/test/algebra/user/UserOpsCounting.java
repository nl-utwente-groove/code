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

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.annotation.UserOperation;
import nl.utwente.groove.util.AIGenerated;

/**
 * Class with a user operation that counts its own invocations, to test how often
 * an operation is invoked. The operation is not determinate, though it is not
 * declared to be indeterminate.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class UserOpsCounting {
    /** Returns the number of times this operation has been invoked since the last
     * {@link #reset()}, this invocation included.
     */
    @UserOperation
    static public int count() {
        calls++;
        return calls;
    }

    /** Sets the number of invocations back to zero. */
    static public void reset() {
        calls = 0;
    }

    /** The number of invocations of {@link #count()} since the last {@link #reset()}. */
    static private int calls;
}
