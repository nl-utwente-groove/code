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
package nl.utwente.groove.gui.tree;

import static nl.utwente.groove.util.HTMLConverter.HTML_TAG;

import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JTree;
import javax.swing.ToolTipManager;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.UserCatalog;
import nl.utwente.groove.algebra.UserCatalog.ClassKind;
import nl.utwente.groove.algebra.UserCatalog.Entry;
import nl.utwente.groove.algebra.UserCatalog.Op;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.gui.display.DismissDelayer;
import nl.utwente.groove.gui.look.Values;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.line.Line;
import nl.utwente.groove.util.line.Line.Style;

/**
 * Tree of the loaded user classes (gh #945), over a {@link UserCatalog}.
 * A user class is shown as a node type is in the label tree: by its name,
 * in bold for a user type and in italic for a user interface, with below it
 * <ul>
 * <li> its fields, as the attributes of a node type;
 * <li> the operations it declares on a value, by name;
 * <li> one node, collapsed at first, for every user interface that it implements
 * or extends, with the operations it has on a value through that interface;
 * <li> the static operations it declares, by name and underlined.
 * </ul>
 * The user types and user interfaces come first and are expanded at first; the classes
 * that only hold static operations come after them and are collapsed at first.
 * An operation that hides a built-in operator on sequences has the warning colour.
 * Every node has the documentation of its class or operation as tool tip.
 * The tree offers nothing beyond that and the expansion of its nodes;
 * in particular, nothing can be selected in it.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class UserTypeTree extends JTree {
    /** Constructs a tree that shows no user classes yet. */
    public UserTypeTree() {
        super(new DefaultMutableTreeNode());
        setRootVisible(false);
        setShowsRootHandles(true);
        // there is nothing to select: this also keeps a row from being painted as selected
        setSelectionModel(null);
        var renderer = new DefaultTreeCellRenderer();
        renderer.setBackgroundNonSelectionColor(null);
        renderer.setLeafIcon(null);
        renderer.setClosedIcon(null);
        renderer.setOpenIcon(null);
        setCellRenderer(renderer);
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new DismissDelayer(this));
        setBackground(null);
    }

    /** Returns the catalogue that this tree shows.
     * @return the catalogue; {@code null} if none has been set yet
     */
    public @Nullable UserCatalog getCatalog() {
        return this.catalog;
    }

    /** Makes this tree show the currently loaded user classes, if it does not do so already.
     * @return the catalogue that the tree now shows
     * @see UserSignature#getCatalog()
     */
    public UserCatalog refresh() {
        var result = UserSignature.getCatalog();
        setCatalog(result);
        return result;
    }

    /** Makes this tree show a given catalogue.
     * Does nothing if that is the catalogue being shown: a catalogue is immutable,
     * and another one is built whenever the user classes are loaded.
     * Otherwise, the nodes of the classes and interfaces that were shown before
     * are expanded or collapsed as they were.
     */
    public void setCatalog(UserCatalog catalog) {
        if (catalog == this.catalog) {
            return;
        }
        var expansion = getExpansion();
        this.catalog = catalog;
        var root = new DefaultMutableTreeNode();
        for (var entry : catalog.getEntries()) {
            root.add(createNode(entry));
        }
        // this collapses all nodes below the root
        setModel(new DefaultTreeModel(root));
        // the nodes of the classes before those below them, as expanding a node
        // expands the ones above it
        for (int i = 0; i < root.getChildCount(); i++) {
            var classNode = (Node) root.getChildAt(i);
            setExpansion(classNode, expansion);
            if (!isExpanded(new TreePath(classNode.getPath()))) {
                continue;
            }
            for (int j = 0; j < classNode.getChildCount(); j++) {
                setExpansion((Node) classNode.getChildAt(j), expansion);
            }
        }
    }

    /** The catalogue being shown, if any. */
    private @Nullable UserCatalog catalog;

    /** Returns, for the key of every inner node that is now in the tree, whether it shows expanded. */
    private Map<String,@Nullable Boolean> getExpansion() {
        Map<String,@Nullable Boolean> result = new HashMap<>();
        var root = (DefaultMutableTreeNode) getModel().getRoot();
        var nodes = root.depthFirstEnumeration();
        while (nodes.hasMoreElements()) {
            if (nodes.nextElement() instanceof Node node) {
                var key = node.getKey();
                if (key != null) {
                    result.put(key, isExpanded(new TreePath(node.getPath())));
                }
            }
        }
        return result;
    }

    /** Expands a given node if it is an inner node that was expanded according to
     * a given record of the expansion, or one that is not in the record and
     * is expanded at first.
     */
    private void setExpansion(Node node, Map<String,@Nullable Boolean> expansion) {
        var key = node.getKey();
        if (key != null) {
            var expanded = expansion.get(key);
            if (expanded == null
                ? node.isExpandedAtFirst()
                : expanded) {
                expandPath(new TreePath(node.getPath()));
            }
        }
    }

    /** Creates the node of a user class, with the nodes of its fields and operations. */
    private Node createNode(Entry entry) {
        var result = new Node(entry.getLine(), entry.getToolTip(), getKey(entry),
            entry.getKind() != ClassKind.HOLDER);
        entry.getFields().forEach(f -> result.add(createNode(f)));
        entry.getOps().stream().filter(o -> !o.isStatic()).forEach(o -> result.add(createNode(o)));
        for (var inherited : entry.getInterfaces()) {
            var node = createNode(entry, inherited);
            // the fields of the user interface may be all that a user type has through it
            if (!node.isLeaf()) {
                result.add(node);
            }
        }
        entry.getOps().stream().filter(Op::isStatic).forEach(o -> result.add(createNode(o)));
        return result;
    }

    /** Creates the node, under a user class, of a user interface that it implements or extends,
     * with the nodes of the operations that the class has on a value through the user interface.
     * The fields of the user interface are among them for a user interface that extends it,
     * and not for a user type that implements it, which has them as fields of its own.
     * @param entry the user class
     * @param inherited the user interface that it implements or extends
     */
    private Node createNode(Entry entry, Entry inherited) {
        var result = new Node(inherited.getLine(), inherited.getToolTip(),
            getKey(entry) + "/" + getKey(inherited), false);
        if (entry.getKind() == ClassKind.INTERFACE) {
            inherited.getFields().forEach(f -> result.add(createNode(f)));
        }
        inherited
            .getOps()
            .stream()
            .filter(o -> !o.isStatic())
            .forEach(o -> result.add(createNode(o)));
        return result;
    }

    /** Creates the node of a field or operation. */
    private Node createNode(Op op) {
        var line = op.line();
        if (op.isStatic()) {
            line = line.style(Style.UNDERLINE);
        }
        if (op.hidden() != null) {
            line = line.color(Values.WARNING_COLOR);
        }
        return new Node(line, op.toolTip(), null, false);
    }

    /** Returns the key by which the expansion of the node of a user class is remembered. */
    private String getKey(Entry entry) {
        return entry.getUserClass().getName();
    }

    @Override
    public @Nullable String getToolTipText(@Nullable MouseEvent evt) {
        if (evt == null) {
            return null;
        }
        var path = getPathForLocation(evt.getX(), evt.getY());
        return path != null && path.getLastPathComponent() instanceof Node node
            ? node.getToolTip()
            : null;
    }

    /** Node of the tree, for a user class or for one of its fields or operations. */
    private static class Node extends DefaultMutableTreeNode {
        /** Constructs a node.
         * @param line the text of the node
         * @param toolTip the HTML-formatted tool tip of the node
         * @param key key by which the expansion of the node is remembered
         * when the tree is built anew; {@code null} for a node without nodes below it
         * @param expandedAtFirst flag indicating that the node is expanded as long as
         * the user has not collapsed it
         */
        Node(Line line, String toolTip, @Nullable String key, boolean expandedAtFirst) {
            super(HTML_TAG.on(line.toHTMLString()));
            this.toolTip = toolTip;
            this.key = key;
            this.expandedAtFirst = expandedAtFirst;
        }

        /** Returns the HTML-formatted tool tip of this node. */
        String getToolTip() {
            return this.toolTip;
        }

        private final String toolTip;

        /** Returns the key by which the expansion of this node is remembered.
         * @return the key; {@code null} for the node of a field or operation
         */
        @Nullable
        String getKey() {
            return this.key;
        }

        private final @Nullable String key;

        /** Indicates if this node is expanded when it is first shown. */
        boolean isExpandedAtFirst() {
            return this.expandedAtFirst;
        }

        private final boolean expandedAtFirst;
    }
}
