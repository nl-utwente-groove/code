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
package nl.utwente.groove.control.parse;

import static nl.utwente.groove.control.parse.CtrlParser.ANY;
import static nl.utwente.groove.control.parse.CtrlParser.ID;
import static nl.utwente.groove.control.parse.CtrlParser.OTHER;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.stream.Collectors;

import org.antlr.runtime.CommonToken;
import org.antlr.runtime.Token;
import org.antlr.runtime.tree.CommonTree;

import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.UserSignature.TypeSet;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.control.Call;
import nl.utwente.groove.control.CtrlArg;
import nl.utwente.groove.control.CtrlType;
import nl.utwente.groove.control.CtrlVar;
import nl.utwente.groove.control.Procedure;
import nl.utwente.groove.grammar.Action;
import nl.utwente.groove.grammar.Callable;
import nl.utwente.groove.grammar.Callable.Kind;
import nl.utwente.groove.grammar.CheckPolicy;
import nl.utwente.groove.grammar.Signature;
import nl.utwente.groove.grammar.UnitPar;
import nl.utwente.groove.grammar.UnitPar.Direction;
import nl.utwente.groove.grammar.aspect.AspectKind;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.ModuleName;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.Strings;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Helper class for GCL parsing.
 * Acts as an interface between the grammar and the namespace.
 * @author Arend Rensink
 * @version $Revision$
 */
public class CtrlHelper {
    /** Constructs a helper object for a given parser and namespace. */
    public CtrlHelper(Namespace namespace) {
        assert namespace != null;
        this.namespace = namespace;
    }

    /** Sets the package for the declared names. */
    void setPackage(CtrlTree packageTree) {
        this.packageName = packageTree.getQualName();
        ModuleName parentName = this.namespace.getModuleName();
        if (!parentName.equals(this.packageName)) {
            emitErrorMessage(packageTree,
                             "Package declaration '%s' does not equal program location '%s'",
                             this.packageName, parentName);
        }
    }

    /**
     * Creates a new tree with a {@link CtrlParser#PACKAGE} token at the root, and
     * an empty text.
     */
    CtrlTree emptyPackage() {
        CommonToken token = new CommonToken(CtrlParser.ID, "");
        CtrlTree name = new CtrlTree(token);
        // the empty package does not get a qualified name,
        // since it stands for ModuleName.TOP
        name.addChild(new CtrlTree(token));
        // construct the result tree
        CtrlTree result = new CtrlTree(CtrlParser.PACKAGE);
        result.addChild(name);
        result.addChild(new CtrlTree(CtrlParser.SEMI));
        return result;
    }

    /** Adds an import to this compilation unit. */
    void addImport(CtrlTree importTree) {
        this.namespace.addImport(importTree.getQualName());
    }

    /** Closes the current variable scope. */
    void openScope() {
        this.symbolTable.openScope();
    }

    /** Opens a new variable scope. */
    void closeScope() {
        this.symbolTable.closeScope();
    }

    /**
     * Declares a new branch in the program. This checkpoints the set of
     * initialised variables.
     */
    @SuppressWarnings("unchecked")
    void startBranch() {
        this.initVarScopes.push(new Set[] {new HashSet<>(this.initVars), null});
    }

    /**
     * Switches to the next option in the top level branch of the program.
     */
    void nextBranch() {
        Set<CtrlVar>[] topInitVarScope = this.initVarScopes.peek();
        if (topInitVarScope[1] == null) {
            topInitVarScope[1] = new HashSet<>(this.initVars);
        } else {
            topInitVarScope[1].retainAll(this.initVars);
        }
        this.initVars = new HashSet<>(topInitVarScope[0]);
    }

    /**
     * Ends the top level branch of the program. Sets the initialised variables
     * to those initialised in every option.
     */
    void endBranch() {
        Set<CtrlVar>[] topInitVarScope = this.initVarScopes.pop();
        if (topInitVarScope[1] == null) {
            // this was the only branch
        } else {
            // at least one branch was ended before; take the intersection
            // with the current (final) branch
            this.initVars.retainAll(topInitVarScope[1]);
        }
    }

