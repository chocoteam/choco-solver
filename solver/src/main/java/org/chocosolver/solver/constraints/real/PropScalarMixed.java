/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.real;

import org.chocosolver.solver.constraints.Operator;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.PropagatorPriority;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.RealVar;
import org.chocosolver.solver.variables.Variable;
import org.chocosolver.solver.variables.events.IntEventType;
import org.chocosolver.solver.variables.events.RealEventType;
import org.chocosolver.util.ESat;
import org.chocosolver.util.tools.VariableUtils;

import java.util.Arrays;

/**
 * A propagator for SUM(c_i * x_i) op b, where the coefficients c_i and the bound b are doubles,
 * the variables x_i are integer or real variables and op is one of =, &le;, &ge;.
 * <p>
 * Since the coefficients and the bound are rounded to doubles, the constraint is satisfied with
 * a tolerance epsilon:
 * <ul>
 *     <li>=: b - epsilon &le; SUM(c_i * x_i) &le; b + epsilon,</li>
 *     <li>&le;: SUM(c_i * x_i) &le; b + epsilon,</li>
 *     <li>&ge;: SUM(c_i * x_i) &ge; b - epsilon.</li>
 * </ul>
 * The filtering computes bounds with outward rounding: no assignment satisfying the constraint
 * (in exact arithmetic on the double values of the coefficients and of the bound) is removed.
 * Only inexact operations are rounded outward: computed on exact values (e.g., integer coefficients
 * and bounds), the bounds are exact.
 * </p>
 *
 * @author Charles Prud'homme
 * @since 18/03/11
 */
public class PropScalarMixed extends Propagator<Variable> {

    /**
     * Number of variables
     */
    private final int l;

    /**
     * The coefficients
     */
    private final double[] c;

    /**
     * Whether a variable is a real variable
     */
    private final boolean[] isReal;

    /**
     * The operator among EQ, LE and GE
     */
    private final Operator o;

    /**
     * The bound to respect
     */
    private final double b;

    /**
     * The tolerance
     */
    private final double epsilon;

    /**
     * Rounded down b - epsilon and rounded up b + epsilon
     */
    private final double bLo, bHi;

    /**
     * Lower bound (rounded down) of the smallest value of each term
     */
    private final double[] tLo;

    /**
     * Upper bound (rounded up) of the largest value of each term
     */
    private final double[] tHi;

    /**
     * Rounded sums of the finite values of tLo and tHi
     */
    private double sumLo, sumHi;

    /**
     * Number of infinite values in tLo and in tHi
     */
    private int nInfLo, nInfHi;

    /**
     * Create a scalar product: SUM(c_i * x_i) o b, with the default tolerance (see
     * {@link #defaultEpsilon(Variable[])}).
     *
     * @param variables list of variables (integer or real)
     * @param coeffs    list of coefficients
     * @param o         operator, one of EQ, LE and GE
     * @param b         bound to respect.
     */
    public PropScalarMixed(Variable[] variables, double[] coeffs, Operator o, double b) {
        this(variables, coeffs, o, b, defaultEpsilon(variables));
    }

    /**
     * Create a scalar product: SUM(c_i * x_i) o b, with a tolerance epsilon.
     *
     * @param variables list of variables (integer or real)
     * @param coeffs    list of coefficients
     * @param o         operator, one of EQ, LE and GE
     * @param b         bound to respect.
     * @param epsilon   tolerance, positive or null
     */
    public PropScalarMixed(Variable[] variables, double[] coeffs, Operator o, double b, double epsilon) {
        super(variables, PropagatorPriority.LINEAR, false);
        checkArguments(variables.length, coeffs, o, b, epsilon);
        this.l = vars.length;
        this.c = coeffs.clone();
        this.o = o;
        this.b = b;
        this.epsilon = epsilon;
        this.bLo = subDown(b, epsilon);
        this.bHi = addUp(b, epsilon);
        this.isReal = new boolean[l];
        for (int i = 0; i < l; i++) {
            isReal[i] = VariableUtils.isReal(vars[i]);
        }
        this.tLo = new double[l];
        this.tHi = new double[l];
    }

