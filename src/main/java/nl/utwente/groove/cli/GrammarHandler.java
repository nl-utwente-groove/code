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
package nl.utwente.groove.cli;

import nl.utwente.groove.util.FileType;

/**
 * Option handler that adds a {@code .gps} extension to a directory name,
 * if the directory has no extension and does not exist.
 */
public class GrammarHandler extends DirectoryHandler {
    /** Required constructor. */
    public GrammarHandler() {
        super(FileType.GRAMMAR);
    }

    /** Meta-variable for the grammar argument. */
    public static final String META_VAR = "grammar";
    /** Usage message of the grammar argument. */
    public static final String USAGE =
        "Grammar location (default extension .gps)";

    /** Name of the option for the grammar in the context of which a graph is shown or rendered. */
    public static final String CONTEXT_NAME = "-g";
    /** Long name of the option for the grammar in the context of which a graph is shown or
     * rendered. */
    public static final String CONTEXT_LONG_NAME = "--grammar";
    /** Usage message of the option for the grammar in the context of which a graph is shown or
     * rendered. */
    public static final String CONTEXT_USAGE
        = "Grammar (default extension .gps) in the context of which the input is interpreted, "
            + "regardless of where the input is stored. "
            + "By default, this is the grammar that contains the input, if any. "
            + "Can also be given as " + CONTEXT_LONG_NAME;
}
