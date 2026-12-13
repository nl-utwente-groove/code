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
package nl.utwente.groove.test.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Before;
import org.junit.Test;

import nl.utwente.groove.control.Call;
import nl.utwente.groove.control.CtrlLoader;
import nl.utwente.groove.control.CtrlArg;
import nl.utwente.groove.control.Procedure;
import nl.utwente.groove.control.parse.CtrlTree;
import nl.utwente.groove.control.parse.Namespace;
import nl.utwente.groove.control.template.Location;
import nl.utwente.groove.control.template.Template;
import nl.utwente.groove.control.term.ProgramBuilder;
import nl.utwente.groove.control.term.Term;
import nl.utwente.groove.grammar.Callable;
import nl.utwente.groove.grammar.Grammar;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatErrorSet;
import nl.utwente.groove.util.parse.FormatException;

/**
 * @author Arend Rensink
 * @version $Revision$
 */
@SuppressWarnings("javadoc")
public class ProgramBuildTest {
    /** The directory from which grammars are loaded. */
    public static final String CONTROL_DIR = "junit/control/";

    @Before
    public void init() {
        initGrammar("emptyrules");
    }

    @Test
    public void testNoProcedures() {
        ProgramBuilder p = build("ab", "a; b;");
        assertEquals(call("a").seq(call("b")), p.getMain());
        assertEquals(0, p.getProcs()
            .size());
    }

    @Test
    public void testDouble() {
        // no procedure name may be declared more than once
        buildWrong("double", "function f() { a; } function f() { a; }");
        buildWrong("double", "function f(out node x) { a; } function f(int x) { a; }");
    }

    @Test
    public void testEmpty() {
        //  empty behaviour
        buildWrong("empty", "function f() { }");
        build("empty", "function f() { choice a; or {} }");
        build("empty", "function f() { try a; }");
        build("empty", "< >");
        build("empty", "< choice a; or {} >");
        build("empty", "< try a; >");
        buildWrong("empty", "recipe f() { }");
        buildWrong("empty", "recipe f() { choice a; or {} }");
        buildWrong("empty", "recipe f() { try a; }");
    }

    @Test
    public void testUndefinedCall() {
        buildWrong("main", "a; b; Idontexist;");
        buildWrong("nested", "function f() { g() }");
        // direction of rule parameters
        build("rulepars", "int x; bInt(out x);");
        buildWrong("rulepars", "int x; iInt(out x)");
        build("rulepars", "node x; oNode(out x);");
        build("rulepars", "node x; oNode(out x); bNode(x);");
        build("rulepars", "node x; bNode(out x); bNode(x);");
        buildWrong("rulepars", "node x; oNode(out x); oNode(x);");
        // typing of rule parameters
        buildWrong("rulepars", "iInt(1.0)");
        // direction of function parameters
        build("funpars", "function f(out node x) { oNode(out x); } node y; f(out y);");
        buildWrong("funpars",
            "function f(out node x) { oNode(out x); } node y; oNode(out y); f(y);");
        buildWrong("funpars", "function f(node x) { iNode(x); } node y; f(out y);");
        build("funpars", "function f(node x) { iNode(x); } node y; oNode(out y); f(y);");
        // typing of function parameters
        build("funpars", "function f(int x) { iInt(x); } f(1);");
        buildWrong("funpars", "function f(int x) { iInt(x); } f(1.0);");
        buildWrong("funpars", "function f(int x) { iInt(x); } node y; oNode(out y); f(y);");
    }

    /** Tests integer sequence parameters and sequence literals as arguments (gh #942). */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testIntSeqArgs() {
        build("seqpars", "function f(intseq x) { a; } f([1, 2, -3]);");
        build("seqpars", "function f(intseq x) { a; } function g(intseq y) { f(y); } g([4]);");
        buildWrong("seqpars", "function f(intseq x) { a; } f(1);");
        buildWrong("seqpars", "function f(int x) { iInt(x); } f([1]);");
        buildWrong("seqpars", "function f(intseq x) { a; } f([1.0]);");
    }

