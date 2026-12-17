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
package nl.utwente.groove.grammar.aspect;

import static nl.utwente.groove.grammar.aspect.AspectParser.ASSIGN;
import static nl.utwente.groove.grammar.aspect.AspectParser.SEPARATOR;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.eclipse.jdt.annotation.NonNull;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.Operator;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.syntax.Assignment;
import nl.utwente.groove.algebra.syntax.ExprTree;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.algebra.syntax.SortMap;
import nl.utwente.groove.grammar.aspect.AspectContent.ColorContent;
import nl.utwente.groove.grammar.aspect.AspectContent.ExprContent;
import nl.utwente.groove.grammar.aspect.AspectContent.IdContent;
import nl.utwente.groove.grammar.aspect.AspectContent.IntegerContent;
import nl.utwente.groove.grammar.aspect.AspectContent.LabelPatternContent;
import nl.utwente.groove.grammar.aspect.AspectContent.MultiplicityContent;
import nl.utwente.groove.grammar.aspect.AspectContent.NestedValueContent;
import nl.utwente.groove.grammar.aspect.AspectContent.NullContent;
import nl.utwente.groove.grammar.aspect.AspectContent.OpContent;
import nl.utwente.groove.grammar.aspect.AspectContent.TermContent;
import nl.utwente.groove.grammar.aspect.AspectParser.Status;
import nl.utwente.groove.grammar.type.LabelPattern;
import nl.utwente.groove.grammar.type.Multiplicity;
import nl.utwente.groove.grammar.type.TypeLabel;
import nl.utwente.groove.graph.EdgeRole;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.util.Colors;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.Keywords;
import nl.utwente.groove.util.parse.FormatException;
import nl.utwente.groove.util.parse.IdValidator;
import nl.utwente.groove.util.parse.ParseResult;

/**
 * Content of an {@link Aspect}
 * @author Arend Rensink
 * @version $Revision$
 */