    /**
     * Checks the arguments of a scalar product SUM(c_i * x_i) o b with a tolerance epsilon.
     *
     * @param nbVars  number of variables
     * @param coeffs  list of coefficients
     * @param o       operator, one of EQ, LE and GE
     * @param b       bound to respect, not NaN
     * @param epsilon tolerance, finite and positive or null
     * @throws SolverException if an argument is not valid
     */
    public static void checkArguments(int nbVars, double[] coeffs, Operator o, double b, double epsilon) {
        if (nbVars != coeffs.length) {
            throw new SolverException("PropScalarMixed requires as many coefficients as variables");
        }
        if (o != Operator.EQ && o != Operator.LE && o != Operator.GE) {
            throw new SolverException("PropScalarMixed only accepts the operators =, <= and >=, not " + o);
        }
        if (Double.isNaN(b)) {
            throw new SolverException("PropScalarMixed requires a bound that is a number");
        }
        if (!(epsilon >= 0) || Double.isInfinite(epsilon)) {
            throw new SolverException("PropScalarMixed requires a finite tolerance, positive or null");
        }
        for (double coeff : coeffs) {
            if (!Double.isFinite(coeff)) {
                throw new SolverException("PropScalarMixed requires finite coefficients");
            }
        }
    }

    /**
     * Whether an empty sum, that is 0, satisfies 0 o b with a tolerance epsilon.
     *
     * @param o       operator, one of EQ, LE and GE
     * @param b       bound to respect
     * @param epsilon tolerance
     * @return true if 0 o b holds, up to epsilon
     */
    public static boolean isSatisfiedByEmptySum(Operator o, double b, double epsilon) {
        switch (o) {
            case LE:
                return 0 <= b + epsilon;
            case GE:
                return 0 >= b - epsilon;
            default:
                return b - epsilon <= 0 && 0 <= b + epsilon;
        }
    }

    /**
     * The default tolerance: 0 when a real variable is involved, since its domain absorbs
     * the rounding errors, the precision of the model otherwise.
     *
     * @param variables list of variables, not empty
     * @return the default tolerance
     * @throws SolverException if there is no variable
     */
    public static double defaultEpsilon(Variable[] variables) {
        if (variables.length == 0) {
            throw new SolverException("PropScalarMixed requires at least one variable");
        }
        if (Arrays.stream(variables).anyMatch(VariableUtils::isReal)) {
            return 0.;
        }
        return variables[0].getModel().getPrecision();
    }

    @Override
    public int getPropagationConditions(int vIdx) {
        boolean up = (o == Operator.LE) == (c[vIdx] > 0); // the lower bound matters
        switch (o) {
            case LE:
            case GE:
                if (isReal[vIdx]) {
                    return up ? RealEventType.INCLOW.getMask() : RealEventType.DECUPP.getMask();
                } else {
                    return up ? IntEventType.lowerBoundAndInst() : IntEventType.upperBoundAndInst();
                }
            default:
                if (isReal[vIdx]) {
                    return RealEventType.BOUND.getMask();
                } else {
                    return IntEventType.boundAndInst();
                }
        }
    }

    @Override
    public void propagate(int evtmask) throws ContradictionException {
        boolean anychange;
        do {
            prepare();
            if ((o != Operator.GE && minSum() > bHi) || (o != Operator.LE && maxSum() < bLo)) {
                fails();
            }
            anychange = false;
            for (int i = 0; i < l; i++) {
                if (c[i] != 0) {
                    anychange |= filter(i);
                }
            }
        } while (anychange);
    }

    /**
     * Computes, for each term, an enclosure of its smallest and largest values, and their sums.
     */
    private void prepare() {
        sumLo = sumHi = 0;
        nInfLo = nInfHi = 0;
        for (int i = 0; i < l; i++) {
            double lb, ub;
            if (isReal[i]) {
                lb = vars[i].asRealVar().getLB();
                ub = vars[i].asRealVar().getUB();
            } else {
                lb = vars[i].asIntVar().getLB();
                ub = vars[i].asIntVar().getUB();
            }
            if (c[i] == 0) {
                tLo[i] = tHi[i] = 0;
            } else if (c[i] > 0) {
                tLo[i] = mulDown(c[i], lb);
                tHi[i] = mulUp(c[i], ub);
            } else {
                tLo[i] = mulDown(c[i], ub);
                tHi[i] = mulUp(c[i], lb);
            }
            if (tLo[i] == Double.NEGATIVE_INFINITY) {
                nInfLo++;
            } else {
                sumLo = addDown(sumLo, tLo[i]);
            }
            if (tHi[i] == Double.POSITIVE_INFINITY) {
                nInfHi++;
            } else {
                sumHi = addUp(sumHi, tHi[i]);
            }
        }
    }

