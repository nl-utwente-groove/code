/**
 *
 */
package nl.utwente.groove.util;

import static nl.utwente.groove.util.Resources.RESOURCE_PACKAGE;
import static nl.utwente.groove.util.Resources.getResourceStream;

import java.io.BufferedReader;
import java.io.IOException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * Class to include version info in a maintainable way. Taken from <a
 * href="http://forum.java.sun.com/thread.jspa?forumID=31&threadID=583820">here</a>
 * @author Arend Rensink, at the suggestion of Christian Hofmann
 * @version $Revision$
 */
@NonNullByDefault
public class Version {
    /**
     * Print version information to system console (System.out).
     * @param args Not required.
     */
    public static void main(String[] args) {
        System.out.println(getAbout());
        System.exit(0);
    }

    /**
     * Get about information of this project (plain text).
     *
     * @return 'About' information.
     */
    static public String getAbout() {
        return TITLE + " " + NUMBER + " (Date: " + DATE + ", build " + BUILD
            + ") - (C) University of Twente";
    }

    /**
     * Get about information of this project (HTML formatted).
     * @return 'About' information.
     */
    static public String getAboutHTML() {
        StringBuffer sb = new StringBuffer("<html><center><font size=+2>");
        sb.append(TITLE);
        sb.append("</font></center><br>Version: ");
        sb.append(NUMBER);
        sb.append("<br><font size=-2>(Date: ");
        sb.append(DATE);
        sb.append(", build: ");
        sb.append(BUILD);
        sb.append(")</font><br>Java required: ");
        sb.append(NUMBER_JAVAMIN);
        sb.append("<hr size=1>\u00a9 ");
        sb.append("University of Twente");
        sb.append("</html>");

        return sb.toString();
    }

    /** Tests if a given string represents a known GXL file format. */
    static public boolean isKnownGxlVersion(@Nullable String version) {
        return version == null || version.isEmpty() || GXL_VERSION.equals(version);
    }

    /** Name of the version sub-package of the Groove resource package. */
    public static final String VERSION_PACKAGE_TOKEN = "version";

    /** Qualified absolute name of the version package. */
    public static final QualName VERSION_PACKAGE = RESOURCE_PACKAGE.extend(VERSION_PACKAGE_TOKEN);

    /** Returns the first line of a named resource file. */
    private static String read(String filename) {
        try (var file = new BufferedReader(getResourceStream(VERSION_PACKAGE.extend(filename)))) {
            String result = file.readLine();
            if (result == null) {
                throw Exceptions.illegalArg("Resource %s is empty", filename);
            }
            return result;
        } catch (IOException exc) {
            throw Exceptions.illegalArg("Can't read from %s", filename);
        }
    }

    /** Build number (timestamp with format yyyymmdd). */
    public static final String BUILD = read("GROOVE_BUILD");

    /** Release date of this version (date format dd.mm.yyyy). */
    public static final String DATE;

    static {
        String year = BUILD.substring(0, 4);
        String month = BUILD.substring(4, 6);
        String day = BUILD.substring(6, 8);
        DATE = day + "." + month + "." + year;
    }

    /** Suffix to the {@link #NUMBER} that indicates this is a development version. */
    static private final String SNAPSHOT_SUFFIX = "-SNAPSHOT";

    /**
     * Groove Version number of format x.y.z, with
     * <ul>
     * <li>x = major version
     * <li>y = minor version
     * <li>z = bug fix version
     * </ul>
     * The suffix {@link #SNAPSHOT_SUFFIX} indicates a development version.
     */
    public static final String NUMBER = read("GROOVE_VERSION");

    /** Minimum Java JRE version required. */
    static public final String NUMBER_JAVAMIN = read("JAVA_VERSION");

    /** Title of this project. */
    static public final String TITLE = "GROOVE";

    /**
     * Version number of the GXL format used for storing rules and graphs. Known
     * version are:
     * <ul>
     * <li> <b>null</b>: no version info.
     * <li> <b>curly</b>: use curly braces for regular expressions; quotes are
     * taken literally in graphs, but surround atoms in rules.
     * </ul>
     */
    static public final String GXL_VERSION = read("GXL_VERSION");