    /** Constructs a qualified name tree from a single token
     * (which is an {@link #ANY}, {@link #OTHER}) or {@link #ID}).
     * The new control tree has an empty path or the {@link #ID} text
     * as token text, and a single child recording the line/column data
     * @param asterisk a (potentially {@code null}) asterisk token
     * @param call the {@link #ANY}, {@link #OTHER} or {@link #ID} token
     */
    CtrlTree toQualName(Token asterisk, Token call) {
        assert asterisk == null || asterisk.getType() == CtrlParser.ASTERISK;
        assert call.getType() == ANY || call.getType() == OTHER || call.getType() == ID;
        QualName qualName;
        Token topToken;
        if (asterisk == null) {
            qualName = QualName.name(getText(call));
            assert !qualName.hasErrors();
            topToken = call;
        } else {
            qualName = QualName.name(getText(asterisk)).extend(getText(call));
            topToken = asterisk;
        }
        CommonToken top = new CommonToken(call.getType(), qualName.toString());
        top.setLine(topToken.getLine());
        top.setTokenIndex(topToken.getTokenIndex());
        CtrlTree result = new CtrlTree(top);
        result.setQualName(qualName);
        // artificial child
        CommonToken child = new CommonToken(ID, "");
        child.setLine(call.getLine());
        child.setTokenIndex(call.getTokenIndex());
        result.addChild(new CtrlTree(child));
        return result;
    }

    /** Creates a qualified name tree by extending an existing one
     * with an additional fragment in front.
     * @param init token holding the additional level text
     * @param subTree the existing tree; may be {@code null}, in which case
     * the result is calculated using {@link #toQualName(Token,Token)} with first
     * argument {@code null}
     */
    CommonTree toQualName(Token init, CtrlTree subTree) {
        CtrlTree result;
        if (subTree == null || this.namespace.hasErrors()) {
            result = toQualName(null, init);
        } else {
            Token subTop = subTree.getToken();
            QualName qualName = subTree.getQualName().nest(getText(init));
            CommonToken top = new CommonToken(subTop.getType(), qualName.toString());
            top.setLine(init.getLine());
            top.setTokenIndex(init.getTokenIndex());
            result = new CtrlTree(top);
            result.setQualName(qualName);
            result.addChild(subTree.getChild(0));
        }
        return result;
    }

    /**
     * Tests if the rule name is qualified;
     * if not, first tries to look it up in the import map, and if that fails,
     * prefixes it with the package name.
     */
    CtrlTree qualify(CtrlTree ruleNameToken) {
        CtrlTree result = ruleNameToken;
        QualName qualName = ruleNameToken.getQualName();
        if (!this.namespace.hasErrors() && qualName.parent().isTop()) {
            String simpleName = qualName.last();
            Map<String,QualName> importMap = getNamespace().getImportMap();
            if (importMap.containsKey(simpleName)) {
                var imported = importMap.get(simpleName);
                assert imported != null; // the key presence has just been tested
                qualName = imported;
            } else if (!isAnyOther(simpleName)) {
                qualName = this.packageName.extend(simpleName);
            }
            CommonToken token = new CommonToken(ruleNameToken.getType(), qualName.toString());
            token.setLine(ruleNameToken.getLine());
            token.setTokenIndex(ruleNameToken.getToken().getTokenIndex());
            result = new CtrlTree(token);
            result.setQualName(qualName);
            result.addChild(ruleNameToken.getChild(0));
        }
        return result;
    }

    /**
     * Retrieves the text in a token,
     * while stripping the optional backquotes from an ID token
     */
    String getText(Token idToken) {
        String result = idToken.getText();
        if (idToken.getType() == CtrlParser.ID && !result.isEmpty() && result.charAt(0) == '`') {
            assert result.charAt(result.length() - 1) == '`';
            result = result.substring(1, result.length() - 1);
        }
        return result;
    }

    /** Tests if a certain string equals the #ANY or #OTHER token text. */
    private boolean isAnyOther(String text) {
        return text.equals(ANY_TEXT) || text.equals(OTHER_TEXT);
    }

    /** Qualifies a given name by prefixing it with the package name,
     * if it is not already a qualified name. */
    QualName qualify(String name) {
        return this.namespace.getModuleName().extend(name);
    }

    /** Sets the control name (from the name space) of this given program tree. */
    void declareProgram(CtrlTree programTree) {
        /** Make the program start at index 0, so the token indices aren't off
         * when requesting a corresponding input stream
         */
        programTree.setTokenStartIndex(0);
        programTree.setControlName(this.namespace.getControlName());
    }