    /** Tests real, string and boolean sequence parameters and literals as arguments (gh #942). */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testOtherSeqArgs() {
        build("seqpars", "function f(realseq x) { a; } f([1.5, -2.0]);");
        build("seqpars", "function f(stringseq x) { a; } f([\"a\", \"b\"]);");
        build("seqpars", "function f(boolseq x) { a; } f([true, false]);");
        build("seqpars",
            "function f(realseq x) { a; } function g(realseq y) { f(y); } g([4.0]);");
        build("seqpars",
            "function f(stringseq x) { a; } function g(stringseq y) { f(y); } g([\"c\"]);");
        build("seqpars",
            "function f(boolseq x) { a; } function g(boolseq y) { f(y); } g([true]);");
        // wrong element sorts
        buildWrong("seqpars", "function f(realseq x) { a; } f([1]);");
        buildWrong("seqpars", "function f(stringseq x) { a; } f([1.0]);");
        buildWrong("seqpars", "function f(boolseq x) { a; } f([\"true\"]);");
        buildWrong("seqpars", "function f(intseq x) { a; } f([true]);");
        // mixed elements
        buildWrong("seqpars", "function f(realseq x) { a; } f([1.0, 2]);");
        buildWrong("seqpars", "function f(stringseq x) { a; } f([\"a\", true]);");
        // a sequence variable of the wrong sort
        buildWrong("seqpars",
            "function f(realseq x) { a; } function g(intseq y) { f(y); } g([4]);");
        buildWrong("seqpars",
            "function f(boolseq x) { a; } function g(stringseq y) { f(y); } g([\"c\"]);");
        // a scalar where a sequence is expected, and the other way around
        buildWrong("seqpars", "function f(stringseq x) { a; } f(\"a\");");
        buildWrong("seqpars", "function f(bool x) { a; } f([true]);");
    }

