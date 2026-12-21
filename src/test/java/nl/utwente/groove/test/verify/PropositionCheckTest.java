/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2026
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
package nl.utwente.groove.test.verify;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.Test;

import nl.utwente.groove.io.Groove;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.lts.UserStateProperty;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;
import nl.utwente.groove.verify.Formula;
import nl.utwente.groove.verify.Logic;

/**
 * Tests the check of the propositions in a temporal formula against a
 * transition system (gh #821).
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public class PropositionCheckTest {
    /** Tests calls of actions without special label. */
    @Test
    public void testCall() {
        prepare("junit/samples/attributes");
        correct("set_score");
        wrong("no_such_rule", "not defined");
        // number of arguments
        correct("set_score(n0, 100)");
        wrong("set_score()", "arity 2, not 0");
        wrong("set_score(_)", "arity 2, not 1");
        // type of the arguments
        correct("set_score(_, _)");
        correct("set_gravity(9.81)");
        correct("set_finished(true)");
        correct("set_name('text')");
        wrong("set_score('n0', _)", "Argument 1");
        wrong("set_score(_, n0)", "Argument 2");
        wrong("set_score(_, '100')", "Argument 2");
        wrong("set_gravity(9)", "'real'");
        wrong("set_name(text)", "'string'");
    }

    /** Tests calls and literals where the actions have a special label. */
    @Test
    public void testSpecialLabel() {
        prepare("junit/samples/attributes-label");
        // special label 'sc(%s,%s)'
        correct("sc");
        correct("sc(n0, 100)");
        correct("'sc(n0,100)'");
        wrong("add_score", "special label");
        wrong("'add_score(n0,100)'", "does not match");
        // special label 'grav %s', which is never a call with name 'grav'
        // unless the argument makes it one
        correct("'grav 9.81'");
        correct("grav");
        wrong("gravity", "not defined");
        wrong("set_gravity", "special label");
        wrong("'grav'", "does not match");
        prepare("junit/samples/mc-label");
        // special label 'go'
        correct("go");
        correct("'go'");
        wrong("'going'", "does not match");
        wrong("p", "special label");
        wrong("'p'", "does not match");
    }

    /** Tests literals for actions without special label. */
    @Test
    public void testLiteral() {
        prepare("junit/samples/attributes");
        correct("'set_finished(true)'");
        wrong("'set_finished'", "lacks the arguments");
        wrong("'set_finish(true)'", "does not match");
        wrong("'no such label'", "does not match");
        prepare("junit/samples/mc");
        correct("'p'");
        correct("'p()'");
        wrong("'x'", "does not match");
    }

    /** Tests a recipe and a rule called by it. The rule is accepted, since the
     * grammar does not tell if it is also called outside the recipe. */
    @Test
    public void testRecipe() {
        prepare("junit/control/recipes");
        correct("r");
        correct("r(_)");
        wrong("r(1)", "Argument 1");
        correct("a");
    }

    /** Tests state properties, also as literals. */
    @Test
    public void testStateProperty() {
        var gts = prepare("junit/samples/mc");
        correct("$start");
        correct("$final");
        correct("'$final'");
        wrong("$mine", "not defined");
        wrong("'$mine'", "does not match");
        gts.addStateProperty(new UserStateProperty("mine", "Test", s -> true));
        correct("$mine");
        correct("'$mine'");
        // there is no result yet when LTL is checked
        assertTrue(check(Logic.CTL, "EF $result") == null);
        assertTrue(check(Logic.LTL, "F $result") != null);
        assertTrue(check(Logic.LTL, "F '$result'") != null);
        assertTrue(check(Logic.LTL, "p -> F($result & q)") != null);
    }

    /** Tests that the check against the grammar does not reject unknown state
     * properties, which are the business of the GTS. */
    @Test
    public void testGrammarCheck() throws FormatException {
        var grammar = prepare("junit/samples/mc").getGrammar();
        Formula.parse("F($mine | '$mine')").check(grammar);
        assertThrows(FormatException.class, () -> Formula.parse("F x").check(grammar));
    }

    /** Sets the GTS to that of a given grammar, without exploring it. */
    private GTS prepare(String grammar) {
        try {
            return this.gts = new GTS(Groove.loadGrammar(grammar).toGrammar());
        } catch (IOException | FormatException exc) {
            throw new AssertionError(exc);
        }
    }

    /** Asserts that a given proposition is accepted in both logics. */
    private void correct(String prop) {
        for (var logic : Logic.values()) {
            var error = check(logic, toFormula(logic, prop));
            if (error != null) {
                fail("%s in %s: %s".formatted(prop, logic, error));
            }
        }
    }

    /** Asserts that a given proposition is rejected in both logics,
     * with an error message that contains a given text. */
    private void wrong(String prop, String message) {
        for (var logic : Logic.values()) {
            var error = check(logic, toFormula(logic, prop));
            if (error == null) {
                fail("%s in %s is accepted".formatted(prop, logic));
            } else {
                assertTrue(error, error.contains(message));
            }
        }
    }

    /** Wraps a proposition into a formula of a given logic. */
    private String toFormula(Logic logic, String prop) {
        return logic == Logic.CTL
            ? "true & !EF " + prop
            : "true & !F " + prop;
    }

    /** Parses a formula and checks it against the current GTS.
     * @return the error message, or {@code null} if there is none
     */
    private @Nullable String check(Logic logic, String text) {
        Formula formula;
        try {
            formula = Formula.parse(logic, text);
        } catch (FormatException exc) {
            throw new AssertionError(exc);
        }
        var gts = this.gts;
        assert gts != null; // set by prepare
        try {
            formula.check(gts);
            return null;
        } catch (FormatException exc) {
            return exc.getMessage();
        }
    }

    private @Nullable GTS gts;
}
