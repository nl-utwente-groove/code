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

package nl.utwente.groove.test.verify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import nl.utwente.groove.cli.Generator;
import nl.utwente.groove.graph.Graph;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.lts.ExploreResult;
import nl.utwente.groove.lts.LTSLabels;
import nl.utwente.groove.verify.CTLMarker;
import nl.utwente.groove.verify.Formula;
import nl.utwente.groove.verify.CTLModelFacade;

/**
 * Tests the CTLStarFormula class.
 * @author Harmen Kastenberg
 * @version $Revision$
 */
public class CTLTest {
    /**
     * Tests whether the circular buffer fulfils certain properties and whether
     * the number of counter examples is correct for other properties.
     */
    @Test
    public void testCircularBuffer() {
        setGTS("circular-buffer", null);
        testFormula("AG(put|get)", 5);
        testFormula("AX(put)", 4);
        testFormula("EX(put)", 5);
        testFormula("!put | EX(get)", 5);
        testFormula("AG(put)", 0);
    }

    /** Test on a specially designed transition system. */
    @Test
    public void testMC() {
        setGTS("mc", "start");
        testFormula("p & !q", 1);
        testFormula("'p' & !'q'", 1);
        testFormula("E(p U r)", 3);
        testFormula("A(p U r)", 1);
        testFormula("EX r", 3);
        testFormula("!AX r", 3);
        testFormula("EFEG p", 3);
        testFormula("AF(EG p | EG r)", 3);
        testFormula("AX q", 2);
        testFormula("EXEG p", 3);
        testFormula("AXEG p", 0);
        testFormula("AG(p|q)", 3);
        testFormula("AG p", 0);
    }

    /** Tests the weak-until, release and strong-release operators.
     * Regression test for the marking of these operators, which formerly
     * used the naive until-duality {@code A(a W b) = !E(!b U !a)} (missing
     * the strengthening to {@code !a&!b}) and an E-until combinator that
     * built an A-until. Expected counts are hand-derived from the mc
     * transition system: s0 -p-&gt; s1, s0 -p-&gt; s2, s1 -q-&gt; s0,
     * s1 -r-&gt; s1, s2 -p-&gt; s2, s2 -q-&gt; s1, giving the propositions
     * p={s0,s2}, q={s1,s2}, r={s1}. */
    @Test
    public void testMCWeakUntilRelease() {
        setGTS("mc", "start");
        testFormula("A(p W q)", 3);
        testFormula("E(p W q)", 3);
        testFormula("E(p M q)", 1);
        testFormula("A(p M q)", 1);
        testFormula("E(q M p)", 2);
        testFormula("E(p R q)", 2);
        testFormula("A(p R q)", 1);
    }

    /** Tests the equivalence operator (gh #972), which formerly compared its
     * first operand with itself and so held in every state. The expected counts
     * follow from the propositions listed at {@link #testMCWeakUntilRelease()}. */
    @Test
    public void testMCEquivalence() {
        setGTS("mc", "start");
        // holds in s2 only, where both operands hold
        testFormula("p <-> q", 1);
        testFormula("(p -> q) & (q -> p)", 1);
        testFormula("!(p <-> q)", 2);
        // holds in s1, where both operands hold, and in s0, where neither does
        testFormula("q <-> r", 2);
        // the operands are complementary
        testFormula("p <-> r", 0);
        testFormula("p <-> !r", 3);
    }

    /** Test the treatment of parameters in propositions. */
    @Test
    public void testParameters() {
        setGTS("attributes", "start");
        // real parameter
        testFormula("EF 'set_gravity(9.81)'", 1);
        testFormula("EF set_gravity(_)", 1);
        testFormula("EF set_gravity", 1);
        testFormula("EF set_gravity(9)", 0);
        testFormula("EF set_gravity()", 0);
        testFormula("EF set_gravity('text')", 0);
        // text parameter
        testFormula("EX 'set_name(\"attributes test\")'", 1);
        testFormula("EX set_name(\"attributes test\")", 1);
        testFormula("EX set_name( 'attributes test' )", 1);
        testFormula("EX set_name(_)", 1);
        testFormula("EX set_name", 1);
        testFormula("EX set_name( 'attributes  test' )", 0);
        testFormula("EX 'set_name(_)'", 0);
        testFormula("EX 'set_name'", 0);
        testFormula("EX set_name()", 0);
        testFormula("EX set_name(test)", 0);
        // two parameters
        testFormula("EXEX add_score(n0, 100)", 2);
        testFormula("EXEX add_score(_, 100)", 2);
        testFormula("EXEX add_score(n0, _)", 2);
        testFormula("EXEX add_score(_, _)", 2);
        testFormula("EXEX add_score", 2);
        testFormula("EXEX add_score(n3, _)", 0);
        testFormula("EXEX add_score(_)", 0);
        testFormula("EXEX add_score()", 0);
        testFormula("EXEX add_score('n0',100)", 0);
        testFormula("EXEX add_score(n0,'100')", 0);
    }

