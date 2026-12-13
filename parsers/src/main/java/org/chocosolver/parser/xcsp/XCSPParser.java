/*
 * This file is part of choco-parsers, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.parser.xcsp;

import gnu.trove.map.hash.TIntObjectHashMap;
import gnu.trove.map.hash.TObjectIntHashMap;
import org.chocosolver.parser.ParserException;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.constraints.nary.automata.FA.FiniteAutomaton;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.expression.discrete.arithmetic.NaArExpression;
import org.chocosolver.solver.expression.discrete.logical.LoExpression;
import org.chocosolver.solver.expression.discrete.logical.NaLoExpression;
import org.chocosolver.solver.expression.discrete.relational.NaReExpression;
import org.chocosolver.solver.expression.discrete.relational.ReExpression;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.selectors.values.IntValueSelector;
import org.chocosolver.solver.search.strategy.selectors.variables.InputOrder;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import org.chocosolver.solver.variables.Variable;
import org.chocosolver.util.objects.graphs.MultivaluedDecisionDiagram;
import org.chocosolver.util.objects.queues.CircularQueue;
import org.chocosolver.util.tools.ArrayUtils;
import org.chocosolver.util.tools.MathUtils;
import org.chocosolver.util.tools.VariableUtils;
import org.xcsp.common.Condition;
import org.xcsp.common.Types;
import org.xcsp.common.predicates.XNode;
import org.xcsp.common.predicates.XNodeParent;
import org.xcsp.common.structures.Transition;
import org.xcsp.parser.callbacks.XCallbacks2;
import org.xcsp.parser.entries.XConstraints;
import org.xcsp.parser.entries.XVariables;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.xcsp.common.Constants.STAR_INT;
import static org.xcsp.common.Types.TypeExpr.*;

/**
 * <p>
 * Project: choco-parsers.
 *
 * @author Charles Prud'homme
 * @since 01/06/2016.
 */
public class XCSPParser implements XCallbacks2 {

    private static final String S_INST_IN = "v <instantiation id='sol%s' type='solution' ";
    private static final String S_INST_OUT = "</instantiation>\n";
    private static final String S_LIST_IN = "<list>";
    private static final String S_LIST_OUT = "</list>";
    private static final String S_VALU_IN = "<values>";
    private static final String S_VALU_OUT = "</values>";

    /**
     * Mapping between XCSP vars and Choco vars
     */
    protected HashMap<XVariables.XVar, IntVar> mvars;
    protected HashSet<IntVar> symbolics;
    protected TObjectIntHashMap<String> symbolToInt;
    protected TIntObjectHashMap<String> intToSymbol;
    protected int unusedSymbol = 0;
    private ArrayList<IntVar> ovars;
    private WeakHashMap<Object, Object> weakHashMap = new WeakHashMap<>();
    /**
     * The model to feed
     */
    Model model;

    Implem implem;

    public void model(Model model, String instance) throws Exception {
        this.model = model;
        this.mvars = new HashMap<>();
        this.symbolics = new HashSet<>();
        this.symbolToInt = new TObjectIntHashMap<>();
        this.intToSymbol = new TIntObjectHashMap<>();
        this.implem = new Implem(this);
        File file = new File(instance);
        if (file.exists()) {
            loadInstance(instance);
        } else {
            throw new RuntimeException("FILE DOES NOT EXIST");
        }
        weakHashMap.clear();
    }

    @Override
    public void endArray(XVariables.XArray a) {
        IntVar[] array = Arrays.stream(a.vars)
                .filter(Objects::nonNull)
                .filter(v -> v.degree != 0)
                .map(x -> mvars.get(x))
                .toArray(IntVar[]::new);
        // an empty group would hide the other variables from the round-robin search (#1270)
        if (array.length > 0) {
            model.addAsGroup(a.id, array);
        }
    }

    /**
     * The reification of the constraint being loaded, if any, as long as no callback has dealt with it.
     */
    private XConstraints.XReification reification;

    /**
     * Loads a constraint. The (half) reification of a constraint is not passed to the callbacks by the XCSP3 tools,
     * so it is handled here, in two steps:
     * <ul>
     * <li>the callback of the constraint may deal with the reification itself, by calling {@link #reify(BoolVar)};</li>
     * <li>otherwise, the constraints posted by the callback are reified instead of being posted,
     * provided that their conjunction is equivalent to the XCSP3 constraint.</li>
     * </ul>
     *
     * @param c the constraint to load
     */
    @Override
    public void loadCtr(XConstraints.XCtr c) {
        if (c.reification == null) {
            XCallbacks2.super.loadCtr(c);
            return;
        }
        int nbVars = model.getNbVars();
        int nbCstrs = model.getNbCstrs();
        int nbClauses = model.getSolver().getSat() == null ? 0 : model.getSolver().getSat().nClauses();
        reification = c.reification;
        try {
            XCallbacks2.super.loadCtr(c);
            if (reification == null) {
                // the callback dealt with the reification
                return;
            }
            Constraint[] posted = Arrays.copyOfRange(model.getCstrs(), nbCstrs, model.getNbCstrs());
            // The conjunction of the posted constraints is equivalent to the XCSP3 constraint
            // only if no auxiliary variable was introduced: views and constants are harmless.
            boolean auxiliary = false;
            for (int i = nbVars; i < model.getNbVars() && !auxiliary; i++) {
                Variable v = model.getVar(i);
                auxiliary = !v.isAConstant() && (v.getTypeAndKind() & Variable.VIEW) == 0;
            }
            int nbClausesAfter = model.getSolver().getSat() == null ? 0 : model.getSolver().getSat().nClauses();
            if (posted.length == 0 || auxiliary || nbClauses != nbClausesAfter) {
                throw new ParserException("The reification of this constraint is not supported: " + c);
            }
            model.unpost(posted);
            Constraint ctr = posted.length == 1 ? posted[0] : model.and(posted);
            BoolVar r = reificationVar();
            switch (reification.type) {
                case FULL:
                    ctr.reifyWith(r);
                    break;
                case HALF_FROM:
                    ctr.impliedBy(r);
                    break;
                case HALF_TO:
                    ctr.implies(r);
                    break;
                default:
                    throw new ParserException("Unknown type of reification: " + reification.type);
            }
        } finally {
            reification = null;
        }
    }

    /**
     * @return the 0/1 variable of the reification of the constraint being loaded
     */
    private BoolVar reificationVar() {
        IntVar x = var(reification.var);
        if (x instanceof BoolVar) {
            return (BoolVar) x;
        }
        BoolVar r = model.boolVar();
        model.arithm(r, "=", x).post();
        return r;
    }

    /**
     * To be called by the callback of a constraint that deals itself with the reification:
     * links the truth value of the constraint to the 0/1 variable of the reification.
     * Then, the reification is considered as done.
     *
     * @param b a variable which is true if and only if the constraint being loaded is satisfied
     */
    private void reify(BoolVar b) {
        BoolVar r = reificationVar();
        switch (reification.type) {
            case FULL:
                model.arithm(r, "=", b).post();
                break;
            case HALF_FROM:
                model.arithm(r, "<=", b).post();
                break;
            case HALF_TO:
                model.arithm(b, "<=", r).post();
                break;
            default:
                throw new ParserException("Unknown type of reification: " + reification.type);
        }
        reification = null;
    }

    /**
     * Returns a variable for the result of a function, which is subject to a condition.
     * When the constraint being loaded is reified, the result is a fresh variable and the condition on it is reified.
     * So, this must be called only if the callback then posts "result = f(...)" where f is a total function
     * whose values are in [min, max].
     *
     * @param condition the condition on the result
     * @param min       the smallest value of the result
     * @param max       the largest value of the result
     * @return the variable to be used as result
     */
    private IntVar resultVar(Condition condition, int min, int max) {
        if (reification == null) {
            return condToVar(condition, min, max);
        }
        IntVar res = model.intVar(model.generateName("res_"), min, max);
        reify(satisfies(res, condition).boolVar());
        return res;
    }

