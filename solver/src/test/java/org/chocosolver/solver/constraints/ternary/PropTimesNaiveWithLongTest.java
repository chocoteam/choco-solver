/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.ternary;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.ESat;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Tests of {@link PropTimesNaiveWithLong}, the propagator of X * Y = Z used when the bounds of X * Y
 * overflow an int. Its filtering is checked against {@link PropTimesNaive}, which implements the same
 * algorithm with int arithmetic, and its solutions against a brute-force enumeration.
 *
 * @author Charles Prud'homme
 * @since 11/12/2026
 */
public class PropTimesNaiveWithLongTest {

    private static SettingsBuilder noTable() {
        return SettingsBuilder.init().setEnableTableSubstitution(false);
    }

    /**
     * The factory selects {@link PropTimesNaiveWithLong} since the bounds of X * Y overflow an int.
     * Z excludes 0 and Y is positive: X and Y have to be filtered by division, up to the fixpoint.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testDivWhenZExcludesZero() throws ContradictionException {
        Model m = new Model(noTable());
        IntVar x = m.intVar("x", 20001, 335544);
        IntVar y = m.intVar("y", 1, 335544);
        IntVar z = m.intVar("z", 20001, 21474836);
        Constraint c = m.times(x, y, z);
        Assert.assertTrue(c.getPropagator(0) instanceof PropTimesNaiveWithLong);
        c.post();
        m.arithm(z, "=", 100000).post();
        m.getSolver().propagate();
        Assert.assertEquals(x.getLB(), 25000); // 100000 / 4
        Assert.assertEquals(x.getUB(), 100000);
        Assert.assertEquals(y.getLB(), 1);
        Assert.assertEquals(y.getUB(), 4);
    }

    /**
     * Same as above with negative values: Z excludes 0 and Y is negative.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testDivWhenZExcludesZeroNegative() throws ContradictionException {
        Model m = new Model(noTable());
        IntVar x = m.intVar("x", 20001, 335544);
        IntVar y = m.intVar("y", -335544, -1);
        IntVar z = m.intVar("z", -21474836, -20001);
        Constraint c = m.times(x, y, z);
        Assert.assertTrue(c.getPropagator(0) instanceof PropTimesNaiveWithLong);
        c.post();
        m.arithm(z, "=", -100000).post();
        m.getSolver().propagate();
        Assert.assertEquals(x.getLB(), 25000); // 100000 / 4
        Assert.assertEquals(x.getUB(), 100000);
        Assert.assertEquals(y.getLB(), -4);
        Assert.assertEquals(y.getUB(), -1);
    }

    /**
     * The product 65536 * 65536 overflows an int (it gives 0): the constraint is not satisfied by z = 0.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testIsEntailedWithIntOverflow() {
        Model m = new Model(noTable());
        IntVar x = m.intVar("x", 65536);
        IntVar y = m.intVar("y", 65536);
        IntVar z = m.intVar("z", 0);
        Constraint c = new Constraint("times", new PropTimesNaiveWithLong(x, y, z));
        Assert.assertEquals(c.isSatisfied(), ESat.FALSE);
    }

    /**
     * Reified X * Y = Z where X * Y overflows an int: b = 0 is a solution.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testReifiedWithIntOverflow() {
        Model m = new Model(noTable());
        IntVar x = m.intVar("x", 1, 70000);
        IntVar y = m.intVar("y", 1, 70000);
        IntVar z = m.intVar("z", 0, 10);
        Constraint c = m.times(x, y, z);
        Assert.assertTrue(c.getPropagator(0) instanceof PropTimesNaiveWithLong);
        BoolVar b = c.reify();
        m.arithm(x, "=", 65536).post();
        m.arithm(y, "=", 65536).post();
        m.arithm(z, "=", 0).post();
        Assert.assertTrue(m.getSolver().solve());
        Assert.assertEquals(b.getValue(), 0);
        Assert.assertFalse(m.getSolver().solve());
    }

    /**
     * Random small domains (negative values, 0, holes): after the initial propagation,
     * {@link PropTimesNaiveWithLong} and {@link PropTimesNaive} must give the same domains,
     * and {@link PropTimesNaiveWithLong} must find exactly the solutions of a brute-force enumeration.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testRandomSmallDomains() {
        Random rnd = new Random(0);
        for (int i = 0; i < 5000; i++) {
            int[][] doms = new int[3][];
            for (int j = 0; j < 3; j++) {
                doms[j] = randomDomain(rnd, 8, j == 2 ? 16 : 8);
            }
            String msg = "domains: " + Arrays.deepToString(doms);
            String naive = filter(doms, PropTimesNaive::new);
            String withLong = filter(doms, PropTimesNaiveWithLong::new);
            Assert.assertEquals(withLong, naive, msg);
            Assert.assertEquals(countSolutions(doms), bruteForce(doms), msg);
        }
    }

    /**
     * Random domains with large magnitudes, so that X * Y overflows an int:
     * {@link PropTimesNaiveWithLong} must find exactly the solutions of a brute-force enumeration.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testRandomLargeDomains() {
        Random rnd = new Random(0);
        int[] offsets = {0, 46340, 100_000, 1_000_000, IntVar.MAX_INT_BOUND - 10};
        for (int i = 0; i < 2000; i++) {
            int[][] doms = new int[3][];
            for (int j = 0; j < 2; j++) {
                int off = offsets[rnd.nextInt(offsets.length)];
                int[] d = randomDomain(rnd, 4, 6);
                for (int k = 0; k < d.length; k++) {
                    d[k] = (rnd.nextBoolean() ? 1 : -1) * Math.min(off + Math.abs(d[k]), IntVar.MAX_INT_BOUND);
                }
                doms[j] = Arrays.stream(d).distinct().sorted().toArray();
            }
            // Z: some products of X and Y (when they fit in the domain bounds), plus random values
            doms[2] = randomProducts(rnd, doms[0], doms[1]);
            String msg = "domains: " + Arrays.deepToString(doms);
            Assert.assertEquals(countSolutions(doms), bruteForce(doms), msg);
        }
    }

    private static int[] randomDomain(Random rnd, int maxAbs, int maxWidth) {
        int lb = rnd.nextInt(2 * maxAbs + 1) - maxAbs;
        int width = rnd.nextInt(maxWidth + 1);
        if (rnd.nextBoolean()) {
            return IntStream.rangeClosed(lb, lb + width).toArray();
        }
        return rnd.ints(width + 1, lb, lb + width + 1).distinct().sorted().toArray();
    }

    private static int[] randomProducts(Random rnd, int[] dx, int[] dy) {
        int n = 1 + rnd.nextInt(4);
        int[] dz = new int[n + 1];
        for (int k = 0; k < n; k++) {
            long p = (long) dx[rnd.nextInt(dx.length)] * dy[rnd.nextInt(dy.length)];
            p += rnd.nextInt(3) - 1;
            dz[k] = (int) Math.max(IntVar.MIN_INT_BOUND, Math.min(IntVar.MAX_INT_BOUND, p));
        }
        dz[n] = rnd.nextInt(21) - 10;
        return Arrays.stream(dz).distinct().sorted().toArray();
    }

    private static IntVar[] makeVars(Model m, int[][] doms) {
        IntVar[] vars = new IntVar[3];
        for (int j = 0; j < 3; j++) {
            vars[j] = m.intVar("v" + j, doms[j]);
        }
        return vars;
    }

    private static String filter(int[][] doms, TriFunction builder) {
        Model m = new Model(noTable());
        IntVar[] vars = makeVars(m, doms);
        new Constraint("times", builder.apply(vars[0], vars[1], vars[2])).post();
        try {
            m.getSolver().propagate();
        } catch (ContradictionException e) {
            return "fail";
        }
        return Arrays.toString(vars);
    }

    private static long countSolutions(int[][] doms) {
        Model m = new Model(noTable());
        IntVar[] vars = makeVars(m, doms);
        new Constraint("times", new PropTimesNaiveWithLong(vars[0], vars[1], vars[2])).post();
        return m.getSolver().findAllSolutions().size();
    }

    private static long bruteForce(int[][] doms) {
        Model m = new Model(noTable());
        IntVar[] vars = makeVars(m, doms);
        long count = 0;
        for (int vx = vars[0].getLB(); vx <= vars[0].getUB(); vx = vars[0].nextValue(vx)) {
            for (int vy = vars[1].getLB(); vy <= vars[1].getUB(); vy = vars[1].nextValue(vy)) {
                long p = (long) vx * vy;
                if ((int) p == p && vars[2].contains((int) p)) {
                    count++;
                }
            }
        }
        return count;
    }

    @FunctionalInterface
    private interface TriFunction {
        Propagator<IntVar> apply(IntVar x, IntVar y, IntVar z);
    }
}
