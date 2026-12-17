/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.presolve;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.ConstraintsName;
import org.chocosolver.solver.constraints.OnPostDecompositionConstraint;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.nary.min_max.PropMax;
import org.chocosolver.solver.constraints.nary.min_max.PropMin;
import org.chocosolver.solver.constraints.ternary.PropMaxBC;
import org.chocosolver.solver.constraints.ternary.PropMinBC;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;

import java.util.Arrays;

/**
 * Simplifications of min and max constraints, applied when they are created.
 * They rely on the current domains of the variables, which is valid for a constraint posted before the resolution
 * starts or posted temporarily, but not for a constraint permanently posted during the resolution.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public final class MinMaxPresolve {

    private MinMaxPresolve() {
    }

    /**
     * Removes the variables that cannot be the maximum (resp. minimum) of <i>vars</i>: for max, a variable
     * whose upper bound is at most the lower bound of another variable;
     * for min, a variable whose lower bound is at least the upper bound of another variable.
     * Among variables fixed to the same value, one is kept.
     * The maximum (resp. minimum) of the remaining variables is the one of <i>vars</i>.
     *
     * @param vars variables
     * @param max  <i>true</i> for max, <i>false</i> for min
     * @return the remaining variables (<i>vars</i> itself if none is removed), at least one if <i>vars</i> is not empty
     */
    public static IntVar[] undominated(IntVar[] vars, boolean max) {
        if (vars.length == 0) {
            return vars;
        }
        // best: index of the largest lower bound (max) or of the smallest upper bound (min);
        // ties are broken by the largest upper bound (max) or the smallest lower bound (min),
        // so that a variable dominated by another one is never the best (e.g., a constant 0 and a boolean for max)
        int best = 0;
        for (int i = 1; i < vars.length; i++) {
            if (better(vars[i], vars[best], max)) {
                best = i;
            }
        }
        int bound = max ? vars[best].getLB() : vars[best].getUB();
        IntVar[] kept = new IntVar[vars.length];
        int k = 0;
        for (int i = 0; i < vars.length; i++) {
            if (i == best || mayBeExtremum(vars[i], bound, max)) {
                kept[k++] = vars[i];
            }
        }
        return k == vars.length ? vars : Arrays.copyOf(kept, k);
    }

    /**
     * @return <i>true</i> if <i>x</i> is a better candidate than <i>y</i> to dominate the others:
     * for max, a larger lower bound, then a larger upper bound; for min, a smaller upper bound, then a smaller lower bound
     */
    private static boolean better(IntVar x, IntVar y, boolean max) {
        if (max) {
            return x.getLB() > y.getLB() || (x.getLB() == y.getLB() && x.getUB() > y.getUB());
        }
        return x.getUB() < y.getUB() || (x.getUB() == y.getUB() && x.getLB() < y.getLB());
    }

    /**
     * @return <i>true</i> if <i>x</i> may be strictly greater (max) or smaller (min) than <i>bound</i>
     */
    private static boolean mayBeExtremum(IntVar x, int bound, boolean max) {
        return max ? x.getUB() > bound : x.getLB() < bound;
    }

    /**
     * @param ivar an integer variable
     * @return <i>true</i> if the domain of <i>ivar</i> is included in {0, 1}
     */
    public static boolean isBinary(IntVar ivar) {
        return ivar.getLB() >= 0 && ivar.getUB() <= 1;
    }

    /**
     * With LCG, target = max(vars) (or(vars)) or target = min(vars) (and(vars)), when <i>target</i> and all
     * <i>vars</i> have a domain included in {0, 1}, as a constraint that is turned into clauses when it is posted.
     * Nothing is added when the constraint is created: it can be posted or reified as any other constraint.
     * <ul>
     *     <li>one variable: <i>target = vars[0]</i>;</li>
     *     <li>two variables: {@link PropMaxBC} (resp. {@link PropMinBC});</li>
     *     <li>more variables: {@link PropMax} (resp. {@link PropMin}).</li>
     * </ul>
     * With two variables or more, it is a {@link OnPostDecompositionConstraint}: when posted permanently before the
     * resolution starts, the relation is turned into clauses and the propagator becomes passive;
     * otherwise (reified, posted temporarily or during the resolution), the propagator filters, with explanations.
     *
     * @param model  the model, with LCG
     * @param target the maximum or minimum, of domain included in {0, 1}
     * @param vars   variables of domain included in {0, 1}, at least one
     * @param max    <i>true</i> for max, <i>false</i> for min
     * @return the constraint, neither posted nor reified
     */
    public static Constraint booleanConstraint(Model model, IntVar target, IntVar[] vars, boolean max) {
        // without SAT solver, addClauses* would post a min/max constraint again
        assert model.getSolver().isLCG() : "boolean min/max turned into clauses only with LCG";
        if (vars.length == 1) {
            return model.arithm(target, "=", vars[0]);
        }
        // boolean views are created now, not while the constraint is posted
        BoolVar[] bools = Arrays.stream(vars)
                .map(v -> v instanceof BoolVar b ? b : model.isEq(v, 1))
                .toArray(BoolVar[]::new);
        BoolVar t = target instanceof BoolVar b ? b : model.isEq(target, 1);
        OnPostDecompositionConstraint.Decomposition clauses = m -> {
            if (max) {
                m.addClausesBoolOrArrayEqVar(bools, t);
            } else {
                m.addClausesBoolAndArrayEqVar(bools, t);
            }
        };
        Propagator<IntVar> prop;
        if (vars.length == 2) {
            prop = max ? new PropMaxBC(target, vars[0], vars[1]) : new PropMinBC(target, vars[0], vars[1]);
        } else {
            prop = max ? new PropMax(vars, target) : new PropMin(vars, target);
        }
        return new OnPostDecompositionConstraint(max ? ConstraintsName.MAX : ConstraintsName.MIN, clauses, prop);
    }
}
