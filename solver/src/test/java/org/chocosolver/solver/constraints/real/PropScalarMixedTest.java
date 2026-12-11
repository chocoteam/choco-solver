/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.real;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.RealVar;
import org.chocosolver.solver.variables.Variable;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * Tests of {@link PropScalarMixed}, the propagator of SUM(c_i * x_i) op b with double coefficients.
 * The solutions are compared with an exact enumeration (BigDecimal arithmetic on the double values):
 * every assignment satisfying |SUM - b| &le; epsilon (resp. SUM &le; b + epsilon, SUM &ge; b - epsilon)
 * must be found, and no assignment violating it by more than a rounding error may be found.
 *
 * @author Charles Prud'homme
 * @since 11/12/2026
 */
public class PropScalarMixedTest {

    private static final double ROUNDING = 1e-9;

    @Test(groups = "1s", timeOut = 60000)
    public void testDecimalCoefficients() {
        Assert.assertEquals(countIntSolutions(new double[]{0.1, 0.2}, "=", 0.3, 0, 5), 2);
        Assert.assertEquals(countIntSolutions(new double[]{0.1, 0.7}, "=", 0.8, 0, 10), 2);
        Assert.assertEquals(countIntSolutions(new double[]{0.3, -0.1}, "=", 0.0, -10, 10), 7);
        Assert.assertEquals(countIntSolutions(new double[]{1.1, 2.2, 3.3}, "=", 6.6, -5, 5), 38);
        Assert.assertEquals(countIntSolutions(new double[]{0.5, 0.25}, "=", 1.0, -8, 8), 9);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExplicitEpsilon() {
        Model m = new Model();
        IntVar x = m.intVar("x", 0, 10);
        // 0.3 * x = 1 has no solution, but |0.3 * 3 - 1| = 0.1 and |0.3 * 4 - 1| = 0.2
        m.scalar(new Variable[]{x}, new double[]{0.3}, "=", 1, 0.15).post();
        Assert.assertTrue(m.getSolver().solve());
        Assert.assertEquals(x.getValue(), 3);
        Assert.assertFalse(m.getSolver().solve());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testRandomIntOnly() {
        Random rnd = new Random(0);
        String[] ops = {"=", "<=", ">="};
        for (int t = 0; t < 1000; t++) {
            int n = 1 + rnd.nextInt(3);
            double[] c = new double[n];
            int[] lb = new int[n];
            int[] ub = new int[n];
            BigDecimal target = BigDecimal.ZERO;
            for (int i = 0; i < n; i++) {
                c[i] = randomCoefficient(rnd);
                lb[i] = rnd.nextInt(11) - 5;
                ub[i] = lb[i] + rnd.nextInt(6);
                int v = lb[i] + rnd.nextInt(ub[i] - lb[i] + 1);
                target = target.add(new BigDecimal(Double.toString(c[i])).multiply(BigDecimal.valueOf(v)));
            }
            double b = target.doubleValue() + (rnd.nextInt(4) == 0 ? rnd.nextInt(3) - 1 : 0);
            String op = ops[rnd.nextInt(ops.length)];
            double eps = rnd.nextBoolean() ? new Model().getPrecision() : rnd.nextInt(3) * 0.05;
            checkIntOnly(c, op, b, eps, lb, ub);
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testRandomRealResult() {
        Random rnd = new Random(0);
        for (int t = 0; t < 300; t++) {
            int n = 1 + rnd.nextInt(3);
            double[] c = new double[n];
            Model m = new Model();
            IntVar[] x = new IntVar[n];
            long expected = 1;
            for (int i = 0; i < n; i++) {
                c[i] = randomCoefficient(rnd);
                int lb = rnd.nextInt(11) - 5;
                x[i] = m.intVar("x" + i, lb, lb + rnd.nextInt(5));
                expected *= x[i].getDomainSize();
            }
            RealVar r = m.realVar("r", -1000, 1000, 1e-6);
            m.scalar(x, c, "=", r).post();
            Solver s = m.getSolver();
            s.setSearch(Search.inputOrderLBSearch(x), Search.realVarSearch(r));
            String msg = Arrays.toString(c) + " " + Arrays.toString(x);
            long count = 0;
            while (s.solve()) {
                count++;
                BigDecimal sum = exactSum(c, Arrays.stream(x).mapToInt(IntVar::getValue).toArray());
                Assert.assertTrue(new BigDecimal(r.getLB()).compareTo(sum) <= 0
                        && sum.compareTo(new BigDecimal(r.getUB())) <= 0, msg + " r=" + r);
            }
            Assert.assertEquals(count, expected, msg);
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testMixedFiltering() throws ContradictionException {
        Model m = new Model();
        IntVar x = m.intVar("x", 0, 5);
        RealVar r = m.realVar("r", 0, 1.5, 1e-6);
        m.scalar(new Variable[]{x, r}, new double[]{1, 0.5}, "=", 3).post();
        m.getSolver().propagate();
        Assert.assertEquals(x.getLB(), 3);
        Assert.assertEquals(x.getUB(), 3);
        Assert.assertEquals(r.getLB(), 0.);
        Assert.assertTrue(r.getUB() < 1e-9, r.toString());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testInfiniteRealBounds() throws ContradictionException {
        Model m = new Model();
        IntVar x = m.intVar("x", -3, 4);
        IntVar y = m.intVar("y", 1, 2);
        RealVar r = m.realVar("r", Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, 1e-6);
        m.scalar(new IntVar[]{x, y}, new double[]{1.5, -2}, "=", r).post();
        m.getSolver().propagate();
        Assert.assertEquals(r.getLB(), -8.5, 1e-9);
        Assert.assertEquals(r.getUB(), 4, 1e-9);
        Assert.assertEquals(x.getLB(), -3);
        Assert.assertEquals(x.getUB(), 4);
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = SolverException.class)
    public void testNotEqualIsRejected() {
        Model m = new Model();
        IntVar x = m.intVar("x", 0, 5);
        m.scalar(new Variable[]{x}, new double[]{0.5}, "!=", 1);
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = SolverException.class)
    public void testNaNBoundIsRejected() {
        Model m = new Model();
        IntVar x = m.intVar("x", 0, 5);
        m.scalar(new Variable[]{x}, new double[]{0.5}, "=", Double.NaN);
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = SolverException.class)
    public void testNaNBoundIsRejectedWithEpsilon() {
        Model m = new Model();
        IntVar x = m.intVar("x", 0, 5);
        m.scalar(new Variable[]{x}, new double[]{0.5}, "<=", Double.NaN, 0.1);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testEmptySum() {
        // the sum is 0, compared with the bound up to the tolerance (the precision of the model by default)
        Object[][] cases = {
                {"=", 0., true}, {"=", 1e-5, true}, {"=", 1e-3, false}, {"=", -1e-3, false},
                {"<=", -1e-5, true}, {"<=", -1e-3, false}, {"<=", 1., true},
                {">=", 1e-5, true}, {">=", 1e-3, false}, {">=", -1., true},
        };
        for (Object[] cas : cases) {
            Model m = new Model();
            m.scalar(new Variable[0], new double[0], (String) cas[0], (double) cas[1]).post();
            Assert.assertEquals(m.getSolver().solve(), (boolean) cas[2], Arrays.toString(cas));
        }
        Model m = new Model();
        m.scalar(new Variable[0], new double[0], "=", 0.5, 0.5).post();
        Assert.assertTrue(m.getSolver().solve());
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = SolverException.class)
    public void testEmptySumChecksArguments() {
        Model m = new Model();
        m.scalar(new Variable[0], new double[0], "!=", 0.);
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = SolverException.class)
    public void testEmptyVarsWithCoefficients() {
        Model m = new Model();
        m.scalar(new Variable[0], new double[]{1.}, "=", 0.);
    }

    private static double randomCoefficient(Random rnd) {
        double c;
        do {
            switch (rnd.nextInt(3)) {
                case 0:
                    c = (rnd.nextInt(41) - 20) / 10.;
                    break;
                case 1:
                    c = (rnd.nextInt(401) - 200) / 100.;
                    break;
                default:
                    c = (rnd.nextInt(17) - 8) / 4.;
                    break;
            }
        } while (c == 0);
        return c;
    }

    private static long countIntSolutions(double[] c, String op, double b, int lb, int ub) {
        Model m = new Model();
        IntVar[] x = m.intVarArray("x", c.length, lb, ub);
        m.scalar(x, c, op, b).post();
        return m.getSolver().findAllSolutions().size();
    }

    private static void checkIntOnly(double[] c, String op, double b, double eps, int[] lb, int[] ub) {
        int n = c.length;
        Model m = new Model();
        IntVar[] x = new IntVar[n];
        for (int i = 0; i < n; i++) {
            x[i] = m.intVar("x" + i, lb[i], ub[i]);
        }
        m.scalar(x, c, op, b, eps).post();
        Set<String> found = new HashSet<>();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(x));
        while (s.solve()) {
            found.add(Arrays.toString(Arrays.stream(x).mapToInt(IntVar::getValue).toArray()));
        }
        String msg = Arrays.toString(c) + " " + op + " " + b + " (eps=" + eps + "), x in "
                + Arrays.toString(lb) + ".." + Arrays.toString(ub);
        // enumerate all assignments
        int[] v = lb.clone();
        while (true) {
            String key = Arrays.toString(v);
            BigDecimal sum = exactSum(c, v);
            if (satisfies(sum, op, b, eps)) {
                Assert.assertTrue(found.contains(key), msg + ": missing " + key);
            }
            if (found.contains(key)) {
                Assert.assertTrue(satisfies(sum, op, b, eps + ROUNDING), msg + ": wrong " + key);
            }
            int k = 0;
            while (k < n && v[k] == ub[k]) {
                v[k] = lb[k];
                k++;
            }
            if (k == n) {
                break;
            }
            v[k]++;
        }
    }

    private static BigDecimal exactSum(double[] c, int[] v) {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < c.length; i++) {
            sum = sum.add(new BigDecimal(c[i]).multiply(BigDecimal.valueOf(v[i])));
        }
        return sum;
    }

    private static boolean satisfies(BigDecimal sum, String op, double b, double eps) {
        BigDecimal lo = new BigDecimal(b).subtract(new BigDecimal(eps));
        BigDecimal hi = new BigDecimal(b).add(new BigDecimal(eps));
        switch (op) {
            case "<=":
                return sum.compareTo(hi) <= 0;
            case ">=":
                return sum.compareTo(lo) >= 0;
            default:
                return sum.compareTo(lo) >= 0 && sum.compareTo(hi) <= 0;
        }
    }
}