    private double minSum() {
        return nInfLo > 0 ? Double.NEGATIVE_INFINITY : sumLo;
    }

    private double maxSum() {
        return nInfHi > 0 ? Double.POSITIVE_INFINITY : sumHi;
    }

    /**
     * @return a lower bound of the smallest value of the terms but the i-th one
     */
    private double minRest(int i) {
        boolean inf = tLo[i] == Double.NEGATIVE_INFINITY;
        if (nInfLo - (inf ? 1 : 0) > 0) {
            return Double.NEGATIVE_INFINITY;
        }
        return inf ? sumLo : subDown(sumLo, tLo[i]);
    }

    /**
     * @return an upper bound of the largest value of the terms but the i-th one
     */
    private double maxRest(int i) {
        boolean inf = tHi[i] == Double.POSITIVE_INFINITY;
        if (nInfHi - (inf ? 1 : 0) > 0) {
            return Double.POSITIVE_INFINITY;
        }
        return inf ? sumHi : subUp(sumHi, tHi[i]);
    }

    /**
     * Filters the domain of the i-th variable, with c[i] != 0.
     *
     * @return true if the domain of the variable has been significantly modified
     */
    private boolean filter(int i) throws ContradictionException {
        // the i-th term is in [lo, hi]
        double lo = Double.NEGATIVE_INFINITY, hi = Double.POSITIVE_INFINITY;
        if (o != Operator.GE) {
            double rest = minRest(i);
            if (rest != Double.NEGATIVE_INFINITY) {
                hi = subUp(bHi, rest);
            }
        }
        if (o != Operator.LE) {
            double rest = maxRest(i);
            if (rest != Double.POSITIVE_INFINITY) {
                lo = subDown(bLo, rest);
            }
        }
        // the i-th variable is in [vlo, vhi]
        double vlo, vhi;
        if (c[i] > 0) {
            vlo = divDown(lo, c[i]);
            vhi = divUp(hi, c[i]);
        } else {
            vlo = divDown(hi, c[i]);
            vhi = divUp(lo, c[i]);
        }
        if (isReal[i]) {
            RealVar var = vars[i].asRealVar();
            double size = var.getUB() - var.getLB();
            boolean changed = false;
            if (vlo > var.getLB()) {
                changed = var.updateLowerBound(vlo, this);
            }
            if (vhi < var.getUB()) {
                changed |= var.updateUpperBound(vhi, this);
            }
            // a real domain may shrink by tiny amounts many times: only a significant
            // reduction calls for another round
            return changed && size - (var.getUB() - var.getLB()) > var.getPrecision();
        } else {
            IntVar var = vars[i].asIntVar();
            boolean changed = false;
            if (vlo > var.getLB()) {
                changed = var.updateLowerBound((long) Math.ceil(vlo), this);
            }
            if (vhi < var.getUB()) {
                changed |= var.updateUpperBound((long) Math.floor(vhi), this);
            }
            return changed;
        }
    }

    /*
     * Directed rounding. An operation on doubles is rounded to the nearest double, which is moved
     * outward by one ulp only when the operation is inexact: an exact computation (e.g., on integer
     * values) keeps an exact bound. Inexactness is decided on the exact error of the operation:
     * TwoSum for sums, the remainder computed with a fused multiply-add for products and quotients.
     * Where this error may not be exact (infinite result, values close to the subnormal range),
     * the result is moved outward anyway.
     */

    /**
     * Below this magnitude, the error of a product or of a quotient computed with a fused multiply-add
     * may be rounded: inexactness is then assumed.
     */
    private static final double TINY = 0x1p-969;

