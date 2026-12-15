/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete.logical;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.ConstraintsName;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.expression.discrete.relational.ReExpression;
import org.chocosolver.solver.expression.discrete.relational.UnCReExpression;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Turns a logical expression over literals into a conjunction of clauses (conjunctive normal form),
 * so that it can be posted without any intermediary variable.
 * <p>
 * A literal is a relational expression that can be represented by a BoolVar without intermediary
 * variable: a BoolVar, the comparison of a variable to a constant or an expression that depends on a
 * single variable (see {@link ReExpression#unaryBoolVar()}).
 * The logical operators are AND, OR, NOT, IMP, and the binary forms of IFF and XOR.
 * The transformation distributes OR over AND, which may produce many clauses:
 * it gives up as soon as the number of clauses exceeds a given bound.
 *
 * @author Charles Prud'homme
 */
public final class CNF {

    /**
     * Maximum number of clauses of the conjunctive normal form of an expression
     */
    public static final int MAX_CLAUSES = 64;

    private final int maxClauses;
    private final Map<ReExpression, BoolVar> literals = new IdentityHashMap<>();

    private CNF(int maxClauses) {
        this.maxClauses = maxClauses;
    }

    /**
     * A literal of a clause: a relational expression (a leaf of the logical expression) and its sign.
     */
    private static final class Lit {
        final ReExpression e;
        final boolean positive;

        Lit(ReExpression e, boolean positive) {
            this.e = e;
            this.positive = positive;
        }
    }

    /**
     * @param e          a relational expression
     * @param maxClauses maximum number of clauses
     * @return a constraint equivalent to <i>e</i> made of clauses only,
     * or <i>null</i> if <i>e</i> is not a logical expression over literals or if it needs more than
     * <i>maxClauses</i> clauses
     */
    public static Constraint toConstraint(ReExpression e, int maxClauses) {
        return toConstraint(e, maxClauses, Integer.MAX_VALUE);
    }

    /**
     * @param e             a relational expression
     * @param maxClauses    maximum number of clauses
     * @param maxClauseSize maximum number of literals of a clause
     * @return a constraint equivalent to <i>e</i> made of clauses only,
     * or <i>null</i> if <i>e</i> is not a logical expression over literals, if it needs more than
     * <i>maxClauses</i> clauses or if one of them has more than <i>maxClauseSize</i> literals
     * (no variable is created in that case)
     */
    public static Constraint toConstraint(ReExpression e, int maxClauses, int maxClauseSize) {
        if (!(e instanceof LoExpression)) {
            return null;
        }
        CNF cnf = new CNF(maxClauses);
        List<List<Lit>> clauses = cnf.cnf(e, true);
        if (clauses == null || clauses.isEmpty() || clauses.stream().anyMatch(c -> c.size() > maxClauseSize)) {
            return null;
        }
        Model model = e.getModel();
        Constraint[] cs = new Constraint[clauses.size()];
        for (int i = 0; i < cs.length; i++) {
            List<Lit> clause = clauses.get(i);
            BoolVar[] lits = new BoolVar[clause.size()];
            for (int j = 0; j < lits.length; j++) {
                BoolVar b = cnf.literal(clause.get(j).e);
                lits[j] = clause.get(j).positive ? b : b.not();
            }
            if (lits.length == 1) {
                cs[i] = model.arithm(lits[0], "=", 1);
            } else if (lits.length == 2) {
                cs[i] = model.arithm(lits[0], "+", lits[1], ">", 0);
            } else {
                cs[i] = model.sum(lits, ">", 0);
            }
        }
        return cs.length == 1 ? cs[0] : Constraint.merge(ConstraintsName.CNF, cs);
    }

    /**
     * @param e a relational expression
     * @return <i>true</i> if <i>e</i> can be represented by a BoolVar without intermediary variable
     */
    private static boolean isLiteral(ReExpression e) {
        if (e instanceof BoolVar) {
            return true;
        }
        if (e instanceof LoExpression) {
            return false;
        }
        if (e instanceof UnCReExpression && e.getExpressionChild()[0].isExpressionLeaf()) {
            return true;
        }
        HashSet<IntVar> vars = new LinkedHashSet<>();
        e.extractVar(vars);
        return vars.size() == 1 && vars.iterator().next().getDomainSize() <= ReExpression.MAX_UNARY_DOMAIN_SIZE;
    }

    private BoolVar literal(ReExpression e) {
        return literals.computeIfAbsent(e, k -> {
            if (k instanceof BoolVar) {
                return (BoolVar) k;
            }
            if (k instanceof UnCReExpression && k.getExpressionChild()[0].isExpressionLeaf()) {
                return k.boolVar(); // a view
            }
            return k.unaryBoolVar();
        });
    }

    /**
     * @param e        a relational expression
     * @param positive the polarity of <i>e</i>
     * @return the clauses of <i>e</i> (or of its negation when <i>positive</i> is false),
     * or <i>null</i> if it cannot be turned into a small enough conjunction of clauses
     */
    private List<List<Lit>> cnf(ReExpression e, boolean positive) {
        if (!(e instanceof LoExpression)) {
            if (!isLiteral(e)) {
                return null;
            }
            List<List<Lit>> res = new ArrayList<>();
            List<Lit> clause = new ArrayList<>();
            clause.add(new Lit(e, positive));
            res.add(clause);
            return res;
        }
        LoExpression.Operator op = ((LoExpression) e).getOperator();
        ArExpression[] ch = e.getExpressionChild();
        ReExpression[] sons = new ReExpression[ch.length];
        for (int i = 0; i < ch.length; i++) {
            if (!(ch[i] instanceof ReExpression)) {
                return null;
            }
            sons[i] = (ReExpression) ch[i];
        }
        switch (op) {
            case NOT:
                return cnf(sons[0], !positive);
            case AND:
                return positive ? and(sons, true) : or(sons, false);
            case OR:
                return positive ? or(sons, true) : and(sons, false);
            case IMP:
                // a -> b == not(a) or b ; not(a -> b) == a and not(b)
                return positive ? or2(sons[0], false, sons[1], true) : and2(sons[0], true, sons[1], false);
            case IFF:
            case XOR:
                if (sons.length != 2) {
                    return null;
                }
                // a <-> b == (not(a) or b) and (a or not(b)) ; a xor b == not(a <-> b)
                boolean iff = (op == LoExpression.Operator.IFF) == positive;
                List<List<Lit>> c1 = or2(sons[0], false, sons[1], iff);
                List<List<Lit>> c2 = or2(sons[0], true, sons[1], !iff);
                return conj(c1, c2);
            default:
                return null;
        }
    }

    private List<List<Lit>> conj(List<List<Lit>> c1, List<List<Lit>> c2) {
        if (c1 == null || c2 == null || c1.size() + c2.size() > maxClauses) {
            return null;
        }
        List<List<Lit>> res = new ArrayList<>(c1);
        res.addAll(c2);
        return res;
    }

    private List<List<Lit>> and(ReExpression[] sons, boolean positive) {
        List<List<Lit>> res = new ArrayList<>();
        for (ReExpression s : sons) {
            res = conj(res, cnf(s, positive));
            if (res == null) {
                return null;
            }
        }
        return res;
    }

    private List<List<Lit>> and2(ReExpression a, boolean pa, ReExpression b, boolean pb) {
        return conj(cnf(a, pa), cnf(b, pb));
    }

    private List<List<Lit>> or(ReExpression[] sons, boolean positive) {
        List<List<Lit>> res = null;
        for (ReExpression s : sons) {
            List<List<Lit>> c = cnf(s, positive);
            res = res == null ? c : disj(res, c);
            if (res == null) {
                return null;
            }
        }
        return res;
    }

    private List<List<Lit>> or2(ReExpression a, boolean pa, ReExpression b, boolean pb) {
        List<List<Lit>> c = cnf(a, pa);
        return c == null ? null : disj(c, cnf(b, pb));
    }

    /**
     * Distributes the disjunction of two conjunctions of clauses.
     */
    private List<List<Lit>> disj(List<List<Lit>> c1, List<List<Lit>> c2) {
        if (c1 == null || c2 == null || (long) c1.size() * c2.size() > maxClauses) {
            return null;
        }
        List<List<Lit>> res = new ArrayList<>();
        for (List<Lit> a : c1) {
            for (List<Lit> b : c2) {
                List<Lit> c = new ArrayList<>(a);
                c.addAll(b);
                res.add(c);
            }
        }
        return res;
    }
}
