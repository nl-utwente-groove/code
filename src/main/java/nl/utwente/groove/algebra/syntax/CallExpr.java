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

import static nl.utwente.groove.graph.EdgeRole.BINARY;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import org.eclipse.jdt.annotation.NonNull;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.graph.Label;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.parse.OpKind;
import nl.utwente.groove.util.parse.OpKind.Direction;
import nl.utwente.groove.util.parse.OpKind.Placement;

/**
 * "Proper" term, consisting of an operator applied to other terms.
 * @author Arend Rensink
 * @version $Revision$
 */
public final class CallExpr extends Expression {
    /** Constructs a term from a given operator and list of arguments. */
    public CallExpr(boolean prefixed, Operator op, List<Expression> args) {
        super(prefixed);
        this.op = op;
        this.args = new ArrayList<>(args);
        assert isTypeCorrect() : String.format("%s is not a type correct term", toString());
    }

    /**
     * Constructs a term from a given operator and sequence of arguments.
     * The term will be considered type prefixed if the operator is ambiguous.
     * @see #isPrefixed()
     * @see Operator#isAmbiguous()
     */
    public CallExpr(Operator op, Expression... args) {
        this(op.isAmbiguous(), op, Arrays.asList(args));
    }

    /* A call expression is a term if all its arguments are terms. */
    @Override
    public boolean isTerm() {
        boolean result = true;
        for (Expression arg : getArgs()) {
            if (!arg.isTerm()) {
                result = false;
                break;
            }
        }
        return result;
    }

    @AIGenerated("Claude Fable 5.2, 2026-11")
    @Override
    public int getEnumeratorCount() {
        int result = getOperator().isEnumerator()
            ? 1
            : 0;
        for (Expression arg : getArgs()) {
            result += arg.getEnumeratorCount();
        }
        return result;
    }

    @Override
    protected SortMap computeTyping() {
        SortMap result = super.computeTyping();
        getArgs().stream().forEach(a -> result.add(a.getTyping()));
        return result;
    }

    @Override
    public Sort getSort() {
        return this.op.getResultSort();
    }

    /** Returns the operator of this term. */
    public Operator getOperator() {
        return this.op;
    }

    /** Returns an unmodifiable view on the list of arguments of this term. */
    public List<Expression> getArgs() {
        return Collections.unmodifiableList(this.args);
    }

    @Override
    public Expression relabel(Label oldLabel, Label newLabel) {
        CallExpr result = this;
        if (oldLabel.getRole() == BINARY) {
            List<Expression> newArgs = new ArrayList<>();
            boolean isNew = false;
            for (int i = 0; i < getArgs().size(); i++) {
                Expression oldArg = getArgs().get(i);
                Expression newArg = oldArg.relabel(oldLabel, newLabel);
                newArgs.add(newArg);
                isNew |= newArg != oldArg;
            }
            if (isNew) {
                result = new CallExpr(isPrefixed(), getOperator(), newArgs);
            }
        }
        return result;
    }

    @Override
    public @NonNull Expression bind(Function<Variable,Object> bindMap) {
        List<Expression> newArgs = new ArrayList<>();
        getArgs().stream().map(a -> a.bind(bindMap)).forEach(newArgs::add);
        return new CallExpr(isPrefixed(), getOperator(), newArgs);
    }

    @Override
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean hasUserPoint() {
        return getArgs().stream().anyMatch(Expression::hasUserPoint);
    }

