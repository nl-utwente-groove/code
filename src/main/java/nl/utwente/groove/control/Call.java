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
package nl.utwente.groove.control;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.syntax.Variable;
import nl.utwente.groove.grammar.Callable;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.Signature;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Strings;

/**
 * Call of a callable unit.
 * Two calls are equal if they have the same unit and arguments,
 * irrespective of whether the arguments are explicit (see {@link #hasExplicitArgs()}).
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
public final class Call implements Comparable<Call> {
    /**
     * Constructs a call of a given unit, with arguments.
     */
    private Call(Callable unit, List<? extends CtrlArg> args, boolean explicitArgs) {
        assert args != null;
        this.unit = unit;
        this.args = args;
        this.explicitArgs = explicitArgs;
    }

    /**
     * Constructs a call of a given unit, with (non-{@code null}) arguments.
     */
    public Call(Callable unit, List<? extends CtrlArg> args) {
        this(unit, args, true);
    }

    /**
     * Constructs a call of a given unit, without arguments.
     * This will construct wildcard arguments for the call.
     */
    public Call(Callable unit) {
        this(unit, createWildArgs(unit.getSignature()), false);
    }

    /** Indicates if this call has explicit arguments. */
    public boolean hasExplicitArgs() {
        return this.explicitArgs;
    }

    private final boolean explicitArgs;

    /** Returns the called unit. */
    public Callable getUnit() {
        return this.unit;
    }

    private final Callable unit;

    /** Returns the called unit, cast to a {@link Rule}. */
    public Rule getRule() {
        return (Rule) this.unit;
    }

    /** Returns the list of arguments. */
    public List<? extends CtrlArg> getArgs() {
        return this.args;
    }

    private final List<? extends CtrlArg> args;

    /** Indicates if this switch has any output variables. */
    public boolean hasOutVars() {
        return !getOutVars().isEmpty();
    }

    /** Returns the mapping of output variables to argument positions of this call. */
    public Map<CtrlVar,@Nullable Integer> getOutVars() {
        var result = this.outVars;
        if (result == null) {
            initVars();
            result = this.outVars;
            assert result != null;
        }
        return result;
    }

    private @Nullable Map<CtrlVar,@Nullable Integer> outVars;

    /** Returns the mapping of input variables to argument positions of this call. */
    public Map<CtrlVar,@Nullable Integer> getInVars() {
        var result = this.inVars;
        if (result == null) {
            initVars();
            result = this.inVars;
            assert result != null;
        }
        return result;
    }

    private @Nullable Map<CtrlVar,@Nullable Integer> inVars;

    /** Initialises the input and output variables of this call. */
    private void initVars() {
        Map<CtrlVar,@Nullable Integer> outVars = new LinkedHashMap<>();
        Map<CtrlVar,@Nullable Integer> inVars = new LinkedHashMap<>();
        int size = getArgs().size();
        for (int i = 0; i < size; i++) {
            CtrlArg arg = getArgs().get(i);
            if (arg instanceof CtrlArg.Var v) {
                CtrlVar var = v.var();
                if (arg.inOnly()) {
                    inVars.put(var, i);
                } else {
                    assert arg.outOnly();
                    outVars.put(var, i);
                }
            }
        }
        this.outVars = outVars;
        this.inVars = inVars;
    }

    /** Returns a copy of this call in which all data variables are enriched with binding information. */
    public Call bind(java.util.function.Function<Variable,Object> bindMap) {
        var newArgs = getArgs().stream().map(a -> a.bind(bindMap)).toList();
        return new Call(getUnit(), newArgs);
    }

    /**
     * Tests for equality of the unit and the arguments.
     * Whether the arguments are explicit is deliberately left out of the comparison:
     * a call without arguments equals one with explicit wildcard arguments.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) {
            return true;
        }
        return obj instanceof Call other && this.unit.equals(other.unit)
            && this.args.equals(other.args);
    }

    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Override
    public int hashCode() {
        int result = this.hashCode;
        if (result == 0) {
            result = computeHashCode();
            if (result == 0) {
                result = 1;
            }
            this.hashCode = result;
        }
        return result;
    }

    /** Computes the hash code from the unit and the arguments. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private int computeHashCode() {
        return this.unit.hashCode() ^ (this.args.hashCode() << 1);
    }

    /** The lazily computed hash code; 0 means "not yet computed". */
    private int hashCode;

    @Override
    public String toString() {
        return getUnit().getQualName() + Strings.toString(getArgs().toArray(), "(", ")", ", ");
    }

    @Override
    public int compareTo(Call o) {
        int result = getUnit().getQualName().compareTo(o.getUnit().getQualName());
        if (result != 0) {
            return result;
        }
        result = getArgs().size() - o.getArgs().size();
        if (result != 0) {
            return result;
        }
        for (int i = 0; i < getArgs().size(); i++) {
            result = getArgs().get(i).toString().compareTo(o.getArgs().get(i).toString());
            if (result != 0) {
                return result;
            }
        }
        return result;
    }

    private static List<CtrlArg> createWildArgs(Signature<?> sig) {
        int count = sig.size();
        List<CtrlArg> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            result.add(CtrlArg.wild());
        }
        return result;
    }
}