    /**
     * Attempts to add a function or recipe declaration with a given name.
     * Checks for overlap with the previously declared names.
     * @return {@code true} if no rule, function or recipe with the name of this one was
     * already declared; {@code false} otherwise
     */
    boolean declareCtrlUnit(CtrlTree unitTree) {
        boolean result = false;
        assert (unitTree.getType() == CtrlParser.FUNCTION
            || unitTree.getType() == CtrlParser.RECIPE) && unitTree.getChildCount() <= 4;
        QualName qualName = qualify(unitTree.getChild(0).getText());
        Callable unit = this.namespace.getCallable(qualName);
        if (unit != null) {
            emitErrorMessage(unitTree, "Duplicate name: %s %s already defined",
                             unit.getKind().getName(true), qualName);
        } else {
            int priority = unitTree.getChildCount() == 3
                ? 0
                : Integer.parseInt(unitTree.getChild(2).getText());
            Signature<UnitPar.ProcedurePar> parList = getPars(qualName, unitTree.getChild(1));
            QualName controlName = this.namespace.getControlName();
            Kind kind = toProcKind(unitTree);
            this.namespace
                .addProcedure(Procedure
                    .newInstance(qualName, kind, priority, parList, controlName, unitTree.getLine(),
                                 this.namespace.getGrammarProperties()));
            result = true;
        }
        return result;
    }

    /**
     * Converts a tree token type to a procedure kind.
     */
    private Kind toProcKind(CtrlTree tree) {
        return tree.getType() == CtrlParser.FUNCTION
            ? Kind.FUNCTION
            : Kind.RECIPE;
    }

    /**
     * Extracts the parameter declarations of a function or recipe.
     */
    private Signature<UnitPar.ProcedurePar> getPars(QualName procName, CtrlTree parListTree) {
        List<UnitPar.ProcedurePar> result = new ArrayList<>();
        if (!this.namespace.hasErrors()) {
            assert parListTree.getType() == CtrlChecker.PARS;
            for (int i = 0; i < parListTree.getChildCount(); i++) {
                CtrlTree parTree = parListTree.getChild(i);
                boolean out = parTree.getChildCount() == 3;
                CtrlTree typeTree = parTree
                    .getChild(out
                        ? 1
                        : 0);
                CtrlType type = typeTree.getCtrlType();
                String name = parTree
                    .getChild(out
                        ? 2
                        : 1)
                    .getText();
                result
                    .add(UnitPar
                        .par(procName, name, type, typeTree.getUserType(), out
                            ? Direction.OUT
                            : Direction.IN));
            }
        }
        return new Signature<>(result);
    }

    /** Starts a procedure declaration. */
    void startBody(CtrlTree unitTree) {
        setContext(unitTree);
        this.initVars.clear();
        openScope();
    }

    /** Ends a procedure declaration. */
    void endBody(CtrlTree bodyTree) {
        for (String outPar : this.symbolTable.getOutPars()) {
            if (!this.initVars
                .contains(new CtrlVar(this.procName, outPar, this.symbolTable.getType(outPar)))) {
                emitErrorMessage(bodyTree, "Output parameter %s may fail to be initialised",
                                 outPar);
            }
        }
        closeScope();
        resetContext();
    }

    /** Sets the context being processed to a given procedure. */
    void setContext(CtrlTree unitTree) {
        assert this.procName == null;
        QualName procName = qualify(unitTree.getChild(0).getText());
        this.procName = procName;
    }

    /** Resets the context being processed. */
    void resetContext() {
        assert this.procName != null;
        this.procName = null;
    }

    /** The procedure name currently processed. */
    private QualName procName;

    /**
     * Registers a call dependency.
     */
    void registerCall(CtrlTree callTree) {
        QualName to = callTree.getQualName();
        if (to != null && !to.hasWildCard()) {
            this.namespace.addCall(this.procName, to);
        }
    }

    /** Adds a formal parameter to the symbol table. */
    boolean declarePar(CtrlTree nameTree, CtrlTree typeTree, CtrlTree out) {
        boolean result = true;
        String name = nameTree.getText();
        CtrlType type = typeTree.getCtrlType();
        checkUserType(typeTree);
        if (!this.symbolTable.declareSymbol(name, type, typeTree.getUserType(), out != null)) {
            emitErrorMessage(nameTree, "Duplicate local variable name %s", name);
            result = false;
        } else if (out == null) {
            CtrlVar var = new CtrlVar(this.procName, name, type);
            nameTree.setCtrlVar(var);
            this.initVars.add(var);
        }
        return result;
    }

    /** Adds a variable to the symbol table. */
    boolean declareVar(CtrlTree nameTree, CtrlTree typeTree) {
        boolean result = true;
        String name = nameTree.getText();
        CtrlType type = typeTree.getCtrlType();
        checkUserType(typeTree);
        if (!this.symbolTable.declareSymbol(name, type, typeTree.getUserType(), false)) {
            emitErrorMessage(nameTree, "Duplicate local variable name %s", name);
            result = false;
        } else {
            nameTree.setCtrlVar(new CtrlVar(this.procName, name, type));
        }
        return result;
    }

