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
package nl.utwente.groove.test.grammar;

import static nl.utwente.groove.test.grammar.UserTypeFixture.COUNT_ON_STACK;
import static nl.utwente.groove.test.grammar.UserTypeFixture.edge;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.control.CtrlType;
import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.grammar.UnitPar;
import nl.utwente.groove.grammar.UnitPar.Direction;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the declared user types in control programs (gh #944): the type
 * {@code user<Name>} of variables and procedure parameters, with the simple name
 * of a user type or user interface, and the declared user types of rule parameters,
 * which are those of their nodes. A call is checked in the direction in which
 * the value flows: what is known of an input argument has to lie within the user
 * types of the parameter, and the user types of an output parameter within those
 * of the variable that takes the value. No declaration stands for all user types.
 * <p>
 * The type graph is that of {@link UserTypeFixture}: a node type {@code A} with
 * the attributes {@code u} (without declared user type), {@code s} (a stack),
 * {@code q} (a queue), {@code c} (a container) and {@code k} (a counter).
 * The rules are those of {@link #newGrammar()}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-11")
public class UserTypeControlTest {
    /** Unloads the user classes, which every grammar of the fixture loads,
     * so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserTypeFixture.unloadUserClasses();
    }

    /** Declared user types parse for variables and procedure parameters,
     * and show in the signatures of procedures.
     */
    @Test
    public void testSyntax() throws IOException {
        assertErrors(List.of(), "user<UserTypeStack> s; user t;");
        // a name can be in backquotes, as one that equals a keyword has to be
        assertErrors(List.of(), "user<`UserTypeStack`> s := outS(); inS(s);");
        var grammar = newGrammar();
        assertEquals(List.of(), UserTypeFixture
            .controlErrors(grammar, """
                function f(user<UserTypeStack> s, out user<UserContainer> c) { c := outS(); }
                user<UserContainer> c; f(UserTypeStack("x"), out c);
                """));
        var proc = grammar.getControlModel().getProgram().getProc(QualName.name("f"));
        assertNotNull(proc);
        assertEquals("(user<UserTypeStack>,out user<UserContainer>)",
                     proc.getSignature().toString());
    }

    /** A declared user type has to be the name of a loaded user type or user interface. */
    @Test
    public void testUnknownUserType() throws IOException {
        assertErrors(List.of(UNKNOWN), "user<Stak> s;");
        assertErrors(List.of(UNKNOWN), "user<Stak> s := outS(); inS(s);");
        assertErrors(List.of(UNKNOWN), "function f(user<Stak> s) { inS(s); } f(UserTypeStack(\"x\"));");
        assertErrors(List.of(UNKNOWN), "function f(out user<Stak> s) { s := outQ(); } user t; f(out t);");
    }

    /** An argument can call a user operation in method form, and read a field of
     * a user value without parentheses (gh #951).
     */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testMethodForm() throws IOException {
        var decl = "user<UserTypeStack> s := outS(); ";
        assertErrors(List.of(), decl + "inS(s.push(1)); inInt(s.next());");
        assertErrors(List.of(), decl + "inS(s.push(1).push(s.next() + 1));");
        assertErrors(List.of(), decl + "inS((s).push(1)); inS(user:s.push(1));");
        assertErrors(List.of(), decl + "inInt(-s.next()); inInt(s.next() * 2);");
        assertErrors(List.of(), decl + "inInt(size(s.items())); inS(push(s, s.next()));");
        // inside a procedure, on a parameter
        assertErrors(List.of(), decl + "function f(user<UserTypeStack> t) { inS(t.push(1)); } f(s.push(2));");
        // a field
        assertErrors(List.of(), "inInt(UserTypeCounter(\"c\",5).count);");
        assertErrors(List.of(), "user k := outU(); inInt(k.count); inInt(k.count + 1);");
        assertErrors(List.of(), "user k := outU(); inInt(int:k.count); inInt(k.count());");
        // a field that the user interface of the stack declares
        assertErrors(List.of(), decl + "inInt(size(s.items)); inInt(at(s.push(1).items, 0));");
        // the receiver is checked as a variable, and against its declared type
        assertTrue(errors("inInt(t.next());").contains("Local variable t not declared"));
        assertErrorText("UserTypeCounter", decl + "inInt(s.count);");
        // an operation is no field, and only a user operation can be called on a value
        assertErrorText("write 'next()'", decl + "inInt(s.next);");
        assertErrorText("cannot be called on a value", decl + "inInt(s.items().size());");
        // the name of a user class is reported next to its not being a variable
        assertTrue(errors("inInt(UserTypeStack.next());")
            .stream()
            .anyMatch(e -> e.contains("name of a user class")));
    }

    /** Asserts that a control program over the grammar of {@link #newGrammar()} has
     * exactly one error, which contains a given text.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void assertErrorText(String text, String program) throws IOException {
        var errors = errors(program);
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains(text), errors.get(0));
    }

    /**
     * The user point constant only occurs in states under the point algebra family:
     * it is not allowed in a control argument (gh #942). By itself it is read as
     * the name of a variable, which is also reported where it is part of an argument.
     */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testUserPoint() throws IOException {
        var undeclared = "Local variable AnyU not declared";
        var error = Constant.USER_POINT_ERROR;
        assertErrors(List.of(undeclared), "inU(AnyU);");
        assertErrors(List.of(undeclared, error.formatted("AnyU")), "inU(user:AnyU);");
        assertErrors(List.of(undeclared, error.formatted("AnyU.push(1)")),
                     "inU(push(AnyU, 1));");
        // a variable of the name is not read as one inside an expression
        assertErrors(List.of(error.formatted("AnyU.push(1)")),
                     "user AnyU := outU(); inU(push(AnyU, 1));");
    }

    /** An input argument has to be known to lie within the declared user types of
     * the rule parameter.
     */
    @Test
    public void testRuleInput() throws IOException {
        assertErrors(List.of(), "user<UserTypeStack> x := outS(); inS(x);");
        assertErrors(List.of(notApplicable("inS", "UserTypeStack", "user<UserTypeQueue>")),
                     "user<UserTypeQueue> x := outQ(); inS(x);");
        assertErrors(List.of(notApplicable("inS", "UserTypeStack", "user<UserContainer>")),
                     "user<UserContainer> x := outS(); inS(x);");
        assertErrors(List.of(notApplicable("inS", "UserTypeStack", "user")),
                     "user x := outS(); inS(x);");
        // an undeclared parameter takes anything
        assertErrors(List.of(), """
            user<UserTypeStack> x := outS(); user<UserTypeQueue> y := outQ();
            user<UserContainer> z := outS(); user w := outU();
            inU(x); inU(y); inU(z); inU(w);
            """);
        // a container parameter takes stacks, queues and containers
        assertErrors(List.of(), """
            user<UserTypeStack> x := outS(); user<UserTypeQueue> y := outQ();
            user<UserContainer> z := outS(); inC(x); inC(y); inC(z);
            """);
        assertErrors(List.of(notApplicable("inC", "UserContainer", "user")),
                     "user w := outU(); inC(w);");
    }

    /** An expression argument is known to be of the user types that follow from it. */
    @Test
    public void testExpressionInput() throws IOException {
        // constants
        assertErrors(List.of(), "inS(UserTypeStack(\"x\"));");
        assertErrors(List.of(notApplicable("inS", "UserTypeStack", "user<UserTypeQueue>")),
                     "inS(UserTypeQueue(\"y\"));");
        // operations on declared variables
        assertErrors(List.of(), "user<UserTypeStack> x := outS(); inS(push(x,1));");
        assertErrors(List.of(notApplicable("inS", "UserTypeStack", "user<UserContainer>")),
                     "user<UserContainer> x := outS(); inS(push(x,1));");
        // an operation that the declared type does not have
        var errors = errors("user<UserTypeStack> x := outS(); inInt(count(x));");
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains(COUNT_ON_STACK)), errors::toString);
    }

    /** The declared user types of an output parameter have to lie within those of
     * the variable that takes the value.
     */
    @Test
    public void testRuleOutput() throws IOException, FormatException {
        assertErrors(List.of(), """
            user<UserTypeStack> x; user<UserContainer> y; user z;
            x := outS(); y := outS(); z := outS();
            outS(out x); outS(out y); outS(out z);
            user<UserTypeStack> w := outS();
            """);
        assertErrors(List.of(notAssignable("outS", "user<UserTypeQueue>")),
                     "user<UserTypeQueue> x; x := outS();");
        assertErrors(List.of(notAssignable("outS", "user<UserTypeQueue>")),
                     "user<UserTypeQueue> x := outS();");
        assertErrors(List.of("Rule outS(out user<UserTypeStack>) not applicable for arguments (out user<UserTypeQueue>)"),
                     "user<UserTypeQueue> x; outS(out x);");
        // an output node without declared type
        assertEquals("(out user)", ruleSignature("outU"));
        assertErrors(List.of(notAssignable("outU", "user<UserTypeStack>")),
                     "user<UserTypeStack> x := outU();");
        assertErrors(List.of(), "user x := outU();");
    }

    /** An output parameter on a declared expression node has the declared type. */
    @Test
    public void testExpressionOutput() throws IOException, FormatException {
        assertEquals("(out user<UserTypeStack>)", ruleSignature("outE"));
        var grammar = newGrammar();
        var par = grammar.getRuleModel(QualName.name("outE")).toResource().getSignature().getPar(0);
        assertEquals("UserTypeStack", par.getUserType());
        assertErrors(List.of(), "user<UserTypeStack> x := outE(); inS(x);");
    }

    /** A bidirectional parameter is checked in the direction of the argument. */
    @Test
    public void testBidirectional() throws IOException, FormatException {
        assertEquals("(bi user<UserTypeStack>)", ruleSignature("biS"));
        assertErrors(List.of(), "user<UserTypeStack> x := outS(); biS(x);");
        assertErrors(List
            .of("Rule biS(bi user<UserTypeStack>) not applicable for arguments (user<UserTypeQueue>)"),
                     "user<UserTypeQueue> x := outQ(); biS(x);");
        assertErrors(List.of(), "user<UserContainer> x; biS(out x);");
        assertErrors(List
            .of("Rule biS(bi user<UserTypeStack>) not applicable for arguments (out user<UserTypeQueue>)"),
                     "user<UserTypeQueue> x; biS(out x);");
        assertErrors(List.of(), "biS(_);");
    }

    /** Declared user types of procedure parameters are checked in the body and at calls. */
    @Test
    public void testProcedures() throws IOException {
        assertErrors(List.of(), "function f(user<UserTypeStack> s) { inS(s); } f(UserTypeStack(\"x\"));");
        assertErrors(List.of(notApplicable("inQ", "UserTypeQueue", "user<UserTypeStack>")),
                     "function f(user<UserTypeStack> s) { inQ(s); } f(UserTypeStack(\"x\"));");
        assertErrors(List
            .of("Function f(user<UserTypeStack>) not applicable for arguments (user<UserTypeQueue>)"),
                     "function f(user<UserTypeStack> s) { inS(s); } user<UserTypeQueue> x := outQ(); f(x);");
        assertErrors(List.of(notAssignable("outU", "user<UserTypeStack>")),
                     "function f(out user<UserTypeStack> s) { s := outU(); } user x; f(out x);");
        assertErrors(List
            .of("Outcome of function f() not assignable to variables user<UserTypeQueue>"),
                     "function f(out user<UserTypeStack> s) { s := outS(); } user<UserTypeQueue> x := f();");
        assertErrors(List.of(), """
            function f(out user<UserTypeStack> s) { s := outS(); }
            user<UserContainer> x := f(); inC(x);
            """);
        // recipes
        assertErrors(List
            .of("Recipe g(user<UserTypeStack>) not applicable for arguments (user<UserTypeQueue>)"),
                     "recipe g(user<UserTypeStack> s) { inS(s); } user<UserTypeQueue> x := outQ(); g(x);");
        assertErrors(List
            .of("Outcome of recipe g() not assignable to variables user<UserTypeQueue>"),
                     "recipe g(out user<UserTypeStack> s) { s := outS(); } user<UserTypeQueue> x := g();");
    }

    /** A correct program with a declared variable used in an expression builds and runs. */
    @Test
    public void testExploration() throws IOException, FormatException {
        var grammar = newGrammar();
        var start = UserTypeFixture
            .graph(grammar, "start", GraphRole.HOST, edge("a", "s", "v"),
                   edge("v", "user:UserTypeStack(\"x\")", "v"));
        ((SystemStore) grammar.getStore())
            .putGraphs(ResourceKind.HOST, List.of(start), false);
        UserTypeFixture.putControl(grammar, "user<UserTypeStack> x := outS(); setS(push(x,1));");
        var gts = new GTS(grammar.toGrammar());
        var exploration = Exploration.explore(gts);
        assertFalse(exploration.isInterrupted());
        var finals = gts.getFinalStates();
        assertEquals(1, finals.size());
        var finalGraph = finals.iterator().next().getGraph().toString();
        assertTrue(finalGraph.contains("UserTypeStack(\"x\",1)"), finalGraph);
    }

    /** Procedure parameters that differ only in their declared user type are distinct. */
    @Test
    public void testUnitPar() {
        var stack = UnitPar.par(null, "s", CtrlType.USER, "UserTypeStack", Direction.IN);
        var queue = UnitPar.par(null, "s", CtrlType.USER, "UserTypeQueue", Direction.IN);
        var none = UnitPar.par(null, "s", CtrlType.USER, null, Direction.IN);
        var stackOut = UnitPar.par(null, "s", CtrlType.USER, "UserTypeStack", Direction.OUT);
        assertNotEquals(stack, queue);
        assertNotEquals(stack, none);
        assertEquals(stack, UnitPar.par(null, "s", CtrlType.USER, "UserTypeStack", Direction.IN));
        assertEquals(stack.hashCode(),
                     UnitPar.par(null, "s", CtrlType.USER, "UserTypeStack", Direction.IN).hashCode());
        assertEquals("user<UserTypeStack> s", stack.toString());
        assertEquals("out user<UserTypeStack> s", stackOut.toString());
        assertEquals("user s", none.toString());
        assertEquals("user<UserTypeStack>", stack.getTypeName());
    }

    /**
     * Creates the grammar of the fixture with the rules used in the tests:
     * {@code inS}, {@code inQ}, {@code inC} and {@code inU}, with an input parameter
     * declared as stack, queue, container and not at all; {@code inInt} with an integer
     * input parameter; {@code outS}, {@code outQ} and {@code outU}, with an output parameter
     * read from {@code s}, {@code q} and {@code s} and declared as stack, queue and not
     * at all; {@code outE} with an output parameter on a declared expression node;
     * {@code biS} with a bidirectional parameter declared as stack and read from {@code s};
     * and {@code setS}, which sets {@code s} to its input parameter.
     */
    private GrammarModel newGrammar() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        UserTypeFixture
            .putRules(grammar, rule(grammar, "inS", par("x", "user=UserTypeStack:", "parin:0")),
                      rule(grammar, "inQ", par("x", "user=UserTypeQueue:", "parin:0")),
                      rule(grammar, "inC", par("x", "user=UserContainer:", "parin:0")),
                      rule(grammar, "inU", par("x", "user:", "parin:0")),
                      rule(grammar, "inInt", par("x", "int:", "parin:0")),
                      rule(grammar, "outS", par("x", "user=UserTypeStack:", "parout:0"),
                           edge("a", "s", "x")),
                      rule(grammar, "outQ", par("x", "user=UserTypeQueue:", "parout:0"),
                           edge("a", "q", "x")),
                      rule(grammar, "outU", par("x", "user:", "parout:0"), edge("a", "s", "x")),
                      rule(grammar, "outE", par("x", "user:", "id:x"), edge("a", "s", "x"),
                           par("t", "user=UserTypeStack:push(x,1)", "parout:0")),
                      rule(grammar, "biS", par("x", "user=UserTypeStack:", "par:0"),
                           edge("a", "s", "x")),
                      rule(grammar, "setS", par("x", "user=UserTypeStack:", "parin:0"),
                           edge("a", "del:s", "v"), edge("v", "user:", "v"),
                           edge("a", "new:s", "x")));
        return grammar;
    }

    /** Returns a node of a given name with two given self-edge labels. */
    private String[][] par(String name, String sortLabel, String parLabel) {
        return new String[][] {edge(name, sortLabel, name)[0], edge(name, parLabel, name)[0]};
    }

    /** Returns a rule of a given name over the fixture grammar. */
    private AspectGraph rule(GrammarModel grammar, String name, String[][]... edges) {
        return UserTypeFixture.graph(grammar, name, GraphRole.RULE, edges);
    }

    /** Returns the signature of a rule of the grammar of {@link #newGrammar()}. */
    private String ruleSignature(String rule) throws IOException, FormatException {
        var grammar = newGrammar();
        var model = grammar.getRuleModel(QualName.name(rule));
        assertEquals(List.of(), UserTypeFixture.toStrings(model.getErrors(), model.getSource()));
        return model.toResource().getSignature().toString();
    }

    /** Returns the errors of a control program over the grammar of {@link #newGrammar()}. */
    private List<String> errors(String program) throws IOException {
        return UserTypeFixture.controlErrors(newGrammar(), program);
    }

    /** Asserts that a control program over the grammar of {@link #newGrammar()} has
     * given errors, in order.
     */
    private void assertErrors(List<String> expected, String program) throws IOException {
        assertEquals(expected, errors(program), program);
    }

    /** Returns the error on a call of a rule with a single parameter of a given
     * declared user type with an argument of given type.
     */
    private String notApplicable(String rule, String parType, String argType) {
        return String
            .format("Rule %s(user<%s>) not applicable for arguments (%s)", rule, parType,
                    argType);
    }

    /** Returns the error on an assignment from a rule to a variable of given type. */
    private String notAssignable(String rule, String varType) {
        return String.format("Outcome of rule %s() not assignable to variables %s", rule, varType);
    }

    /** The error on the unknown user type {@code Stak}. */
    static private final String UNKNOWN = "Unknown user type 'Stak'";
}