    /**
     * @param res       a variable
     * @param condition a condition
     * @return the expression which is true if and only if the variable satisfies the condition
     */
    private ReExpression satisfies(IntVar res, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            ArExpression k;
            if (condition instanceof Condition.ConditionVal) {
                k = model.intVar((int) ((Condition.ConditionVal) condition).k);
            } else if (condition instanceof Condition.ConditionVar) {
                k = var((XVariables.XVarInteger) ((Condition.ConditionVar) condition).x);
            } else {
                throw new ParserException("Unknown condition: " + condition);
            }
            switch (((Condition.ConditionRel) condition).operator) {
                case LT:
                    return res.lt(k);
                case LE:
                    return res.le(k);
                case GE:
                    return res.ge(k);
                case GT:
                    return res.gt(k);
                case NE:
                    return res.ne(k);
                case EQ:
                    return res.eq(k);
                default:
                    throw new ParserException("Unknown condition: " + condition);
            }
        } else if (condition instanceof Condition.ConditionIntvl) {
            int lb = (int) ((Condition.ConditionIntvl) condition).min;
            int ub = (int) ((Condition.ConditionIntvl) condition).max;
            ReExpression in = res.ge(lb).and(res.le(ub));
            return ((Condition.ConditionIntvl) condition).operator == Types.TypeConditionOperatorSet.IN ? in : in.not();
        } else if (condition instanceof Condition.ConditionIntset) {
            int[] values = ((Condition.ConditionIntset) condition).t;
            return ((Condition.ConditionIntset) condition).operator == Types.TypeConditionOperatorSet.IN
                    ? res.in(values) : res.notin(values);
        }
        throw new ParserException("Unknown condition: " + condition);
    }

    @Override
    public void loadSlide(XConstraints.XSlide s) {
        if (s.reification != null) {
            throw new ParserException("The reification of this meta-constraint is not supported: " + s);
        }
        XCallbacks2.super.loadSlide(s);
    }

    @Override
    public void loadLogic(XConstraints.XLogic l) {
        if (l.reification != null) {
            throw new ParserException("The reification of this meta-constraint is not supported: " + l);
        }
        XCallbacks2.super.loadLogic(l);
    }

    @Override
    public void loadGroup(XConstraints.XGroup g) {
        beginGroup(g);
        //System.out.println(g.argss.length+" occs");
        if (g.template instanceof XConstraints.XCtr)
            loadCtrs((XConstraints.XCtr) g.template, g.argss, g);
        else if (g.template instanceof XConstraints.XLogic && ((XConstraints.XLogic) g.template).getType() == Types.TypeCtr.not) {
            XConstraints.CEntryReifiable child = ((XConstraints.XLogic) g.template).components[0];
            // http://sofdem.github.io/gccat/aux/pdf/not_all_equal.pdf
            Stream.of(g.argss).forEach(o -> model.notAllEqual(vars((XVariables.XVarInteger[]) o)).post());
        } else
            unimplementedCase(g);
        endGroup(g);
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// //////////////////////////////////////// VARIABLES //////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    @Override
    public void buildVarInteger(XVariables.XVarInteger x, int minValue, int maxValue) {
        mvars.put(x, model.intVar(x.id, minValue, maxValue));
    }

    @Override
    public void buildVarInteger(XVariables.XVarInteger x, int[] values) {
        mvars.put(x, model.intVar(x.id, values));
    }

    @Override
    public void buildVarSymbolic(XVariables.XVarSymbolic x, String[] values) {
        int[] domain = new int[values.length];
        for (int i = 0; i < values.length; i++) {
            int value;
            if (symbolToInt.contains(values[i])) {
                value = symbolToInt.get(values[i]);
            } else {
                value = unusedSymbol++;
                symbolToInt.put(values[i], value);
                intToSymbol.put(value, values[i]);
            }
            domain[i] = value;
        }
        mvars.put(x, model.intVar(x.id, domain));
        symbolics.add(var(x));
    }

    @Override
    public void buildCtrIntension(String id, XVariables.XVarInteger[] scope, XNodeParent<XVariables.XVarInteger> tree) {
        manageExpression(scope, tree);
    }


    private <V extends XVariables.XVar> void manageExpression(V[] scope, XNodeParent<V> tree) {
        if (tree.type == IF) {
            ReExpression b = buildRe(tree.sons[0]);
            b.imp(buildRe(tree.sons[1])).post();
            b.not().imp(buildRe(tree.sons[2])).post();
            return;
        }

        ReExpression exp = buildRe(tree);
        if (reification != null) {
            reify(exp.boolVar());
            return;
        }
        exp.embody().post();
    }

    private <V extends XVariables.XVar> ArExpression[] extractAr(XNode<V>[] sons) {
        return Arrays.stream(sons).map(this::buildAr).toArray(ArExpression[]::new);
    }

    private <V extends XVariables.XVar> ReExpression[] extractRe(XNode<V>[] sons) {
        return Arrays.stream(sons).map(this::buildRe).toArray(ReExpression[]::new);
    }

    private <V extends XVariables.XVar> ReExpression buildRe(XNode<V> tree) {
        Types.TypeExpr type = tree.type;
        if (type == Types.TypeExpr.VAR) {
            return (BoolVar) var(tree.var(0));
        } else if (type == Types.TypeExpr.LONG) {
            // TODO: deal with boolean primitive?
            return (BoolVar) model.intVar(tree.val(0));
        }
        XNode<V>[] sons = tree.sons;
        switch (type) {
            // relationnal
            case LT:
                return buildAr(sons[0]).lt(buildAr(sons[1]));
            case LE:
                return buildAr(sons[0]).le(buildAr(sons[1]));
            case GE:
                return buildAr(sons[0]).ge(buildAr(sons[1]));
            case GT:
                return buildAr(sons[0]).gt(buildAr(sons[1]));
            case NE:
                if (sons.length == 2) {
                    return buildAr(sons[0]).ne(buildAr(sons[1]));
                } else {
                    return new NaReExpression(ReExpression.Operator.NE, extractAr(sons));
                }
            case IN:
                List<ArExpression> set0 = new ArrayList<>();
                for (XNode<V> sonsons : sons[1].sons) {
                    set0.add(buildAr(sonsons));
                }
                //noinspection ConstantForZeroLengthArrayAllocation
                return buildAr(sons[0]).in(set0.toArray(new ArExpression[0]));
            case NOTIN:
                List<ArExpression> set1 = new ArrayList<>();
                for (XNode<V> sonsons : sons[1].sons) {
                    set1.add(buildAr(sonsons));
                }
                //noinspection ConstantForZeroLengthArrayAllocation
                return buildAr(sons[0]).notin(set1.toArray(new ArExpression[0]));
            case EQ:
                if (sons.length == 2) {
                    return buildAr(sons[0]).eq(buildAr(sons[1]));
                } else {
                    return new NaReExpression(ReExpression.Operator.EQ, extractAr(sons));
                }
                // logical
            case AND:
                return new NaLoExpression(LoExpression.Operator.AND, extractRe(sons));
            case OR:
                return new NaLoExpression(LoExpression.Operator.OR, extractRe(sons));
            case XOR:
                return new NaLoExpression(LoExpression.Operator.XOR, extractRe(sons));
            case IFF:
                return new NaLoExpression(LoExpression.Operator.IFF, extractRe(sons));
            case IMP:
                return buildRe(sons[0]).imp(buildRe(sons[1]));
            case NOT:
                return buildRe(sons[0]).not();
            default:
                throw new UnsupportedOperationException("Unknown type : " + type);
        }
    }

    private <V extends XVariables.XVar> ArExpression buildAr(XNode<V> node) {
        Types.TypeExpr type = node.type;
        if (type == Types.TypeExpr.VAR) {
            return var(node.var(0));
        } else if (type == Types.TypeExpr.SYMBOL) {
            return model.intVar(symbolToInt.get(node.toString()));
        } else if (type == Types.TypeExpr.LONG) {
            return new ArExpression.IntPrimitive(node.val(0), model);
        }
        XNode<V>[] sons = node.sons;
        if (type.isLogicalOperator() && type.arityMax > 1 || type.equals(Types.TypeExpr.NOT)) {
            ReExpression[] res = extractRe(sons);
            switch (type) {
                // logical
                case AND:
                    if (res.length == 2) {
                        return res[0].and(res[1]);
                    }
                    return new NaLoExpression(LoExpression.Operator.AND, res);
                case OR:
                    if (res.length == 2) {
                        return res[0].or(res[1]);
                    }
                    return new NaLoExpression(LoExpression.Operator.OR, res);
                case XOR:
                    if (res.length == 2) {
                        return res[0].xor(res[1]);
                    }
                    return new NaLoExpression(LoExpression.Operator.XOR, res);
                case IFF:
                    if (res.length == 2) {
                        return res[0].iff(res[1]);
                    }
                    return new NaLoExpression(LoExpression.Operator.IFF, res);
                case IMP:
                    assert res.length == 2;
                    return res[0].imp(res[1]);
                case NOT:
                    return res[0].not();
                default:
                    throw new UnsupportedOperationException("Unknown type : " + type);
            }
        } else {
            if (type == IN) {
                List<ArExpression> set = new ArrayList<>();
                for (XNode<V> sonsons : sons[1].sons) {
                    set.add(buildAr(sonsons));
                }
                //noinspection ConstantForZeroLengthArrayAllocation
                return buildAr(sons[0]).in(set.toArray(new ArExpression[0]));
            } else if (type == NOTIN) {
                List<ArExpression> set = new ArrayList<>();
                for (XNode<V> sonsons : sons[1].sons) {
                    set.add(buildAr(sonsons));
                }
                //noinspection ConstantForZeroLengthArrayAllocation
                return buildAr(sons[0]).notin(set.toArray(new ArExpression[0]));
            }

            ArExpression[] aes = extractAr(sons);
            switch (type) {
                // arithmetic
//            return this == ADD || this == SUB || this == MUL || this == DIV || this == MOD || this == POW || this == DIST;
                case ADD:
                    if (aes.length == 2) {
                        return aes[0].add(aes[1]);
                    }
                    return new NaArExpression(ArExpression.Operator.ADD, aes);
                case SUB:
                    return aes[0].sub(aes[1]);
                case MUL:
                    if (aes.length == 2) {
                        return aes[0].mul(aes[1]);
                    }
                    return new NaArExpression(ArExpression.Operator.MUL, aes);
                case MIN:
                    if (aes.length == 2) {
                        return aes[0].min(aes[1]);
                    }
                    return new NaArExpression(ArExpression.Operator.MIN, aes);
                case MAX:
                    if (aes.length == 2) {
                        return aes[0].max(aes[1]);
                    }
                    return new NaArExpression(ArExpression.Operator.MAX, aes);
                case DIV:
                    return aes[0].div(aes[1]);
                case MOD:
                    return aes[0].mod(aes[1]);
                case POW:
                    return aes[0].pow(aes[1]);
                case DIST:
                    return aes[0].dist(aes[1]);
                case NEG:
                    return aes[0].neg();
                case ABS:
                    return aes[0].abs();
                case SQR:
                    return aes[0].sqr();
                // relationnal
                case LT:
                    return aes[0].lt(aes[1]);
                case LE:
                    return aes[0].le(aes[1]);
                case GE:
                    return aes[0].ge(aes[1]);
                case GT:
                    return aes[0].gt(aes[1]);
                case NE:
                    return aes[0].ne(aes[1]);
                case EQ:
                    if (aes.length == 2) {
                        return aes[0].eq(aes[1]);
                    } else {
                        return new NaReExpression(ReExpression.Operator.EQ, aes);
                    }
                    // logical
                case IF:
                    return ((ReExpression) aes[0]).ift(aes[1], aes[2]);
                default:
                    throw new UnsupportedOperationException("Unknown type : " + type);
            }
        }
    }


    private <V extends XVariables.XVar> IntVar var(V var) {
        return mvars.get(var);
    }

    private <V extends XVariables.XVar> IntVar[] vars(V[] vars) {
        return Arrays.stream(vars).map(this::var).toArray(IntVar[]::new);
    }

    private <V extends XVariables.XVar> IntVar[][] vars(V[][] vars) {
        return Arrays.stream(vars).map(this::vars).toArray(IntVar[][]::new);
    }

    private <V extends XVariables.XVar> BoolVar bool(V var) {
        return (BoolVar) mvars.get(var);
    }

    private <V extends XVariables.XVar> BoolVar[] bools(V[] vars) {
        return Arrays.stream(vars).map(this::bool).toArray(BoolVar[]::new);
    }

    private <V extends XVariables.XVar> BoolVar[][] bools(V[][] vars) {
        return Arrays.stream(vars).map(this::bools).toArray(BoolVar[][]::new);
    }

    private <V extends XVariables.XVar> IntVar var(XNode<V> tree) {
        //todo: use caching to avoid useless clones
        return buildAr(tree).intVar();
    }

    private <V extends XVariables.XVar> IntVar[] vars(XNode<V>[] trees) {
        return Arrays.stream(trees).map(this::var).toArray(IntVar[]::new);
    }

    public String printSolution(boolean format) {
        StringBuilder buffer = new StringBuilder();
        if (ovars == null) {
            ovars = new ArrayList<>(mvars.values());
            ovars.sort(IntVar::compareTo);
        }
        buffer.append(String.format(S_INST_IN, model.getSolver().getSolutionCount()));
        if (model.getSolver().hasObjective()) {
            buffer.append("cost='").append(model.getObjective().asIntVar().getValue()).append("' ");
        }
        buffer.append(">");
        buffer.append(format ? "\nv \t" : "").append(S_LIST_IN);
        // list variables
        ovars.forEach(ovar -> buffer.append(ovar.getName()).append(' '));
        buffer.append(S_LIST_OUT).append(format ? "\nv \t" : "").append(S_VALU_IN);
        ovars.forEach(ovar -> {
            if (symbolics.contains(ovar)) {
                buffer.append(intToSymbol.get(ovar.getValue())).append(' ');
            } else {
                buffer.append(ovar.getValue()).append(' ');
            }
        });
        buffer.append(S_VALU_OUT).append(format ? "\nv " : "").append(S_INST_OUT);
        return buffer.toString();
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// ////////////////////////////////////// EXTENSION CONSTRAINTS ////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    @Override
    public void buildCtrIntension(String id, XVariables.XVarSymbolic[] scope, XNodeParent<XVariables.XVarSymbolic> syntaxTreeRoot) {
        manageExpression(scope, syntaxTreeRoot);
    }

    @Override
    public void buildCtrExtension(String id, XVariables.XVarSymbolic x, String[] values, boolean positive, Set<Types.TypeFlag> flags) {
        if (flags.contains(Types.TypeFlag.STARRED_TUPLES)) {
            // can you manage tables with symbol * ?
            throw new ParserException("Tables with symbol * are not supported");
        }
        //noinspection StatementWithEmptyBody
        if (flags.contains(Types.TypeFlag.UNCLEAN_TUPLES)) {
            // do you have to clean the tuples, so as to remove those that cannot be built from variable domains ?
        }
        if (positive) {
            model.member(var(x), Arrays.stream(values).mapToInt(t -> symbolToInt.get(t)).toArray()).post();
        } else {
            model.notMember(var(x), Arrays.stream(values).mapToInt(t -> symbolToInt.get(t)).toArray()).post();
        }
    }

    @Override
    public void buildCtrExtension(String id, XVariables.XVarSymbolic[] list, String[][] tuples, boolean positive, Set<Types.TypeFlag> flags) {
        //noinspection StatementWithEmptyBody
        if (flags.contains(Types.TypeFlag.UNCLEAN_TUPLES)) {
            // do you have to clean the tuples, to remove those that cannot be built from variable domains?
        }
        Tuples mTuples = (Tuples) weakHashMap.get(tuples);
        if (mTuples == null) {
            mTuples = new Tuples(Arrays.stream(tuples)
                    .map(t -> Arrays.stream(t).mapToInt(e -> symbolToInt.get(e)).toArray())
                    .toArray(int[][]::new), positive,
                    flags.contains(Types.TypeFlag.STARRED_TUPLES) ? OptionalInt.of(STAR_INT) : OptionalInt.empty());
            weakHashMap.put(tuples, mTuples);
        }
        model.table(vars(list), mTuples).post();
    }

    @Override
    public void buildCtrExtension(String id, XVariables.XVarInteger[] list, int[][] tuples, boolean positive, Set<Types.TypeFlag> flags) {
        //noinspection StatementWithEmptyBody
        if (flags.contains(Types.TypeFlag.UNCLEAN_TUPLES)) {
            // do you have to clean the tuples, to remove those that cannot be built from variable domains ?
        }
        Tuples mTuples = (Tuples) weakHashMap.get(tuples);
        if (mTuples == null) {
            mTuples = new Tuples(tuples, positive,
                    flags.contains(Types.TypeFlag.STARRED_TUPLES) ? OptionalInt.of(STAR_INT) : OptionalInt.empty());
            weakHashMap.put(tuples, mTuples);
        }
        model.table(vars(list), mTuples).post();
    }

    @Override
    public void buildCtrExtension(String id, XVariables.XVarInteger x, int[] values, boolean positive, Set<Types.TypeFlag> flags) {
        if (flags.contains(Types.TypeFlag.STARRED_TUPLES)) {
            // can you manage tables with symbol * ?
            throw new ParserException("Tables with symbol * are not supported");
        }
        //noinspection StatementWithEmptyBody
        if (flags.contains(Types.TypeFlag.UNCLEAN_TUPLES)) {
            // do you have to clean the tuples, so as to remove those that cannot be built from variable domains ?
        }
        if (positive) {
            model.member(var(x), values).post();
        } else {
            model.notMember(var(x), values).post();
        }
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// ////////////////////////////////////// PRIMITIVE CONSTRAINTS ////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private static ReExpression rel(ArExpression a, Types.TypeConditionOperatorRel op, int k) {
        ReExpression e = null;
        switch (op) {
            case LT:
                e = a.lt(k);
                break;
            case LE:
                e = a.le(k);
                break;
            case GE:
                e = a.ge(k);
                break;
            case GT:
                e = a.gt(k);
                break;
            case NE:
                e = a.ne(k);
                break;
            case EQ:
                e = a.eq(k);
                break;
        }
        return e;
    }

    private static ReExpression rel(ArExpression a, Types.TypeConditionOperatorRel op, IntVar k) {
        ReExpression e = null;
        switch (op) {
            case LT:
                e = a.lt(k);
                break;
            case LE:
                e = a.le(k);
                break;
            case GE:
                e = a.ge(k);
                break;
            case GT:
                e = a.gt(k);
                break;
            case NE:
                e = a.ne(k);
                break;
            case EQ:
                e = a.eq(k);
                break;
        }
        return e;
    }

    private static ArExpression ari(ArExpression a, Types.TypeArithmeticOperator opa, ArExpression b) {
        ArExpression e = null;
        switch (opa) {
            case ADD:
                e = a.add(b);
                break;
            case SUB:
                e = a.sub(b);
                break;
            case MUL:
                e = a.mul(b);
                break;
            case DIV:
                e = a.div(b);
                break;
            case MOD:
                e = a.mod(b);
                break;
            case POW:
                e = a.pow(b);
                break;
            case DIST:
                e = a.dist(b);
                break;
        }
        return e;
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeConditionOperatorRel op, int k) {
        switch (op) {
            case LT:
                model.arithm(var(x), "<", k).post();
                break;
            case LE:
                model.arithm(var(x), "<=", k).post();
                break;
            case GE:
                model.arithm(var(x), ">=", k).post();
                break;
            case GT:
                model.arithm(var(x), ">", k).post();
                break;
            case NE:
                model.arithm(var(x), "!=", k).post();
                break;
            case EQ:
                model.arithm(var(x), "=", k).post();
                break;
            default:
                rel(var(x), op, k).post();
                break;
        }
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeArithmeticOperator opa, XVariables.XVarInteger y, Types.TypeConditionOperatorRel op, int k) {
        //System.out.printf("%s %s %s %s %d\n", x.id, opa.toString(), y.id, op.toString(), k);
        if (opa.equals(Types.TypeArithmeticOperator.MOD) || opa.equals(Types.TypeArithmeticOperator.POW)) {
            rel(ari(var(x), opa, var(y)), op, k).post();
        } else if (opa.equals(Types.TypeArithmeticOperator.DIST)) {
            switch (op) {
                case LT:
                    model.distance(var(x), var(y), "<", k).post();
                    break;
                case LE:
                    model.distance(var(x), var(y), "<", k + 1).post();
                    break;
                case GE:
                    model.distance(var(x), var(y), ">", k - 1).post();
                    break;
                case GT:
                    model.distance(var(x), var(y), ">", k).post();
                    break;
                case NE:
                    model.distance(var(x), var(y), "!=", k).post();
                    break;
                case EQ:
                    model.distance(var(x), var(y), "=", k).post();
                    break;
            }
        } else {
            String o = "";
            switch (opa) {
                case ADD:
                    o = "+";
                    break;
                case SUB:
                    o = "-";
                    break;
                case MUL:
                    o = "*";
                    break;
                case DIV:
                    o = "/";
                    break;
                default:
                    throw new IllegalStateException("Unexpected value: " + opa);
            }
            switch (op) {
                case LT:
                    model.arithm(var(x), o, var(y), "<", k).post();
                    break;
                case LE:
                    model.arithm(var(x), o, var(y), "<=", k).post();
                    break;
                case GE:
                    model.arithm(var(x), o, var(y), ">=", k).post();
                    break;
                case GT:
                    model.arithm(var(x), o, var(y), ">", k).post();
                    break;
                case NE:
                    model.arithm(var(x), o, var(y), "!=", k).post();
                    break;
                case EQ:
                    model.arithm(var(x), o, var(y), "=", k).post();
                    break;
            }
        }
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeArithmeticOperator opa, XVariables.XVarInteger y, Types.TypeConditionOperatorRel op, XVariables.XVarInteger z) {
        // TODO
        rel(ari(var(x), opa, var(y)), op, var(z)).post();
    }

    @Override
    public void buildCtrLogic(String id, Types.TypeLogicalOperator op, XVariables.XVarInteger[] vars) {
        repost(id);
    }

    @Override
    public void buildCtrLogic(String id, XVariables.XVarInteger x, XVariables.XVarInteger y, Types.TypeConditionOperatorRel op, int k) {
        repost(id);
    }

    @Override
    public void buildCtrLogic(String id, XVariables.XVarInteger x, XVariables.XVarInteger y, Types.TypeConditionOperatorRel op, XVariables.XVarInteger z) {
        repost(id);
    }

    @Override
    public void buildCtrLogic(String id, XVariables.XVarInteger x, Types.TypeEqNeOperator op, Types.TypeLogicalOperator lop, XVariables.XVarInteger[] vars) {
        repost(id);
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeArithmeticOperator aop, int p, Types.TypeConditionOperatorRel op, int k) {
        rel(ari(var(x), aop, model.intVar(p)), op, model.intVar(k)).post();
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeUnaryArithmeticOperator aop, XVariables.XVarInteger y) {
        switch (aop) {
            case ABS:
                model.absolute(var(x), var(y)).post();
                break;
            case NEG:
                model.arithm(var(x), "+", var(y), "=", 0).post();
                break;
            case SQR:
                model.square(var(x), var(y)).post();
                break;
            case NOT:
                XCallbacks2.super.buildCtrPrimitive(id, x, aop, y);
                break;
        }
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeArithmeticOperator aop, int p, Types.TypeConditionOperatorRel op, XVariables.XVarInteger y) {
        rel(ari(var(x), aop, model.intVar(p)), op, var(y)).post();
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeConditionOperatorSet op, int[] t) {
        switch (op) {
            case IN:
                model.member(var(x), t).post();
                break;
            case NOTIN:
                model.notMember(var(x), t).post();
                break;
        }
    }

    @Override
    public void buildCtrPrimitive(String id, XVariables.XVarInteger x, Types.TypeConditionOperatorSet op, int min, int max) {
        switch (op) {
            case IN:
                model.member(var(x), min, max).post();
                break;
            case NOTIN:
                model.notMember(var(x), min, max).post();
                break;
        }
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////// GLOBAL CONSTRAINTS //////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    @Override
    public void buildCtrAtLeast(String id, XVariables.XVarInteger[] list, int value, int k) {
        if (reification != null) {
            IntVar res = model.intVar(model.generateName("res_"), 0, list.length);
            reify(res.ge(k).boolVar());
            model.count(value, vars(list), res).post();
            return;
        }
        model.count(value, vars(list), model.intVar(k, list.length)).post();
    }

    @Override
    public void buildCtrAtMost(String id, XVariables.XVarInteger[] list, int value, int k) {
        if (reification != null) {
            IntVar res = model.intVar(model.generateName("res_"), 0, list.length);
            reify(res.le(k).boolVar());
            model.count(value, vars(list), res).post();
            return;
        }
        model.count(value, vars(list), model.intVar(0, k)).post();
    }

    @Override
    public void buildCtrAllDifferent(String id, XVariables.XVarInteger[] list) {
        model.allDifferent(vars(list)).post();
    }

    @Override
    public void buildCtrAllDifferentMatrix(String id, XVariables.XVarInteger[][] matrix) {
        for (XVariables.XVarInteger[] list : matrix) {
            model.allDifferent(vars(list)).post();
        }
        XVariables.XVarInteger[][] tmatrix = ArrayUtils.transpose(matrix);
        for (XVariables.XVarInteger[] list : tmatrix) {
            model.allDifferent(vars(list)).post();
        }
    }

    @Override
    public void buildCtrAllDifferentExcept(String id, XVariables.XVarInteger[] list, int[] except) {
        if (except.length == 0) {
            model.allDifferent(vars(list)).post();
        } else if (except.length == 1 && except[0] == 0) {
            model.allDifferentExcept0(vars(list)).post();
        } else {
            model.allDifferentExceptValues(vars(list), except).post();
        }
    }

    @Override
    public void buildCtrAllDifferentMatrix(String id, XVariables.XVarInteger[][] matrix, int[] except) {
        for (XVariables.XVarInteger[] list : matrix) {
            this.buildCtrAllDifferentExcept(id, list, except);
        }
        XVariables.XVarInteger[][] tmatrix = ArrayUtils.transpose(matrix);
        for (XVariables.XVarInteger[] list : tmatrix) {
            this.buildCtrAllDifferentExcept(id, list, except);
        }
    }

    @Override
    public void buildCtrAllDifferentList(String id, XVariables.XVarInteger[][] lists) {
        int d1 = lists.length;
        for (int i = 0; i < d1; i++) {
            for (int j = i + 1; j < d1; j++) {
                buildDistinctVectors(vars(lists[i]), vars(lists[j]));
            }
        }
    }

    @Override
    public void buildCtrAllDifferent(String id, XNode<XVariables.XVarInteger>[] trees) {
        model.allDifferent(vars(trees)).post();
    }

    @Override
    public void buildCtrAllDifferent(String id, XVariables.XVarSymbolic[] list) {
        model.allDifferent(vars(list)).post();
    }

    private void buildDistinctVectors(IntVar[] t1, IntVar[] t2) {
        int k = t1.length;
        BoolVar[] diffs = model.boolVarArray(k);
        for (int i = 0; i < k; i++) {
            model.reifyXneY(t1[i], t2[i], diffs[i]);
        }
        model.addClausesBoolOrArrayEqualTrue(diffs);
    }

    @Override
    public void buildCtrAllEqual(String id, XVariables.XVarInteger[] list) {
        model.allEqual(vars(list)).post();
    }

    @Override
    public void buildCtrAllEqual(String id, XNode<XVariables.XVarInteger>[] trees) {
        model.allEqual(vars(trees)).post();
    }

    @Override
    public void buildCtrNotAllEqual(String id, XVariables.XVarInteger[] list) {
        model.notAllEqual(vars(list)).post();
    }

    @Override
    public void buildCtrCardinality(String id, XVariables.XVarInteger[] list, boolean closed, int[] values, XVariables.XVarInteger[] occurs) {
        model.globalCardinality(vars(list), values, vars(occurs), closed).post();
    }

    @Override
    public void buildCtrCardinality(String id, XVariables.XVarInteger[] list, boolean closed, int[] values, int[] occurs) {
        model.globalCardinality(
                vars(list),
                values,
                Arrays.stream(occurs)
                        .mapToObj(v -> model.intVar(v))
                        .toArray(IntVar[]::new),
                closed
        ).post();
    }

    @Override
    public void buildCtrCardinality(String id, XVariables.XVarInteger[] list, boolean closed, int[] values, int[] occursMin, int[] occursMax) {
        model.globalCardinality(
                vars(list),
                values,
                IntStream.range(0, values.length)
                        .mapToObj(i -> model.intVar(occursMin[i], occursMax[i]))
                        .toArray(IntVar[]::new),
                closed
        ).post();
    }

    @Override
    public void buildCtrCardinality(String id, XVariables.XVarInteger[] list, boolean closed, XVariables.XVarInteger[] values, XVariables.XVarInteger[] occurs) {
        model.globalCardinalityDec(vars(list), vars(values), vars(occurs), closed);
    }

    @Override
    public void buildCtrCardinality(String id, XVariables.XVarInteger[] list, boolean closed, XVariables.XVarInteger[] values, int[] occurs) {
        model.globalCardinalityDec(vars(list), vars(values), Arrays.stream(occurs).mapToObj(o -> model.intVar(o))
                .toArray(IntVar[]::new), closed);
    }

    @Override
    public void buildCtrCardinality(String id, XVariables.XVarInteger[] list, boolean closed, XVariables.XVarInteger[] values, int[] occursMin, int[] occursMax) {
        model.globalCardinalityDec(vars(list), vars(values), IntStream.range(0, occursMin.length)
                        .mapToObj(i -> model.intVar(occursMin[i], occursMax[i])).toArray(IntVar[]::new),
                closed);
    }

    @Override
    public void buildCtrClause(String id, XVariables.XVarInteger[] pos, XVariables.XVarInteger[] neg) {
        model.addClauses(bools(pos), bools(neg));
    }

    @Override
    public void buildCtrCircuit(String id, XVariables.XVarInteger[] list, int startIndex) {
        model.subCircuit(vars(list), startIndex, model.intVar("circ_size", 0, list.length)).post();
    }

    @Override
    public void buildCtrCircuit(String id, XVariables.XVarInteger[] list, int startIndex, int size) {
        model.subCircuit(vars(list), startIndex, model.intVar(size)).post();
    }

    @Override
    public void buildCtrCircuit(String id, XVariables.XVarInteger[] list, int startIndex, XVariables.XVarInteger size) {
        model.subCircuit(vars(list), startIndex, var(size)).post();
    }

    private void buildSum(IntVar[] res, int[] coeffs, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            Condition.ConditionRel conditionRel = (Condition.ConditionRel) condition;
            IntVar resu = null;
            if (conditionRel instanceof Condition.ConditionVal) {
                resu = model.intVar((int) ((Condition.ConditionVal) condition).k);
            } else if (conditionRel instanceof Condition.ConditionVar) {
                resu = var(((XVariables.XVarInteger) ((Condition.ConditionVar) conditionRel).x));
            }
            switch (conditionRel.operator) {
                case LT:
                    model.scalar(res, coeffs, "<", resu).post();
                    break;
                case LE:
                    model.scalar(res, coeffs, "<=", resu).post();
                    break;
                case GE:
                    model.scalar(res, coeffs, ">=", resu).post();
                    break;
                case GT:
                    model.scalar(res, coeffs, ">", resu).post();
                    break;
                case NE:
                    model.scalar(res, coeffs, "!=", resu).post();
                    break;
                case EQ:
                    model.scalar(res, coeffs, "=", resu).post();
                    break;
            }
        } else if (reification != null) {
            int[] bounds = VariableUtils.boundsForScalar(res, coeffs);
            model.scalar(res, coeffs, "=", resultVar(condition, bounds[0], bounds[1])).post();
        } else if (condition instanceof Condition.ConditionSet) {
            Condition.ConditionSet conditionSet = (Condition.ConditionSet) condition;
            switch (conditionSet.operator) {
                case IN: {
                    IntVar resu = null;
                    if (conditionSet instanceof Condition.ConditionIntset) {
                        resu = model.intVar(((Condition.ConditionIntset) condition).t);
                    } else if (conditionSet instanceof Condition.ConditionIntvl) {
                        int lb = (int) ((Condition.ConditionIntvl) condition).min;
                        int ub = (int) ((Condition.ConditionIntvl) condition).max;
                        resu = model.intVar(lb, ub);
                    }
                    model.scalar(res, coeffs, "=", resu).post();
                }
                break;
                case NOTIN: {
                    int[] bounds = VariableUtils.boundsForScalar(res, coeffs);
                    IntVar sum = model.intVar(bounds[0], bounds[1]);
                    model.scalar(res, coeffs, "=", sum).post();
                    if (conditionSet instanceof Condition.ConditionIntset) {
                        model.notMember(sum, ((Condition.ConditionIntset) condition).t).post();
                    } else if (conditionSet instanceof Condition.ConditionIntvl) {
                        int lb = (int) ((Condition.ConditionIntvl) condition).min;
                        int ub = (int) ((Condition.ConditionIntvl) condition).max;
                        model.notMember(sum, lb, ub).post();
                    }
                }
                break;
            }
        }
    }


    @Override
    public void buildCtrSum(String id, XNode<XVariables.XVarInteger>[] trees, Condition condition) {
        int[] coeffs = new int[trees.length];
        Arrays.fill(coeffs, 1);
        buildSum(vars(trees), coeffs, condition);
    }

    @Override
    public void buildCtrSum(String id, XNode<XVariables.XVarInteger>[] trees, int[] coeffs, Condition condition) {
        buildSum(vars(trees), coeffs, condition);
    }

    @Override
    public void buildCtrSum(String id, XNode<XVariables.XVarInteger>[] trees, XVariables.XVarInteger[] coeffs, Condition condition) {
        IntVar[] res = new IntVar[trees.length];
        for (int i = 0; i < trees.length; i++) {
            IntVar var = var(trees[i]);
            int[] bounds = VariableUtils.boundsForMultiplication(var, var(coeffs[i]));
            res[i] = model.intVar(bounds[0], bounds[1]);
            model.times(var, var(coeffs[i]), res[i]).post();
        }
        int[] _coeffs = new int[trees.length];
        Arrays.fill(_coeffs, 1);
        buildSum(res, _coeffs, condition);
    }

    @Override
    public void buildCtrSum(String id, XVariables.XVarInteger[] list, Condition condition) {
        int[] coeffs = new int[list.length];
        Arrays.fill(coeffs, 1);
        buildSum(vars(list), coeffs, condition);
    }

    @Override
    public void buildCtrSum(String id, XVariables.XVarInteger[] list, int[] coeffs, Condition condition) {
        buildSum(vars(list), coeffs, condition);
    }

    @Override
    public void buildCtrSum(String id, XVariables.XVarInteger[] list, XVariables.XVarInteger[] _coeffs, Condition condition) {
        IntVar[] res = new IntVar[list.length];
        for (int i = 0; i < list.length; i++) {
            int[] bounds = VariableUtils.boundsForMultiplication(var(list[i]), var(_coeffs[i]));
            res[i] = model.intVar(bounds[0], bounds[1]);
            model.times(var(list[i]), var(_coeffs[i]), res[i]).post();
        }
        int[] coeffs = new int[list.length];
        Arrays.fill(coeffs, 1);
        buildSum(res, coeffs, condition);

    }

    @Override
    public void buildCtrCount(String id, XVariables.XVarInteger[] list, int[] values, Condition condition) {
        IntVar x = resultVar(condition, 0, list.length);
        model.among(x, vars(list), values).post();
    }


    @Override
    public void buildCtrCount(String id, XNode<XVariables.XVarInteger>[] trees, int[] values, Condition condition) {
        IntVar x = resultVar(condition, 0, trees.length);
        model.among(x, vars(trees), values).post();
    }

    @Override
    public void buildCtrCount(String id, XVariables.XVarInteger[] list, XVariables.XVarInteger[] values, Condition condition) {
        IntVar x = condToVar(condition, 0, list.length);
        model.amongDec(x, vars(list), vars(values));
    }


    private void buildCtrNValues(String id, IntVar[] vars, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            Condition.ConditionRel conditionRel = (Condition.ConditionRel) condition;
            model.nValues(vars, resultVar(condition, 0, vars.length)).post();
            return;
        }
        this.unimplementedCase(id);
    }

    @Override
    public void buildCtrNValues(String id, XVariables.XVarInteger[] list, Condition condition) {
        buildCtrNValues(id, vars(list), condition);
    }

    @Override
    public void buildCtrNValues(String id, XNode<XVariables.XVarInteger>[] trees, Condition condition) {
        buildCtrNValues(id, vars(trees), condition);
    }

    @Override
    public void buildCtrNValuesExcept(String id, XVariables.XVarInteger[] list, int[] except, Condition condition) {
        XCallbacks2.super.buildCtrNValuesExcept(id, list, except, condition);
    }


    @Override
    public void buildCtrRegular(String id, XVariables.XVarInteger[] list, Transition[] transitions, String startState, String[] finalStates) {
        FiniteAutomaton auto = new FiniteAutomaton();
        TObjectIntHashMap<String> s2s = new TObjectIntHashMap<>(16, 1.5f, -1);
        // add offset to support negative values in transitions
        int minVal = Arrays.stream(transitions).mapToInt(tr -> ((Long) tr.value).intValue()).min().getAsInt();
        int offset = minVal < 0 ? -minVal : 0;
        for (Transition tr : transitions) {
            int f = s2s.get(tr.start);
            int v = ((Long) tr.value).intValue() + offset;
            if (f == -1) {
                f = auto.addState();
                s2s.put(tr.start, f);
            }
            int t = s2s.get(tr.end);
            if (t == -1) {
                t = auto.addState();
                s2s.put(tr.end, t);
            }
            auto.addTransition(f, t, v);
        }
        auto.setInitialState(s2s.get(startState));
        auto.setFinal(Arrays.stream(finalStates).mapToInt(s2s::get).toArray());
        IntVar[] vars = vars(list);
        if (offset > 0) {
            vars = Arrays.stream(vars).map(v -> model.intView(1, v, offset)).toArray(IntVar[]::new);
        }
        model.regularDec(vars, auto);//.post();
    }

    @Override
    public void buildCtrMDD(String id, XVariables.XVarInteger[] list, Transition[] transitions) {
        int[][] mtransitions = (int[][]) weakHashMap.get(transitions);
        if (mtransitions == null) {
            HashMap<String, List<Transition>> layers = new HashMap<>();
            HashSet<String> possibleRoots = new HashSet<>(), notRoots = new HashSet<>();
            Set<String> possibleWells = new HashSet<>(), notWells = new HashSet<>();
            for (int t = 0; t < transitions.length; t++) {
                String src = transitions[t].start, tgt = transitions[t].end;
                notWells.add(src);
                notRoots.add(tgt);
                if (!notRoots.contains(src)) {
                    possibleRoots.add(src);
                }
                if (!notWells.contains(tgt)) {
                    possibleWells.add(tgt);
                }
                possibleRoots.remove(tgt);
                possibleWells.remove(src);
                List<Transition> succs = layers.computeIfAbsent(src, k -> new ArrayList<>());
                succs.add(transitions[t]);
            }

            String first = possibleRoots.toArray(new String[1])[0];
            String last = possibleWells.toArray(new String[1])[0];
            TObjectIntHashMap<String> map = new TObjectIntHashMap<>();
            map.put(first, 0);
            map.put(last, -1);
            possibleRoots.add(last);
            int n = 1;

            mtransitions = new int[transitions.length][3];
            int k = 0;
            CircularQueue<String> queue = new CircularQueue<>(layers.size());
            queue.addLast(first);
            while (!queue.isEmpty()) {
                String src = queue.pollFirst();
                List<Transition> succs = layers.get(src);
                if (succs == null) continue;
                for (Transition t : succs) {
                    String tgt = t.end;
                    if (!possibleRoots.contains(tgt)) {
                        queue.addLast(tgt);
                        possibleRoots.add(tgt);
                        map.put(tgt, n++);
                    }
                    mtransitions[k++] = new int[]{map.get(src), ((Long) t.value).intValue(), map.get(tgt)};
                }
            }
            weakHashMap.put(transitions, mtransitions);
        }
        IntVar[] mVars = vars(list);
        MultivaluedDecisionDiagram mdd = new MultivaluedDecisionDiagram(mVars, mtransitions);
        model.mddc(mVars, mdd).post();

    }


    @Override
    public void buildCtrExactly(String id, XVariables.XVarInteger[] list, int value, int k) {
        model.count(value, vars(list), model.intVar(k)).post();
    }

    @Override
    public void buildCtrExactly(String id, XVariables.XVarInteger[] list, int value, XVariables.XVarInteger k) {
        model.count(value, vars(list), var(k)).post();
    }

    @Override
    public void buildCtrAmong(String id, XVariables.XVarInteger[] list, int[] values, int k) {
        model.among(model.intVar(k), vars(list), values).post();
    }

    @Override
    public void buildCtrAmong(String id, XVariables.XVarInteger[] list, int[] values, XVariables.XVarInteger k) {
        model.among(var(k), vars(list), values).post();
    }

    @Override
    public void buildCtrMinimum(String id, XVariables.XVarInteger[] list, Condition condition) {
        buildMin(vars(list), condition);
    }

    @Override
    public void buildCtrMinimum(String id, XNode<XVariables.XVarInteger>[] trees, Condition condition) {
        buildMin(vars(trees), condition);
    }

    private void buildMin(IntVar[] vars, Condition condition) {
        int min = Arrays.stream(vars).min(Comparator.comparingInt(IntVar::getLB)).get().getLB();
        int max = Arrays.stream(vars).max(Comparator.comparingInt(IntVar::getUB)).get().getUB();
        IntVar x = resultVar(condition, min, max);
        model.min(x, vars).post();
    }

    @Override
    public void buildCtrMinimumArg(String id, XVariables.XVarInteger[] list, Types.TypeRank rank, Condition condition) {
        buildArgmin(vars(list), rank, condition);
    }

    @Override
    public void buildCtrMinimumArg(String id, XNode<XVariables.XVarInteger>[] trees, Types.TypeRank rank, Condition condition) {
        buildArgmin(vars(trees), rank, condition);
    }

    /**
     * @return true if the rank is "any" and the condition does not fix the index, i.e., is not an equality:
     * an index variable would then be an auxiliary variable, branching on which duplicates the solutions
     */
    private boolean isAnyRankNotFixingIndex(Types.TypeRank rank, Condition condition) {
        return rank.equals(Types.TypeRank.ANY)
                && !(condition instanceof Condition.ConditionRel
                && ((Condition.ConditionRel) condition).operator == Types.TypeConditionOperatorRel.EQ);
    }

    /** The index idx, given by the condition, is the index of any extremum of vars. */
    private void buildArgAnyIndexed(IntVar[] vars, IntVar idx, boolean isMax) {
        IntVar ext = extremum(vars, isMax);
        model.element(ext, vars, idx, 0).post();
    }

    /**
     * At least one index satisfying the condition is the index of an extremum of vars.
     * Stated on reified expressions, without any index variable.
     */
    private void buildArgAny(IntVar[] vars, Condition condition, boolean isMax) {
        IntVar ext = extremum(vars, isMax);
        BoolVar[] bs = new BoolVar[vars.length];
        for (int i = 0; i < vars.length; i++) {
            bs[i] = satisfies(model.intVar(i), condition).and(vars[i].eq(ext)).boolVar();
        }
        model.sum(bs, ">=", 1).post();
    }

    private IntVar extremum(IntVar[] vars, boolean isMax) {
        int lb = Arrays.stream(vars).mapToInt(IntVar::getLB).min().getAsInt();
        int ub = Arrays.stream(vars).mapToInt(IntVar::getUB).max().getAsInt();
        IntVar ext = model.intVar(lb, ub);
        if (isMax) {
            model.max(ext, vars).post();
        } else {
            model.min(ext, vars).post();
        }
        return ext;
    }

    private void buildArgmin(IntVar[] vars, Types.TypeRank rank, Condition condition) {
        if (isAnyRankNotFixingIndex(rank, condition)) {
            buildArgAny(vars, condition, false);
            return;
        }
        IntVar idx = condToVar(condition, 0, vars.length);
        if (rank.equals(Types.TypeRank.LAST)) {
            // first index j in the reversed list is the index n - 1 - j in the original one
            ArrayUtils.reverse(vars);
            IntVar idx2 = model.intView(-1, idx, vars.length - 1);
            model.argmin(idx2, 0, vars).post();
        } else if (rank.equals(Types.TypeRank.FIRST)) {
            model.argmin(idx, 0, vars).post();
        } else {
            // any, with an index fixed by the condition (idx = y)
            buildArgAnyIndexed(vars, idx, false);
        }
    }

    @Override
    public void buildCtrElement(String id, XVariables.XVarInteger[] list, Condition condition) {
        IntVar[] vars = vars(list);
        if (condition instanceof Condition.ConditionVal) {
            // at least one variable satisfies the condition: stated on views, without any auxiliary variable,
            // so that each solution is found once and the constraint can be reified
            int k = (int) ((Condition.ConditionVal) condition).k;
            BoolVar[] bs = new BoolVar[vars.length];
            for (int i = 0; i < vars.length; i++) {
                switch (((Condition.ConditionVal) condition).operator) {
                    case LT:
                        bs[i] = model.intLeView(vars[i], k - 1);
                        break;
                    case LE:
                        bs[i] = model.intLeView(vars[i], k);
                        break;
                    case GE:
                        bs[i] = model.intGeView(vars[i], k);
                        break;
                    case GT:
                        bs[i] = model.intGeView(vars[i], k + 1);
                        break;
                    case NE:
                        bs[i] = model.intNeView(vars[i], k);
                        break;
                    case EQ:
                        bs[i] = model.intEqView(vars[i], k);
                        break;
                    default:
                        throw new ParserException("Unknown operator: " + condition);
                }
            }
            model.sum(bs, ">=", 1).post();
            return;
        }
        // other conditions (variable, interval, set): same decomposition, still without any index variable
        BoolVar[] bs = new BoolVar[vars.length];
        for (int i = 0; i < vars.length; i++) {
            bs[i] = satisfies(vars[i], condition).boolVar();
        }
        model.sum(bs, ">=", 1).post();
    }

    @Override
    public void buildCtrElement(String id, XVariables.XVarInteger[] list,
                                int startIndex, XVariables.XVarInteger index,
                                Types.TypeRank rank, Condition condition) {
        if (rank == Types.TypeRank.ANY) {
            IntVar[] vars = vars(list);
            int min = Arrays.stream(vars).min(Comparator.comparingInt(IntVar::getLB)).get().getLB();
            int max = Arrays.stream(vars).max(Comparator.comparingInt(IntVar::getUB)).get().getUB();
            IntVar x = condToVar(condition, min, max);
            model.element(x, vars(list), var(index), startIndex).post();
        } else XCallbacks2.super.buildCtrElement(id, list, startIndex, index, rank, condition);
    }

    @Override
    public void buildCtrElement(String id, int[] list, int startIndex, XVariables.XVarInteger index,
                                Types.TypeRank rank, Condition condition) {
        if (rank == Types.TypeRank.ANY) {
            int min = Arrays.stream(list).min().getAsInt();
            int max = Arrays.stream(list).max().getAsInt();
            IntVar x = condToVar(condition, min, max);
            model.element(x, list, var(index), startIndex).post();
        } else XCallbacks2.super.buildCtrElement(id, list, startIndex, index, rank, condition);
    }

    @Override
    public void buildCtrElement(String id, int[][] matrix, int startRowIndex, XVariables.XVarInteger rowIndex,
                                int startColIndex, XVariables.XVarInteger colIndex, Condition condition) {
        int min = Arrays.stream(matrix).mapToInt(r -> Arrays.stream(r).min().getAsInt()).min().getAsInt();
        int max = Arrays.stream(matrix).mapToInt(r -> Arrays.stream(r).max().getAsInt()).max().getAsInt();
        IntVar x = condToVar(condition, min, max);
        model.element(x, matrix, var(rowIndex), startColIndex, var(colIndex), startColIndex);
    }

    @Override
    public void buildCtrElement(String id, XVariables.XVarInteger[][] matrix, int startRowIndex,
                                XVariables.XVarInteger rowIndex, int startColIndex, XVariables.XVarInteger colIndex,
                                Condition condition) {
        IntVar[][] vars = vars(matrix);
        int min = Arrays.stream(vars).mapToInt(r -> Arrays.stream(r).mapToInt(IntVar::getLB)
                .min().getAsInt()).min().getAsInt();
        int max = Arrays.stream(vars).mapToInt(r -> Arrays.stream(r).mapToInt(IntVar::getUB)
                .max().getAsInt()).max().getAsInt();
        IntVar x = condToVar(condition, min, max);
        model.element(x, vars(matrix), var(rowIndex), startColIndex, var(colIndex), startColIndex);
    }

    @Override
    public void buildCtrMaximum(String id, XVariables.XVarInteger[] list, Condition condition) {
        buildMax(vars(list), condition);
    }

    @Override
    public void buildCtrMaximum(String id, XNode<XVariables.XVarInteger>[] trees, Condition condition) {
        buildMax(vars(trees), condition);
    }

    private void buildMax(IntVar[] vars, Condition condition) {
        int min = Arrays.stream(vars).min(Comparator.comparingInt(IntVar::getLB)).get().getLB();
        int max = Arrays.stream(vars).max(Comparator.comparingInt(IntVar::getUB)).get().getUB();
        IntVar x = resultVar(condition, min, max);
        model.max(x, vars).post();
    }

    @Override
    public void buildCtrMaximumArg(String id, XVariables.XVarInteger[] list, Types.TypeRank rank, Condition condition) {
        buildArgmax(vars(list), rank, condition);
    }

    @Override
    public void buildCtrMaximumArg(String id, XNode<XVariables.XVarInteger>[] trees, Types.TypeRank rank, Condition condition) {
        buildArgmax(vars(trees), rank, condition);
    }

    private void buildArgmax(IntVar[] vars, Types.TypeRank rank, Condition condition) {
        if (isAnyRankNotFixingIndex(rank, condition)) {
            buildArgAny(vars, condition, true);
            return;
        }
        IntVar idx = condToVar(condition, 0, vars.length);
        if (rank.equals(Types.TypeRank.LAST)) {
            // first index j in the reversed list is the index n - 1 - j in the original one
            ArrayUtils.reverse(vars);
            IntVar idx2 = model.intView(-1, idx, vars.length - 1);
            model.argmax(idx2, 0, vars).post();
        } else if (rank.equals(Types.TypeRank.FIRST)) {
            model.argmax(idx, 0, vars).post();
        } else {
            // any, with an index fixed by the condition (idx = y)
            buildArgAnyIndexed(vars, idx, true);
        }
    }

    @Override
    public void buildCtrLexMatrix(String id, XVariables.XVarInteger[][] matrix, Types.TypeOperatorRel operator) {
        switch (operator) {
            case LT: {
                model.lexChainLess(vars(matrix)).post();
                XVariables.XVarInteger[][] tmatrix = ArrayUtils.transpose(matrix);
                model.lexChainLess(vars(tmatrix)).post();
            }
            break;
            case LE: {
                model.lexChainLessEq(vars(matrix)).post();
                XVariables.XVarInteger[][] tmatrix = ArrayUtils.transpose(matrix);
                model.lexChainLessEq(vars(tmatrix)).post();
            }
            break;
            case GT: {
                XVariables.XVarInteger[][] rmatrix = matrix.clone();
                ArrayUtils.reverse(rmatrix);
                model.lexChainLess(vars(rmatrix)).post();
                XVariables.XVarInteger[][] rtmatrix = ArrayUtils.transpose(matrix);
                ArrayUtils.reverse(rtmatrix);
                model.lexChainLess(vars(rtmatrix)).post();
            }
            break;
            case GE: {
                XVariables.XVarInteger[][] rmatrix = matrix.clone();
                ArrayUtils.reverse(rmatrix);
                model.lexChainLessEq(vars(rmatrix)).post();
                XVariables.XVarInteger[][] rtmatrix = ArrayUtils.transpose(matrix);
                ArrayUtils.reverse(rtmatrix);
                model.lexChainLessEq(vars(rtmatrix)).post();
            }
            break;
        }
    }

    @Override
    public void buildCtrPrecedence(String id, XVariables.XVarInteger[] list, int[] values, boolean covered) {
        model.intValuePrecedeChain(vars(list), values).post();
        if (covered) {
            buildCtrAtLeast(id, list, values[values.length - 1], 1);
        }
    }

    @Override
    public void buildCtrPrecedence(String id, XVariables.XVarInteger[] list) {
        IntVar[] vars = vars(list);
        model.intValuePrecedeChain(vars,
                        Arrays.stream(vars)
                                .flatMapToInt(IntVar::stream)
                                .boxed()
                                .collect(Collectors.toSet())
                                .stream().mapToInt(i -> i)
                                .sorted().toArray())
                .post();
    }

    @Override
    public void buildCtrOrdered(String id, XVariables.XVarInteger[] list, Types.TypeOperatorRel operator) {
        IntVar[] vars = vars(list);
        IntVar[][] vectors = new IntVar[vars.length][1];
        for (int i = 0; i < vars.length; i++) {
            vectors[i] = new IntVar[]{vars[i]};
        }
        lexCtr(vectors, operator);
    }

    @Override
    public void buildCtrOrdered(String id, XVariables.XVarInteger[] list, int[] lengths, Types.TypeOperatorRel operator) {
        // Decomposed on purpose: a global constraint (lexChain over views shifted by the prefix sums
        // of the lengths) explores the same search tree but is up to 2 times slower as soon as there are failures.
        IntVar[] vars = vars(list);
        for (int i = 0; i < vars.length - 1; i++) {
            ordered(vars[i].add(lengths[i]), operator, vars[i + 1]);
        }
    }

    @Override
    public void buildCtrOrdered(String id, XVariables.XVarInteger[] list, XVariables.XVarInteger[] lengths, Types.TypeOperatorRel operator) {
        // Decomposed on purpose: a global constraint over prefix sums of the lengths
        // requires auxiliary variables, filters less and is much slower.
        IntVar[] vars = vars(list);
        for (int i = 0; i < vars.length - 1; i++) {
            ordered(vars[i].add(var(lengths[i])), operator, vars[i + 1]);
        }
    }

    private static void ordered(ArExpression a, Types.TypeOperatorRel operator, IntVar b) {
        switch (operator) {
            case LT:
                a.lt(b).post();
                break;
            case LE:
                a.le(b).post();
                break;
            case GE:
                a.ge(b).post();
                break;
            case GT:
                a.gt(b).post();
                break;
        }
    }

    @Override
    public void buildCtrLex(String id, XVariables.XVarInteger[] list, int[] limit, Types.TypeOperatorRel operator) {
        IntVar[][] scopes = new IntVar[2][];
        scopes[0] = vars(list);
        scopes[1] = Arrays.stream(limit).mapToObj(l -> model.intVar(l)).toArray(IntVar[]::new);
        lexCtr(scopes, operator);
    }

    @Override
    public void buildCtrLex(String id, XVariables.XVarInteger[][] lists, Types.TypeOperatorRel operator) {
        lexCtr(vars(lists), operator);
    }

    private void lexCtr(IntVar[][] vectors, Types.TypeOperatorRel operator) {
        switch (operator) {
            case LT:
                model.lexChainLess(vectors).post();
                break;
            case LE:
                model.lexChainLessEq(vectors).post();
                break;
            case GE: {
                ArrayUtils.reverse(vectors);
                model.lexChainLessEq(vectors).post();
            }
            break;
            case GT: {
                ArrayUtils.reverse(vectors);
                model.lexChainLess(vectors).post();
            }
            break;
        }
    }

    @Override
    public void buildCtrChannel(String id, XVariables.XVarInteger[] list, int startIndex) {
        model.inverseChanneling(vars(list), vars(list), startIndex, startIndex).post();
    }

    @Override
    public void buildCtrChannel(String id, XVariables.XVarInteger[] list1, int startIndex1, XVariables.XVarInteger[] list2, int startIndex2) {
        if (list1.length == list2.length) {
            model.inverseChanneling(vars(list1), vars(list2), startIndex1, startIndex2).post();
        } else if (list1.length < list2.length) {
            IntVar[] x = vars(list1);
            IntVar[] y = vars(list2);
            for (int xi = 0; xi < x.length; xi++) {
                model.element(model.intVar(xi + startIndex1), y, x[xi], startIndex2).post();
            }
        } else {
            XCallbacks2.super.buildCtrChannel(id, list1, startIndex1, list2, startIndex2);
        }
    }

    @Override
    public void buildCtrChannel(String id, XVariables.XVarInteger[] list, int startIndex, XVariables.XVarInteger value) {
        model.boolsIntChanneling(bools(list), var(value), startIndex).post();
    }


    @Override
    public void buildCtrNoOverlap(String id, XVariables.XVarInteger[] origins, int[] lengths, boolean zeroIgnored) {
        // disjunctive
        model.cumulative(
                IntStream.range(0, origins.length)
                        .mapToObj(i -> model.taskVar(var(origins[i]), lengths[i]))
                        .toArray(Task[]::new),
                model.intVarArray(origins.length, 1, 1),
                model.intVar(1)
        ).post();
        if (!zeroIgnored && IntStream.of(lengths).anyMatch(l -> l == 0)) {
            noOverlapOfZeroLengthTasks(vars(origins), IntStream.of(lengths).mapToObj(model::intVar).toArray(IntVar[]::new));
        }
    }

    @Override
    public void buildCtrNoOverlap(String id, XVariables.XVarInteger[] origins, XVariables.XVarInteger[] lengths, boolean zeroIgnored) {
        // disjunctive
        model.cumulative(
                IntStream.range(0, origins.length)
                        .mapToObj(i -> model.taskVar(var(origins[i]), var(lengths[i])))
                        .toArray(Task[]::new),
                model.intVarArray(origins.length, 1, 1),
                model.intVar(1)
        ).post();
        IntVar[] ls = vars(lengths);
        if (!zeroIgnored && Arrays.stream(ls).anyMatch(l -> l.getLB() <= 0)) {
            noOverlapOfZeroLengthTasks(vars(origins), ls);
        }
    }

    /**
     * The cumulative constraint posted for a noOverlap in one dimension ignores the tasks of length 0.
     * With zeroIgnored="false", such a task must not start strictly inside another task:
     * a diffN on a single row, which does not ignore the boxes of width 0, ensures it.
     *
     * @param origins the origins of the tasks
     * @param lengths the lengths of the tasks
     */
    private void noOverlapOfZeroLengthTasks(IntVar[] origins, IntVar[] lengths) {
        IntVar[] zeros = new IntVar[origins.length];
        IntVar[] ones = new IntVar[origins.length];
        Arrays.fill(zeros, model.intVar(0));
        Arrays.fill(ones, model.intVar(1));
        model.diffN(origins, zeros, lengths, ones, false).post();
    }

    @Override
    public void buildCtrNoOverlap(String id, XVariables.XVarInteger[][] origins, int[][] lengths, boolean zeroIgnored) {
        if (origins[0].length == 2) {
            IntVar[] X = Arrays.stream(origins).map(o -> var(o[0])).toArray(IntVar[]::new);
            IntVar[] Y = Arrays.stream(origins).map(o -> var(o[1])).toArray(IntVar[]::new);
            IntVar[] W = Arrays.stream(lengths).map(l -> model.intVar(l[0])).toArray(IntVar[]::new);
            IntVar[] H = Arrays.stream(lengths).map(l -> model.intVar(l[1])).toArray(IntVar[]::new);
            model.diffN(X, Y, W, H, true).post();
        } else {
            XCallbacks2.super.buildCtrNoOverlap(id, origins, lengths, zeroIgnored);
        }
    }

    @Override
    public void buildCtrNoOverlap(String id, XVariables.XVarInteger[][] origins, XVariables.XVarInteger[][] lengths, boolean zeroIgnored) {
        if (origins[0].length == 2) {
            IntVar[] X = Arrays.stream(origins).map(o -> var(o[0])).toArray(IntVar[]::new);
            IntVar[] Y = Arrays.stream(origins).map(o -> var(o[1])).toArray(IntVar[]::new);
            IntVar[] W = Arrays.stream(lengths).map(l -> var(l[0])).toArray(IntVar[]::new);
            IntVar[] H = Arrays.stream(lengths).map(l -> var(l[1])).toArray(IntVar[]::new);
            model.diffN(X, Y, W, H, true).post();
        } else {
            XCallbacks2.super.buildCtrNoOverlap(id, origins, lengths, zeroIgnored);
        }
    }

    @Override
    public void buildCtrNoOverlap(String id, XVariables.XVarInteger[] xs, XVariables.XVarInteger[] ys, XVariables.XVarInteger[] lx, int[] ly, boolean zeroIgnored) {
        model.diffN(
                vars(xs),
                vars(ys),
                vars(lx),
                IntStream.of(ly).mapToObj(l -> model.intVar(l)).toArray(IntVar[]::new),
                true
        ).post();
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, int[] lengths, int[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(heights);
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), lengths[i]))
                            .toArray(Task[]::new),
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.intVar(heights[i]))
                            .toArray(IntVar[]::new),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, int[] lengths, XVariables.XVarInteger[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(Arrays.stream(heights).mapToLong(XVariables.XVarInteger::lastValue));
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), lengths[i]))
                            .toArray(Task[]::new),
                    vars(heights),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, XVariables.XVarInteger[] lengths, int[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(heights);
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), var(lengths[i])))
                            .toArray(Task[]::new),
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.intVar(heights[i]))
                            .toArray(IntVar[]::new),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, XVariables.XVarInteger[] lengths, XVariables.XVarInteger[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(Arrays.stream(heights).mapToLong(XVariables.XVarInteger::lastValue));
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), var(lengths[i])))
                            .toArray(Task[]::new),
                    vars(heights),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, int[] lengths, XVariables.XVarInteger[] ends, int[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(heights);
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), lengths[i]))
                            .toArray(Task[]::new),
                    IntStream.of(heights).mapToObj(i -> model.intVar(i)).toArray(IntVar[]::new),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, int[] lengths, XVariables.XVarInteger[] ends, XVariables.XVarInteger[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(Arrays.stream(heights).mapToLong(XVariables.XVarInteger::lastValue));
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), lengths[i]))
                            .toArray(Task[]::new),
                    vars(heights),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, XVariables.XVarInteger[] lengths, XVariables.XVarInteger[] ends, int[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(heights);
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), var(lengths[i])))
                            .toArray(Task[]::new),
                    IntStream.of(heights).mapToObj(i -> model.intVar(i)).toArray(IntVar[]::new),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrCumulative(String id, XVariables.XVarInteger[] origins, XVariables.XVarInteger[] lengths, XVariables.XVarInteger[] ends, XVariables.XVarInteger[] heights, Condition condition) {
        if (condition instanceof Condition.ConditionRel) {
            int sumLe = MathUtils.safeSum(Arrays.stream(heights).mapToLong(XVariables.XVarInteger::lastValue));
            model.cumulative(
                    IntStream.range(0, origins.length)
                            .mapToObj(i -> model.taskVar(var(origins[i]), var(lengths[i])))
                            .toArray(Task[]::new),
                    vars(heights),
                    condToVar(condition, 0, sumLe)
            ).post();
            return;
        }
        XCallbacks2.super.buildCtrCumulative(id, origins, lengths, heights, condition);
    }

    @Override
    public void buildCtrBinPacking(String id, XVariables.XVarInteger[] list, int[] sizes, Condition condition) {
        int sumSiz = MathUtils.safeSum(sizes);
        IntVar[] cds = new IntVar[list.length];
        for (int i = 0; i < cds.length; i++) {
            cds[i] = condToVar(condition, 0, sumSiz);
        }
        model.binPacking(vars(list), sizes, cds, 0).post();
    }

    @Override
    public void buildCtrBinPacking(String id, XVariables.XVarInteger[] list, int[] sizes, int[] capacities, boolean loads) {
        model.binPacking(vars(list), sizes,
                IntStream.of(capacities).mapToObj(c -> model.intVar(loads ? c : 0, c)).toArray(IntVar[]::new), 0).post();
    }

    @Override
    public void buildCtrBinPacking(String id, XVariables.XVarInteger[] list, int[] sizes, XVariables.XVarInteger[] capacities, boolean loads) {
        IntVar[] binLoad;
        if (loads) {
            binLoad = vars(capacities);
        } else {
            binLoad = Arrays.stream(capacities).map(c -> model.intVar(0, (int) c.lastValue())).toArray(IntVar[]::new);
            for (int i = 0; i < binLoad.length; i++) {
                binLoad[i].le(var(capacities[i])).post();
            }
        }
        model.binPacking(vars(list), sizes, binLoad, 0).post();

    }

    @Override
    public void buildCtrBinPacking(String id, XVariables.XVarInteger[] list, int[] sizes, Condition[] conditions, int startIndex) {
        int sumSiz = MathUtils.safeSum(sizes);
        IntVar[] cds = new IntVar[conditions.length];
        for (int i = 0; i < cds.length; i++) {
            cds[i] = condToVar(conditions[i], 0, sumSiz);
        }
        model.binPacking(vars(list), sizes, cds, startIndex).post();
    }

    @Override
    public void buildCtrKnapsack(String id, XVariables.XVarInteger[] list, int[] weights, Condition wcondition, int[] profits, Condition pcondition) {
        assert IntStream.of(weights).min().orElse(0) > -1;
        assert IntStream.of(profits).min().orElse(0) > -1;
        model.knapsack(vars(list),
                condToVar(wcondition, 0, MathUtils.safeSum(weights)),
                condToVar(pcondition, 0, MathUtils.safeSum(profits)),
                weights, profits).post();

    }

    @Override
    public void buildCtrFlow(String id, XVariables.XVarInteger[] list, int[] balance, int[][] arcs) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, offset = Integer.MAX_VALUE;
        for (int i = 0; i < list.length; i++) {
            assert list[i].firstValue() >= 0;
            offset = Math.min(Math.min(arcs[i][0], arcs[i][1]), offset);
            min = Math.min(MathUtils.safeCast(list[i].firstValue()), min);
            max = Math.max(MathUtils.safeCast(list[i].lastValue()), max);
        }
        model.costFlow(
                ArrayUtils.getColumn(arcs, 0),
                ArrayUtils.getColumn(arcs, 1),
                balance,
                IntStream.range(0, list.length).map(i -> 1).toArray(),
                vars(list),
                model.intVar(MathUtils.safeMultiply(min, list.length), MathUtils.safeMultiply(max, list.length)),
                offset);
    }

    @Override
    public void buildCtrFlow(String id, XVariables.XVarInteger[] list, int[] balance, int[][] arcs, int[] weights, Condition condition) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, offset = Integer.MAX_VALUE;
        for (int i = 0; i < list.length; i++) {
            assert weights[i] >= 0;
            assert list[i].firstValue() >= 0;
            offset = Math.min(Math.min(arcs[i][0], arcs[i][1]), offset);
            min = Math.min(MathUtils.safeCast(list[i].firstValue() * weights[i]), min);
            max = Math.max(MathUtils.safeCast(list[i].lastValue() * weights[i]), max);
        }
        model.costFlow(
                ArrayUtils.getColumn(arcs, 0),
                ArrayUtils.getColumn(arcs, 1),
                balance,
                weights,
                vars(list),
                condToVar(condition, MathUtils.safeMultiply(min, list.length), MathUtils.safeMultiply(max, list.length)),
                offset);
    }

    @Override
    public void buildCtrInstantiation(String id, XVariables.XVarInteger[] list, int[] values) {
        Tuples mTuples = (Tuples) weakHashMap.get(values);
        if (mTuples == null) {
            mTuples = new Tuples(true);
            mTuples.add(values);
            weakHashMap.put(values, mTuples);
        }
        model.table(vars(list), mTuples).post();
    }

    /**
     * This method ignore the operator
     *
     * @param condition
     * @return
     */
    private IntVar condToVar(Condition condition, int min, int max) {
        if (condition instanceof Condition.ConditionVal) {
            return dealWithConditionVal((Condition.ConditionVal) condition, min, max);
        } else if (condition instanceof Condition.ConditionVar) {
            return dealWithConditionVar((Condition.ConditionVar) condition, min, max);
        } else if (condition instanceof Condition.ConditionIntvl) {
            return dealWithConditionIntvl((Condition.ConditionIntvl) condition, min, max);
        } else if (condition instanceof Condition.ConditionIntset) {
            return dealWithConditionIntset((Condition.ConditionIntset) condition, min, max);
        } else {
            throw new ParserException("unknow result for condV" + condition);
        }
    }

    private IntVar dealWithConditionVal(Condition.ConditionVal condition, int min, int max) {
        int k = (int) condition.k;
        switch (condition.operator) {
            case LT:
                return model.intVar(Math.min(min, k - 1), Math.min(max, k - 1));
            case LE:
                return model.intVar(Math.min(min, k), Math.min(max, k));
            case GT:
                return model.intVar(Math.max(min, k + 1), Math.max(max, k + 1));
            case GE:
                return model.intVar(Math.max(min, k), Math.max(max, k));
            case NE:
                IntVar r = model.intVar(min, max);
                r.ne(k).post();
                return r;
            case EQ:
                return model.intVar(k);
        }
        throw new ParserException("dealWithConditionVal " + condition);
    }

    private IntVar dealWithConditionVar(Condition.ConditionVar condition, int min, int max) {
        IntVar k = var((XVariables.XVarInteger) condition.x);
        IntVar res = model.intVar(min, max);
        switch (condition.operator) {
            case LT:
                res.lt(k).post();
                break;
            case LE:
                res.le(k).post();
                break;
            case GE:
                res.ge(k).post();
                break;
            case GT:
                res.gt(k).post();
                break;
            case NE:
                res.ne(k).post();
                break;
            case EQ:
                res.eq(k).post();
                break;
        }
        return res;
    }

    private IntVar dealWithConditionIntset(Condition.ConditionIntset condition, int min, int max) {
        int[] values = condition.t;
        switch (condition.operator) {
            case IN:
                return model.intVar(values);
            case NOTIN:
                IntVar r = model.intVar(min, max);
                model.notMember(r, values).post();
                return r;
        }
        throw new ParserException("dealWithConditionVal " + condition);
    }

    private IntVar dealWithConditionIntvl(Condition.ConditionIntvl condition, int min, int max) {
        int mi = (int) condition.min;
        int ma = (int) condition.max;
        switch (condition.operator) {
            case IN:
                return model.intVar(mi, ma);
            case NOTIN:
                IntVar r = model.intVar(min, max);
                model.notMember(r, mi, ma).post();
                return r;
        }
        throw new ParserException("dealWithConditionVal " + condition);
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////// GROUP ///////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////


    @Override
    public Implem implem() {
        return implem;
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////// ANNOTATIONS /////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    @Override
    public void buildAnnotationDecision(XVariables.XVarInteger[] list) {
        model.addHook("decisions", vars(list));
    }


    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////// OBJECTIVE ///////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private IntVar optSum(IntVar[] vars) {
        int[] bounds = VariableUtils.boundsForAddition(vars);
        IntVar res = model.intVar("SUM", bounds[0], bounds[1], true);
        model.sum(vars, "=", res).post();
        return res;
    }

    private IntVar optScalar(IntVar[] vars, int[] coeffs) {
        int[] bounds = VariableUtils.boundsForScalar(vars, coeffs);
        //bounds[0] = 184396;
        IntVar res = model.intVar("SCALAR", bounds[0], bounds[1], true);
        model.scalar(vars, coeffs, "=", res).post();
        return res;
    }

    private IntVar optMin(IntVar[] vars) {
        int[] bounds = VariableUtils.boundsForMinimum(vars);
        IntVar res = model.intVar("MIN", bounds[0], bounds[1]);
        model.min(res, vars).post();
        return res;
    }

    private IntVar optMax(IntVar[] vars) {
        int[] bounds = VariableUtils.boundsForMaximum(vars);
        IntVar res = model.intVar("MAX", bounds[0], bounds[1]);
        model.max(res, vars).post();
        return res;
    }

    private IntVar optNValues(IntVar[] vars) {
        IntVar res = model.intVar("NVALUES", 0, vars.length);
        model.nValues(vars, res).post();
        return res;
    }

    private void buildObjective(boolean maximize, Types.TypeObjective type, IntVar[] vars) {
        switch (type) {
            case SUM:
                model.setObjective(maximize, optSum(vars));
                break;
            case MINIMUM:
                model.setObjective(maximize, optMin(vars));
                break;
            case MAXIMUM:
                model.setObjective(maximize, optMax(vars));
                break;
            case NVALUES:
                model.setObjective(maximize, optNValues(vars));
                break;
            case EXPRESSION:
            case PRODUCT:
            case LEX:
                throw new UnsupportedOperationException("Unknown objective");
        }
    }

    private void buildObjective(boolean maximize, Types.TypeObjective type, IntVar[] vars, int[] coeffs) {
        // Only SUM supports coeffs
        switch (type) {
            case SUM:
                model.setObjective(maximize, optScalar(vars, coeffs));
                break;
            case MINIMUM:
            case MAXIMUM:
            case NVALUES:
            case EXPRESSION:
            case PRODUCT:
            case LEX:
                throw new UnsupportedOperationException("Unknown objective");
        }
    }

    @Override
    public void buildObjToMinimize(String id, XVariables.XVarInteger x) {
        model.setObjective(false, var(x));
    }

    @Override
    public void buildObjToMaximize(String id, XVariables.XVarInteger x) {
        model.setObjective(true, var(x));
    }

    @Override
    public void buildObjToMaximize(String id, XNodeParent<XVariables.XVarInteger> tree) {
        model.setObjective(true, buildAr(tree).intVar());
    }

    @Override
    public void buildObjToMinimize(String id, XNodeParent<XVariables.XVarInteger> tree) {
        model.setObjective(false, buildAr(tree).intVar());
    }

    @Override
    public void buildObjToMinimize(String id, Types.TypeObjective type, XVariables.XVarInteger[] list) {
        buildObjective(false, type, vars(list));
    }

    @Override
    public void buildObjToMaximize(String id, Types.TypeObjective type, XVariables.XVarInteger[] list) {
        buildObjective(true, type, vars(list));
    }

    @Override
    public void buildObjToMinimize(String id, Types.TypeObjective type, XNode<XVariables.XVarInteger>[] trees) {
        buildObjective(false, type, vars(trees));
    }

    @Override
    public void buildObjToMaximize(String id, Types.TypeObjective type, XNode<XVariables.XVarInteger>[] trees) {
        buildObjective(true, type, vars(trees));
    }

    @Override
    public void buildObjToMinimize(String id, Types.TypeObjective type, XVariables.XVarInteger[] list, int[] coeffs) {
        buildObjective(false, type, vars(list), coeffs);
    }


    @Override
    public void buildObjToMaximize(String id, Types.TypeObjective type, XVariables.XVarInteger[] list, int[] coeffs) {
        buildObjective(true, type, vars(list), coeffs);
    }

    @Override
    public void buildObjToMinimize(String id, Types.TypeObjective type, XNode<XVariables.XVarInteger>[] trees, int[] coeffs) {
        buildObjective(false, type, vars(trees), coeffs);
    }

    @Override
    public void buildObjToMaximize(String id, Types.TypeObjective type, XNode<XVariables.XVarInteger>[] trees, int[] coeffs) {
        buildObjective(true, type, vars(trees), coeffs);
    }

    @Override
    public void buildAnnotationValHeuristicStatic(XVariables.XVarInteger[] list, int[] order) {
        Solver solver = model.getSolver();
        IntValueSelector valueSelector = var -> {
            for (int j : order) {
                if (var.contains(j)) {
                    return j;
                }
            }
            return var.getLB();
        };
        solver.setSearch(
                solver.getSearch(),
                Search.intVarSearch(new InputOrder<>(model), valueSelector, vars(list)));
    }
}
