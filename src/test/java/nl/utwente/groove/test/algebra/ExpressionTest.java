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
package nl.utwente.groove.test.algebra;

import static nl.utwente.groove.algebra.syntax.Expression.i;
import static nl.utwente.groove.algebra.syntax.Expression.iField;
import static nl.utwente.groove.algebra.syntax.Expression.iOp;
import static nl.utwente.groove.algebra.syntax.Expression.r;
import static nl.utwente.groove.algebra.syntax.Expression.rField;
import static nl.utwente.groove.algebra.syntax.Expression.rOp;
import static nl.utwente.groove.algebra.syntax.Expression.s;
import static nl.utwente.groove.algebra.syntax.Expression.sField;
import static nl.utwente.groove.algebra.syntax.Expression.sOp;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Signature.OpValue;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.syntax.ExprTreeParser;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.FieldExpr;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.parse.FormatException;

/** Tests the parsing abilities of the {@link Expression} class. */
public class ExpressionTest {
    /** Test constant representations. */
    @Test
    public void testConstants() {
        // strings
        Expression empty = parse("\"\"");
        assertFalse(empty.equals(parse("\"a\"")));
        assertEquals(empty, parse("string:\"\""));
        parseFail("\"");
        assertTrue(parse("string:a") instanceof FieldExpr);
        // reals
        Expression oneReal = parse("1.");
        assertFalse(oneReal.equals(parse(".1")));
        assertEquals(oneReal, parse("real:1."));
        parse("real:-1.");
        parseFail(".");
        parseFail(".1.");
        parseFail("real:1");
        // integers
        Expression one = parse("1");
        assertFalse(one.equals(parse("1.")));
        assertFalse(one.equals(parse("\"1\"")));
        parse("int:-1");
        parseFail("1 1");
        parseFail("int:1.");
        // booleans
        Expression tru = parse("true");
        assertEquals(tru, parse("bool:true"));
        assertFalse(tru.equals(parse("false")));
        assertTrue(parse("bool:tru") instanceof FieldExpr);
    }

    /** Tests all operators. */
    @Test
    public void testOperators() {
        testOperators(Sort.INT);
        testOperators(Sort.REAL);
        testOperators(Sort.STRING);
        testOperators(Sort.BOOL);
        testOperators(Sort.INTSEQ);
        testOperators(Sort.REALSEQ);
        testOperators(Sort.STRINGSEQ);
        testOperators(Sort.BOOLSEQ);

        assertEquals(parse("x == 2"), parse("x=2", true));
    }

    /** Tests more complex expressions. */
    @Test
    public void testComplex() {
        parseFail("self.x-max(p1.speed,p2.speed)");
        parse("int:self.x-max(p1.speed,p2.speed)");
    }

    /** Tests equality with manually built expressions. */
    @Test
    public void testEquals() {
        assertEquals(iOp("+", i(1), iField("x")), parse("1+x"));
        assertEquals(sOp("concat", sField("x"), s("suffix")), parse("concat(x,\"suffix\")"));
        assertEquals(rOp("ite", iOp("==", i(1), iField("x")), r(1.1),
                         rOp("*", rField("y"), rField("a", "y"))),
                     parse("ite(1==x,1.1,real:y*a.y)"));
    }

    private void testOperators(Sort sig) {
        for (OpValue opValue : sig.getOpValues()) {
            Operator op = opValue.getOperator();
            if (op.isBracket()) {
                // not called by name (see SequenceBracketTest)
                continue;
            }
            String call = op.getFullName() + "(";
            Expression result = null;
            List<String> args = new ArrayList<>();
            for (int i = 0; i <= 2; i++) {
                if (i == op.getArity()) {
                    result = parse(call + ")");
                    break;
                } else if (!op.isVarArgs()) {
                    parseFail(call + ")");
                }
                if (i > 0) {
                    call = call + ",";
                }
                Sort type = i < op.getArity()
                    ? op.getParamSorts().get(i)
                    : Sort.STRING;
                String arg = switch (type) {
                case BOOL -> this.boolOperands[i];
                case INT -> this.intOperands[i];
                case REAL -> this.realOperands[i];
                case STRING -> this.stringOperands[i];
                case INTSEQ -> this.intSeqOperands[i];
                case REALSEQ -> this.realSeqOperands[i];
                case STRINGSEQ -> this.stringSeqOperands[i];
                case BOOLSEQ -> this.boolSeqOperands[i];
                // the operators on user values are tested where there are user classes
                case USER, USERSEQ -> throw Exceptions.unreachable();
                };
                args.add(arg);
                call = call + arg;
            }
            String symbol = op.getSymbol();
            if (symbol != null) {
                switch (op.getKind().getPlace()) {
                case INFIX -> assertEquals(result, parse(args.get(0) + symbol + args.get(1)));
                case POSTFIX -> assertEquals(result, parse(args.get(0) + symbol));
                case PREFIX -> assertEquals(result, parse(symbol + args.get(0)));
                default -> throw Exceptions.unreachable();
                }
            }
        }
    }

