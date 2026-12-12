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

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;

import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.graph.Edge;
import nl.utwente.groove.graph.Element;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.Node;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.graph.plain.PlainNode;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.FileType;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatErrorSet;

/**
 * The grammar on which the declared user types are tested (gh #944): a type graph
 * with a node type {@code A} that has a user-sorted attribute for every way in
 * which one can be declared, and rules and host graphs with a node {@code a}
 * of that type, built from edges between nodes that are created as they are named.
 * The user classes are the stack, queue, counter and polynomial fixtures of
 * {@code nl.utwente.groove.test.algebra.user}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-11")
final class UserTypeFixture {
    private UserTypeFixture() {
        // no instances
    }

    /** Loads the user classes, and given further classes of the same package. */
    static void loadUserClasses(String... more) {
        UserSignature
            .setUserClass(Stream
                .concat(Stream
                    .of("UserTypeStack", "UserTypeQueue", "UserTypeCounter", "UserTypePoly"),
                        Stream.of(more))
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    static void unloadUserClasses() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /**
     * Creates a grammar in a temporary directory with given type graphs, all active.
     * The user classes are loaded afterwards, since the store sets them from the
     * grammar properties when it is created.
     */
    static GrammarModel newGrammar(AspectGraph... types) throws IOException {
        File dir = Files.createTempDirectory("user-type-test").toFile();
        dir.deleteOnExit();
        File gps = new File(dir, "userTypes" + FileType.GRAMMAR.getExtension());
        var store = SystemStore.newStore(gps, true, true);
        store.putGraphs(ResourceKind.TYPE, List.of(types), false);
        // the store's own model, which follows later changes to the store
        var result = store.toGrammarModel();
        result
            .setLocalActiveNames(ResourceKind.TYPE, Stream
                .of(types)
                .map(AspectGraph::getQualName)
                .toArray(QualName[]::new));
        // the store unloads the user classes, as the grammar properties name none
        loadUserClasses();
        return result;
    }

    /** Creates the grammar with the type graph of {@link #typeGraph()}. */
    static GrammarModel newGrammar() throws IOException {
        return newGrammar(typeGraph());
    }

    /**
     * Returns the type graph with a node type {@code A} that has the attributes
     * {@code u} (without declared user type), {@code s} (a stack), {@code q} (a queue),
     * {@code c} (a container) and {@code k} (a counter).
     */
    static AspectGraph typeGraph() {
        return typeGraph("type", "user:u", "user=UserTypeStack:s", "user=UserTypeQueue:q",
                         "user=UserContainer:c", "user=UserTypeCounter:k");
    }

    /** Returns a type graph of a given name with a node type {@code A} that has
     * given labels.
     */
    static AspectGraph typeGraph(String name, String... labels) {
        var plain = new PlainGraph(name, GraphRole.TYPE, true);
        var node = plain.addNode();
        plain.addEdge(node, "type:A", node);
        for (var label : labels) {
            plain.addEdge(node, label, node);
        }
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /** Returns the attribute of {@link #typeGraph()} that is declared as a given
     * sort label says.
     */
    static String attribute(String sortLabel) {
        return switch (sortLabel) {
        case "user=UserTypeStack:" -> "s";
        case "user=UserTypeQueue:" -> "q";
        case "user=UserContainer:" -> "c";
        case "user=UserTypeCounter:" -> "k";
        default -> "u";
        };
    }

    /** Returns an edge, as its source node name, label and target node name;
     * an empty label stands for no edge.
     */
    static String[][] edge(String source, String label, String target) {
        return new String[][] {{source, label, target}};
    }

    /**
     * Builds a graph of a given role with a node {@code a} of type {@code A}
     * and given further edges, between nodes that are created as they are named.
     * A rule graph gets the fields of the type graph of a given grammar,
     * as the rules of the grammar have.
     */
    static AspectGraph graph(GrammarModel grammar, GraphRole role, String[][]... edges) {
        return graph(grammar, "graph", role, edges);
    }

    /**
     * Builds a graph of a given name, as {@link #graph(GrammarModel, GraphRole, String[][][])}
     * does.
     */
    @AIGenerated("Claude Opus 5.5, 2026-11")
    static AspectGraph graph(GrammarModel grammar, String name, GraphRole role,
                             String[][]... edges) {
        var plain = new PlainGraph(name, role, true);
        Map<String,PlainNode> nodes = new LinkedHashMap<>();
        var a = plain.addNode();
        nodes.put("a", a);
        plain.addEdge(a, "type:A", a);
        for (var group : edges) {
            for (var edge : group) {
                var source = nodes.computeIfAbsent(edge[0], k -> plain.addNode());
                var target = nodes.computeIfAbsent(edge[2], k -> plain.addNode());
                if (!edge[1].isEmpty()) {
                    plain.addEdge(source, edge[1], target);
                }
            }
        }
        plain.setFixed();
        var result = AspectGraph.newInstance(plain);
        if (role == GraphRole.RULE) {
            result = result.clone();
            result.setTypeSortMap(grammar.getTypeModel().getTypeSortMap());
            result.setFixed();
        }
        return result;
    }

    /**
     * Returns the errors of a rule of a given grammar, in order, after testing
     * that each has context elements in the source graph of the rule.
     */
    static List<String> ruleErrors(GrammarModel grammar, AspectGraph rule) {
        var model = new RuleModel(grammar, rule);
        return toStrings(model.getErrors(), model.getSource());
    }

    /**
     * Returns given errors as strings, in order, after testing
     * that each has context elements in a given graph.
     */
    static List<String> toStrings(FormatErrorSet errors, AspectGraph source) {
        var result = new ArrayList<String>();
        for (var error : errors) {
            result.add(error.toString());
            var context = error
                .getContext(Element.class)
                .stream()
                .filter(e -> e instanceof Node n
                    ? source.containsNode(n)
                    : source.containsEdge((Edge) e))
                .toList();
            assertFalse(context.isEmpty(), () -> "Error '" + error
                + "' carries no source element, only " + error.getContext(Element.class));
        }
        return result;
    }

    /** Adds given rules to a grammar; they are enabled, as new rules are. */
    @AIGenerated("Claude Opus 5.5, 2026-11")
    static void putRules(GrammarModel grammar, AspectGraph... rules) throws IOException {
        ((SystemStore) grammar.getStore()).putGraphs(ResourceKind.RULE, List.of(rules), false);
    }

    /**
     * Adds a control program named {@link #CONTROL_NAME} to a grammar and makes it
     * the active one.
     */
    @AIGenerated("Claude Opus 5.5, 2026-11")
    static void putControl(GrammarModel grammar, String program) throws IOException {
        ((SystemStore) grammar.getStore())
            .putTexts(ResourceKind.CONTROL, Map.of(CONTROL_NAME, program));
        grammar.setLocalActiveNames(ResourceKind.CONTROL, CONTROL_NAME);
    }

    /**
     * Adds a control program to a grammar, as {@link #putControl} does, and returns
     * its errors as strings, in order, without the {@code line L:C} prefix they carry.
     */
    @AIGenerated("Claude Opus 5.5, 2026-11")
    static List<String> controlErrors(GrammarModel grammar, String program) throws IOException {
        putControl(grammar, program);
        var result = new ArrayList<String>();
        for (var error : grammar.getControlModel(CONTROL_NAME).getErrors()) {
            result.add(error.toString().replaceFirst("^line \\d+:\\d+ ", ""));
        }
        return result;
    }

    /** The name of the control program of {@link #putControl}. */
    static final QualName CONTROL_NAME = QualName.name("control");

    /** Description of the user interface {@code UserContainer} in messages. */
    static final String CONTAINER = "UserContainer (implemented by UserTypeStack, UserTypeQueue)";
    /** The error on count applied to a stack. */
    static final String COUNT_ON_STACK
        = "User operation 'count' is not implemented for a value of type UserTypeStack, only for UserTypeCounter";

    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
