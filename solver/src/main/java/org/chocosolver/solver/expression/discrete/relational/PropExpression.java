/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete.relational;

import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.PropagatorPriority;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.expression.discrete.arithmetic.BiArExpression;
import org.chocosolver.solver.expression.discrete.arithmetic.IfArExpression;
import org.chocosolver.solver.expression.discrete.arithmetic.NaArExpression;
import org.chocosolver.solver.expression.discrete.arithmetic.UnArExpression;
import org.chocosolver.solver.expression.discrete.arithmetic.UnCArExpression;
import org.chocosolver.solver.expression.discrete.logical.BiLoExpression;
import org.chocosolver.solver.expression.discrete.logical.LoExpression;
import org.chocosolver.solver.expression.discrete.logical.NaLoExpression;
import org.chocosolver.solver.expression.discrete.logical.UnLoExpression;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.ESat;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * A propagator for a relational expression, without intermediary variable.
 * <p>
 * The expression is compiled into a directed acyclic graph whose nodes are the sub-expressions (a variable appearing
 * several times is a single node). Each node is given an interval: [0,1] for a relational or logical node.
 * The filtering is HC4-like:
 * <ul>
 *     <li>a forward pass evaluates the interval of each node from the intervals of its children;</li>
 *     <li>the root is restricted to the required truth value;</li>
 *     <li>a backward pass projects the interval of each node onto its children: interval arithmetic for the
 *     arithmetic nodes, the relation (or its negation) for a relational node whose truth value is known, and unit
 *     propagation for the logical nodes;</li>
 *     <li>the bounds of the variables are updated, and both passes are repeated until no variable changes.</li>
 * </ul>
 * The consistency is weaker than bound consistency in general: a variable appearing several times is handled as
 * independent occurrences, and the holes in the domains are only taken into account when a variable is compared
 * with a constant (equality or difference).
 * <p>
 * Semantics, as in the decomposition ({@link ReExpression#decompose()}): a division or a modulo by zero has no
 * value, so the expression is false and so is its negation; the value of every sub-expression must fit in an int.
 * Operators not supported ({@code POW}) are reported by {@link #supports(ArExpression)}.
 * <p>
 * This propagator does not explain its filtering: it must not be used with Lazy Clause Generation.
 *
 * @author Charles Prud'homme
 */
final class PropExpression extends Propagator<IntVar> {

    // node kinds
    static final int VAR = 0, CST = 1, NEG = 2, ABS = 3, SQR = 4, ADD = 5, SUB = 6, MUL = 7, DIV = 8, MOD = 9,
            MIN = 10, MAX = 11, IF = 12, LT = 13, LE = 14, EQ = 15, NE = 16, AND = 17, OR = 18, XOR = 19, IFF = 20,
            IMP = 21, NOT = 22;

    /**
     * The compiled expression, shared by a propagator and its negation.
     * Nodes are stored in topological order: the children of a node have smaller indices, the root is the last node.
     *
     * @param kind  the kind of each node
     * @param child the children of each node
     * @param value the value of a CST node, the index of the variable of a VAR node
     * @param vars  the variables of the expression
     */
    record Tree(int[] kind, int[][] child, long[] value, IntVar[] vars) {

        private static Tree of(List<Integer> kind, List<int[]> child, List<Long> value, List<IntVar> vars) {
            return new Tree(kind.stream().mapToInt(Integer::intValue).toArray(),
                    child.toArray(new int[0][]),
                    value.stream().mapToLong(Long::longValue).toArray(),
                    vars.toArray(new IntVar[0]));
        }

        int root() {
            return kind.length - 1;
        }
    }

    /**
     * Builds the tree of a relational expression.
     *
     * @param e a relational expression
     * @return the tree, or null if an operator is not supported
     */
    static Tree compile(ReExpression e) {
        Builder b = new Builder();
        if (b.node(e) < 0) {
            return null;
        }
        return Tree.of(b.kind, b.child, b.value, b.vars);
    }

    /**
     * @param e an expression
     * @return true if every operator of the expression is supported by this propagator
     */
    static boolean supports(ArExpression e) {
        return new Builder().node(e) >= 0;
    }

    private static final class Builder {
        final List<Integer> kind = new ArrayList<>();
        final List<int[]> child = new ArrayList<>();
        final List<Long> value = new ArrayList<>();
        final List<IntVar> vars = new ArrayList<>();
        final Map<IntVar, Integer> varNodes = new IdentityHashMap<>();

        int add(int k, long v, int... ch) {
            for (int c : ch) {
                if (c < 0) {
                    return -1;
                }
            }
            kind.add(k);
            child.add(ch);
            value.add(v);
            return kind.size() - 1;
        }

        int cst(long v) {
            return add(CST, v);
        }

        /** left fold of a n-ary operator into binary nodes */
        int fold(int k, ArExpression[] es) {
            int n = node(es[0]);
            for (int i = 1; i < es.length && n >= 0; i++) {
                n = add(k, 0, n, node(es[i]));
            }
            return n;
        }

        int[] nodes(ArExpression[] es) {
            int[] ns = new int[es.length];
            for (int i = 0; i < es.length; i++) {
                ns[i] = node(es[i]);
            }
            return ns;
        }

        int node(ArExpression e) {
            OptionalInt p = e.primitive();
            if (p.isPresent()) {
                return cst(p.getAsInt());
            }
            if (e.isExpressionLeaf()) {
                // an instantiated variable is not turned into a constant: the instantiation may be undone
                IntVar v = (IntVar) e;
                Integer n = varNodes.get(v);
                if (n == null) {
                    n = add(VAR, vars.size());
                    vars.add(v);
                    varNodes.put(v, n);
                }
                return n;
            }
            if (e instanceof UnCArExpression) {
                UnCArExpression u = (UnCArExpression) e;
                int k = arithmetic(u.getOp());
                return k < 0 ? -1 : add(k, 0, node(u.getExpressionChild()[0]), cst(u.getConstant()));
            }
            if (e instanceof UnArExpression) {
                ArExpression.Operator op = ((UnArExpression) e).getOp();
                int k = op == ArExpression.Operator.NEG ? NEG : op == ArExpression.Operator.ABS ? ABS
                        : op == ArExpression.Operator.SQR ? SQR : -1;
                return k < 0 ? -1 : add(k, 0, node(e.getExpressionChild()[0]));
            }
            if (e instanceof BiArExpression) {
                int k = arithmetic(((BiArExpression) e).getOp());
                ArExpression[] ch = e.getExpressionChild();
                return k < 0 ? -1 : add(k, 0, node(ch[0]), node(ch[1]));
            }
            if (e instanceof NaArExpression) {
                int k = arithmetic(((NaArExpression) e).getOp());
                ArExpression[] ch = e.getExpressionChild();
                if (k == ADD || k == MIN || k == MAX) {
                    return add(k, 0, nodes(ch));
                }
                // the decomposition bounds every partial product to an int
                return k < 0 ? -1 : fold(k, ch);
            }
            if (e instanceof IfArExpression) {
                ArExpression[] ch = e.getExpressionChild();
                return add(IF, 0, node(ch[0]), node(ch[1]), node(ch[2]));
            }
            if (e instanceof UnCReExpression) {
                UnCReExpression u = (UnCReExpression) e;
                return relation(u.op, node(u.getExpressionChild()[0]), cst(u.getConstant()));
            }
            if (e instanceof BiReExpression) {
                ArExpression[] ch = e.getExpressionChild();
                return relation(((BiReExpression) e).op, node(ch[0]), node(ch[1]));
            }
            if (e instanceof NaReExpression) {
                ReExpression.Operator op = ((NaReExpression) e).op;
                ArExpression[] ch = e.getExpressionChild();
                int x0 = node(ch[0]);
                int[] rs = new int[ch.length - 1];
                for (int i = 1; i < ch.length; i++) {
                    rs[i - 1] = relation(op == ReExpression.Operator.EQ || op == ReExpression.Operator.IN
                            ? ReExpression.Operator.EQ : ReExpression.Operator.NE, x0, node(ch[i]));
                }
                switch (op) {
                    case EQ: // all equal to the first one
                    case NIN: // all different from the first one
                        return add(AND, 0, rs);
                    case NE: // one different from the first one
                    case IN: // one equal to the first one
                        return add(OR, 0, rs);
                    default:
                        return -1;
                }
            }
            if (e instanceof LoExpression) {
                LoExpression.Operator op = ((LoExpression) e).getOperator();
                ArExpression[] ch = e.getExpressionChild();
                if (e instanceof UnLoExpression) {
                    return op == LoExpression.Operator.NOT ? add(NOT, 0, node(ch[0])) : -1;
                }
                if (!(e instanceof NaLoExpression) && !(e instanceof BiLoExpression)) {
                    return -1;
                }
                switch (op) {
                    case AND:
                        return add(AND, 0, nodes(ch));
                    case OR:
                        return add(OR, 0, nodes(ch));
                    case XOR: // b1 != b2 != ... : parity
                        return add(XOR, 0, nodes(ch));
                    case IFF: // all equal
                        return add(IFF, 0, nodes(ch));
                    case IMP: // ((b1 -> b2) -> b3) ...
                        return fold(IMP, ch);
                    default:
                        return -1;
                }
            }
            return -1;
        }

        int relation(ReExpression.Operator op, int x, int y) {
            if (x < 0 || y < 0) {
                return -1;
            }
            switch (op) {
                case LT:
                    return add(LT, 0, x, y);
                case LE:
                    return add(LE, 0, x, y);
                case GT:
                    return add(LT, 0, y, x);
                case GE:
                    return add(LE, 0, y, x);
                case EQ:
                case IN:
                    return add(EQ, 0, x, y);
                case NE:
                case NIN:
                    return add(NE, 0, x, y);
                default:
                    return -1;
            }
        }

        static int arithmetic(ArExpression.Operator op) {
            switch (op) {
                case ADD:
                    return ADD;
                case SUB:
                    return SUB;
                case MUL:
                    return MUL;
                case DIV:
                    return DIV;
                case MOD:
                    return MOD;
                case MIN:
                    return MIN;
                case MAX:
                    return MAX;
                default:
                    return -1;
            }
        }
    }

    private final Tree tree;
    /** the arrays of the tree, read at each propagation */
    private final int[] kind;
    private final int[][] child;
    private final long[] value;
    /** the DIV and MOD nodes: the expression has no value when one of their divisors is 0 */
    private final int[] partial;
    /** required truth value of the root: 1 for the expression, 0 for its negation */
    private final int required;
    private final long[] lo, hi;
    /** set when the domain of a variable has been modified during the current backward pass */
    private boolean changed;
    /** set by {@link #forward()} when an interval exceeds the int range: some assignments have no value */
    private boolean overflow;

    /**
     * @param tree     the compiled expression
     * @param required 1 to enforce the expression, 0 to enforce its negation
     */
    PropExpression(Tree tree, int required) {
        super(tree.vars(), PropagatorPriority.LINEAR, false);
        this.tree = tree;
        this.kind = tree.kind();
        this.child = tree.child();
        this.value = tree.value();
        this.partial = java.util.stream.IntStream.range(0, kind.length)
                .filter(i -> kind[i] == DIV || kind[i] == MOD).toArray();
        this.required = required;
        this.lo = new long[kind.length];
        this.hi = new long[kind.length];
    }

    @Override
    public void propagate(int evtmask) throws ContradictionException {
        int root = tree.root();
        do {
            changed = false;
            if (!forward()) {
                fails();
            }
            if (entailed(root)) {
                setPassive();
                return;
            }
            narrow(root, required, required);
            for (int i = root; i >= 0; i--) {
                backward(i);
            }
        } while (changed);
        if (isCompletelyInstantiated()) {
            setPassive();
        }
    }

    @Override
    public ESat isEntailed() {
        if (!forward()) {
            return ESat.FALSE;
        }
        int root = tree.root();
        if (entailed(root)) {
            return ESat.TRUE;
        }
        if (lo[root] == hi[root] && lo[root] != required) {
            // a false expression, or one with no value, satisfies neither itself nor its negation
            return ESat.FALSE;
        }
        return ESat.UNDEFINED;
    }

    /**
     * To be called after {@link #forward()}.
     *
     * @return true if the root has the required value for every assignment of the variables:
     * its interval is reduced to that value, no sub-expression may exceed the int range
     * and no divisor may be 0 (the expression always has a value)
     */
    private boolean entailed(int root) {
        if (overflow || lo[root] != required || hi[root] != required) {
            return false;
        }
        for (int i : partial) {
            int d = child[i][1];
            if (lo[d] <= 0 && hi[d] >= 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return "PropExpression(" + (required == 1 ? "" : "not ") + kind.length + " nodes)";
    }

    // ------------------------------------------------------------------------------------------------------------
    // forward pass
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Evaluates the interval of every node from its children.
     *
     * @return false if a node has no value
     */
    private boolean forward() {
        overflow = false;
        for (int i = 0; i < kind.length; i++) {
            if (!eval(i)) {
                return false;
            }
            // as in the decomposition, every sub-expression is an int
            if (lo[i] < Integer.MIN_VALUE) {
                lo[i] = Integer.MIN_VALUE;
                overflow = true;
            }
            if (hi[i] > Integer.MAX_VALUE) {
                hi[i] = Integer.MAX_VALUE;
                overflow = true;
            }
            if (lo[i] > hi[i]) {
                return false;
            }
        }
        return true;
    }

    private void set(int i, long l, long h) {
        lo[i] = l;
        hi[i] = h;
    }

    private void setBool(int i, boolean isTrue, boolean isFalse) {
        set(i, isTrue ? 1 : 0, isFalse ? 0 : 1);
    }

    private boolean eval(int i) {
        int[] c = child[i];
        switch (kind[i]) {
            case VAR: {
                IntVar v = vars[(int) value[i]];
                set(i, v.getLB(), v.getUB());
                return true;
            }
            case CST:
                set(i, value[i], value[i]);
                return true;
            case NEG:
                set(i, -hi[c[0]], -lo[c[0]]);
                return true;
            case ABS: {
                long l = lo[c[0]], h = hi[c[0]];
                if (l >= 0) {
                    set(i, l, h);
                } else if (h <= 0) {
                    set(i, -h, -l);
                } else {
                    set(i, 0, Math.max(-l, h));
                }
                return true;
            }
            case SQR: {
                long l = lo[c[0]], h = hi[c[0]];
                long m = Math.max(Math.abs(l), Math.abs(h));
                long n = l > 0 ? l : h < 0 ? -h : 0;
                set(i, n * n, m * m);
                return true;
            }
            case ADD: {
                long l = 0, h = 0;
                for (int k : c) {
                    l += lo[k];
                    h += hi[k];
                }
                set(i, l, h);
                return true;
            }
            case SUB:
                set(i, lo[c[0]] - hi[c[1]], hi[c[0]] - lo[c[1]]);
                return true;
            case MUL: {
                long a = lo[c[0]] * lo[c[1]], b = lo[c[0]] * hi[c[1]];
                long d = hi[c[0]] * lo[c[1]], e = hi[c[0]] * hi[c[1]];
                set(i, Math.min(Math.min(a, b), Math.min(d, e)), Math.max(Math.max(a, b), Math.max(d, e)));
                return true;
            }
            case DIV:
                return evalDiv(i, c[0], c[1]);
            case MOD:
                return evalMod(i, c[0], c[1]);
            case MIN: {
                long l = Long.MAX_VALUE, h = Long.MAX_VALUE;
                for (int k : c) {
                    l = Math.min(l, lo[k]);
                    h = Math.min(h, hi[k]);
                }
                set(i, l, h);
                return true;
            }
            case MAX: {
                long l = Long.MIN_VALUE, h = Long.MIN_VALUE;
                for (int k : c) {
                    l = Math.max(l, lo[k]);
                    h = Math.max(h, hi[k]);
                }
                set(i, l, h);
                return true;
            }
            case IF: {
                int b = c[0], t = c[1], f = c[2];
                if (lo[b] == 1) {
                    set(i, lo[t], hi[t]);
                } else if (hi[b] == 0) {
                    set(i, lo[f], hi[f]);
                } else {
                    set(i, Math.min(lo[t], lo[f]), Math.max(hi[t], hi[f]));
                }
                return true;
            }
            case LT:
                setBool(i, hi[c[0]] < lo[c[1]], lo[c[0]] >= hi[c[1]]);
                return true;
            case LE:
                setBool(i, hi[c[0]] <= lo[c[1]], lo[c[0]] > hi[c[1]]);
                return true;
            case EQ:
                setBool(i, isFixed(c[0]) && isFixed(c[1]) && lo[c[0]] == lo[c[1]], disjoint(c[0], c[1]));
                return true;
            case NE:
                setBool(i, disjoint(c[0], c[1]), isFixed(c[0]) && isFixed(c[1]) && lo[c[0]] == lo[c[1]]);
                return true;
            case AND: {
                boolean all = true, one = false;
                for (int k : c) {
                    all &= lo[k] == 1;
                    one |= hi[k] == 0;
                }
                setBool(i, all, one);
                return true;
            }
            case OR: {
                boolean one = false, none = true;
                for (int k : c) {
                    one |= lo[k] == 1;
                    none &= hi[k] == 0;
                }
                setBool(i, one, none);
                return true;
            }
            case XOR: {
                int parity = 0;
                boolean fixed = true;
                for (int k : c) {
                    fixed &= isFixed(k);
                    parity ^= (int) lo[k];
                }
                setBool(i, fixed && parity == 1, fixed && parity == 0);
                return true;
            }
            case IFF: {
                boolean has0 = false, has1 = false, fixed = true;
                for (int k : c) {
                    fixed &= isFixed(k);
                    has0 |= hi[k] == 0;
                    has1 |= lo[k] == 1;
                }
                setBool(i, fixed && !(has0 && has1), has0 && has1);
                return true;
            }
            case IMP:
                setBool(i, hi[c[0]] == 0 || lo[c[1]] == 1, lo[c[0]] == 1 && hi[c[1]] == 0);
                return true;
            case NOT:
                set(i, 1 - hi[c[0]], 1 - lo[c[0]]);
                return true;
            default:
                throw new UnsupportedOperationException();
        }
    }

    private boolean isFixed(int i) {
        return lo[i] == hi[i];
    }

    /**
     * @return true if the nodes cannot take the same value; uses the domain of a variable compared to a constant
     */
    private boolean disjoint(int x, int y) {
        if (hi[x] < lo[y] || hi[y] < lo[x]) {
            return true;
        }
        if (kind[x] == VAR && isFixed(y)) {
            return !vars[(int) value[x]].contains((int) lo[y]);
        }
        if (kind[y] == VAR && isFixed(x)) {
            return !vars[(int) value[y]].contains((int) lo[x]);
        }
        return false;
    }

    /** truncated division (as in Java), the divisor being different from 0 */
    private boolean evalDiv(int i, int a, int b) {
        long l = Long.MAX_VALUE, h = Long.MIN_VALUE;
        if (lo[b] <= -1) {
            long bl = lo[b], bh = Math.min(hi[b], -1);
            l = Math.min(l, min4(lo[a] / bl, lo[a] / bh, hi[a] / bl, hi[a] / bh));
            h = Math.max(h, max4(lo[a] / bl, lo[a] / bh, hi[a] / bl, hi[a] / bh));
        }
        if (hi[b] >= 1) {
            long bl = Math.max(lo[b], 1), bh = hi[b];
            l = Math.min(l, min4(lo[a] / bl, lo[a] / bh, hi[a] / bl, hi[a] / bh));
            h = Math.max(h, max4(lo[a] / bl, lo[a] / bh, hi[a] / bl, hi[a] / bh));
        }
        set(i, l, h);
        return l <= h;
    }

    /** remainder of the truncated division (as in Java), the divisor being different from 0 */
    private boolean evalMod(int i, int a, int b) {
        if (lo[b] == 0 && hi[b] == 0) {
            return false;
        }
        // largest absolute value of the remainder
        long m = Math.max(Math.abs(lo[b]), Math.abs(hi[b])) - 1;
        long al = lo[a], ah = hi[a];
        if (isFixed(b) && al / lo[b] == ah / lo[b] && (al >= 0 || ah <= 0)) {
            // a single quotient: the remainder is monotonic
            set(i, al % lo[b], ah % lo[b]);
        } else if (al >= 0) {
            set(i, 0, Math.min(ah, m));
        } else if (ah <= 0) {
            set(i, Math.max(al, -m), 0);
        } else {
            set(i, Math.max(al, -m), Math.min(ah, m));
        }
        return true;
    }

    private static long min4(long a, long b, long c, long d) {
        return Math.min(Math.min(a, b), Math.min(c, d));
    }

    private static long max4(long a, long b, long c, long d) {
        return Math.max(Math.max(a, b), Math.max(c, d));
    }

    // ------------------------------------------------------------------------------------------------------------
    // backward pass
    // ------------------------------------------------------------------------------------------------------------

    private void narrow(int i, long l, long h) throws ContradictionException {
        if (l > lo[i]) {
            lo[i] = l;
        }
        if (h < hi[i]) {
            hi[i] = h;
        }
        if (lo[i] > hi[i]) {
            fails();
        }
    }

    /** removes a value from a node: its bounds, and the domain of a variable */
    private void remove(int i, long v) throws ContradictionException {
        if (kind[i] == VAR) {
            if (v >= Integer.MIN_VALUE && v <= Integer.MAX_VALUE) {
                changed |= vars[(int) value[i]].removeValue((int) v, this);
            }
        }
        if (lo[i] == v) {
            narrow(i, v + 1, hi[i]);
        } else if (hi[i] == v) {
            narrow(i, lo[i], v - 1);
        }
    }

    /** restricts a node to values whose absolute value is at least m */
    private void atLeastInAbs(int i, long m) throws ContradictionException {
        if (m <= 0) {
            return;
        }
        if (lo[i] > -m) {
            narrow(i, m, hi[i]);
        } else if (hi[i] < m) {
            narrow(i, lo[i], -m);
        }
    }

    private void backward(int i) throws ContradictionException {
        int[] c = child[i];
        long l = lo[i], h = hi[i];
        switch (kind[i]) {
            case VAR: {
                IntVar v = vars[(int) value[i]];
                changed |= v.updateBounds((int) l, (int) h, this);
                break;
            }
            case CST:
                break;
            case NEG:
                narrow(c[0], -h, -l);
                break;
            case ABS:
                narrow(c[0], -h, h);
                atLeastInAbs(c[0], l);
                break;
            case SQR: {
                long s = sqrtFloor(h);
                narrow(c[0], -s, s);
                atLeastInAbs(c[0], sqrtCeil(l));
                break;
            }
            case ADD: {
                long sl = 0, sh = 0;
                for (int k : c) {
                    sl += lo[k];
                    sh += hi[k];
                }
                for (int k : c) {
                    long ol = sl - lo[k], oh = sh - hi[k];
                    narrow(k, l - oh, h - ol);
                    sl = ol + lo[k];
                    sh = oh + hi[k];
                }
                break;
            }
            case SUB:
                narrow(c[0], l + lo[c[1]], h + hi[c[1]]);
                narrow(c[1], lo[c[0]] - h, hi[c[0]] - l);
                break;
            case MUL:
                if (l > 0 || h < 0) {
                    // no factor is zero
                    remove(c[0], 0);
                    remove(c[1], 0);
                }
                divide(c[0], l, h, c[1]);
                divide(c[1], l, h, c[0]);
                break;
            case DIV: {
                remove(c[1], 0);
                // hull of the dividends a such that a / b is in [l, h], on each side of 0 for b
                long bl = lo[c[1]], bh = hi[c[1]];
                long al = Long.MAX_VALUE, ah = Long.MIN_VALUE;
                if (bh >= 1) {
                    long p = Math.max(bl, 1);
                    al = Math.min(al, dividendMin(l, p, bh));
                    ah = Math.max(ah, dividendMax(h, p, bh));
                }
                if (bl <= -1) {
                    // a / b = -(a / -b)
                    long p = Math.max(-bh, 1);
                    al = Math.min(al, dividendMin(-h, p, -bl));
                    ah = Math.max(ah, dividendMax(-l, p, -bl));
                }
                narrow(c[0], al, ah);
                break;
            }
            case MOD: {
                remove(c[1], 0);
                int a = c[0], b = c[1];
                if (l > 0) {
                    // a >= r > 0 and |b| > r
                    narrow(a, l, hi[a]);
                    atLeastInAbs(b, l + 1);
                } else if (h < 0) {
                    narrow(a, lo[a], h);
                    atLeastInAbs(b, -h + 1);
                }
                long minAbsB = lo[b] > 0 ? lo[b] : hi[b] < 0 ? -hi[b] : 1;
                if (Math.max(Math.abs(lo[a]), Math.abs(hi[a])) < minAbsB) {
                    // a % b = a
                    narrow(a, l, h);
                }
                break;
            }
            case MIN: {
                int candidate = -1, nb = 0;
                for (int k : c) {
                    narrow(k, l, hi[k]);
                    if (lo[k] <= h) {
                        candidate = k;
                        nb++;
                    }
                }
                if (nb == 1) {
                    narrow(candidate, lo[candidate], h);
                }
                break;
            }
            case MAX: {
                int candidate = -1, nb = 0;
                for (int k : c) {
                    narrow(k, lo[k], h);
                    if (hi[k] >= l) {
                        candidate = k;
                        nb++;
                    }
                }
                if (nb == 1) {
                    narrow(candidate, l, hi[candidate]);
                }
                break;
            }
            case IF: {
                int b = c[0], t = c[1], f = c[2];
                if (!isFixed(b)) {
                    if (hi[t] < l || lo[t] > h) {
                        narrow(b, 0, 0);
                    } else if (hi[f] < l || lo[f] > h) {
                        narrow(b, 1, 1);
                    }
                }
                if (lo[b] == 1) {
                    narrow(t, l, h);
                } else if (hi[b] == 0) {
                    narrow(f, l, h);
                }
                break;
            }
            case LT:
            case LE:
            case EQ:
            case NE:
                if (l == h) {
                    relation(kind[i], l == 1, c[0], c[1]);
                }
                break;
            case AND:
                if (l == 1) {
                    for (int k : c) {
                        narrow(k, 1, 1);
                    }
                } else if (h == 0) {
                    lastOne(c, 1, 0);
                }
                break;
            case OR:
                if (h == 0) {
                    for (int k : c) {
                        narrow(k, 0, 0);
                    }
                } else if (l == 1) {
                    lastOne(c, 0, 1);
                }
                break;
            case XOR:
                if (l == h) {
                    int free = -1, parity = (int) l;
                    for (int k : c) {
                        if (!isFixed(k)) {
                            if (free >= 0) {
                                return;
                            }
                            free = k;
                        } else {
                            parity ^= (int) lo[k];
                        }
                    }
                    if (free >= 0) {
                        narrow(free, parity, parity);
                    }
                }
                break;
            case IFF:
                if (l == 1) {
                    for (int k : c) {
                        if (isFixed(k)) {
                            for (int j : c) {
                                narrow(j, lo[k], lo[k]);
                            }
                            break;
                        }
                    }
                } else if (h == 0) {
                    // not all equal: if all but one are equal to v, the last one is not v
                    int free = -1;
                    long v = -1;
                    for (int k : c) {
                        if (!isFixed(k)) {
                            if (free >= 0) {
                                return;
                            }
                            free = k;
                        } else if (v < 0) {
                            v = lo[k];
                        } else if (v != lo[k]) {
                            return;
                        }
                    }
                    if (free >= 0) {
                        narrow(free, 1 - v, 1 - v);
                    }
                }
                break;
            case IMP:
                if (l == 1) {
                    if (lo[c[0]] == 1) {
                        narrow(c[1], 1, 1);
                    } else if (hi[c[1]] == 0) {
                        narrow(c[0], 0, 0);
                    }
                } else if (h == 0) {
                    narrow(c[0], 1, 1);
                    narrow(c[1], 0, 0);
                }
                break;
            case NOT:
                narrow(c[0], 1 - h, 1 - l);
                break;
            default:
                throw new UnsupportedOperationException();
        }
    }

    /**
     * If all the children but one are equal to {@code others}, sets the last one to {@code last}.
     */
    private void lastOne(int[] c, int others, int last) throws ContradictionException {
        int free = -1;
        for (int k : c) {
            if (!(isFixed(k) && lo[k] == others)) {
                if (free >= 0) {
                    return;
                }
                free = k;
            }
        }
        if (free >= 0) {
            narrow(free, last, last);
        }
    }

    /** enforces x op y, or its negation */
    private void relation(int op, boolean holds, int x, int y) throws ContradictionException {
        switch (op) {
            case LT:
                if (holds) {
                    lessOrEqual(x, y, 1);
                } else {
                    lessOrEqual(y, x, 0);
                }
                break;
            case LE:
                if (holds) {
                    lessOrEqual(x, y, 0);
                } else {
                    lessOrEqual(y, x, 1);
                }
                break;
            case EQ:
                if (holds) {
                    equal(x, y);
                } else {
                    different(x, y);
                }
                break;
            case NE:
                if (holds) {
                    different(x, y);
                } else {
                    equal(x, y);
                }
                break;
            default:
                throw new UnsupportedOperationException();
        }
    }

    /** x + gap <= y */
    private void lessOrEqual(int x, int y, long gap) throws ContradictionException {
        narrow(x, lo[x], hi[y] - gap);
        narrow(y, lo[x] + gap, hi[y]);
    }

    private void equal(int x, int y) throws ContradictionException {
        narrow(x, lo[y], hi[y]);
        narrow(y, lo[x], hi[x]);
        if (isFixed(x) && kind[y] == VAR) {
            changed |= vars[(int) value[y]].instantiateTo((int) lo[x], this);
        } else if (isFixed(y) && kind[x] == VAR) {
            changed |= vars[(int) value[x]].instantiateTo((int) lo[y], this);
        }
    }

    private void different(int x, int y) throws ContradictionException {
        if (isFixed(y)) {
            remove(x, lo[y]);
        }
        if (isFixed(x)) {
            remove(y, lo[x]);
        }
    }

    /**
     * Restricts {@code x} with {@code x * y = n}, n in [l, h].
     */
    private void divide(int x, long l, long h, int y) throws ContradictionException {
        long yl = lo[y], yh = hi[y];
        if (yl > 0 || yh < 0) {
            narrow(x, Math.min(Math.min(ceilDiv(l, yl), ceilDiv(l, yh)), Math.min(ceilDiv(h, yl), ceilDiv(h, yh))),
                    Math.max(Math.max(floorDiv(l, yl), floorDiv(l, yh)), Math.max(floorDiv(h, yl), floorDiv(h, yh))));
        } else if (l > 0 || h < 0) {
            // y is not 0: split its domain into its negative and its positive parts
            long nl = Long.MAX_VALUE, nh = Long.MIN_VALUE;
            if (yl <= -1) {
                long a = yl, b = -1;
                nl = Math.min(nl, Math.min(Math.min(ceilDiv(l, a), ceilDiv(l, b)), Math.min(ceilDiv(h, a), ceilDiv(h, b))));
                nh = Math.max(nh, Math.max(Math.max(floorDiv(l, a), floorDiv(l, b)), Math.max(floorDiv(h, a), floorDiv(h, b))));
            }
            if (yh >= 1) {
                long a = 1, b = yh;
                nl = Math.min(nl, Math.min(Math.min(ceilDiv(l, a), ceilDiv(l, b)), Math.min(ceilDiv(h, a), ceilDiv(h, b))));
                nh = Math.max(nh, Math.max(Math.max(floorDiv(l, a), floorDiv(l, b)), Math.max(floorDiv(h, a), floorDiv(h, b))));
            }
            narrow(x, nl, nh);
        }
    }

    /**
     * @return the smallest a such that a / b (truncated) is at least l, for some b in [p, pp], 1 &le; p &le; pp
     */
    private static long dividendMin(long l, long p, long pp) {
        // q >= 1: a >= q.b ; q <= 0: a >= (q - 1).b + 1
        return l >= 1 ? l * p : (l - 1) * pp + 1;
    }

    /**
     * @return the largest a such that a / b (truncated) is at most h, for some b in [p, pp], 1 &le; p &le; pp
     */
    private static long dividendMax(long h, long p, long pp) {
        // q <= -1: a <= q.b ; q >= 0: a <= (q + 1).b - 1
        return h <= -1 ? h * p : (h + 1) * pp - 1;
    }

    private static long floorDiv(long a, long b) {
        return Math.floorDiv(a, b);
    }

    private static long ceilDiv(long a, long b) {
        return -Math.floorDiv(-a, b);
    }

    private static long sqrtFloor(long v) {
        if (v < 0) {
            return -1;
        }
        long s = (long) Math.sqrt((double) v);
        while (s * s > v) {
            s--;
        }
        while ((s + 1) * (s + 1) <= v) {
            s++;
        }
        return s;
    }

    private static long sqrtCeil(long v) {
        if (v <= 0) {
            return 0;
        }
        long s = sqrtFloor(v);
        return s * s == v ? s : s + 1;
    }
}