    /** Test the treatment of special transition labels (gh #855). */
    @Test
    public void testTransitionLabels() {
        setGTS("mc-label", "start");
        // rule p has special transition label 'go'
        testFormula("go & !q", 1);
        testFormula("E(go U r)", 3);
        testFormula("AG(go|q)", 3);
        testFormula("AG go", 0);
        // the special label replaces the rule name
        testFormula("EF p", 0);
        setGTS("attributes-label", "start");
        // rule set_gravity has special label 'grav %s', which does not
        // format to a parseable call and so is matched as a literal
        testFormula("EF 'grav 9.81'", 1);
        testFormula("EF grav", 0);
        testFormula("EF set_gravity(_)", 0);
        // rule add_score has special label 'sc(%s,%s)', which formats
        // to a parseable call and so supports argument matching
        testFormula("EXEX sc(n0, 100)", 2);
        testFormula("EXEX sc(_, _)", 2);
        testFormula("EXEX sc(n3, _)", 0);
        testFormula("EXEX sc", 2);
        testFormula("EXEX add_score(n0, 100)", 0);
    }

    /** Test on a specially designed transition system. */
    @Test
    public void testSpecialLabels() {
        setGTS("mc", "start-with-final", "-s", "crule:r");
        testFormula("EF $start", 1);
        testFormula("EF $open", 3);
        testFormula("EF $final", 3);
        testFormula("EF $result", 3);
        setGTS("mc", "start", "-s", "crule:r", "-a", "any");
        testFormula("EF $start", 1);
        testFormula("EF $open", 3);
        testFormula("EF $final", 0);
        testFormula("EF $result", 3);
    }

    /** Sets the GTS to a given grammar in the JUnit samples. */
    private void setGTS(String grammarName, String startGraphName, String... otherArgs) {
        try {
            File tmp = File.createTempFile("gts-" + grammarName, ".gxl");
            this.ltsLabels = new LTSLabels("sfro");
            List<String> genArgs = new ArrayList<>();
            genArgs
                .addAll(Arrays
                    .asList("-v", "0", "-o", tmp.getCanonicalPath(), "-ef",
                            this.ltsLabels.toString()));
            genArgs.addAll(Arrays.asList(otherArgs));
            genArgs.add("junit/samples/" + grammarName);
            if (startGraphName != null) {
                genArgs.add(startGraphName);
            }
            Generator generator = new Generator(genArgs.toArray(new String[0]));
            this.result = generator.start();
            this.gtsGraph = Groove.loadGraph(tmp);
            tmp.delete();
        } catch (Exception e) {
            e.printStackTrace();
            Assert.fail(e.getMessage());
        }
    }

    /** Tests the number of counterexamples in the current;y
     * set GTS for a given formula. */
    private void testFormula(String formula, int stateCount) {
        try {
            // all states satisfy the following property
            Formula property = Formula.parse(formula).toCtlFormula();
            CTLMarker marker = new CTLMarker(property, CTLModelFacade.newModel(this.result));
            assertEquals(stateCount, marker.getCount());
            marker = new CTLMarker(property, CTLModelFacade.newModel(this.gtsGraph, this.ltsLabels));
            assertEquals(stateCount, marker.getCount());
        } catch (Exception efe) {
            fail(efe.getMessage());
        }
    }

    /** Transistion system used by this test. */
    private ExploreResult result;
    private LTSLabels ltsLabels;
    private Graph gtsGraph;
}