    /** Tests that the declared user type of a type tree, if it has one, is the name
     * of a loaded user type or user interface (gh #944).
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private void checkUserType(CtrlTree typeTree) {
        String userType = typeTree.getUserType();
        if (userType != null && UserSignature.getDeclaredSet(userType) == null) {
            emitErrorMessage(typeTree, "Unknown user type '%s'", userType);
        }
    }

    /**
     * Tests if a formal parameter can take a given argument: if the two are compatible in
     * type and direction (see {@link UnitPar#compatibleWith}), and if the declared user types
     * allow the value to be passed (gh #944). The latter follows the direction of the flow:
     * what is known of an input argument has to lie within the user types of the parameter,
     * and the user types of the parameter within those of the variable that takes its output.
     * A parameter or variable without declared user type stands for all user types;
     * a declared type of an unknown name, which is reported where it is declared,
     * and a wildcard argument are not tested.
     * For a sequence of user values, the same holds of the user types of its elements
     * (gh #942).
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private boolean fits(UnitPar par, CtrlArg arg) {
        if (!par.compatibleWith(arg)) {
            return false;
        }
        if (par.getType() != CtrlType.USER && par.getType() != CtrlType.USERSEQ
            || arg.dontCare()) {
            return true;
        }
        TypeSet parSet = getTypeSet(par.getUserType());
        TypeSet argSet = getTypeSet(arg);
        if (parSet == null || argSet == null) {
            return true;
        }
        return arg.inOnly()
            ? parSet.includes(argSet)
            : argSet.includes(parSet);
    }

    /** Returns the user types that a declared user type stands for.
     * @param userType the declared user type, or {@code null} if there is none
     * @return the user types, which are all user types if none is declared,
     * or {@code null} if {@code userType} is not the name of a loaded user type
     * or user interface
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private TypeSet getTypeSet(String userType) {
        return userType == null
            ? TypeSet.all()
            : UserSignature.getDeclaredSet(userType);
    }

    /**
     * Returns the user types that the value of a user-sorted argument is known to have:
     * those of the declared user type of a variable, and for an expression those that
     * follow from its constants, its operations and the declared user types of its variables.
     * @return the user types, or {@code null} if the argument is a wildcard or
     * a variable with a declared user type of an unknown name
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private TypeSet getTypeSet(CtrlArg arg) {
        if (arg instanceof CtrlArg.Var v) {
            return getTypeSet(this.symbolTable.getUserType(v.var().name()));
        } else if (arg instanceof CtrlArg.Expr e) {
            return UserSignature.getTypeSet(e.expr(), this.symbolTable.getSortMap());
        } else {
            return null;
        }
    }

    /**
     * Returns the type of an argument as it is shown in an error message: the control type,
     * followed for a user-sorted argument by what is known of its user types
     * (see {@link #getTypeSet(CtrlArg)}) unless they can be any, as in {@code user<Stack>}.
     */
    @AIGenerated("Claude Fable 5.2, 2026-11")
    private String getTypeName(CtrlArg arg) {
        CtrlType type = arg.getType();
        if (type != CtrlType.USER && type != CtrlType.USERSEQ) {
            return "" + type;
        }
        String userType = null;
        if (arg instanceof CtrlArg.Var v) {
            userType = this.symbolTable.getUserType(v.var().name());
        } else {
            TypeSet set = getTypeSet(arg);
            if (set != null && !set.equals(TypeSet.all())) {
                userType = set.getName();
            }
        }
        return UnitPar.toTypeName(type, userType);
    }

    /** Tests whether a package declaration is appropriate. */
    void checkPackage(CtrlTree packageTree) {
        QualName packageName = packageTree.getQualName();
        ModuleName moduleName = this.namespace.getModuleName();
        if (packageName == null && !moduleName.isTop()) {
            emitErrorMessage(packageTree, "No declared package; should be %s", packageName,
                             moduleName);
        } else if (packageName != null && !packageName.equals(moduleName)) {
            emitErrorMessage(packageTree, "Package %s should be %s", packageName, moduleName);
        }
    }

    /** Tests whether an imported name actually exists. */
    void checkImport(CtrlTree importTree) {
        QualName name = importTree.getQualName();
        if (!this.namespace.hasCallable(name)) {
            var invisible = this.namespace.getInvisible(name);
            if (invisible == null) {
                emitErrorMessage(importTree, "Imported name '%s' does not exist", name);
            } else {
                emitErrorMessage(importTree, "Imported %s", invisible.toMessage(name, false));
            }
        }
    }

