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

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;

import javax.swing.Icon;
import javax.swing.JTabbedPane;
import javax.swing.JTree;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTreeUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.algebra.UserCatalog;
import nl.utwente.groove.algebra.UserCatalog.ClassKind;
import nl.utwente.groove.algebra.UserCatalog.Entry;
import nl.utwente.groove.algebra.UserCatalog.Op;
import nl.utwente.groove.algebra.UserCatalog.OpForm;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.gui.display.DismissDelayer;
import nl.utwente.groove.gui.look.Values;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.line.Line;

/**
 * Tree of the loaded user classes (gh #945), over a {@link UserCatalog}.
 * A user class is shown as a node type is in the label tree: by its name,
 * in bold for a user type and in bold italic for a user interface, with below it
 * <ul>
 * <li> its fields, as the attributes of a node type;
 * <li> its constructor, if it is a user type;
 * <li> the operations it declares on a value, by name;
 * <li> one node, collapsed at first, for every user interface that it implements
 * or extends, with the operations it has on a value through that interface;
 * the node has the icon by which the label tree marks a supertype;
 * <li> the static operations it declares, by name.
 * </ul>
 * The tree has the look of the label tree (see {@link CheckboxTree}) in its background,
 * its handles and the spacing of its rows.
 * The user types and user interfaces come first and are expanded at first; the classes
 * that only hold static operations come after them and are collapsed at first.
 * An operation that hides a built-in operator on sequences has the warning colour.
 * Every field and operation has an icon that says which of the two it is
 * (see {@link #getIcon(OpForm)}).
 * Every node has the documentation of its class or operation as tool tip.
 * The tree offers nothing beyond that and the expansion of its nodes;
 * in particular, nothing can be selected in it. A place that refers to a user class
 * can have its node revealed (see {@link #reveal(Class)}).
 * <p>
 * In its reduced form, the tree has the user types only, each with its fields
 * and nothing else: this is what there is to know of a user value that is not
 * called upon, as in a state. A user interface is not in it, as every value is of
 * a user type, which has the fields that its user interfaces declare as its own.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class UserTypeTree extends JTree {
    /** Constructs a tree in the full form that shows no user classes yet. */
    public UserTypeTree() {
        this(false);
    }

    /** Constructs a tree that shows no user classes yet.
     * @param reduced if {@code true}, the tree is in the reduced form: it has the
     * user types only, with their fields and nothing else
     */
    public UserTypeTree(boolean reduced) {
        super(new DefaultMutableTreeNode());
        this.reduced = reduced;
        setRootVisible(false);
        setShowsRootHandles(true);
        // the label tree has this user interface rather than that of the look-and-feel
        setUI(new BasicTreeUI());
        setLargeModel(true);
        // there is nothing to select: this also keeps a row from being painted as selected
        setSelectionModel(null);
        setCellRenderer(new Renderer());
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new DismissDelayer(this) {
            @Override
            public void mousePressed(MouseEvent e) {
                super.mousePressed(e);
                clearRevealed();
            }
        });
    }

    /* Remembers the background for the time that the tree is enabled, as the label tree does. */
    @Override
    public void setBackground(@Nullable Color background) {
        if (background != null) {
            this.enabledBackground = background;
        }
        super.setBackground(background);
    }

    /**
     * In addition to delegating the method to {@code super}, sets the
     * background colour to {@code null} when disabled and back to the last one
     * that was set when enabled, as the label tree does.
     */
    @Override
    public void setEnabled(boolean enabled) {
        if (enabled != isEnabled()) {
            super.setBackground(enabled
                ? this.enabledBackground
                : null);
        }
        super.setEnabled(enabled);
    }

    /** The last background colour that was set and is not {@code null}. */
    private @Nullable Color enabledBackground;

    /** Sets whether a hatch pattern is painted over this tree, as there is over
     * the label tree of a state that is absent.
     */
    public void setHatched(boolean hatched) {
        if (hatched != this.hatched) {
            this.hatched = hatched;
            repaint();
        }
    }

    /** Flag indicating that a hatch pattern is painted over this tree. */
    private boolean hatched;

    @Override
    protected void paintComponent(@Nullable Graphics g) {
        super.paintComponent(g);
        if (this.hatched && g != null) {
            Values.paintHatch(this, g);
        }
    }

    /** Indicates if this tree is in the reduced form: the user types only,
     * with their fields and nothing else.
     */
    public boolean isReduced() {
        return this.reduced;
    }

    /** Flag indicating that this tree is in the reduced form. */
    private final boolean reduced;

    /** Indicates if this tree has no nodes.
     * That is so if no catalogue has been set or the catalogue is empty; and,
     * for a tree in the reduced form, if the catalogue has no user types.
     */
    public boolean isEmpty() {
        return ((TreeNode) getModel().getRoot()).getChildCount() == 0;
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
        this.revealed = null;
        var root = new DefaultMutableTreeNode();
        for (var entry : catalog.getEntries()) {
            if (!this.reduced || entry.getKind() == ClassKind.TYPE) {
                root.add(createNode(entry));
            }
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

    /** Indicates if this tree has a node for a given user class.
     * A tree in the reduced form has one for a user type only.
     */
    public boolean hasNode(Class<?> userClass) {
        return getNode(userClass) != null;
    }

    /**
     * Reveals the node of a given user class, as a place does that refers to the class
     * (such as the entry of an attribute of that type in the label tree):
     * the tab that this tree is in, if any, is brought in front; the node is expanded
     * and scrolled to, with as much of what is below it as fits; and its line is
     * emphasised, until the mouse is pressed on this tree, another node is revealed
     * or the user classes are loaded anew.
     * This stands in for a selection, which the tree does not have.
     * @return {@code true} if the tree has a node for the class
     * @see #hasNode(Class)
     */
    public boolean reveal(Class<?> userClass) {
        var node = getNode(userClass);
        if (node == null) {
            return false;
        }
        // the innermost tabbed pane is the info panel
        Component child = this;
        for (var parent = getParent(); parent != null; parent = parent.getParent()) {
            if (parent instanceof JTabbedPane pane) {
                pane.setSelectedComponent(child);
                break;
            }
            child = parent;
        }
        var path = new TreePath(node.getPath());
        expandPath(path);
        this.revealed = node;
        var bounds = getPathBounds(path);
        if (bounds != null) {
            // the line of the class comes at the top if there is more below it than fits
            bounds.x = 0;
            bounds.height = Math.max(bounds.height, getVisibleRect().height);
            scrollRectToVisible(bounds);
        }
        repaint();
        return true;
    }

    /** Indicates if the line of a given user class is emphasised, which it is
     * after the node of the class was revealed.
     * @see #reveal(Class)
     */
    public boolean isRevealed(Class<?> userClass) {
        var revealed = this.revealed;
        return revealed != null && revealed == getNode(userClass);
    }

    /** Stops emphasising the line of the node that was revealed, if any. */
    private void clearRevealed() {
        if (this.revealed != null) {
            this.revealed = null;
            repaint();
        }
    }

    /** The node that was revealed last and whose line is emphasised, if any. */
    private @Nullable Node revealed;

    /** Returns the node of a given user class.
     * @return the node; {@code null} if this tree has none for the class
     */
    private @Nullable Node getNode(Class<?> userClass) {
        var key = userClass.getName();
        var root = (TreeNode) getModel().getRoot();
        for (int i = 0; i < root.getChildCount(); i++) {
            if (root.getChildAt(i) instanceof Node node && key.equals(node.getKey())) {
                return node;
            }
        }
        return null;
    }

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

    /** Creates the node of a user class, with the nodes of its fields and,
     * unless the tree is in the reduced form, of its operations.
     */
    private Node createNode(Entry entry) {
        var result = new Node(entry.getLine(), null, entry.getToolTip(), getKey(entry),
            entry.getKind() != ClassKind.HOLDER);
        entry.getFields().forEach(f -> result.add(createNode(f)));
        if (this.reduced) {
            return result;
        }
        var constructor = entry.getConstructor();
        if (constructor != null) {
            result.add(createNode(constructor));
        }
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
        var result = new Node(inherited.getLine(), TypeTree.getModeIcon(false),
            inherited.getToolTip(), getKey(entry) + "/" + getKey(inherited), false);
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

    /** Creates the node of a field or operation.
     * What the line is (a field, a constructor, an operation on a value or
     * a static one) is said by its icon, not by its style.
     */
    private Node createNode(Op op) {
        var line = op.line();
        if (op.hidden() != null) {
            line = line.color(Values.WARNING_COLOR);
        }
        return new Node(line, getIcon(op.form()), op.toolTip(), null, false);
    }

    /**
     * Returns the icon in front of the line of a field or operation of a given form.
     * The icon is the first letter of what the line is, in a box: F for a field,
     * C for a constructor, O for an operation on a value and S for a static operation.
     */
    public static Icon getIcon(OpForm form) {
        return switch (form) {
        case FIELD -> MemberIcon.FIELD;
        case CONSTRUCTOR -> MemberIcon.CONSTRUCTOR;
        case METHOD -> MemberIcon.METHOD;
        case STATIC -> MemberIcon.STATIC;
        };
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

    /** Renderer of the nodes: a label without the icons of a tree, with the icon
     * of the node if it has one, and with the insets of a row of the label tree.
     */
    private static class Renderer extends DefaultTreeCellRenderer {
        Renderer() {
            setBackgroundNonSelectionColor(null);
            setLeafIcon(null);
            setClosedIcon(null);
            setOpenIcon(null);
            setBorder(new EmptyBorder(0, 2, 0, 7));
        }

        @Override
        public Component getTreeCellRendererComponent(@Nullable JTree tree, @Nullable Object value,
                                                      boolean sel, boolean expanded, boolean leaf,
                                                      int row, boolean hasFocus) {
            super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
            var icon = value instanceof Node node
                ? node.getIcon()
                : null;
            setIcon(icon);
            // a label derives the icon for when it is disabled from an image only;
            // an icon that is painted does that itself
            setDisabledIcon(icon instanceof MemberIcon
                ? icon
                : null);
            // the line of a node that was revealed has the background of a selection
            // in a tree without the focus, which goes with the colours of the lines;
            // the look-and-feel may leave the background of a row to the tree
            // (as the label tree finds), so the label paints it itself
            boolean revealed = tree instanceof UserTypeTree t && value != null
                && value == t.revealed;
            Color background = null;
            if (revealed) {
                background = UIManager.getColor("Tree.selectionInactiveBackground");
                if (background == null) {
                    background = getBackgroundSelectionColor();
                }
            }
            setOpaque(background != null);
            setBackground(background);
            return this;
        }
    }

    /** Icon in front of the line of a field or operation, which says what it is.
     * The icon is painted pixel by pixel and without anti-aliasing: at this size
     * a curve, a slanted line or a letter of a font that is drawn is a patch of grey
     * pixels, none of them of the full colour.
     * There are three designs, of which {@link #STYLE} selects one.
     */
    private enum MemberIcon implements Icon {
        /** An F in a box, or an open square. */
        FIELD("#####/#..../#..../####./#..../#..../#....", ""),
        /** A C in a box, or an open diamond with a superscript C. */
        CONSTRUCTOR(".###./#...#/#..../#..../#..../#...#/.###.", ".###/#.../#.../#.../.###"),
        /** An O in a box, or an open diamond. */
        METHOD(".###./#...#/#...#/#...#/#...#/#...#/.###.", ""),
        /** An S in a box, or an open diamond with a superscript S. */
        STATIC(".####/#..../#..../.###./....#/....#/####.", ".###/#.../.##./...#/###.");

        /** Constructs an icon.
         * @param letter the rows of the letter in the box, separated by slashes,
         * with a {@code #} for every pixel that is painted
         * @param mark the rows of the letter at the upper right of a diamond,
         * in the same form; empty if the diamond has no letter
         */
        MemberIcon(String letter, String mark) {
            this.letter = letter.split("/");
            this.mark = mark.isEmpty()
                ? new String[0]
                : mark.split("/");
        }

        /** The rows of pixels of the letter in the box. */
        private final String[] letter;
        /** The rows of pixels of the letter at the upper right of the diamond, if any. */
        private final String[] mark;

        @Override
        public void paintIcon(@Nullable Component c, @Nullable Graphics g, int x, int y) {
            if (g == null) {
                return;
            }
            var g2 = (Graphics2D) g.create();
            g2.translate(x, y);
            g2
                .setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                  RenderingHints.VALUE_ANTIALIAS_OFF);
            boolean enabled = c == null || c.isEnabled();
            switch (STYLE) {
            case BOXED -> paintBoxed(g2, enabled);
            case SHAPE -> paintShape(g2, enabled, false);
            case FILLED_SHAPE -> paintShape(g2, enabled, true);
            }
            g2.dispose();
        }

        /** Paints the icon as a letter in a box: the box in grey, so that
         * the letter is what is seen.
         */
        private void paintBoxed(Graphics2D g, boolean enabled) {
            g.setColor(enabled
                ? BOX_COLOR
                : DISABLED_BOX_COLOR);
            paintSquare(g, BOX_X, BOX_Y, BOX_SIDE);
            g.setColor(enabled
                ? COLOR
                : DISABLED_COLOR);
            paintPixels(g, this.letter, BOX_X + (BOX_SIDE - this.letter[0].length()) / 2,
                        BOX_Y + (BOX_SIDE - this.letter.length) / 2);
        }

        /** Paints the icon as a shape: a square for a field and a diamond for an operation,
         * with a letter at the upper right for a constructor and a static operation.
         * The shapes have the same centre, at the lower left of the icon,
         * which leaves the upper right for the letter.
         * @param filled if {@code true}, the inside of the shape is light grey
         */
        private void paintShape(Graphics2D g, boolean enabled, boolean filled) {
            if (filled) {
                g.setColor(FILL_COLOR);
                if (this == FIELD) {
                    int r = SQUARE_RADIUS - 1;
                    g.fillRect(CENTRE_X - r, CENTRE_Y - r, 2 * r + 1, 2 * r + 1);
                } else {
                    for (int d = 0; d < DIAMOND_RADIUS - 1; d++) {
                        paintRing(g, d);
                    }
                }
            }
            g.setColor(enabled
                ? COLOR
                : DISABLED_COLOR);
            if (this == FIELD) {
                int r = SQUARE_RADIUS;
                paintSquare(g, CENTRE_X - r, CENTRE_Y - r, 2 * r + 1);
            } else {
                // two rings of pixels: one ring is a line of which the pixels touch
                // at their corners only, which is lighter than the sides of the square
                paintRing(g, DIAMOND_RADIUS);
                paintRing(g, DIAMOND_RADIUS - 1);
            }
            g.setColor(enabled
                ? MARK_COLOR
                : DISABLED_COLOR);
            paintPixels(g, this.mark, MARK_X, MARK_Y);
        }

        /** Paints the outline of a square with given upper left corner and side. */
        private void paintSquare(Graphics2D g, int x, int y, int side) {
            g.fillRect(x, y, side, 1);
            g.fillRect(x, y + side - 1, side, 1);
            g.fillRect(x, y, 1, side);
            g.fillRect(x + side - 1, y, 1, side);
        }

        /** Paints the pixels at a given distance from the centre of the shape,
         * counted in steps to the side and up or down: the outline of a diamond.
         */
        private void paintRing(Graphics2D g, int distance) {
            for (int dx = -distance; dx <= distance; dx++) {
                int dy = distance - Math.abs(dx);
                g.fillRect(CENTRE_X + dx, CENTRE_Y - dy, 1, 1);
                g.fillRect(CENTRE_X + dx, CENTRE_Y + dy, 1, 1);
            }
        }

        /** Paints rows of pixels, with their upper left corner at a given position. */
        private void paintPixels(Graphics2D g, String[] rows, int x, int y) {
            for (int row = 0; row < rows.length; row++) {
                var pixels = rows[row];
                for (int col = 0; col < pixels.length(); col++) {
                    if (pixels.charAt(col) == '#') {
                        g.fillRect(x + col, y + row, 1, 1);
                    }
                }
            }
        }

        @Override
        public int getIconWidth() {
            return WIDTH;
        }

        @Override
        public int getIconHeight() {
            return HEIGHT;
        }

        /** Design of the icons. */
        private enum Style {
            /** The first letter of what the line is (F for a field, C for a constructor,
             * O for an operation on a value, S for a static operation) in a box.
             */
            BOXED,
            /** A square for a field and a diamond for an operation, with a superscript
             * C for a constructor and S for a static operation.
             */
            SHAPE,
            /** As {@link #SHAPE}, with the inside of the shape in light grey. */
            FILLED_SHAPE
        }

        /** The design that is painted. The letter in a box is Arend's choice
         * of 2026-12-19; the two with shapes are kept for him to consider again.
         */
        private static final Style STYLE = Style.BOXED;
        /** Width of the icon, which is that of the icon of a supertype in the label tree. */
        private static final int WIDTH = 14;
        /** Height of the icon, which is that of the icon of a supertype in the label tree. */
        private static final int HEIGHT = 16;
        /** Column of the left side of the box. */
        private static final int BOX_X = 0;
        /** Row of the top of the box, which makes it stand on the base line of the text
         * and reach as high as a capital.
         */
        private static final int BOX_Y = 2;
        /** Width and height of the box: a letter of 5 by 7 pixels, the sides,
         * and a pixel between them above and below and two to the left and right.
         */
        private static final int BOX_SIDE = 11;
        /** Column of the centre of the shape. */
        private static final int CENTRE_X = 4;
        /** Row of the centre of the shape. */
        private static final int CENTRE_Y = 9;
        /** Number of pixels between the centre of the square and its sides, the side included. */
        private static final int SQUARE_RADIUS = 3;
        /** Number of pixels between the centre of the diamond and its corners, the corner
         * included. One more than that of the square: a diamond is half as large as
         * the square around it.
         */
        private static final int DIAMOND_RADIUS = 4;
        /** Column of the left side of the letter at the upper right of a diamond. */
        private static final int MARK_X = 9;
        /** Row of the top of the letter at the upper right of a diamond. */
        private static final int MARK_Y = 2;
        /** Colour of the letter in the box, and of the shape. */
        private static final Color COLOR = Color.BLACK;
        /** Colour of the box, which is lighter than the letter in it. */
        private static final Color BOX_COLOR = Color.GRAY;
        /** Colour of the letter at the upper right of a diamond,
         * which is lighter than the shape that it says something about.
         */
        private static final Color MARK_COLOR = Color.DARK_GRAY;
        /** Colour of the inside of a filled shape. */
        private static final Color FILL_COLOR = new Color(0xD8D8D8);
        /** Colour of the letters and the shape in a tree that is disabled. */
        private static final Color DISABLED_COLOR = Color.GRAY;
        /** Colour of the box in a tree that is disabled. */
        private static final Color DISABLED_BOX_COLOR = Color.LIGHT_GRAY;
    }

    /** Node of the tree, for a user class or for one of its fields or operations. */
    private static class Node extends DefaultMutableTreeNode {
        /** Constructs a node.
         * @param line the text of the node
         * @param icon the icon in front of the text, if any
         * @param toolTip the HTML-formatted tool tip of the node
         * @param key key by which the expansion of the node is remembered
         * when the tree is built anew; {@code null} for a node without nodes below it
         * @param expandedAtFirst flag indicating that the node is expanded as long as
         * the user has not collapsed it
         */
        Node(Line line, @Nullable Icon icon, String toolTip, @Nullable String key,
             boolean expandedAtFirst) {
            super(HTML_TAG.on(line.toHTMLString()));
            this.icon = icon;
            this.toolTip = toolTip;
            this.key = key;
            this.expandedAtFirst = expandedAtFirst;
        }

        /** Returns the icon in front of the text of this node.
         * @return the icon; {@code null} if the node has none
         */
        @Nullable
        Icon getIcon() {
            return this.icon;
        }

        private final @Nullable Icon icon;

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
