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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

import nl.utwente.groove.algebra.Algebra;
import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Algebras;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Keywords;

/** Tests the functionality of the java algebra family. */
public class AlgebrasTest {
    /** Tests consistency of the algebras. */
    @Test
    public void testConsistency() {
        Set<String> names = new HashSet<>();
        for (AlgebraFamily family : AlgebraFamily.values()) {
            for (Sort sort : Sort.values()) {
                if (sort == Sort.USER && family != AlgebraFamily.DEFAULT) {
                    continue;
                }
                Algebra<?> algebra = family.getAlgebra(sort);
                boolean freshName = names.add(algebra.getName());
                assertTrue(freshName);
            }
        }
    }

    /** Smoke-tests the syntax documentation maps: they must be non-empty
     * and carry a tool tip for every syntax line. */
    @Test
    public void testDocMaps() {
        assertFalse(Algebras.getOpDocMap().isEmpty());
        for (var entry : Algebras.getOpDocMap().entrySet()) {
            assertNotNull(entry.getKey());
            assertNotNull(entry.getValue());
        }
        assertFalse(Algebras.getExprDocMap().isEmpty());
        for (var entry : Algebras.getExprDocMap().entrySet()) {
            assertNotNull(entry.getKey());
            assertNotNull(entry.getValue());
        }
    }

    /**
     * Tests the syntax documentation of the sequences: the constants of the
     * sequence sorts share one item that names all of them, and the tool tip
     * of an operator shows sorts rather than Java types.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testSequenceDocs() {
        var literals = Algebras
            .getExprDocMap()
            .entrySet()
            .stream()
            .filter(e -> e.getValue().contains("Sequence literal"))
            .toList();
        assertEquals(1, literals.size());
        var literal = literals.get(0).getValue();
        for (Sort sort : Sort.values()) {
            if (sort.isSequence()) {
                assertTrue(sort.getName(), literal.contains(sort.getName()));
            }
        }
        assertTrue(Algebras
            .getExprDocMap()
            .keySet()
            .stream()
            .anyMatch(k -> k.contains(Keywords.ANYU)));
        for (var entry : Algebras.getOpDocMap().entrySet()) {
            assertFalse(entry.getKey(), entry.getValue().contains("java.util"));
        }
    }
}