    /**
     * Checks whether a given variable has been declared and
     * (optionally) initialised.
     *
     * @param nameTree the variable to be checked
     * @param checkInit if {@code true}, the variable should also be checked for initialisation
     * @return the declared control variable
     */
    CtrlVar checkVar(CtrlTree nameTree, boolean checkInit) {
        CtrlVar result = null;
        String name = nameTree.getText();
        CtrlType type = this.symbolTable.getType(name);
        if (type == null) {
            emitErrorMessage(nameTree, "Local variable %s not declared", name);
        } else {
            result = new CtrlVar(this.procName, name, type);
            nameTree.setCtrlVar(result);
            if (checkInit && !this.initVars.contains(result)) {
                emitErrorMessage(nameTree, "Variable %s may not have been initialised", name);
            } else {
                this.initVars.add(result);
            }
        }
        return result;
    }

    /**
     * Checks that a given syntax tree is a correct (input or output) variable argument;
     * if so, sets the parameter field of that tree.
     * @see CtrlTree#setCtrlArg(CtrlArg)
     */
    void checkVarArg(CtrlTree argTree) {
        int childCount = argTree.getChildCount();
        assert (argTree.getType() == CtrlChecker.ARG_ID || argTree.getType() == CtrlChecker.ARG_OUT)
            && childCount == 1;
        boolean isOutArg = argTree.getType() == CtrlChecker.ARG_OUT;
        CtrlVar var = checkVar(argTree.getChild(0), !isOutArg);
        if (var != null) {
            CtrlArg par = new CtrlArg.Var(var, !isOutArg);
            argTree.setCtrlArg(par);
        }
    }

    void checkDontCareArg(CtrlTree argTree) {
        assert argTree.getType() == CtrlChecker.ARG_WILD && argTree.getChildCount() == 0;
        CtrlArg result = CtrlArg.wild();
        argTree.setCtrlArg(result);
    }

    void checkInArg(CtrlTree argTree) {
        if (argTree.getType() == CtrlChecker.ARG_LIT && isNestedArg(argTree)) {
            // a constant inside an argument is typed as a part of that argument:
            // the empty sequence has no sort without its context (gh #942)
            return;
        }
        try {
            var expr = parseExpr(argTree);
            if (expr.hasUserPoint()) {
                // the user point constant only occurs in states (gh #942)
                throw new FormatException(Constant.USER_POINT_ERROR, expr.toDisplayString());
            }
            argTree.setCtrlArg(CtrlArg.expr(expr));
        } catch (FormatException e) {
            emitErrorMessage(argTree, e.getMessage());
        }
    }

    /**
     * Tests if a given input argument tree is a part of another input argument,
     * rather than an argument of a rule, procedure or group call.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private boolean isNestedArg(CtrlTree argTree) {
        var parent = argTree.getParent();
        return switch (parent.getType()) {
        case CtrlChecker.ARG_OP, CtrlChecker.ARG_SORT, CtrlChecker.ARG_METHOD,
            CtrlChecker.LSQUARE ->
            true;
        case CtrlChecker.ARGS -> {
            int callType = parent.getParent().getType();
            yield callType == CtrlChecker.ARG_CALL || callType == CtrlChecker.ARG_METHOD;
        }
        default -> false;
        };
    }

    /** Parses the input string of a given control tree node as an expression. */
    private Expression parseExpr(CtrlTree tree) throws FormatException {
        return Expression.parse(tree.toInputString()).toExpression(this.symbolTable.getSortMap());
    }

    /**
     * Checks whether a given assignment tree satisfies the type constraints.
     * @param assignTree the syntax tree encoding the assignment
     */
    void checkAssign(CtrlTree assignTree) {
        assert assignTree.getType() == CtrlParser.BECOMES;
        assert assignTree.getChildCount() == 2;
        CtrlTree callTree = assignTree.getChild(1);
        List<CtrlArg> targets, args;
        try {
            targets = collectTargets(assignTree.getChild(0));
            args = collectCallArgs(assignTree.getChild(1));
        } catch (PreviousErrorException exc) {
            return;
        }
        for (Callable unit : collectActions(callTree)) {
            if (checkAssign(callTree, unit, args, targets)) {
                List<CtrlArg> unitArgs;
                unitArgs = new ArrayList<>();
                int argCount = 0, targetCount = 0;
                for (UnitPar par : unit.getSignature()) {
                    CtrlArg arg;
                    if (par.isOutOnly() || par.isAsk()) {
                        // output-only and user-provided parameters must be assignment targets
                        arg = targets.get(targetCount);
                        targetCount++;
                    } else if (args == null) {
                        arg = CtrlArg.wild();
                    } else {
                        arg = args.get(argCount);
                        argCount++;
                    }
                    unitArgs.add(arg);
                }
                // create the call
                assignTree.addCall(new Call(unit, unitArgs));
            }
        }
    }

