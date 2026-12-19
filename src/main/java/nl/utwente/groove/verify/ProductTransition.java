/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2023
 * University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 *
 * $Id$
 */
package nl.utwente.groove.verify;

import java.util.Objects;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.grammar.Action;
import nl.utwente.groove.lts.GraphTransition;

/**
 * Models a transition in a product automaton consisting of a graph-transition
 * and a buchi-transition.
 * The graph transition is {@code null} for the artificial self-loops by which
 * the run of the system stutters in a final state.
 *
 * @author Harmen Kastenberg
 * @version $Revision$ $Date: 2008-02-22 13:02:44 $
 */
@NonNullByDefault
public class ProductTransition {
    private final @Nullable GraphTransition graphTransition;
    private final ProductState source;
    private final ProductState target;

    /**
     * Constructor.
     * @param source the source buchi graph-state
     * @param transition the underlying graph-transition; {@code null} for
     * an artificial self-loop of a final graph state
     * @param target the target buchi graph-state
     */
    public ProductTransition(ProductState source, @Nullable GraphTransition transition,
                             ProductState target) {
        this.source = source;
        this.graphTransition = transition;
        this.target = target;
        transitionCount++;
    }

    /** Returns the graph transition of this product transition,
     * or {@code null} if this is an artificial self-loop of a final graph state.
     */
    public @Nullable GraphTransition graphTransition() {
        return this.graphTransition;
    }

    /** returns the source state of this product transition */
    public ProductState source() {
        return this.source;
    }

    /** returns the target state of this product transition */
    public ProductState target() {
        return this.target;
    }

    /** Returns the action of the graph transition of this product transition,
     * or {@code null} if this is an artificial self-loop of a final graph state.
     */
    public @Nullable Action rule() {
        var graphTransition = graphTransition();
        return graphTransition == null
            ? null
            : graphTransition.getAction();
    }

    // ----------------------- OBJECT OVERRIDES -----------------------

    @Override
    public int hashCode() {
        int result = 0;
        result += source().hashCode() + target().hashCode();
        var graphTransition = graphTransition();
        if (graphTransition != null) {
            result += graphTransition.hashCode();
        }
        return result;
    }

    /**
     * This implementation delegates to
     * <tt>{@link #equalsSource(ProductTransition)}</tt>.
     */
    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ProductTransition)) {
            return false;
        }
        ProductTransition other = (ProductTransition) obj;
        return equalsSource(other) && equalsTransition(other);
    }

    // ----------------------- OBJECT OVERRIDES -----------------------

    /**
     * This implementation compares objects on the basis of the source graph,
     * rule and anchor images.
     */
    protected boolean equalsSource(ProductTransition other) {
        return source() == other.source();
    }

    /**
     * This implementation compares objects on the basis of the source graph,
     * rule and anchor images.
     */
    protected boolean equalsTransition(ProductTransition other) {
        return Objects.equals(graphTransition(), other.graphTransition());
    }

    @Override
    public String toString() {
        return source().toString() + "-->" + this.target.toString();
    }

    /** Returns the total number of objects created. */
    public static int getTransitionCount() {
        return transitionCount;
    }

    private static int transitionCount;
}