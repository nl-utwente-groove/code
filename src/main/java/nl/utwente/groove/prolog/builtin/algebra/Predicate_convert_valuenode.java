/*
 * Groove Prolog Interface
 * Copyright (C) 2009 Michiel Hendriks, University of Twente
 * 
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 * 
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 * 
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301  USA
 */
package nl.utwente.groove.prolog.builtin.algebra;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import gnu.prolog.term.AtomTerm;
import gnu.prolog.term.CompoundTerm;
import gnu.prolog.term.FloatTerm;
import gnu.prolog.term.IntegerTerm;
import gnu.prolog.term.JavaObjectTerm;
import gnu.prolog.term.Term;
import gnu.prolog.vm.Environment;
import gnu.prolog.vm.Interpreter;
import gnu.prolog.vm.PrologException;
import nl.utwente.groove.algebra.Algebra;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.annotation.Seq;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.util.AIGenerated;

/**
 * Predicate convert_valuenode(+ValueNode,?Atom)
 * @author Michiel Hendriks
 */
public class Predicate_convert_valuenode extends AlgebraPrologCode {
    @Override
    public int execute(Interpreter interpreter, boolean backtrackMode,
            Term[] args) throws PrologException {
        try {
            ValueNode node = getValueNode(args[0]);

            Algebra<?> alg = node.getAlgebra();
            if (alg.isErrorValue(node.getValue())) {
                // an error value has no Java counterpart; it is wrapped as it is, whatever the sort
                return interpreter.unify(args[1], new JavaObjectTerm(node.getValue()));
            }
            Object value = alg.toJavaValue(node.getValue());
            Term result = toTerm(alg.getSort(), value);
            return interpreter.unify(args[1], result);
        } catch (Exception e) {
            return FAIL;
        }
    }

    /**
     * Converts the Java value of a given sort to a Prolog term.
     * The value of a sequence sort becomes a list of the terms of its elements.
     */
    private static Term toTerm(Sort sort, Object value) {
        // no default: a new sort should be a compile error here, not a silent failure
        return switch (sort) {
        case BOOL -> new JavaObjectTerm(value);
        case INT -> IntegerTerm.get((Integer) value);
        case REAL -> new FloatTerm((Double) value);
        case STRING -> AtomTerm.get((String) value);
        // the term holds the record itself; it unifies by reference only
        case USER -> new JavaObjectTerm(canonical(value));
        case INTSEQ, REALSEQ, STRINGSEQ, BOOLSEQ -> {
            Seq<?> seq = (Seq<?>) value;
            Sort elementSort = sort.getElementSort();
            List<Term> elems = new ArrayList<>();
            for (int i = 0; i < seq.size(); i++) {
                elems.add(toTerm(elementSort, seq.value(i)));
            }
            yield CompoundTerm.getList(elems);
        }
        // a sequence of user values is a list of the records, not a Seq
        case USERSEQ -> {
            List<Term> elems = new ArrayList<>();
            for (Object elem : (List<?>) value) {
                elems.add(toTerm(Sort.USER, elem));
            }
            yield CompoundTerm.getList(elems);
        }
        };
    }

    /**
     * Returns the representative of a given user value: the first value equal to it
     * that was converted and is still in use.
     * Object terms unify by reference, and the conversion of a value node does not
     * always yield the same object: a node of the term algebra, such as those of
     * the start graph of a grammar, builds its record anew on every call. Without a
     * representative the term of such a node would not unify with itself, and equal
     * values of distinct graphs would not unify either.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private static Object canonical(Object value) {
        synchronized (CANONICAL) {
            var ref = CANONICAL.get(value);
            Object result = ref == null
                ? null
                : ref.get();
            if (result == null) {
                CANONICAL.put(value, new WeakReference<>(value));
                result = value;
            }
            return result;
        }
    }

    /**
     * The representatives of the user values converted so far, by value.
     * Both the key and the representative are held weakly, so an entry lasts
     * as long as a term or a graph holds the representative.
     */
    private static final Map<Object,WeakReference<Object>> CANONICAL = new WeakHashMap<>();

    @Override
    public void install(Environment env) {
        /**
         * Left blank by design
         */
    }

    @Override
    public void uninstall(Environment env) {
        /**
         * Left blank by design
         */
    }
}