    /** Tests the associativity rules. */
    @Test
    public void testExprs() {
        Expression ex1 = parse("1+2-3*4");
        assertEquals(ex1, parse("(1+2)-(3*4)"));
        assertEquals(ex1, parse("sub(1+2,mul(3,4))"));
        assertFalse(ex1.equals(parse("(1+2-3)*4")));

        Expression ex2 = parse("! true & false");
        assertEquals(ex2, parse("(!true) & false"));
        assertFalse(ex2.equals(parse("!(true & false)")));

        Expression ex3 = parse("false | true & false");
        assertEquals(ex3, parse("false | (true & false)"));
        assertFalse(ex3.equals(parse("(false | true) & false")));

        Expression ex4 = parse("1 == 2+3");
        assertEquals(ex4, parse("1 == (2+3)"));
        parseFail("(1==2) + 3");

        Expression ex5 = parse("2<3 == true");
        assertEquals(ex5, parse("(2<3) == true"));
        parseFail("2 < (3==true)");

        Expression ex6 = parse("-3+5");
        assertEquals(ex6, parse("(-3)+5"));
        assertFalse(ex6.equals(parse("-(3+5)")));
    }

    /** Tests which expressions count as enumerations (gh #931). */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    @Test
    public void testEnumerations() {
        // constants, fields and calls of ordinary operators are no enumerations
        assertEnumerators(0, "1");
        assertEnumerators(0, "int:n");
        assertEnumerators(0, "int:n + 1");
        assertEnumerators(0, "int:max(int:n, 2)");
        // an enumerator call is one, wherever in the expression it stands
        assertEnumerators(1, "int:range(3)");
        assertEnumerators(1, "int:lo + int:range(int:n)");
        assertEnumerators(1, "int:max(int:lo, 2 * int:range(int:n))");
        assertEnumerators(1, "int:range(int:n) > 2");
        // every call is counted
        assertEnumerators(2, "int:range(3) + int:range(3)");
        assertEnumerators(2, "int:range(int:range(3))");
    }

    /** Asserts the number of enumerator calls in a given expression. */
    private void assertEnumerators(int count, String expr) {
        var parsed = parse(expr, true);
        assertEquals(expr, count, parsed.getEnumeratorCount());
        assertEquals(expr, count > 0, parsed.isEnumeration());
    }

    private Expression parse(String expr) {
        return parse(expr, false);
    }

    private Expression parse(String expr, boolean test) {
        Expression result = null;
        try {
            result = (test
                ? ExprTreeParser.TEST_PARSER
                : ExprTreeParser.EXPR_PARSER).parse(expr).toExpression();
        } catch (FormatException e) {
            fail(String
                .format("Expression %s should have been parsable but fails with %s", expr,
                        e.getMessage()));
        }
        if (result != null) {
            String display = result.toDisplayString();
            try {
                assertEquals(result, Expression.parse(display).toExpression());
            } catch (FormatException e) {
                // the display string didn't have enough typing information; proceed
            }
        }
        return result;
    }

    private void parseFail(String expr) {
        try {
            Expression result = Expression.parse(expr).toExpression();
            fail(String
                .format("Expression %s should not have been parsable but yields %s", expr,
                        result.toDisplayString()));
        } catch (FormatException e) {
            // this is the desired outcome
        }
    }

    private final String[] intOperands = {"1", "2", "3"};
    private final String[] realOperands = {"real:1.", "2.", "3."};
    private final String[] stringOperands = {"\"1\"", "\"2\"", "\"3\""};
    private final String[] boolOperands = {"true", "false", "true"};
    private final String[] intSeqOperands = {"[1, 2]", "[3]", "[-1]"};
    private final String[] realSeqOperands = {"[1.5, -2.0]", "[3.0]", "[-1.0]"};
    private final String[] stringSeqOperands = {"[\"a\", \"b\"]", "[\"c\"]", "[\"d\"]"};
    private final String[] boolSeqOperands = {"[true, false]", "[false]", "[true]"};
}
