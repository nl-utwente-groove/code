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
package nl.utwente.groove.algebra.syntax;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.NoNonNull;
import nl.utwente.groove.util.QualName;

/**
 * Mapping from variable names to sorts.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
public class SortMap {
    /** Creates an initially empty typing. */
    public SortMap() {
        this.sortMap = new HashMap<>();
    }

    /** Adds the types of another typing to this one, and returns {@code this}.
     * @throws IllegalArgumentException if the other typing conflicts with this one. */
    public SortMap add(SortMap other) {
        for (Map.Entry<String,Sort> e : other.sortMap.entrySet()) {
            add(e.getKey(), e.getValue());
        }
        for (Map.Entry<String,String> e : other.userTypeMap.entrySet()) {
            setUserType(e.getKey(), e.getValue());
        }
        var otherNodeIds = other.nodeIds;
        if (otherNodeIds != null) {
            addNodeIds(otherNodeIds);
        }
        return this;
    }

    /**
     * Adds identifiers of nodes that have fields to this sort map (gh #951).
     * After this call, the identifiers that were added are the only such nodes
     * (see {@link #hasNodeIds()}); the collection can be empty, for a context without nodes.
     * @param nodeIds the identifiers of nodes that are no values
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void addNodeIds(Collection<String> nodeIds) {
        var myNodeIds = this.nodeIds;
        if (myNodeIds == null) {
            this.nodeIds = myNodeIds = new LinkedHashSet<>();
        }
        myNodeIds.addAll(nodeIds);
    }

    /**
     * Indicates if this sort map knows the nodes that have fields (gh #951).
     * If so, a name that is no such node (see {@link #isNodeId(String)}) and
     * no variable is a field of the node on which the expression stands;
     * if not, the first name of a qualified name is taken to be a node.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean hasNodeIds() {
        return this.nodeIds != null;
    }

    /** Tests if a given name is known to be the identifier of a node that has fields. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isNodeId(String name) {
        var nodeIds = this.nodeIds;
        return nodeIds != null && nodeIds.contains(name);
    }

    /** The identifiers of the nodes that have fields; {@code null} if those are not known. */
    private @Nullable Set<String> nodeIds;

    /** Adds a variable plus sort to this sort map.
     * @throws IllegalArgumentException if variable already occurs with another sort. */
    public void add(String var, Sort sort) {
        Sort oldType = this.sortMap.put(var, sort);
        if (oldType != null && !oldType.equals(sort)) {
            throw Exceptions
                .illegalArg("Variable %s occurs with distinct sorts %s and %s", var, sort, oldType);
        }
    }

    /** Adds a qualified name plus sort to this sort map.
     * @throws IllegalArgumentException if name already occurs with another sort. */
    public void add(QualName var, Sort type) {
        add(var.toString(), type);
    }

    /**
     * Sets the declared user type of a variable in this sort map (gh #944).
     * For a sequence of user values, this is the declared type of its elements (gh #942).
     * @param var a variable that this sort map types as {@link Sort#USER}
     * or {@link Sort#USERSEQ}
     * @param userType the simple name of the user type or user interface that
     * the variable is declared to have; it need not be the name of a loaded one
     * @throws IllegalArgumentException if the variable is not of one of these sorts
     * or already has another declared user type
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public void setUserType(String var, String userType) {
        var sort = this.sortMap.get(var);
        if (sort != Sort.USER && sort != Sort.USERSEQ) {
            throw Exceptions
                .illegalArg("Variable %s with user type %s is not of sort %s or %s", var, userType,
                            Sort.USER, Sort.USERSEQ);
        }
        String oldType = this.userTypeMap.put(var, userType);
        if (oldType != null && !oldType.equals(userType)) {
            throw Exceptions
                .illegalArg("Variable %s occurs with distinct user types %s and %s", var, userType,
                            oldType);
        }
    }

    /**
     * Returns the declared user type of a given variable name (gh #944).
     * @return the simple name of the user type or user interface that {@code varName}
     * is declared to have, or none if it is unknown or has no declared user type
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    public Optional<String> getUserType(String varName) {
        String userType = this.userTypeMap.get(varName);
        return userType == null
            ? Optional.empty()
            : Optional.of(userType);
    }

    /** Removes a variable name from this sort map. */
    public void remove(String var) {
        this.sortMap.remove(var);
        this.userTypeMap.remove(var);
    }

    /** Removes a qualified name from this sort map. */
    public void remove(QualName var) {
        remove(var.toString());
    }

    private final Map<String,Sort> sortMap;

    /** The declared user types of the variables that have one. */
    private final Map<String,String> userTypeMap = new HashMap<>();

    /** Indicates if this typing is empty. */
    public boolean isEmpty() {
        return this.sortMap.isEmpty();
    }

    /** Indicates whether this sort map contains a given variable name. */
    public boolean contains(String varName) {
        return this.sortMap.containsKey(varName);
    }

    /** Indicates whether this sort map contains a given qualified name. */
    public boolean contains(QualName qualName) {
        return contains(qualName.toString());
    }

    /** Returns the entries in the underlying sort map. */
    public Set<Map.Entry<String,Sort>> entrySet() {
        return this.sortMap.entrySet();
    }

    /**
     * Returns the sort associated with a given (non-<code>null</code>) variable name.
     * @param varName the variable name of which the sort is requested
     * @return the sort of {@code varName}, or none if {@code varName} is unknown
     */
    public Optional<Sort> getSort(String varName) {
        Sort sort = this.sortMap.get(varName);
        return sort == null
            ? Optional.empty()
            : Optional.of(sort);
    }

    /**
     * Returns the sort associated with a given (non-<code>null</code>) qualified name.
     * @param qualName the qualified name of which the sort is requested
     * @return the sort of {@code qualName}, or none if {@code qualName} is unknown
     */
    public Optional<Sort> getSort(QualName qualName) {
        Sort sort = this.sortMap.get(qualName.toString());
        return sort == null
            ? Optional.empty()
            : Optional.of(sort);
    }

    /** Returns the variable names typed by this sort map. */
    public Set<String> keySet() {
        return this.sortMap.keySet();
    }

    @Override
    public int hashCode() {
        // sum of entry hashes, as in Map.hashCode, but with deterministic enum hashes
        int result = 0;
        for (var entry : this.sortMap.entrySet()) {
            result += entry.getKey().hashCode() ^ entry.getValue().ordinal();
        }
        return result + this.userTypeMap.hashCode() + Objects.hashCode(this.nodeIds);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SortMap other)) {
            return false;
        }
        if (!this.sortMap.equals(other.sortMap)) {
            return false;
        }
        if (!this.userTypeMap.equals(other.userTypeMap)) {
            return false;
        }
        return Objects.equals(this.nodeIds, other.nodeIds);
    }

    @Override
    public String toString() {
        var result = NoNonNull.toString(this.sortMap);
        return this.userTypeMap.isEmpty()
            ? result
            : result + this.userTypeMap;
    }

    /** Creates an (initially) empty sort map. */
    static public SortMap newInstance() {
        return new SortMap();
    }

    /** Creates a sort map with a single sorted variable. */
    static public SortMap newInstance(String var, Sort sort) {
        SortMap result = new SortMap();
        result.add(var, sort);
        return result;
    }
}