    /**
     * Collects the target variables of a given assignment.
     * @return the list of arguments, or {@code null} if the
     * call tree has no arguments
     * @throws PreviousErrorException if an error was previously detected and reported,
     * causing the absence of one or more of the arguments
     */
    private List<CtrlArg> collectTargets(CtrlTree targetTree) throws PreviousErrorException {
        List<CtrlArg> result = null;
        if (targetTree.getType() == CtrlParser.ARGS) {
            // this is an ordinary (simultaneous) assignment to multiple variables
            result = collectArgs(targetTree);
        } else {
            // this is a declaration-cum-assignment
            result = new ArrayList<>();
            assert targetTree.getType() == CtrlParser.VAR;
            // skip the first child: it is the declared type
            for (int i = 1; i < targetTree.getChildCount(); i++) {
                CtrlVar var = targetTree.getChild(i).getCtrlVar();
                if (var == null) {
                    throw new PreviousErrorException();
                }
                this.initVars.add(var);
                result.add(new CtrlArg.Var(var, false));
            }
        }
        return result;
    }

    /**
     * Checks whether a given call satisfies the type constraints.
     * @param callTree the syntax tree encoding the call;
     * may be a rule, procedure or group call
     */
    void checkGroupCall(CtrlTree callTree) {
        List<CtrlArg> args;
        try {
            args = collectCallArgs(callTree);
        } catch (PreviousErrorException exc) {
            return;
        }
        for (Callable unit : collectActions(callTree)) {
            assert callTree.getChild(0).getType() == CtrlParser.ID || unit instanceof Action;
            if (checkCall(callTree, unit, args)) {
                Call call;
                if (args != null) {
                    call = new Call(unit, args);
                } else if (callTree.getChild(0).getType() != ID) {
                    call = new Call(unit, createUnitArgs(unit));
                } else {
                    call = new Call(unit);
                }
                callTree.addCall(call);
            }
        }
    }

    /**
     * Creates arguments for a callable unit, based on its signature.
     */
    private List<CtrlArg> createUnitArgs(Callable unit) {
        List<CtrlArg> unitArgs;
        // this is a group call, for which we create artificial output parameters
        unitArgs = new ArrayList<>();
        boolean storeOutPars = getNamespace().getGrammarProperties().isStoreOutPars();
        Signature<?> sig = unit.getSignature();
        for (int i = 0; i < sig.size(); i++) {
            assert !sig.getPar(i).isInOnly();
            CtrlArg arg;
            if (storeOutPars) {
                String argName = unit.getQualName() + "$" + i;
                String argType = sig.getPar(i).getType().getName();
                arg = CtrlArg.outVar(null, argName, argType);
            } else {
                arg = CtrlArg.wild();
            }
            unitArgs.add(arg);
        }
        return unitArgs;
    }

    /**
     * Collects the arguments from a given call tree.
     * @return the list of arguments, or {@code null} if the
     * call tree has no arguments
     * @throws PreviousErrorException if an error was previously detected and reported,
     * causing the absence of one or more of the arguments
     */
    private List<CtrlArg> collectCallArgs(CtrlTree callTree) throws PreviousErrorException {
        assert callTree.getType() == CtrlParser.CALL;
        List<CtrlArg> result = null;
        if (callTree.getChildCount() == 2) {
            result = collectArgs(callTree.getChild(1));
        }
        return result;
    }

    /**
     * Collects the arguments from a given arguments tree.
     * @return the list of arguments, or {@code null} if the
     * call tree has no arguments
     * @throws PreviousErrorException if an error was previously detected and reported,
     * causing the absence of one or more of the arguments
     */
    private List<CtrlArg> collectArgs(CtrlTree argsTree) throws PreviousErrorException {
        assert argsTree.getType() == CtrlParser.ARGS;
        List<CtrlArg> result;
        result = new ArrayList<>();
        // stop at the closing RPAR
        for (int i = 0; i < argsTree.getChildCount() - 1; i++) {
            CtrlArg arg = argsTree.getChild(i).getCtrlPar();
            // if any of the arguments is null, an error was detected
            // and reported earlier; we silently fail
            if (arg == null) {
                throw new PreviousErrorException();
            }
            result.add(arg);
        }
        return result;
    }