public sealed interface AspectContent
    permits ColorContent, IntegerContent, MultiplicityContent, LabelPatternContent,
    NestedValueContent, TermContent, ExprContent, OpContent, IdContent, NullContent {
    /** Retrieves the contained object. */
    Object get();

    /** Checks if the content equals a given object. */
    default boolean has(Object content) {
        return Objects.equals(get(), content);
    }

    /** Returns the kind of this content object. */
    ContentKind kind();

    /** Indicates if this is {@link NullContent}. */
    default boolean isNull() {
        return false;
    }

    /**
     * Returns a string description of this content that
     * can be parsed back by {@link ContentKind#parseContent(String, GraphRole, Status)}
     */
    default String toParsableString() {
        return get().toString();
    }

    /** Returns a parsable string for the aspect
     * consisting of a given aspect kind and this content.
     * @param aspectKind the aspect kind
     * @return a string that, when given to {@link AspectKind#newAspect(String, GraphRole)},
     * returns an aspect with this content
     */
    default String toParsableString(AspectKind aspectKind) {
        if (kind() == ContentKind.LEVEL || kind() == ContentKind.MULTIPLICITY) {
            return aspectKind.getName() + ASSIGN + toParsableString() + SEPARATOR;
        } else {
            return aspectKind.getPrefix() + toParsableString();
        }
    }

    /**
     * Relabels this content object by changing all
     * occurrences of a certain label into another.
     * @param oldLabel the label to be changed
     * @param newLabel the new value for {@code oldLabel}
     * @param typing map to distinguish field names and their sorts
     * @return a clone of this content with changed labels, or
     * the original content if {@code oldLabel} did not occur
     */
    default AspectContent relabel(TypeLabel oldLabel, TypeLabel newLabel, SortMap typing) {
        return this;
    }

    /** Type of content that can be wrapped inside an aspect. */
    static public enum ContentKind {
        /** No content. The label text is not checked. */
        NONE {
            @Override
            ParseResult<NullContent> parse(String text, int pos, GraphRole role,
                                           Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Suffix '%s' not allowed",
                        text.substring(pos, text.indexOf(SEPARATOR)));
                }
                return new ParseResult<>(parseContent("", role, status), text.substring(pos + 1));
            }

            @Override
            NullContent parseContent(String text, GraphRole role,
                                     Status status) throws FormatException {
                if (!text.isEmpty()) {
                    throw new FormatException("Malformed null content '%s'", text);
                }
                return new NullContent(this);
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content == null) {
                    return new NullContent(this);
                } else {
                    return errorContent(content);
                }
            }
        },
        /** Empty content: no text may precede or follow the separator. */
        EMPTY {
            @Override
            ParseResult<NullContent> parse(String text, int pos, GraphRole role,
                                           Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Suffix '%s' not allowed",
                        text.substring(pos, text.indexOf(SEPARATOR)));
                }
                if (pos < text.length() - 1) {
                    throw new FormatException("Label text '%s' not allowed",
                        text.substring(pos + 1));
                }
                return new ParseResult<>(parseContent("", role, status), text.substring(pos + 1));
            }

            @Override
            NullContent parseContent(String text, GraphRole role,
                                     Status status) throws FormatException {
                if (!text.isEmpty()) {
                    throw new FormatException("Malformed null content '%s'", text);
                }
                return new NullContent(this);
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content == null) {
                    return new NullContent(this);
                } else {
                    return errorContent(content);
                }
            }
        },
        /** Quantifier level name. */
        LEVEL {
            @Override
            ParseResult<AspectContent> parse(String text, int pos, GraphRole role,
                                             Status status) throws FormatException {
                AspectContent content;
                int end = text.indexOf(SEPARATOR);
                assert end >= 0;
                content = switch (text.charAt(pos)) {
                case ASSIGN -> content = parseContent(text.substring(pos + 1, end), role, status);
                case SEPARATOR -> content = new NullContent(this);
                default -> throw new FormatException("Can't parse label");
                };
                return new ParseResult<>(content, text.substring(end + 1));
            }

            @Override
            IdContent parseContent(String text, GraphRole role,
                                   Status status) throws FormatException {
                if (text.isEmpty()) {
                    throw new FormatException("Empty quantifier level");
                }
                if (!nodeNameValidator.isValid(text)) {
                    throw new FormatException("Invalid quantifier level name '%s'", text);
                }
                return new IdContent(this, text);
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof String text) {
                    return new IdContent(this, text);
                } else {
                    return errorContent(content);
                }
            }
        },
        /**
         * String constant or operation, used in a typed value aspect.
         */
        STRING(Sort.STRING),
        /**
         * Boolean constant or operation, used in a typed value aspect.
         */
        BOOL(Sort.BOOL),
        /**
         * Integer number constant or operation, used in a typed value aspect.
         */
        INT(Sort.INT),
        /**
         * Real number constant or operation, used in a typed value aspect.
         */
        REAL(Sort.REAL),
        /**
         * Integer sequence constant or operation, used in a typed value aspect.
         */
        INTSEQ(Sort.INTSEQ),
        /**
         * Real number sequence constant or operation, used in a typed value aspect.
         */
        REALSEQ(Sort.REALSEQ),
        /**
         * String sequence constant or operation, used in a typed value aspect.
         */
        STRINGSEQ(Sort.STRINGSEQ),
        /**
         * Boolean sequence constant or operation, used in a typed value aspect.
         */
        BOOLSEQ(Sort.BOOLSEQ),
        /**
         * User-defined operation, used in a typed value aspect.
         */
        USER(Sort.USER),
        /**
         * Sequence of user-defined values, or an operation on one, used in a typed value aspect.
         */
        USERSEQ(Sort.USERSEQ),
        /**
         * Multiplicity: either a single number,
         * or of the form {@code n..m} where {@code n<m} or {@code m=*}.
         */
        MULTIPLICITY {
            @Override
            ParseResult<MultiplicityContent> parse(String text, int pos, GraphRole role,
                                                   Status status) throws FormatException {
                if (text.charAt(pos) != ASSIGN) {
                    throw new FormatException("Malformed multiplicity", text);
                }
                int end = text.indexOf(SEPARATOR, pos);
                assert end >= 0;
                var content = parseContent(text.substring(pos + 1, end), role, status);
                return new ParseResult<>(content, text.substring(end + 1));
            }

            @Override
            MultiplicityContent parseContent(String text, GraphRole role,
                                             Status status) throws FormatException {
                return new MultiplicityContent(Multiplicity.parse(text));
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof Multiplicity mult) {
                    return new MultiplicityContent(mult);
                } else {
                    return errorContent(content);
                }
            }
        },
        /**
         * Parameter content; either a number or empty (i.e.e, unnumbered).
         * This can be specified in two distinct ways:
         * <ul>
         * <li> In obsolete syntax: {@code par=$N:}, with {@code N=0} for an
         * unnumbered parameter and {@code N>0} for a parameter with number {@code N-1}
         * <li> In current syntax:  {@code par:} for an unnumbered parameter
         * or {@code par:M} for a parameter with number {@code M}
         * </ul>
         */
        PARAM {
            @Override
            ParseResult<AspectContent> parse(String text, int pos, GraphRole role,
                                             Status status) throws FormatException {
                assert text.indexOf(SEPARATOR) >= 0;
                // either the prefix is of the form par=$N: or par:M
                // in the first case, the parameter number is N-1
                String nrText = text.substring(pos + 1);
                switch (text.charAt(pos)) {
                case SEPARATOR: // case par:M
                    if (!nrText.isEmpty() && nrText.charAt(0) == PARAM_START_CHAR) {
                        throw new FormatException("Invalid parameter number %s", nrText);
                    }
                    break;
                case ASSIGN:
                    if (nrText.charAt(0) != PARAM_START_CHAR) {
                        throw new FormatException("Parameter number should start with '%s'",
                            "" + PARAM_START_CHAR);
                    }
                    if (nrText.charAt(nrText.length() - 1) != SEPARATOR) {
                        throw new FormatException("Parameter line should end with '%s'",
                            "" + SEPARATOR);
                    }
                    nrText = nrText.substring(0, nrText.length() - 1);
                    if (nrText.length() == 0) {
                        throw new FormatException("Invalid parameter number %s", nrText);
                    }
                    break;
                default:
                    throw new FormatException("Can't parse parameter");
                }
                return new ParseResult<>(parseContent(nrText, role, status), "");
            }

            /** If the text starts with a PARAM_START_CHAR, subtract 1 from the number. */
            @Override
            AspectContent parseContent(String text, GraphRole role,
                                       Status status) throws FormatException {
                AspectContent result;
                var exc = new FormatException("Invalid parameter number %s", text);
                if (text.isEmpty()) {
                    result = new NullContent(this);
                } else {
                    boolean obsolete = false;
                    int subtract = 0;
                    if (text.charAt(0) == PARAM_START_CHAR) {
                        obsolete = true;
                        subtract = 1;
                        text = text.substring(1);
                    }
                    int nr;
                    try {
                        nr = Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        throw exc;
                    }
                    if (nr < 0) {
                        throw exc;
                    }
                    result = obsolete && nr == 0
                        ? new NullContent(this)
                        : new IntegerContent(this, nr - subtract);
                }
                return result;
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof Integer nr) {
                    return new IntegerContent(this, nr);
                } else if (content == null) {
                    return new NullContent(this);
                } else {
                    return errorContent(content);
                }
            }
        },
        /**
         * Argument number.
         * The content is a non-negative value of type {@link Integer}.
         */
        NUMBER {
            @Override
            ParseResult<IntegerContent> parse(String text, int pos, GraphRole role,
                                              Status status) throws FormatException {
                assert text.indexOf(SEPARATOR) >= 0;
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Can't parse argument");
                }
                String nrText = text.substring(pos + 1);
                return new ParseResult<>(parseContent(nrText, role, status), "");
            }

            @Override
            IntegerContent parseContent(String text, GraphRole role,
                                        Status status) throws FormatException {
                int result;
                FormatException formatExc = new FormatException("Invalid argument number %s", text);
                try {
                    result = Integer.parseInt(text);
                } catch (NumberFormatException exc) {
                    throw formatExc;
                }
                if (result < 0) {
                    throw formatExc;
                }
                return new IntegerContent(this, result);
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof Integer nr) {
                    return new IntegerContent(this, nr);
                } else {
                    return errorContent(content);
                }
            }
        },
        /** Content must be a {@link NestedValue}. */
        NESTED {
            @Override
            ParseResult<NestedValueContent> parse(String text, int pos, GraphRole role,
                                                  Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Can't parse quantifier nesting", text);
                }
                return new ParseResult<>(parseContent(text.substring(pos + 1), role, status), "");
            }

            @Override
            NestedValueContent parseContent(String text, GraphRole role,
                                            Status status) throws FormatException {
                NestedValue content = NestedValue.get(text);
                if (content == null) {
                    throw new FormatException("Can't parse quantifier nesting");
                }
                return new NestedValueContent(this, content);
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof NestedValue value) {
                    return new NestedValueContent(this, value);
                } else {
                    return errorContent(content);
                }
            }
        },
        /** Colour name or RGB value. */
        COLOR {
            @Override
            ParseResult<ColorContent> parse(String text, int pos, GraphRole role,
                                            Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Can't parse colour value");
                }
                return new ParseResult<>(parseContent(text.substring(pos + 1), role, status), "");
            }

            @Override
            ColorContent parseContent(String text, GraphRole role,
                                      Status status) throws FormatException {
                Color result = Colors.findColor(text);
                if (result == null) {
                    throw new FormatException("Can't parse '%s' as colour", text);
                }
                return new ColorContent(result);
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof Color color) {
                    return new ColorContent(color);
                } else {
                    return errorContent(content);
                }
            }
        },
        /** Node identifier. */
        NODE_NAME {
            @Override
            ParseResult<IdContent> parse(String text, int pos, GraphRole role,
                                         Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Can't parse node name");
                }
                return new ParseResult<>(parseContent(text.substring(pos + 1), role, status), "");
            }

            @Override
            IdContent parseContent(String text, GraphRole role,
                                   Status status) throws FormatException {
                if (!nodeNameValidator.isValid(text)) {
                    throw new FormatException("Invalid node id '%s'", text);
                }
                if (text.length() == 0) {
                    throw new FormatException("Node id cannot be empty", text);
                }
                if (text.charAt(0) == '$' || text.equals(Keywords.SELF)) {
                    throw new FormatException("Reserved node id '%s'", text);
                }
                return new IdContent(this, text);
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof String text) {
                    return new IdContent(this, text);
                } else {
                    return errorContent(content);
                }
            }
        },
        /** Predicate (attribute) value. */
        TEST_EXPR {
            @Override
            ParseResult<ExprContent> parse(String text, int pos, GraphRole role,
                                           Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Can't parse attribute predicate");
                }
                return new ParseResult<>(parseContent(text.substring(pos + 1), role, status), "");
            }

            @Override
            ExprContent parseContent(String text, GraphRole role,
                                     Status status) throws FormatException {
                return new ExprContent(this, Expression.parseTest(text));
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof ExprTree tree) {
                    return new ExprContent(this, tree);
                } else {
                    return errorContent(content);
                }
            }
        },
        /** Let expression content. */
        LET_EXPR {
            @Override
            ParseResult<ExprContent> parse(String text, int pos, GraphRole role,
                                           Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Can't parse let expression");
                }
                return new ParseResult<>(parseContent(text.substring(pos + 1), role, status), "");
            }

            @Override
            ExprContent parseContent(String text, GraphRole role,
                                     Status status) throws FormatException {
                return new ExprContent(this, Assignment.parse(text));
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof ExprTree tree) {
                    return new ExprContent(this, tree);
                } else {
                    return errorContent(content);
                }
            }
        },

        /** Edge declaration content. */
        EDGE {
            @Override
            ParseResult<LabelPatternContent> parse(String text, int pos, GraphRole role,
                                                   Status status) throws FormatException {
                if (text.charAt(pos) != SEPARATOR) {
                    throw new FormatException("Can't parse edge pattern declaration");
                }
                return new ParseResult<>(parseContent(text.substring(pos + 1), role, status), "");
            }

            @Override
            LabelPatternContent parseContent(String text, GraphRole role,
                                             Status status) throws FormatException {
                return new LabelPatternContent(this, LabelPattern.parse(text));
            }

            @Override
            AspectContent wrapContent(Object content) {
                if (content instanceof LabelPattern pattern) {
                    return new LabelPatternContent(this, pattern);
                } else {
                    return errorContent(content);
                }
            }
        };

        /** Default, empty constructor (without sort). */
        private ContentKind() {
            this.sort = null;
        }

        /** Constructor for aspects of a given sort. */
        private ContentKind(Sort sort) {
            this.sort = sort;
        }

        /**
         * Tries to parse a given string, from a given position, as content
         * of this kind.
         * @param text the text to be parsed
         * @param pos the position within {@code text} at which parsing should start
         * @param role graph role for which the content is parsed
         * @param status the parser status
         * @return a pair consisting of the resulting content value (which
         * may be {@code null} if there is, correctly, no content) and
         * the remainder of the input string
         * @throws FormatException if the input string cannot be parsed
         */
        ParseResult<? extends AspectContent> parse(String text, int pos, GraphRole role,
                                                   Status status) throws FormatException {
            // this implementation tries to find a literal of the
            // correct signature, or no content if the signature is not set
            assert text.indexOf(SEPARATOR, pos) >= 0;
            assert this.sort != null;
            if (text.charAt(pos) != SEPARATOR) {
                throw new FormatException("Prefix %s should be followed by '%s' in %s",
                    text.substring(0, pos), "" + SEPARATOR, text);
            }
            if (pos == text.length() - 1) {
                return new ParseResult<>(new NullContent(this), text.substring(pos + 1));
            } else {
                // the rest of the label should be a constant or operator
                // of the signature
                String value = text.substring(pos + 1);
                assert value != null;
                return new ParseResult<>(parseContent(value, role, status), "");
            }
        }

        /**
         * Tries to parse a given string as content of the correct kind.
         * @param text the text to be parsed
         * @param role graph role for which the content is parsed
         * @param status the parser status
         * @return the resulting content value
         */
        AspectContent parseContent(@NonNull String text, GraphRole role,
                                   Status status) throws FormatException {
            AspectContent result;
            if (!hasSort()) {
                throw Exceptions.unsupportedOp("No content allowed");
            }
            if (role == GraphRole.TYPE || status == Status.ROLE) {
                // in a type graph, this is the declaration of an attribute;
                // within a rule role, it is an attribute field name or operator name
                assert text.length() > 0;
                if (!nodeNameValidator.isValid(text)) {
                    throw new FormatException("Illegal field name '%s'", text);
                }
                result = new IdContent(this, text);
            } else if (role == GraphRole.HOST) {
                // in a host graph, this is a constant, or an expression over constants
                // and the identifiers of other value nodes (gh #950)
                try {
                    result = new TermContent(this, getSort().createConstant(text));
                } catch (FormatException exc) {
                    ExprTree exprTree;
                    try {
                        exprTree = Expression.parse(text);
                        exprTree.checkSort(getSort());
                    } catch (FormatException exprExc) {
                        // not an expression of the sort either: report it as a constant
                        throw exc;
                    }
                    result = new ExprContent(this, exprTree);
                }
            } else {
                assert role == GraphRole.RULE;
                // we know we are not inside a role
                // this is either an operator name or an expression
                if (getSort().hasOperator(text)) {
                    result = new IdContent(this, text);
                } else {
                    // then it must be an expression
                    ExprTree exprTree = Expression.parse(text);
                    // check if the expression can have the appropriate type; the sorts
                    // of the fields in it are only known once the graph is typed
                    exprTree.checkSort(getSort());
                    result = new ExprContent(this, exprTree);
                }
            }
            return result;
        }

        /** Returns a content instance of this kind, wrapping a given object.
         * There is no static type check, so use only if it is clear that the runtime type
         * of the object is compatible with the content type.
         */
        AspectContent wrapContent(Object content) {
            return switch (content) {
            case String text -> new IdContent(this, text);
            case Constant cons -> new TermContent(this, cons);
            case ExprTree tree -> new ExprContent(this, tree);
            default -> errorContent(content);
            };
        }

        AspectContent errorContent(Object content) {
            throw Exceptions
                .illegalArg("Can't create %s content from a %s object", this, content.getClass());
        }

        /**
         * Builds a string description of a given aspect kind and content
         * of this {@link ContentKind}.
        public String toString(AspectKind aspect, AspectContent content) {
            if (content == null) {
                return aspect.getPrefix();
            } else if (this == LEVEL || this == MULTIPLICITY) {
                return aspect.getName() + ASSIGN + content.toParsableString() + SEPARATOR;
            } else {
                return aspect.getPrefix() + content.toParsableString();
            }
        }
         */

        /** Indicates if this content kind has an associated sort. */
        public boolean hasSort() {
            return this.sort != null;
        }

        /** Returns the sort of this content kind, if any. */
        public Sort getSort() {
            return this.sort;
        }

        private final Sort sort;

        /** Start character of parameter strings. */
        static public final char PARAM_START_CHAR = '$';
        /** Reserved name "self". */
        static public final String SELF_NAME = "self";
        /** Validator for field names. */
        static private final IdValidator nodeNameValidator = IdValidator.JAVA_ID_NON_RESERVED;
    }

    /** Correct values of the {@link ContentKind#NESTED} content kind. */
    public static enum NestedValue {
        /** Embedding of one nesting level in another. */
        IN("in"),
        /** Assignment of a nesting level to a rule node. */
        AT("@"),
        /** Count of the number of matches of a universal quantifier. */
        COUNT("count");

        private NestedValue(String text) {
            this.text = text;
        }

        @Override
        public String toString() {
            return this.text;
        }

        private final String text;

        /** Alternative symbol for {@link #AT}. */
        public static final String AT_SYMBOL = "at";

        /**
         * Returns the nested value corresponding to a certain non-{@code null}
         * name, or {@code null} if there is no such value.
         */
        public static NestedValue get(String name) {
            return nestedValueMap.get(name);
        }

        /** Static mapping from nested value texts to values. */
        private static final Map<String,NestedValue> nestedValueMap = new HashMap<>();

        static {
            // initialise the nested value map
            for (NestedValue value : NestedValue.values()) {
                NestedValue oldValue = nestedValueMap.put(value.toString(), value);
                assert oldValue == null;
            }
            nestedValueMap.put(NestedValue.AT_SYMBOL, NestedValue.AT);
        }
    }

    /** Abstract generic implementation of AspectContent. */
    static abstract class AAspectContent<T> {
        protected AAspectContent(ContentKind kind, T value) {
            this.kind = kind;
            this.value = value;
        }

        /** Returns the content kind. */
        public ContentKind kind() {
            return this.kind;
        }

        /** Returns the contained value. */
        public T get() {
            return this.value;
        }

        private final ContentKind kind;
        private final T value;

        /** Calls {@link #toString()} on the contained object. */
        @Override
        public String toString() {
            return get().toString();
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind().ordinal(), get());
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null) {
                return false;
            }
            if (getClass() != obj.getClass()) {
                return false;
            }
            var other = (AAspectContent<?>) obj;
            return this.kind() == other.kind() && get().equals(other.get());
        }
    }

    /**
     * Attribute aspect content consisting of a closed (algebraic) term, which is the
     * content of a value node of a host graph. This is a constant, or a call
     * of operators on constants (gh #950), which only arises as the value of an
     * attribute when the host graph is normalised.
     */
    static public final class TermContent extends AAspectContent<Expression>
        implements AspectContent {
        TermContent(ContentKind kind, Expression term) {
            super(kind, term);
            assert term.isTerm() && term.isClosed() : String
                .format("'%s' is not a closed term", term);
        }

        @Override
        public String toParsableString() {
            return get() instanceof Constant cons
                ? cons.getSymbol()
                : get().toParseString();
        }
    }

    /** Attribute aspect content consisting of an (algebraic) operator. */
    static public final class OpContent extends AAspectContent<Operator> implements AspectContent {
        OpContent(ContentKind kind, Operator op) {
            super(kind, op);
        }

        @Override
        public String toParsableString() {
            return get().getName();
        }
    }

    /** Attribute aspect content consisting of an expression tree. */
    static public final class ExprContent extends AAspectContent<ExprTree>
        implements AspectContent {
        ExprContent(ContentKind kind, ExprTree expr) {
            super(kind, expr);
        }

        @Override
        public ExprContent relabel(TypeLabel oldLabel, TypeLabel newLabel, SortMap typing) {
            ExprTree result = get().relabel(oldLabel, newLabel, typing);
            if (result == get()) {
                return this;
            } else {
                return new ExprContent(kind(), result);
            }
        }

        @Override
        public String toParsableString() {
            return get().getParseString();
        }
    }

    /** Attribute aspect content consisting of a field name. */
    static public final class IdContent extends AAspectContent<String> implements AspectContent {
        IdContent(ContentKind kind, String id) {
            super(kind, id);
        }

        @Override
        public AspectContent relabel(TypeLabel oldLabel, TypeLabel newLabel, SortMap typing) {
            IdContent result = this;
            if (kind().hasSort() && !typing.contains(get())) {
                // this is a field name
                if (oldLabel.getRole() == EdgeRole.BINARY && oldLabel.text().equals(get())) {
                    result = new IdContent(kind(), newLabel.text());
                }
            }
            return result;
        }

    }

    /** Aspect content consisting of an integer. */
    static public final class IntegerContent extends AAspectContent<Integer>
        implements AspectContent {
        IntegerContent(ContentKind kind, Integer value) {
            super(kind, value);
        }
    }

    /** Aspect content consisting of a colour. */
    static public final class ColorContent extends AAspectContent<Color> implements AspectContent {
        ColorContent(Color color) {
            super(ContentKind.COLOR, color);
        }

        @Override
        public String toParsableString() {
            Color color = get();
            int red = color.getRed();
            int green = color.getGreen();
            int blue = color.getBlue();
            int alpha = color.getAlpha();
            String colorString = alpha == 255
                ? "%s,%s,%s"
                : "%s,%s,%s,%s";
            return String.format(colorString, red, green, blue, alpha);
        }
    }

    /** Aspect content consisting of a multiplicity. */
    static public final class MultiplicityContent extends AAspectContent<Multiplicity>
        implements AspectContent {
        MultiplicityContent(Multiplicity mult) {
            super(ContentKind.MULTIPLICITY, mult);
        }
    }

    /** Aspect content consisting of a label pattern. */
    static public final class LabelPatternContent extends AAspectContent<LabelPattern>
        implements AspectContent {
        LabelPatternContent(ContentKind kind, LabelPattern pattern) {
            super(kind, pattern);
        }

        @Override
        public AspectContent relabel(TypeLabel oldLabel, TypeLabel newLabel, SortMap typing) {
            LabelPattern newPattern = get().relabel(oldLabel, newLabel);
            return newPattern == get()
                ? this
                : new LabelPatternContent(kind(), newPattern);
        }
    }

    /** Aspect content consisting of a label pattern. */
    static public final class NestedValueContent extends AAspectContent<NestedValue>
        implements AspectContent {
        NestedValueContent(ContentKind kind, NestedValue value) {
            super(kind, value);
        }
    }

    /** Aspect content consisting of an object of unknown type. */
    static public final class NullContent implements AspectContent {
        NullContent(ContentKind kind) {
            this.kind = kind;
        }

        @Override
        public Void get() {
            // Should never be called on this content object
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean has(Object content) {
            return false;
        }

        @Override
        public ContentKind kind() {
            return this.kind;
        }

        @Override
        public boolean isNull() {
            return true;
        }

        @Override
        public String toParsableString() {
            return "";
        }

        @Override
        public String toParsableString(AspectKind aspectKind) {
            return aspectKind.getPrefix();
        }

        private final ContentKind kind;

        @Override
        public int hashCode() {
            return kind().ordinal();
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof NullContent other)) {
                return false;
            }
            return kind() == other.kind();
        }

        @Override
        public String toString() {
            return "";
        }
    }
}
