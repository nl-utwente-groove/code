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

import java.util.Objects;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.Variable;
import nl.utwente.groove.grammar.UnitPar;
import nl.utwente.groove.grammar.host.HostNode;
import nl.utwente.groove.util.AIGenerated;

/** Individual variable assignment in a control step.
 * @param type the type of source from which the value is to be obtained
 * @param target the target variable or parameter of the assignment
 * @param index the index if this is a {@link Source#VAR}, {@link Source#ANCHOR} or {@link Source#CREATOR} binding
 * @param expr the value if this is an {@link Source#EXPR} binding
 * @param depth the depth in the call stack from which the value is to be obtained
 */
@NonNullByDefault
public record Binding(Binding.Source type, Object target, int index, @Nullable Expression expr,
    int depth) {

    /** Overrides the generated hash code, which would use identity-based enum hashes. */
    @Override
    public int hashCode() {
        return Objects.hash(this.type.ordinal(), this.target, this.index, this.expr, this.depth);
    }

    /** Constructs a top-level binding (depth {@code 0}). */
    private Binding(Source type, Object target, int index, @Nullable Expression expr) {
        this(type, target, index, expr, 0);
    }

    /** Returns a binding based on this one, with a given depth. */
    public Binding toDepth(int depth) {
        return new Binding(this.type, this.target, this.index, this.expr, depth);
    }

    /** Returns a binding based on this one, with a given target. */
    public Binding withTarget(Object target) {
        return new Binding(this.type, target, this.index, this.expr, this.depth);
    }

    /** Returns the index, if this is not a value binding. */
    @Override
    public int index() {
        assert type() != Source.EXPR;
        return this.index;
    }

    /** Returns the target of this binding as a (rule or procedure) parameter.
     * Only valid if the target is a non-{@code null} {@link UnitPar} value.
     */
    public UnitPar par() {
        var result = (UnitPar) target();
        assert result != null;
        return result;
    }

    /** Returns the target of this binding as a control variable.
     * Only valid if the target is a non-{@code null} {@link CtrlVar} value.
     */
    public CtrlVar var() {
        var result = (CtrlVar) target();
        assert result != null;
        return result;
    }

    /** Returns a value from the top level of a given call stack,
     * if this ia a {@link Source#VAR} binding. */
    public @Nullable HostNode get(Object[] stack) {
        assert type() == Source.VAR;
        return (HostNode) stack[this.index];
    }

    /** Returns the assigned value, if this is a value binding. */
    @Override
    public Expression expr() {
        assert type() == Source.EXPR;
        Expression result = this.expr;
        assert result != null;
        return result;
    }

    @Override
    public String toString() {
        var rhs = switch (type()) {
        case EXPR -> expr();
        default -> index();
        };
        return target() + ":=" + type().name() + "(" + rhs + ")";
    }
    //
    //    /**
    //     * Applies this binding to a given call stack, using a retrieval function to
    //     * get the value for {@link Source#ANCHOR} and {@link Source#CREATOR} bindings.
    //     * @param stack the call stack to apply this assignment to
    //     * @param getPar function retrieving the value of {@link Source#EXPR}, {@link Source#CREATOR} and
    //     * {@link Source#ANCHOR} bindings. If {@code null}, this binding should not have one of those
    //     * sources.
    //     * @return the value obtained for this binding
    //     */
    //    public @Nullable HostNode apply(Object[] stack, @Nullable Function<Binding,HostNode> getPar) {
    //        for (int i = 0; i < depth(); i++) {
    //            stack = CallStack.pop(stack);
    //        }
    //        return switch (type()) {
    //        case CONST -> value().getNode();
    //        case VAR -> CallStack.get(stack, index());
    //        case ANCHOR, CREATOR, EXPR -> {
    //            assert getPar != null : String
    //                .format("Can't apply %s: can't retrieve parameter values", this,
    //                        CallStack.toString(stack));
    //            // this is a rule parameter
    //            yield getPar.apply(this);
    //        }
    //        case NONE -> null;
    //        };
    //    }

    /** Constructs a new binding that applies this binding to the outcome of an assignment.
     * A {@link Source#VAR} binding is replaced by the binding of {@code assign} at its index;
     * the variables of a {@link Source#EXPR} binding are rebound in the same way (gh #960);
     * other bindings do not refer to the variables that {@code assign} binds,
     * and are returned unchanged.
     */
    Binding after(Assignment assign) {
        return switch (type()) {
        case VAR -> assign.get(index()).withTarget(target());
        case EXPR -> new Binding(Source.EXPR, target(), this.index,
            expr().bind(v -> rebind(v, assign)), depth());
        default -> this;
        };
    }

    /** Returns the binding of a variable of an expression, applied to the outcome of an assignment. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private static Binding rebind(Variable var, Assignment assign) {
        var result = ((Binding) var.getBinding()).after(assign);
        // a variable without a value would make the expression fail at evaluation
        assert result.type() != Source.NONE : String
            .format("Variable %s of an expression has no value under %s", var, assign);
        return result;
    }

    /** Constructs a targeted binding to a control variable.
     * @see Source#VAR
     */
    public static Binding var(Object target, int index) {
        return new Binding(Source.VAR, target, index, null);
    }

    /** Constructs a targeted binding to an anchor node of a rule match.
     * @param index the index of the anchor node
     * @see Source#ANCHOR
     */
    public static Binding anchor(Object target, int index) {
        return new Binding(Source.ANCHOR, target, index, null);
    }

    /** Constructs a targeted binding to a creator node in a rule application.
     * @param index the index of the creator node
     * @see Source#CREATOR
     */
    public static Binding creator(Object target, int index) {
        return new Binding(Source.CREATOR, target, index, null);
    }

    /** Constructs a targeted binding to an expression.
     * @param expr the binding expression
     * @see Source#EXPR
     */
    public static Binding expr(Object target, Expression expr) {
        return new Binding(Source.EXPR, target, 0, expr);
    }

    /** Constructs targeted a binding to an unspecified value.
     * @see Source#NONE
     */
    public static Binding none(Object target) {
        return new Binding(Source.NONE, target, 0, null);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Binding other)) {
            return false;
        }
        return Objects.equals(this.type, other.type) && Objects.equals(this.target, other.target)
            && this.index == other.index && Objects.equals(this.expr, other.expr)
            && this.depth == other.depth;
    }

    /** Kind of source for a variable assignment. */
    public enum Source {
        /** Source location variable. */
        VAR,
        /** Rule anchor. */
        ANCHOR,
        /** Creator node image. */
        CREATOR,
        /** Expression. */
        EXPR,
        /** Null value. */
        NONE,;

        /** Indicates if source can be looked up
         * in the call stack.
         */
        public boolean isStackBased() {
            return this == VAR || this == NONE;
        }
    }
}