    /**
     * Returns the list of all actions that match a given call.
     * @param callTree the syntax tree encoding the call;
     * may be a rule, procedure or group call
     */
    private List<Callable> collectActions(CtrlTree callTree) {
        assert callTree.getType() == CtrlParser.CALL;
        CtrlTree nameTree = callTree.getChild(0);
        QualName unitName = nameTree.getQualName();
        List<Callable> result = new ArrayList<>();
        if (nameTree.getType() == ID) {
            Callable unit = this.namespace.getCallable(unitName);
            Action action = unit instanceof Action u
                ? u
                : null;
            if (unit == null) {
                var invisible = this.namespace.getInvisible(unitName);
                if (invisible == null) {
                    emitErrorMessage(callTree, "Unknown unit '%s'", unitName);
                } else {
                    emitErrorMessage(callTree, "%s", invisible.toMessage(unitName, true));
                }
            } else if (action != null && action.getPriority() > 0
                && this.namespace.hasEffectivePriorities()) {
                String message = "Explicit call of prioritised %s '%s' not allowed";
                emitErrorMessage(callTree, message, unit.getKind().getName(false), unitName);
            } else if (action != null && action.getRole().isConstraint()) {
                String message = "Explicit call of %s property '%s' not allowed";
                emitErrorMessage(callTree, message, action.getRole().toString(), unitName);
            } else if (action != null && action.getPolicy() == CheckPolicy.OFF) {
                String message = "Explicit call of disabled %s '%s' not allowed";
                emitErrorMessage(callTree, message, action.getRole().toString(), unitName);
            } else {
                result.add(unit);
            }
        } else {
            // this is an OTHER or ALL tree
            // collect all actions with matching names
            boolean other = nameTree.getType() == OTHER;
            Set<QualName> usedNames = this.namespace.getUsedNames();
            ModuleName moduleName = unitName.parent();
            boolean qualified = !moduleName.isTop();
            boolean wildcard = moduleName.hasWildCard();
            for (Action action : this.namespace.getActions()) {
                if (action.isProperty()) {
                    continue;
                }
                QualName actionName = action.getQualName();
                boolean matches;
                if (wildcard) {
                    matches = moduleName.matches(actionName);
                } else if (qualified) {
                    matches = moduleName.equals(actionName.parent());
                } else {
                    // the any or other was unqualified;
                    // only use the action if it is in scope
                    // meaning declared in the current package or imported
                    matches = actionName.parent().equals(this.namespace.getModuleName())
                        || this.namespace.hasImport(actionName);
                }
                if (!matches) {
                    continue;
                }
                if (other && usedNames.contains(actionName)) {
                    continue;
                }
                result.add(action);
            }
        }
        return result;
    }

    /**
     * Tests if an assignment call with a given argument and target list is compatible with
     * the declared signature.
     */
    private boolean checkAssign(CtrlTree callTree, Callable unit, List<CtrlArg> args,
                                List<CtrlArg> targets) {
        assert unit != null;
        assert targets != null;
        Signature<?> sig = unit.getSignature();
        // extract the non-output-only arguments
        List<UnitPar> inPars
            = sig.stream().filter(v -> !v.isOutOnly()).collect(Collectors.toList());
        // extract the output-only arguments
        List<UnitPar> outPars
            = sig.stream().filter(v -> v.isOutOnly()).collect(Collectors.toList());
        QualName unitName = unit.getQualName();
        String kindName = unit.getKind().getName(true);
        String ruleSig = new Signature<>(inPars).toString();
        // check the assignment targets against the output-only parameters
        boolean outResult = true;
        if (outPars.isEmpty()) {
            outResult = false;
            String message = "%s %s%s has no output and cannot be used in assignment";
            emitErrorMessage(callTree, message, kindName, unitName, ruleSig);
        } else {
            outResult = outPars.size() == targets.size();
            for (int i = 0; outResult && i < targets.size(); i++) {
                outResult = fits(outPars.get(i), targets.get(i));
            }
            if (!outResult) {
                String message = "Outcome of %s %s%s not assignable to variables %s";
                String targetSig = toTypeString(targets, false);
                emitErrorMessage(callTree, message, Strings.toLower(kindName), unitName, ruleSig,
                                 targetSig);
            }
        }
        // check the arguments against the input and in/out-parameters
        boolean inResult = true;
        if (args == null) {
            inResult = inPars.stream().allMatch(v -> v.compatibleWith(CtrlArg.wild()));
            if (!inResult) {
                String message = "%s %s%s not assignable without arguments";
                emitErrorMessage(callTree, message, kindName, unitName, ruleSig);
            }
        } else {
            inResult = args.size() == inPars.size();
            for (int i = 0; inResult && i < args.size(); i++) {
                inResult = fits(inPars.get(i), args.get(i));
            }
            if (!inResult) {
                String message = "%s %s%s not callable with arguments %s";
                String callSig = toTypeString(args, true);
                emitErrorMessage(callTree, message, kindName, unitName, ruleSig, callSig);
            }
        }
        return outResult && inResult;
    }

