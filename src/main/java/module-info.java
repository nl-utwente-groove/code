/**
 * Module declaration for GROOVE
 */
module nl.utwente.groove {
    // Exported packages form the API contract of the library. The set is kept
    // deliberately small: extending it on request is cheap, retracting an export
    // is a breaking change. -Xlint:exports (pom.xml) reports every exported
    // signature that mentions a type of an unexported package, so the set must
    // stay closed under signature reachability; extend it only for that reason
    // or for a real client need. Not exported: the Simulator and its view layer
    // (gui.*, under reconstruction for gh #909), the matching engines
    // (match.plan, match.automaton), the control compiler (control.parse, with
    // its generated ANTLR classes, and control.term as its term level), the
    // exploration engine's internals
    // (explore.util, explore.verify; explore.engine itself is exported as the
    // strategy extension point), the concrete import/export formats, the
    // Prolog predicate implementations and the remaining utility packages.
    //
    // -- the pipeline from grammar on disk to state space
    exports nl.utwente.groove;
    exports nl.utwente.groove.io.store;
    exports nl.utwente.groove.io.graph;
    exports nl.utwente.groove.io.external;
    exports nl.utwente.groove.grammar;
    exports nl.utwente.groove.grammar.model;
    exports nl.utwente.groove.grammar.aspect;
    exports nl.utwente.groove.grammar.host;
    exports nl.utwente.groove.grammar.type;
    exports nl.utwente.groove.grammar.rule;
    exports nl.utwente.groove.graph;
    exports nl.utwente.groove.graph.plain;
    exports nl.utwente.groove.graph.iso;
    exports nl.utwente.groove.graph.layout;
    exports nl.utwente.groove.match;
    exports nl.utwente.groove.transform;
    exports nl.utwente.groove.transform.oracle;
    exports nl.utwente.groove.lts;
    exports nl.utwente.groove.explore;
    exports nl.utwente.groove.explore.config;
    exports nl.utwente.groove.explore.feature;
    exports nl.utwente.groove.explore.result;
    exports nl.utwente.groove.explore.engine;
    exports nl.utwente.groove.verify;
    exports nl.utwente.groove.prolog;
    exports nl.utwente.groove.prolog.builtin;
    // -- command-line tools
    exports nl.utwente.groove.cli;
    // -- Prolog predicate classes are instantiated by the Prolog engine
    exports nl.utwente.groove.prolog.builtin.algebra to gnuprologjava;
    exports nl.utwente.groove.prolog.builtin.graph to gnuprologjava;
    exports nl.utwente.groove.prolog.builtin.lts to gnuprologjava;
    exports nl.utwente.groove.prolog.builtin.rule to gnuprologjava;
    exports nl.utwente.groove.prolog.builtin.trans to gnuprologjava;
    exports nl.utwente.groove.prolog.builtin.type to gnuprologjava;
    // -- data values and their expressions
    exports nl.utwente.groove.algebra;
    exports nl.utwente.groove.algebra.syntax;
    exports nl.utwente.groove.annotation;
    // -- control programs: declarations, compiled templates, runtime automata
    exports nl.utwente.groove.control;
    exports nl.utwente.groove.control.template;
    exports nl.utwente.groove.control.instance;
    exports nl.utwente.groove.control.graph;
    // -- utilities reachable from the above
    exports nl.utwente.groove.util;
    exports nl.utwente.groove.util.parse;
    exports nl.utwente.groove.util.line;
    exports nl.utwente.groove.util.cache;
    // -- graph-backend SPI: exported to the module of the yFiles backend only
    //    (the unit in yfiles/, which is not part of this build), so that GROOVE
    //    and that backend can both be on the module path. Not exported
    //    generally: the view layer is no public interface, and to code on the
    //    class path it is closed whenever GROOVE itself is a named module;
    //    see claude/yfiles-restructure.md
    exports nl.utwente.groove.gui.view to nl.utwente.groove.yfiles;
    exports nl.utwente.groove.gui.view.cell to nl.utwente.groove.yfiles;
    exports nl.utwente.groove.gui.look to nl.utwente.groove.yfiles;
    exports nl.utwente.groove.gui.layout to nl.utwente.groove.yfiles;

    // service contributions; each provider is also declared in META-INF/services,
    // which takes over when GROOVE runs from the class path (as the installed
    // application does)
    uses nl.utwente.groove.grammar.model.SettingsSchema.Provider;
    provides nl.utwente.groove.grammar.model.SettingsSchema.Provider
        with nl.utwente.groove.io.external.format.ecore.EcoreMappingSchema.Provider,
        nl.utwente.groove.explore.config.ExploreConfigSchema.Provider;
    uses nl.utwente.groove.grammar.model.ResourceValidator;
    provides nl.utwente.groove.grammar.model.ResourceValidator
        with nl.utwente.groove.prolog.PrologValidator;
    uses nl.utwente.groove.gui.view.GraphBackend;
    provides nl.utwente.groove.gui.view.GraphBackend
        with nl.utwente.groove.gui.jgraph.JGraphBackend;

    requires antlr.complete;
    requires antlrworks;
    requires transitive info.picocli;
    requires transitive gnuprologjava;
    requires transitive jakarta.xml.bind;
    requires transitive java.desktop;
    requires transitive java.prefs;
    requires java.logging;
    requires java.management;
    requires java.net.http;
    requires java.xml;
    requires com.formdev.flatlaf;
    requires jgraph;
    requires ltl2buchi;
    requires org.eclipse.emf.common;
    requires org.eclipse.emf.ecore;
    requires org.eclipse.emf.ecore.xmi;
    requires transitive nl.utwente.groove.gxl;
    requires com.opencsv;
    requires org.apache.groovy;
    requires transitive org.eclipse.jdt.annotation;
    requires org.fife.RSyntaxTextArea;
    requires xmlgraphics.commons;
    requires batik.all;
    requires jdk.xml.dom;
    requires fop.core;

    opens nl.utwente.groove.gui to info.picocli;
    opens nl.utwente.groove.cli to info.picocli;
    // for LayoutHandler, the converter of the layout option of the Imager and
    // the Viewer, which picocli instantiates reflectively
    opens nl.utwente.groove.gui.layout to info.picocli;

    // the following opens clauses are required to allow GROOVE to access
    // these resources at runtime
    opens nl.utwente.groove.resource;
    opens nl.utwente.groove.resource.icon;
    opens nl.utwente.groove.resource.font;
    opens nl.utwente.groove.resource.version;
    opens nl.utwente.groove.resource.antlr;
}