    /**
     * Tests bracket expressions as input arguments: sequences given by their elements,
     * which may be variables and operator invocations (gh #942).
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testBracketArgs() {
        String f = "function f(intseq x) { a; } ";
        build("seqpars", f + "function g(int y) { f([y, 1]); } g(4);");
        build("seqpars", f + "function g(int y) { f([y]); f([y, y + 1, -y]); } g(4);");
        build("seqpars", f + "f([1 + 1, 2]);");
        build("seqpars",
              f + "function g(int y, intseq z) { f([y, size(z), at(z, 0)]); } g(4, [1]);");
        build("seqpars", f + "function g(int y) { f(intseq:[y, 1]); f(intseq : [ y ]); } g(4);");
        // as a part of an argument
        build("seqpars", f + "function g(int y) { f(append([y], 1)); f([y] + [1, 2]); } g(4);");
        build("seqpars", f + "function g(int y) { f([size([y, 1]), 2]); } g(4);");
        build("seqpars",
              "function f(int x) { iInt(x); } function g(int y) { f(at([y, 1], 0)); } g(4);");
        // of the other sorts
        build("seqpars",
              "function f(realseq x) { a; } function g(real y) { f([y, 1.5]); } g(4.0);");
        build("seqpars", "function f(stringseq x) { a; } "
            + "function g(string y) { f([y, y + \"a\"]); } g(\"c\");");
        build("seqpars", "function f(boolseq x) { a; } "
            + "function g(bool y, int z) { f([y, z > 1]); } g(true, 2);");
        // elements of different sorts, or of another sort than the parameter
        buildWrong("seqpars", f + "function g(int y, real z) { f([y, z]); } g(4, 1.0);");
        buildWrong("seqpars", f + "function g(int y) { f([y, 1.0]); } g(4);");
        buildWrong("seqpars", f + "function g(real y) { f([y]); } g(4.0);");
        buildWrong("seqpars", f + "function g(int y) { f(realseq:[y]); } g(4);");
        buildWrong("seqpars", f + "function g(intseq y) { f([y]); } g([4]);");
        buildWrong("seqpars",
                   "function f(int x) { iInt(x); } function g(int y) { f([y]); } g(4);");
        // an element that is no value: an unknown or uninitialised variable, a node
        buildWrong("seqpars", f + "f([y]);");
        buildWrong("seqpars", f + "int y; f([y, 1]);");
        buildWrong("seqpars", f + "function g(node y) { f([y]); }");
        // the syntax is that of the constants
        buildWrong("seqpars", f + "function g(int y) { f([y, ]); } g(4);");
        buildWrong("seqpars", f + "function g(int y) { f([y 1]); } g(4);");
    }

    /**
     * Tests sort prefixes on input arguments, which the empty sequence needs
     * as an argument on its own (gh #942).
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testSortPrefixArgs() {
        // the empty sequence as an argument has no sort of its own
        buildWrong("seqpars", "function f(intseq x) { a; } f([ ]);");
        build("seqpars", "function f(intseq x) { a; } f(intseq:[]);");
        build("seqpars", "function f(intseq x) { a; } f(intseq : [ ]);");
        build("seqpars", "function f(realseq x) { a; } f(realseq:[]);");
        build("seqpars", "function f(stringseq x) { a; } f(stringseq:[]);");
        build("seqpars", "function f(boolseq x) { a; } f(boolseq:[]);");
        buildWrong("seqpars", "function f(intseq x) { a; } f(realseq:[]);");
        buildWrong("seqpars", "function f(intseq x) { a; } f(int:[]);");
        buildWrong("seqpars", "function f(intseq x) { a; } f(intseq:intseq:[]);");
        // inside an argument it is typed by its context, or by a prefix
        build("seqpars", "function f(intseq x) { a; } f(append([], 1));");
        build("seqpars", "function f(intseq x) { a; } f([] + [1]);");
        build("seqpars", "function f(intseq x) { a; } f(intseq:[] + [1]);");
        build("seqpars", "function f(intseq x) { a; } f(concat(intseq:[], []));");
        build("seqpars", "function f(int x) { iInt(x); } f(size(stringseq:[]));");
        buildWrong("seqpars", "function f(intseq x) { a; } f(concat([], []));");
        buildWrong("seqpars", "function f(int x) { iInt(x); } f(size([]));");
        buildWrong("seqpars", "function f(intseq x) { a; } f(append(realseq:[], 1));");
        // a prefix goes on any input argument
        build("seqpars", "function f(int x) { iInt(x); } f(int:1);");
        build("seqpars", "function f(int x) { iInt(x); } f(int:(1 + 2) + int:3);");
        build("seqpars", "function f(intseq x) { a; } f(intseq:append([1], 2));");
        build("seqpars",
            "function f(intseq x) { a; } function g(intseq y) { f(intseq:y); } g([4]);");
        buildWrong("seqpars", "function f(int x) { iInt(x); } f(real:1);");
        buildWrong("seqpars",
            "function f(intseq x) { a; } function g(intseq y) { f(realseq:y); } g([4]);");
        // an uninitialised variable is found under a prefix as well
        buildWrong("seqpars", "function f(int x) { iInt(x); } int y; f(int:y);");
        // a cast is not a prefix
        build("seqpars", "function f(real x) { a; } f((real) 1);");
    }

    @Test
    public void testEndAmbiguous() {
        // termination of a function or recipe may be ambiguous
        build("ambiguous", "function f() { a; choice b; or {} }");
        build("ambiguous", "recipe f() { a; choice b; or {} }");
        // it's OK to terminate after failure
        build("fine", "recipe f() { a; try b; }");
    }

    @Test
    public void testNonTermination() {
        build("nonterminating", "function f() { while (true) { a; } }");
        buildWrong("nonterminating", "recipe f() { while (true) { a; } }");
        build("nonterminating", "function f() { a; g; } function g() { a; f; }");
        buildWrong("nonterminating", "recipe f() { a; g; } function g() { a; f; }");
        build("terminating", "function f() { a; g; } function g() { a; (b|f); }");
        build("terminating", "recipe f() { a; g; } function g() { a; (b|f); }");
        build("alap", "recipe f() { g; alap g; } function g() { a | b; }");
        buildWrong("alap", "recipe f() { g; alap g; } function g() { a; f; }");
        build("alap", "recipe f() { a; alap g; } function g() { a; f; }");
        build("alap", "recipe f() { a; alap f; }");
    }

    @Test
    public void testRecursion() {
        ProgramBuilder p = build("recurse", "function f() { a; r; } function r() { if (b) f; }");
        assertEquals(2, p.getProcs()
            .size());
        Procedure fProc = proc("f");
        Term fTerm = this.prog.getBody(fProc);
        Procedure rProc = proc("r");
        Term rTerm = this.prog.getBody(rProc);
        assertEquals(call("a").seq(call(rProc)), fTerm);
        assertEquals(call("b").ifOnly(call(fProc)), rTerm);
        // circular
        buildWrong("circular", "function f() { f; }");
        buildWrong("circular", "function f() { a | g; } function g() { try a; else f; }");
        buildWrong("unguarded", "function f() { try a; } function g() { f; g; }");
        build("guarded", "function f() { try a; else b; } function g() { f; g; }");
        //
        p = build("forward-call", "f; function f() { a;f; }");
        fProc = proc("f");
        assertEquals(call(fProc), p.getMain());
        assertEquals(call("a").seq(call("f")), this.prog.getBody(fProc));
    }

    @Test
    public void testParameters() {
        build("pars",
            "function f(int x, out node n) { iInt(x); node n2; oNode(out n2); bNode-oNode(n2, out n); }");
        Procedure fProc = proc("f");
        CtrlArg xIn = CtrlArg.inVar(QualName.parse("f"), "x", "int");
        CtrlArg nOut = CtrlArg.outVar(QualName.parse("f"), "n", "node");
        CtrlArg n2In = CtrlArg.inVar(QualName.parse("f"), "n2", "node");
        CtrlArg n2Out = CtrlArg.outVar(QualName.parse("f"), "n2", "node");
        assertEquals(call(rule("iInt"), xIn).seq(call(rule("oNode"), n2Out))
            .seq(call(rule("bNode-oNode"), n2In, nOut)), this.prog.getBody(fProc));
        //
        build("r",
            "recipe r(int p, out node q) { choice oNode(out q); or { bNode(out q); bInt(p); } }");
        //
        buildWrong("out", "function f(node p) { oNode(p); }");
        build("out", "function f(node p) { oNode(out p); }");
        buildWrong("out", "function f(out int p) { a | bInt(p); }");
        build("out", "function f(out node p) { oNode(out p) | bNode(out p); }");
    }

    @Test
    public void testMultiple() {
        add("main", "import sub.f; int n; f(out n);");
        add("sub.defF", "package sub; import bInt; function f(out int x) { bInt(out x); g(x); }");
        add("sub.getG", "package sub; import bInt; function g(int y) { bInt(y); }");
        ProgramBuilder p = build();
        Procedure fProc = proc("sub.f");
        Procedure gProc = proc("sub.g");
        assertEquals(call(fProc, CtrlArg.outVar(null, "n", "int")), p.getMain());
        CtrlArg xIn = CtrlArg.inVar(QualName.parse("sub.f"), "x", "int");
        CtrlArg xOut = CtrlArg.outVar(QualName.parse("sub.f"), "x", "int");
        assertEquals(call(rule("bInt"), xOut).seq(call(gProc, xIn)), this.prog.getBody(fProc));
        CtrlArg yIn = CtrlArg.inVar(QualName.parse("sub.g"), "y", "int");
        assertEquals(call(rule("bInt"), yIn), this.prog.getBody(gProc));
    }

    @Test
    public void testRecipes() {
        build("atomic", "function f() { a; b; } recipe r() { a; b; }");
        Template f = proc("f").getTemplate();
        Location start = f.getStart();
        assertEquals(0, start.getTransience());
        Location next = start.getAttempt()
            .get(0)
            .onFinish();
        assertEquals(0, next.getTransience());
        Location finish = next.getAttempt()
            .get(0)
            .onFinish();
        assertEquals(0, finish.getTransience());
        assertTrue(finish.isFinal());
        Template r = proc("r").getTemplate();
        start = r.getStart();
        assertEquals(0, start.getTransience());
        next = start.getAttempt()
            .get(0)
            .onFinish();
        assertEquals(1, next.getTransience());
        finish = next.getAttempt()
            .get(0)
            .onFinish();
        assertEquals(0, finish.getTransience());
        assertTrue(finish.isFinal());
    }

    /** Loads the grammar to be used for testing. */
    protected void initGrammar(String name) {
        if (!name.equals(this.grammarName)) {
            this.testGrammar = loadGrammar(name);
            this.grammarName = name;
        }
    }