    /**
     * Tests if a call with a given argument list is compatible with
     * the declared signature.
     */
    private boolean checkCall(CtrlTree callTree, Callable unit, List<CtrlArg> args) {
        assert unit != null;
        boolean result;
        QualName name = unit.getQualName();
        Signature<?> sig = unit.getSignature();
        Kind unitKind = unit.getKind();
        if (args == null) {
            result = sig.stream().allMatch(v -> v.compatibleWith(CtrlArg.wild()));
            if (!result) {
                String message = "%s %s%s not applicable without arguments";
                String ruleSig = sig.toString();
                // data-valued input parameters can be turned into oracle-provided ones
                if (sig.stream().anyMatch(v -> v.isInOnly() && v.getType().isSort())) {
                    message += " (use '%s' parameters for oracle-provided values)";
                    emitErrorMessage(callTree, message, unitKind.getName(true), name, ruleSig,
                                     AspectKind.PARAM_ASK.getPrefix());
                } else {
                    emitErrorMessage(callTree, message, unitKind.getName(true), name, ruleSig);
                }
            }
        } else {
            result = args.size() == sig.size();
            for (int i = 0; result && i < args.size(); i++) {
                result = fits(sig.getPar(i), args.get(i));
            }
            if (!result) {
                String message = "%s %s%s not applicable for arguments %s";
                String callSig = toTypeString(args, true);
                String ruleSig = sig.toString();
                emitErrorMessage(callTree, message, unitKind.getName(true), name, ruleSig, callSig);
            }
        }
        return result;
    }

    void checkEOF(CtrlTree EOFToken) {
        if (this.packageName.isTop() && !this.namespace.getModuleName().isTop()) {
            emitErrorMessage(EOFToken, "Missing package declaration",
                             this.namespace.getControlName());
        }
    }

    String toTypeString(List<CtrlArg> sig, boolean brackets) {
        StringBuilder result = new StringBuilder();
        if (brackets) {
            result.append('(');
        }
        for (CtrlArg par : sig) {
            if (result.length() > 1) {
                result.append(',');
            }
            if (brackets && par.outOnly()) {
                result.append(CtrlArg.OUT_PREFIX);
                result.append(' ');
            }
            result.append(getTypeName(par));
        }
        if (brackets) {
            result.append(')');
        }
        return result.toString();
    }

    /** Clears the name space errors. */
    void clearErrors() {
        // we're starting a new control expression forget the old errors
        this.namespace.getErrors().clear();
    }

    /**Adds an error to the name space, if possible prefixed with the line and
     * column of a given control tree. */
    void emitErrorMessage(CtrlTree marker, String message, Object... args) {
        if (marker == null || this.namespace.isArtificial()) {
            this.namespace.addError(message, args);
        } else {
            this.namespace.addError(marker.createError(message, args));
        }
    }

    /** Adds an error to the name space. */
    void addError(String message, int line, int column) {
        this.namespace.addError(message, line, column);
    }

    Namespace getNamespace() {
        return this.namespace;
    }

    /** Namespace to enter the declared functions. */
    private final Namespace namespace;
    /** The symbol table holding the local variable declarations. */
    private final SymbolTable symbolTable = new SymbolTable();
    /** Set of currently initialised variables. */
    private Set<CtrlVar> initVars = new HashSet<>();
    /**
     * Stack of checkpointed initialised variables. Each stack record consists
     * of two sets of variables. The first element is the set of variables
     * initialised at the start of the branch, the second is the set of
     * variables initialised in each case of the branch.
     */
    private final Stack<Set<CtrlVar>[]> initVarScopes = new Stack<>();

    /** Name of the module in which all declared names should be placed. */
    private ModuleName packageName = ModuleName.TOP;

    private final static String ANY_TEXT = CtrlParser.tokenNames[ANY].toLowerCase();
    private final static String OTHER_TEXT = CtrlParser.tokenNames[OTHER].toLowerCase();

    /** Special exception class to signal the effect of a previously
     * detected error.
     * @author Arend Rensink
     * @version $Revision$
     */
    private static class PreviousErrorException extends Exception {
        // empty
    }
}