    @Override
    public boolean isUserConstant() {
        return this.op.isConstructor() && getArgs().stream().allMatch(a -> a instanceof Constant);
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + this.args.hashCode();
        result = prime * result + this.op.hashCode();
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (!(obj instanceof CallExpr other)) {
            return false;
        } else {
            if (!this.op.equals(other.op)) {
                return false;
            }
            if (!this.args.equals(other.args)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected Line toLine(OpKind context) {
        if (isBracket()) {
            return toBracketLine();
        } else if (getOperator().getSymbol() == null) {
            return toCallLine();
        } else {
            return toFixLine(context);
        }
    }

    /** Builds a display string for an operator without symbol.
     * A user operation with a receiver is displayed in method form, as in {@code s.push(1)},
     * and a field of a user type without parentheses, as in {@code p.x},
     * whichever way the call was written (gh #951).
     */
    private @NonNull Line toCallLine() {
        List<Line> result = new ArrayList<>();
        var args = getArgs();
        if (UserSignature.hasReceiver(this.op)) {
            // the context puts the receiver in parentheses if it is an operator expression
            result.add(args.get(0).toLine(OpKind.CALL));
            result.add(Line.atom("."));
            args = args.subList(1, args.size());
            if (UserSignature.isField(this.op)) {
                result.add(Line.atom(this.op.getName()));
                return Line.composed(result);
            }
        }
        result.add(Line.atom(this.op.getName() + '('));
        boolean firstArg = true;
        for (Expression arg : args) {
            if (!firstArg) {
                result.add(Line.atom(", "));
            } else {
                firstArg = false;
            }
            result.add(arg.toLine(OpKind.NONE));
        }
        result.add(Line.atom(")"));
        return Line.composed(result);
    }

    /** Builds a display string for a bracket expression. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private @NonNull Line toBracketLine() {
        List<Line> result = new ArrayList<>();
        result.add(Line.atom(Sort.SEQ_START));
        boolean firstElem = true;
        for (Expression elem : getArgs()) {
            if (!firstElem) {
                result.add(Line.atom(Sort.SEQ_SEPARATOR + " "));
            } else {
                firstElem = false;
            }
            result.add(elem.toLine(OpKind.NONE));
        }
        result.add(Line.atom(Sort.SEQ_END));
        return Line.composed(result);
    }

    /** Builds a display string for an operator with an infix or prefix symbol. */
    private @NonNull Line toFixLine(OpKind context) {
        List<Line> result = new ArrayList<>();
        OpKind me = getOperator().getKind();
        boolean addPars = me.compareTo(context) < 0;
        boolean addSpaces = me.compareTo(OpKind.MULT) < 0;
        int nextArgIx = 0;
        if (addPars) {
            result.add(Line.atom("("));
        }
        if (me.getPlace() != Placement.PREFIX) {
            // add left argument
            result
                .add(this.args
                    .get(nextArgIx)
                    .toLine(me.getDirection() == Direction.LEFT
                        ? me
                        : me.increase()));
            nextArgIx++;
            if (addSpaces) {
                result.add(Line.atom(" "));
            }
        }
        result.add(Line.atom(getOperator().getSymbol()));
        if (me.getPlace() != Placement.POSTFIX) {
            // add left argument
            if (addSpaces) {
                result.add(Line.atom(" "));
            }
            result
                .add(this.args
                    .get(nextArgIx)
                    .toLine(me.getDirection() == Direction.RIGHT
                        ? me
                        : me.increase()));
            nextArgIx++;
        }
        if (addPars) {
            result.add(Line.atom(")"));
        }
        return Line.composed(result);
    }

    @Override
    protected String createParseString() {
        StringBuilder result = new StringBuilder();
        if (isBracket()) {
            if (isPrefixed()) {
                result.append(getSort().getName());
                result.append(':');
            }
            result.append(Sort.SEQ_START);
            boolean firstElem = true;
            for (Expression elem : getArgs()) {
                if (!firstElem) {
                    result.append(Sort.SEQ_SEPARATOR + " ");
                } else {
                    firstElem = false;
                }
                result.append(elem.toParseString());
            }
            result.append(Sort.SEQ_END);
            return result.toString();
        }
        var args = getArgs();
        if (isPrefixed()) {
            result.append(getOperator().getDeclaringSort());
            result.append(':');
        }
        if (UserSignature.hasReceiver(this.op)) {
            // method form (gh #951); a sort prefix in front of the receiver
            // would be read as one of the call
            var receiver = args.get(0);
            boolean pars = receiver.isPrefixed();
            if (pars) {
                result.append('(');
            }
            result.append(receiver.toParseString());
            if (pars) {
                result.append(')');
            }
            result.append('.');
            result.append(getOperator().getName());
            args = args.subList(1, args.size());
            // a field is written without parentheses, unless it could then be read otherwise:
            // a sort prefix would be that of the field, and a field of the node itself
            // is taken for a node where the nodes are not known
            if (UserSignature.isField(this.op) && !isPrefixed()
                && !(receiver instanceof FieldExpr f && f.getTarget() == null)) {
                return result.toString();
            }
        } else {
            result.append(getOperator().getName());
        }
        result.append('(');
        boolean firstArg = true;
        for (Expression arg : args) {
            if (!firstArg) {
                result.append(", ");
            } else {
                firstArg = false;
            }
            result.append(arg.toParseString());
        }
        result.append(')');
        return result.toString();
    }

    @Override
    public String toString() {
        boolean bracket = isBracket();
        StringBuilder result = new StringBuilder(bracket
            ? getSort().getName() + ":"
            : this.op.getFullName());
        result.append(bracket
            ? Sort.SEQ_START
            : "(");
        boolean firstArg = true;
        for (Expression arg : getArgs()) {
            if (!firstArg) {
                result.append(", ");
            } else {
                firstArg = false;
            }
            result.append(arg.toString());
        }
        result.append(bracket
            ? Sort.SEQ_END
            : ")");
        return result.toString();
    }

    /** Method to check the type correctness of the operator/arguments combination. */
    private boolean isTypeCorrect() {
        var args = getArgs();
        var argTypes = this.op.getParamSorts();
        if (!this.op.allowsArgCount(args.size())) {
            return false;
        }
        if (this.op.isVarArgs()) {
            for (var arg : args) {
                if (arg.getSort() != argTypes.get(0)) {
                    return false;
                }
            }
        } else {
            for (int i = 0; i < args.size(); i++) {
                if (!this.op.takesSort(i, args.size(), args.get(i).getSort())) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Indicates if this is a bracket expression (gh #942): a sequence given by its elements
     * between square brackets, at least one of which is not a constant,
     * as in {@code [x, y + 1]}.
     * Such an expression is a call of the bracket operator of its sequence sort,
     * with the elements as arguments (see {@link Operator#isBracket()}).
     * @see #newSeq(boolean, Sort, List)
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public boolean isBracket() {
        return getOperator().isBracket();
    }

    /**
     * Returns the expression for a sequence that is given by its elements (gh #942).
     * If all elements are valid constants, this is the sequence constant; otherwise it is the
     * bracket expression of the elements, which is the call of the bracket operator
     * of the sequence sort on the elements.
     * @param prefixed indicates if the expression was explicitly typed by a sort prefix
     * @param seqSort the sort of the sequence
     * @param elems the elements, which are of the element sort of {@code seqSort}
     * @see #isBracket()
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public static Expression newSeq(boolean prefixed, Sort seqSort, List<Expression> elems) {
        assert seqSort.isSequence();
        if (elems.stream().allMatch(e -> e instanceof Constant c && !c.isError())) {
            return Constant.instance(seqSort, elems.stream().map(e -> (Constant) e).toList());
        }
        var bracket = seqSort.getOperator(Operator.BRACKET_NAME);
        assert bracket != null; // every sequence sort has this operator
        return new CallExpr(prefixed, bracket, elems);
    }

    private final Operator op;
    private final List<Expression> args;
}