    /**
     * @return the latest grammar version.
     */
    public static String getCurrentGrammarVersion() {
        return GRAMMAR_VERSION_3_13;
    }

    /**
     * @return current Groove version.
     */
    public static String getCurrentGrooveVersion() {
        return NUMBER;
    }

    /**
     * @return <code>true</code> if the current version is a development
     *         version, <code>false</code> otherwise
     */
    public static boolean isDevelopmentVersion() {
        return NUMBER.endsWith(SNAPSHOT_SUFFIX);
    }

    /**
     * Indicates if the current version is that of a test release, which by
     * convention has a major version of 99 (see release/README.md).
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public static boolean isTestVersion() {
        return NUMBER.startsWith(TEST_VERSION_PREFIX);
    }

    /** Prefix of the version numbers reserved for test releases. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    static private final String TEST_VERSION_PREFIX = "99.";

    /**
     * @return the grammar version that is to be used when the grammar
     * properties has no entry for the version.
     */
    public static String getInitialGrammarVersion() {
        return GRAMMAR_VERSION_1_0;
    }

    /**
     * @return the Groove version that is to be used when the grammar
     * properties has no entry for the version.
     */
    public static String getInitialGrooveVersion() {
        return "0.0.0";
    }

    /**
     * Compares the given grammar version with the current grammar version.
     * Only the first digit of the version is compared (a difference in the
     * second digit is not supposed to affect loading/saving graphs).
     * The strings should be well formed version strings:
     * numbers separated with dots, with same length.
     * @param version String of the form 0.0.0...
     * @return 0 if the major versions are equal,
     *         1 if {@code current > version},
     *         -1 if{@code version < current}
     */
    public static int compareGrammarVersion(String version) {
        String current = getCurrentGrammarVersion();
        if (current.equals(version)) {
            // The strings are equal, no need to look into version numbers.
            return 0;
        } else {
            String[] as1 = current.split("\\.");
            String[] as2 = version.split("\\.");
            int n1 = 0, n2 = 0;
            if (as1.length > 0) {
                n1 = Integer.parseInt(as1[0]);
            }
            if (as2.length > 0) {
                n2 = Integer.parseInt(as2[0]);
            }
            if (n1 < n2) {
                return -1;
            } else if (n1 == n2) {
                return 0;
            } else {
                return 1;
            }
        }
    }

    /**
     * Compare to arbitrary grammar versions, also looking at the non-major
     * version numbers.
     * @param version1 String of the form 0.0.0...
     * @param version2 String of the form 0.0.0...
     * @return 0 if versions are equal,
     *         1 if version1 > version2,
     *         -1 if version1 &lt; version2
     */
    public static int compareGrammarVersions(String version1, String version2) {
        String[] as1 = version1.split("\\.");
        String[] as2 = version2.split("\\.");
        for (int i = 0; i < Math.max(as1.length, as2.length); i++) {
            int n1 = 0, n2 = 0;
            if (i < as1.length) {
                n1 = Integer.parseInt(as1[i]);
            }
            if (i < as2.length) {
                n2 = Integer.parseInt(as2[i]);
            }
            if (n1 < n2) {
                return -1;
            } else if (n1 > n2) {
                return 1;
            }
        }
        return 0;
    }

    // Grammar Versions
    // IMPORTANT: Do not forget to create a proper FileFilterAction for the
    // save grammar as option.