    private static boolean exactError(double v) {
        return Double.isFinite(v) && Math.abs(v) >= TINY;
    }

    /**
     * @return the exact error (a + b) - s of the rounded sum s = a + b, both finite (TwoSum)
     */
    private static double sumError(double a, double b, double s) {
        double bb = s - a;
        return (a - (s - bb)) + (b - bb);
    }

    /**
     * @return a double lower than or equal to a + b
     */
    static double addDown(double a, double b) {
        double s = a + b;
        if (!Double.isFinite(s)) {
            return Math.nextDown(s);
        }
        return sumError(a, b, s) < 0 ? Math.nextDown(s) : s;
    }

    /**
     * @return a double greater than or equal to a + b
     */
    static double addUp(double a, double b) {
        double s = a + b;
        if (!Double.isFinite(s)) {
            return Math.nextUp(s);
        }
        return sumError(a, b, s) > 0 ? Math.nextUp(s) : s;
    }

    /**
     * @return a double lower than or equal to a - b
     */
    static double subDown(double a, double b) {
        return addDown(a, -b);
    }

    /**
     * @return a double greater than or equal to a - b
     */
    static double subUp(double a, double b) {
        return addUp(a, -b);
    }

    /**
     * @return a double lower than or equal to a * x
     */
    static double mulDown(double a, double x) {
        double p = a * x;
        if ((a == 0 || x == 0) && Double.isFinite(p)) {
            return 0.; // not -0.
        }
        if (!exactError(p)) {
            return Math.nextDown(p);
        }
        return Math.fma(a, x, -p) < 0 ? Math.nextDown(p) : p;
    }

    /**
     * @return a double greater than or equal to a * x
     */
    static double mulUp(double a, double x) {
        double p = a * x;
        if ((a == 0 || x == 0) && Double.isFinite(p)) {
            return 0.; // not -0.
        }
        if (!exactError(p)) {
            return Math.nextUp(p);
        }
        return Math.fma(a, x, -p) > 0 ? Math.nextUp(p) : p;
    }

    /**
     * @return a double lower than or equal to a / d, with d finite and not null
     */
    static double divDown(double a, double d) {
        double q = a / d;
        if (a == 0) {
            return 0.; // not -0.
        }
        if (!exactError(q) || !exactError(a)) {
            return Math.nextDown(q);
        }
        // q - a / d has the sign of (q * d - a) / d
        double r = Math.fma(q, d, -a);
        return r != 0 && (r > 0) == (d > 0) ? Math.nextDown(q) : q;
    }

    /**
     * @return a double greater than or equal to a / d, with d finite and not null
     */
    static double divUp(double a, double d) {
        double q = a / d;
        if (a == 0) {
            return 0.; // not -0.
        }
        if (!exactError(q) || !exactError(a)) {
            return Math.nextUp(q);
        }
        double r = Math.fma(q, d, -a);
        return r != 0 && (r > 0) != (d > 0) ? Math.nextUp(q) : q;
    }

    @Override
    public ESat isEntailed() {
        prepare();
        double min = minSum();
        double max = maxSum();
        if ((o != Operator.GE && min > bHi) || (o != Operator.LE && max < bLo)) {
            return ESat.FALSE;
        }
        if ((o == Operator.GE || max <= b + epsilon) && (o == Operator.LE || min >= b - epsilon)) {
            return ESat.TRUE;
        }
        if (isCompletelyInstantiated()) {
            // the enclosure of the sum is only wider than the exact value by rounding errors
            return ESat.TRUE;
        }
        return ESat.UNDEFINED;
    }

    @Override
    public String toString() {
        StringBuilder linComb = new StringBuilder(20);
        linComb.append(c[0]).append('.').append(vars[0].getName());
        int i = 1;
        for (; i < l; i++) {
            if (c[i] > 0) {
                linComb.append(" + ").append(c[i]);
            } else {
                linComb.append(" - ").append(-c[i]);
            }
            linComb.append('.').append(vars[i].getName());
        }
        linComb.append(" ").append(o).append(" ");
        linComb.append(b);
        if (epsilon > 0) {
            linComb.append(" (+/- ").append(epsilon).append(')');
        }
        return linComb.toString();
    }
}
