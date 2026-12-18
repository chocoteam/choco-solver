/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.real;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.Cause;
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

    /**
     * On integer data, no operation is inexact: the bounds are exact. With an outward rounding of every
     * operation, the bounds of r drifted by a few subnormal values (e.g., r = 6.23E-322 instead of 0).
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testExactBoundsOnIntegerData() throws ContradictionException {
        Model m = new Model();
        int n = 150;
        IntVar[] x = m.intVarArray("x", n, 0, 1);
        RealVar r = m.realVar("r", -999, 999, 1e-4);
        double[] coeffs = new double[n + 1];
        Variable[] vars = new Variable[n + 1];
        int expected = 0;
        for (int i = 0; i < n; i++) {
            coeffs[i] = i % 3 == 0 ? -2 : 3;
            vars[i] = x[i];
        }
        coeffs[n] = -1;
        vars[n] = r;
        m.scalar(vars, coeffs, "=", 0).post();
        m.getSolver().propagate();
        for (int i = 0; i < n; i++) {
            int v = i % 5 == 0 ? 1 : 0;
            x[i].instantiateTo(v, Cause.Null);
            expected += (int) coeffs[i] * v;
        }
        m.getSolver().propagate();
        Assert.assertEquals(r.getLB(), expected);
        Assert.assertEquals(r.getUB(), expected);
        // a null term is 0., not -0. (Double.equals distinguishes them)
        Assert.assertEquals(Double.valueOf(PropScalarMixed.mulDown(-2, 0)), Double.valueOf(0.));
        Assert.assertEquals(Double.valueOf(PropScalarMixed.mulUp(-2, 0)), Double.valueOf(0.));
        Assert.assertEquals(Double.valueOf(PropScalarMixed.divDown(0, -2)), Double.valueOf(0.));
        Assert.assertEquals(Double.valueOf(PropScalarMixed.divUp(0, -2)), Double.valueOf(0.));
    }

    /**
     * The directed operations enclose the exact result (BigDecimal arithmetic), are exact when the operation
     * is exact, and are at most one ulp away from the rounded-to-nearest result otherwise.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testDirectedRounding() {
        Random rnd = new Random(0);
        for (int k = 0; k < 200_000; k++) {
            double a = randomDouble(rnd);
            double b = randomDouble(rnd);
            checkEnclosure("add", a, b, a + b, PropScalarMixed.addDown(a, b), PropScalarMixed.addUp(a, b),
                    exact(a).add(exact(b)));
            checkEnclosure("sub", a, b, a - b, PropScalarMixed.subDown(a, b), PropScalarMixed.subUp(a, b),
                    exact(a).subtract(exact(b)));
            checkEnclosure("mul", a, b, a * b, PropScalarMixed.mulDown(a, b), PropScalarMixed.mulUp(a, b),
                    exact(a).multiply(exact(b)));
            if (b != 0) {
                checkQuotient(a, b, PropScalarMixed.divDown(a, b), PropScalarMixed.divUp(a, b));
            }
        }
    }

    private static double randomDouble(Random rnd) {
        switch (rnd.nextInt(6)) {
            case 0:
                return rnd.nextInt(2001) - 1000; // integers
            case 1:
                return (rnd.nextInt(2001) - 1000) / 8.; // exact binary fractions
            case 2:
                return (rnd.nextInt(20001) - 10000) / 100.; // decimal values, inexact in binary
            case 3:
                return (rnd.nextDouble() - .5) * Math.scalb(1., rnd.nextInt(2000) - 1000); // wide range
            case 4:
                return (rnd.nextDouble() - .5) * Double.MIN_NORMAL * 4; // subnormal range
            default:
                return (rnd.nextDouble() - .5) * Double.MAX_VALUE; // overflow
        }
    }

    private static BigDecimal exact(double v) {
        return new BigDecimal(v);
    }

    private static void checkEnclosure(String op, double a, double b, double nearest, double down, double up,
                                       BigDecimal exact) {
        String msg = op + "(" + a + ", " + b + ")";
        if (Double.isFinite(down)) {
            Assert.assertTrue(exact(down).compareTo(exact) <= 0, msg + " down " + down);
        } else {
            Assert.assertEquals(down, Double.NEGATIVE_INFINITY, msg);
        }
        if (Double.isFinite(up)) {
            Assert.assertTrue(exact(up).compareTo(exact) >= 0, msg + " up " + up);
        } else {
            Assert.assertEquals(up, Double.POSITIVE_INFINITY, msg);
        }
        if (outsideTinyRange(nearest) && exact(nearest).compareTo(exact) == 0) {
            Assert.assertEquals(down, nearest, msg + " exact, down");
            Assert.assertEquals(up, nearest, msg + " exact, up");
        }
        if (Double.isFinite(nearest)) {
            Assert.assertTrue(down == nearest || down == Math.nextDown(nearest), msg + " down too far " + down);
            Assert.assertTrue(up == nearest || up == Math.nextUp(nearest), msg + " up too far " + up);
        }
    }

    /**
     * Close to the subnormal range, the error of an operation may not be exact: the result is then rounded
     * outward even if the operation is exact (still a valid enclosure, checked anyway).
     */
    private static boolean outsideTinyRange(double v) {
        return Double.isFinite(v) && (v == 0 || Math.abs(v) >= 0x1p-969);
    }

    /**
     * Checks down &le; a / d &le; up through multiplications only: q &le; a / d iff q * d &le; a when d &gt; 0.
     */
    private static void checkQuotient(double a, double d, double down, double up) {
        String msg = "div(" + a + ", " + d + ")";
        int sign = d > 0 ? 1 : -1;
        BigDecimal ea = exact(a);
        BigDecimal ed = exact(d);
        if (Double.isFinite(down)) {
            Assert.assertTrue(exact(down).multiply(ed).compareTo(ea) * sign <= 0, msg + " down " + down);
        }
        if (Double.isFinite(up)) {
            Assert.assertTrue(exact(up).multiply(ed).compareTo(ea) * sign >= 0, msg + " up " + up);
        }
        double nearest = a / d;
        if (Double.isFinite(nearest)) {
            if (outsideTinyRange(nearest) && outsideTinyRange(a) && exact(nearest).multiply(ed).compareTo(ea) == 0) {
                Assert.assertEquals(down, nearest, msg + " exact, down");
                Assert.assertEquals(up, nearest, msg + " exact, up");
            }
            Assert.assertTrue(down == nearest || down == Math.nextDown(nearest), msg + " down too far " + down);
            Assert.assertTrue(up == nearest || up == Math.nextUp(nearest), msg + " up too far " + up);
        }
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