    /**
     * This is the grammar version associated with Groove version 3.3.1 or less.
     * This version may contain all functionality except types.
     */
    public static final String GRAMMAR_VERSION_1_0 = "1.0";
    /**
     * This is the grammar version introduced with Groove version 4.0.0.
     * This version introduced typing.
     */
    public static final String GRAMMAR_VERSION_2_0 = "2.0";
    /**
     * This is the grammar version introduced with Groove version 4.2.0.
     * This version integrated layout into the .gxl files.
     */
    public static final String GRAMMAR_VERSION_3_0 = "3.0";
    /**
     * This is the grammar version introduced with Groove version 4.5.0.
     * This version added restrictions to the names of resources.
     */
    public static final String GRAMMAR_VERSION_3_1 = "3.1";
    /**
     * This is the grammar version introduced with Groove version 4.5.3.
     * From this version onward, the start graph name must be set explicitly
     * in the grammar properties.
     */
    public static final String GRAMMAR_VERSION_3_2 = "3.2";
    /**
     * This is the grammar version introduced with Groove version 4.9.3.
     * Attribute expressions are now stored in a more user-friendly format.
     */
    public static final String GRAMMAR_VERSION_3_3 = "3.3";
    /**
     * This is the grammar version introduced with Groove version 5.1.0.
     * Control much improved (atomicity, recursion);
     * Rule properties (conditions, constraints);
     * Several grammar properties added
     */
    public static final String GRAMMAR_VERSION_3_4 = "3.4";
    /**
     * This is the grammar version introduced with Groove version 5.3.0.
     * Much more flexible use of any (package.any, package.*.any)
     */
    public static final String GRAMMAR_VERSION_3_5 = "3.5";
    /**
     * This is the grammar version introduced with Groove version 5.2.0.
     * Assignment syntax for rule and recipe invocations, also in combination with declaration:
     * Instead of {@code node a; rule(1, out a)} use {@code node a; a := rule(1)}
     * or {@code node a := rule(1)}.
     */
    public static final String GRAMMAR_VERSION_3_6 = "3.6";
    /**
     * This is the grammar version introduced with Groove version 5.8.0.
     * It allows more operations:
     * <ul>
     * <li> {@code string:isBool}, {@code string:isInt} and {@code string:isReal} to test if a string is formatted as a data type value
     * <li> {@code string:toBool}, {@code string:toInt} and {@code string:toReal} to convert a string to a data type value
     * <li> {@code int:ite}, {@code real:ite} and {@code string:ite} to encode if-then-else expressions
     * <li> {@code string:substring}, {@code string:suffix} and {@code string:lookup} for substring manipulation
     * </ul>
     */
    public static final String GRAMMAR_VERSION_3_7 = "3.7";
    /**
     * This is the grammar version introduced with Groove version 6.1.0.
     * It introduces more flexibility in the use of cnew: edges adjacent to cnew:-nodes may now be
     * characterised as not: and new:, meaning that they are not considered to be part of the RHS resp. NAC
     */
    public static final String GRAMMAR_VERSION_3_8 = "3.8";
    /**
     * This is the grammar version introduced with Groove version 6.4.0.
     * letnew: was removed after a very short lifetime, in favour of new:let: and many more.
     * Moreover, named variables were introduced.
     */
    public static final String GRAMMAR_VERSION_3_9 = "3.9";
    /**
     * This is the grammar version introduced with Groove version 6.6.3.
     * The GrammarKey#USE_STORED_NODE_IDS was introduced to determine whether node numbers
     * should be based on the stored node IDs, as was the default behaviour before this version.
     * For older grammars, the property is automatically set to {@code true}; the default is
     * {@code false}.
     */
    public static final String GRAMMAR_VERSION_3_10 = "3.10";
    /**
     * This is the grammar version introduced with Groove version 6.9.0.
     * The {@code halt} keyword was added to the control language.
     */
    public static final String GRAMMAR_VERSION_3_11 = "3.11";
    /**
     * This is the grammar version introduced with Groove version 8.0.0.
     * The following changes share this version:
     * <ul>
     * <li> The exploration strategy is now stored in the {@code exploration}
     * property, which names a settings resource holding a feature-model
     * configuration. A stored legacy {@code explorationStrategy} property
     * remains recognised, but is deprecated and ignored if the new property
     * is also set.
     * <li> String constants are now saved with escaped backslashes, as the
     * documentation of {@code StringHandler#toQuoted} always promised;
     * previously only quote characters were escaped, so that string values
     * ending in a backslash produced unparsable labels. Reading is lenient:
     * a backslash followed by anything other than a quote or another
     * backslash is kept literally, so grammars saved by older versions read
     * back unchanged unless a string value contained two consecutive
     * backslashes (now read as one) or a backslash directly before a quote
     * (now a load error).
     * <li> Host graphs can now be multigraphs, holding parallel edges
     * (multiple edges with the same end nodes and label). This is controlled
     * by the new grammar property {@code semantics}, with values
     * {@code SPO-simple} (the classical simple-graph semantics),
     * {@code SPO-multi} (the default for grammars created at this version or
     * later) and {@code DPO}. Parallel host graph edges are written to disk
     * using the new {@code mult=k:} aspect prefix, which stands for
     * {@code k} parallel copies of the same (binary) edge, flag or let-edge.
     * Grammars from before this version keep the simple-graph semantics they
     * were written under: the version repair pins {@code semantics=SPO-simple}
     * explicitly into any pre-3.12 grammar that does not set the key (also
     * when it has no properties file at all), and the value is persisted on
     * the next save. Older Groove versions reject the {@code mult=} aspect
     * and the {@code semantics} property as unknown. (During the development
     * of this version the property was briefly called {@code parallelEdges},
     * with values {@code none}, {@code SPO} and {@code DPO}; a stored legacy
     * key is translated on load and dropped on the next save.)
     * <li> Two further grammar properties are new. {@code regExpMatching}
     * ({@code faithful}, the default, or {@code sloppy}) governs whether a
     * composite regular expression must be witnessed by a path that survives
     * the rule's own erasures; {@code matchBound} (default 10000, {@code 0}
     * disables it) bounds the number of matches in a single state, beyond
     * which exploration halts. The Ecore-related properties
     * {@code ecoreOrdering} and {@code ecoreUseIdentifiers} are gone; see the
     * next item.
     * <li> Settings resources are a new resource kind: schema-checked
     * properties files inside the {@code .gps}, in a top-level folder named
     * after their schema ({@code explore/}, {@code ecore/}), or a top-level
     * file named after the schema if that schema is singular. The
     * {@code exploration} property above names an {@code explore} settings
     * resource; the Ecore import and export options ({@code ordering},
     * {@code useIdentifiers}, per-element overrides) live in an {@code ecore}
     * settings resource. The grammar properties file is now the built-in
     * {@code system} schema, {@code system.properties}; a legacy
     * {@code <grammar name>.properties} file is still read and migrated on
     * the next save, and the folder {@code system/} is reserved.
     * </ul>
     */
    public static final String GRAMMAR_VERSION_3_12 = "3.12";
    /**
     * This is the grammar version introduced with Groove version 8.1.0.
     * <ul>
     * <li> A value of sort {@code user} can be given a declared user type (gh #944):
     * the simple name of a user type or user interface, which is checked against
     * the user operations applied to the value and against what the value is
     * known to be. On a rule node this is written {@code user=Name:} in place
     * of {@code user:}, and for an attribute in a type graph {@code user=Name:field}
     * in place of {@code user:field}; the values of a declared attribute are of
     * the declared type in every state.
     * Grammars from before this version declare nothing and behave as they did.
     * Older Groove versions reject the new labels as a {@code user} prefix
     * that is not followed by a colon.
     * <li> There are five sequence sorts (gh #942): {@code intseq}, {@code realseq},
     * {@code stringseq} and {@code boolseq} for sequences of system values and
     * {@code userseq} for sequences of user values, each with a prefix of that name
     * for nodes, attributes and operators, constants of the form {@code [1, 2, 3]}
     * and a type of that name in control programs. The elements of a {@code userseq}
     * can be given a declared user type, written {@code userseq=Name:} in a graph and
     * {@code userseq<Name>} in a control program.
     * Older Groove versions do not know the prefixes.
     * <li> The operations {@code cAt} and {@code cSize} that used to be generated
     * for a sequence-valued field {@code c} of a user type or user interface are
     * gone. A grammar from before this version that calls them has to be changed
     * by hand: {@code at(c(v), i)} and {@code size(c(v))} take their place.
     * <li> A user operation with a receiving object can be called in method form,
     * {@code s.push(1)} for {@code push(s, 1)}, and a field of a user value is
     * written {@code p.name} (gh #951). Older Groove versions reject both.
     * </ul>
     */
    public static final String GRAMMAR_VERSION_3_13 = "3.13";
}