    private String grammarName;

    /** Returns the currently loaded grammar. */
    protected Grammar getGrammar() {
        return this.testGrammar;
    }

    private Grammar testGrammar;

    /** Loads a named grammar from {@link #CONTROL_DIR}.*/
    protected Grammar loadGrammar(String name) {
        Grammar result = null;
        try {
            result = Groove.loadGrammar(CONTROL_DIR + name)
                .toGrammar();
        } catch (Exception e) {
            e.printStackTrace();
            fail(e.toString());
        }
        return result;
    }

    /** Returns the rule with a given name. */
    protected Rule rule(String name) {
        return this.testGrammar.getRule(QualName.parse(name));
    }

    /** Builds a program object from a control expression.
     * @param controlName name of the control program
     * @param program control expression; non-{@code null}
     */
    protected ProgramBuilder build(String controlName, String program) {
        ProgramBuilder result = null;
        try {
            QualName qualControlName = QualName.parse(controlName);
            Namespace namespace = createNamespace();
            CtrlTree tree = parse(namespace, qualControlName, program, false);
            result = buildProgram(namespace, Collections.singleton(tree));
        } catch (FormatException e) {
            fail(e.toString());
        }
        return result;
    }

    /** The error for an argument-less call of a rule with a data-valued input parameter
     * points at {@code ask:} parameters; for a node-valued one it does not. */
    @Test
    public void testInputParameterHint() {
        assertTrue(buildErrors("iInt;").contains("not applicable without arguments (use 'ask:'"));
        String nodeErrors = buildErrors("iNode;");
        assertTrue(nodeErrors.contains("not applicable without arguments"));
        assertFalse(nodeErrors.contains("ask:"));
    }

