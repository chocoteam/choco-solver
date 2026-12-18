/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete.arithmetic;

import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.VariableUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The linear form <i>&sum; coefs<sub>i</sub>.vars<sub>i</sub> + constant</i> of an arithmetic expression
 * made of additions, subtractions, negations and multiplications by a constant only.
 *
 * @author Charles Prud'homme
 */
public final class LinearForm {

    /**
     * The variables, with a non-zero coefficient
     */
    public final IntVar[] vars;
    /**
     * The coefficients of the variables
     */
    public final int[] coefs;
    /**
     * The constant term
     */
    public final int constant;

    private LinearForm(IntVar[] vars, int[] coefs, int constant) {
        this.vars = vars;
        this.coefs = coefs;
        this.constant = constant;
    }

    /**
     * @param e1 an arithmetic expression
     * @param e2 an arithmetic expression
     * @return the linear form of <i>e1 - e2</i>, or <i>null</i> if one of them is not linear,
     * if it has no variable or if a coefficient overflows
     */
    public static LinearForm ofDifference(ArExpression e1, ArExpression e2) {
        Map<IntVar, Long> acc = new LinkedHashMap<>();
        long[] cst = new long[1];
        if (!collect(e1, 1, acc, cst) || !collect(e2, -1, acc, cst)) {
            return null;
        }
        acc.values().removeIf(c -> c == 0);
        if (acc.isEmpty() || cst[0] != (int) cst[0]) {
            return null;
        }
        IntVar[] vars = new IntVar[acc.size()];
        int[] coefs = new int[acc.size()];
        int i = 0;
        for (Map.Entry<IntVar, Long> en : acc.entrySet()) {
            if (en.getValue() != en.getValue().intValue()) {
                return null;
            }
            vars[i] = en.getKey();
            coefs[i++] = en.getValue().intValue();
        }
        return new LinearForm(vars, coefs, (int) cst[0]);
    }

    private static Integer constantOf(ArExpression e) {
        if (e.primitive().isPresent()) {
            return e.primitive().getAsInt();
        }
        if (e instanceof IntVar && VariableUtils.isConstant((IntVar) e)) {
            return ((IntVar) e).getValue();
        }
        return null;
    }

    private static boolean collect(ArExpression e, long coef, Map<IntVar, Long> acc, long[] cst) {
        if (Math.abs(coef) > Integer.MAX_VALUE || Math.abs(cst[0]) > Integer.MAX_VALUE) {
            return false;
        }
        Integer k0 = constantOf(e);
        if (k0 != null) {
            cst[0] += coef * k0;
            return true;
        }
        if (e.isExpressionLeaf()) {
            if (!(e instanceof IntVar)) {
                return false;
            }
            acc.merge((IntVar) e, coef, Long::sum);
            return true;
        }
        ArExpression[] ch = e.getExpressionChild();
        if (e instanceof UnArExpression) {
            return ((UnArExpression) e).getOp() == ArExpression.Operator.NEG && collect(ch[0], -coef, acc, cst);
        }
        if (e instanceof UnCArExpression) {
            UnCArExpression u = (UnCArExpression) e;
            switch (u.getOp()) {
                case ADD:
                    cst[0] += coef * u.getConstant();
                    return collect(ch[0], coef, acc, cst);
                case SUB:
                    cst[0] -= coef * u.getConstant();
                    return collect(ch[0], coef, acc, cst);
                case MUL:
                    return collect(ch[0], coef * u.getConstant(), acc, cst);
                default:
                    return false;
            }
        }
        ArExpression.Operator op;
        if (e instanceof BiArExpression) {
            op = ((BiArExpression) e).getOp();
        } else if (e instanceof NaArExpression) {
            op = ((NaArExpression) e).getOp();
        } else {
            return false;
        }
        switch (op) {
            case ADD:
                for (ArExpression c : ch) {
                    if (!collect(c, coef, acc, cst)) {
                        return false;
                    }
                }
                return true;
            case SUB:
                return ch.length == 2 && collect(ch[0], coef, acc, cst) && collect(ch[1], -coef, acc, cst);
            case MUL:
                // a product of constants and at most one non-constant child
                ArExpression other = null;
                long k = coef;
                for (ArExpression c : ch) {
                    Integer v = constantOf(c);
                    if (v != null) {
                        k *= v;
                        if (Math.abs(k) > Integer.MAX_VALUE) {
                            return false;
                        }
                    } else if (other == null) {
                        other = c;
                    } else {
                        return false;
                    }
                }
                if (other == null) {
                    cst[0] += k;
                    return true;
                }
                return collect(other, k, acc, cst);
            default:
                return false;
        }
    }
}