    /** Returns the textual errors of building a control expression, which must be erroneous. */
    private String buildErrors(String program) {
        try {
            Namespace namespace = createNamespace();
            CtrlTree tree = parse(namespace, QualName.parse("wrong"), program, false);
            buildProgram(namespace, Collections.singleton(tree));
            fail(String.format("Expected %s to be erronous, but it isn't", program));
            return "";
        } catch (FormatException e) {
            return e.getErrors().toString();
        }
    }

    /** Attempts to build a program object from a control expression;
     * throws an exception if this succeeds.
     * @param controlName name of the control program
     * @param program control expression; non-{@code null}
     */
    protected void buildWrong(String controlName, String program) {
        try {
            QualName qualControlName = QualName.parse(controlName);
            Namespace namespace = createNamespace();
            CtrlTree tree = parse(namespace, qualControlName, program, false);
            buildProgram(namespace, Collections.singleton(tree));
            fail(String.format("Expected %s to be erronous, but it isn't", program));
        } catch (FormatException e) {
            // this is the expected outcome
            if (DEBUG) {
                System.out.println("Expected exception: " + e.toString());
            }
        }
    }

    /** Incrementally adds control expressions to a complete program.
     * The result can be retrieve by {@link #build()}.
     */
    protected void add(String controlName, String program) {
        if (this.namespace == null) {
            this.namespace = createNamespace();
        }
        try {
            QualName qualControlName = QualName.parse(controlName);
            this.trees.put(qualControlName, parse(this.namespace, qualControlName, program, false));
        } catch (FormatException e) {
            fail(e.toString());
        }
    }

    /** Returns the program built in successive calls to {@link #add(String, String)}. */
    protected ProgramBuilder build() {
        ProgramBuilder result = null;
        try {
            result = buildProgram(this.namespace, this.trees.values());
            this.namespace = null;
            this.trees.clear();
        } catch (FormatException e) {
            fail(e.toString());
        }
        return result;
    }

    /** Name space of the programs added by {@link #add(String, String)}. */
    private Namespace namespace;
    /** Parse trees of the programs added by {@link #add(String, String)}, ordered by name. */
    private final Map<QualName,CtrlTree> trees = new TreeMap<>();

    /** Parses a control program in a given name space, as {@link CtrlLoader#addControl} does internally. */
    private CtrlTree parse(Namespace namespace, QualName controlName, String program,
                           boolean artificial) throws FormatException {
        namespace.setControlInfo(controlName, artificial);
        CtrlTree result = CtrlTree.parse(namespace, program);
        result.setArtificial(artificial);
        return result;
    }

    /**
     * Checks a number of parsed control programs and builds a program from them,
     * as {@link CtrlLoader#buildProgram()} does internally, with the empty block as default main.
     * The builder becomes the most recently built program if building succeeds.
     */
    private ProgramBuilder buildProgram(Namespace namespace,
                                        Collection<CtrlTree> trees) throws FormatException {
        FormatErrorSet errors = new FormatErrorSet();
        ProgramBuilder result = new ProgramBuilder();
        for (CtrlTree tree : trees) {
            try {
                result.add(tree.check().toFragment());
            } catch (FormatException e) {
                errors.addAll(e.getErrors());
            }
        }
        errors.throwException();
        if (result.getMain() == null) {
            QualName mainName = new QualName(CtrlLoader.DEFAULT_MAIN_NAME);
            result.add(parse(namespace, mainName, "{}", true).check().toFragment());
        }
        result.setProperties(namespace.getProperties());
        result.build();
        this.prog = result;
        return result;
    }

    protected Term call(String name) {
        Callable unit = rule(name);
        if (unit == null) {
            unit = proc(name);
        }
        return call(unit);
    }

    protected Term call(Callable proc, CtrlArg... pars) {
        return prot.call(new Call(proc, Arrays.asList(pars)));
    }

    /** Callback factory method for a name space of the test grammar. */
    protected Namespace createNamespace() {
        Namespace result = new Namespace(this.testGrammar.getProperties());
        for (Rule rule : this.testGrammar.getAllRules()) {
            result.addRule(rule);
        }
        prot = result.getPrototype();
        return result;
    }

    private Procedure proc(String name) {
        return this.prog.getProcs().get(QualName.parse(name));
    }

    /** Most recently built program. */
    private ProgramBuilder prog;

    static private Term prot = Term.prototype();

    static private final boolean DEBUG = false;
}
