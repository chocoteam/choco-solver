/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.cutoffseq;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.limits.FailCounter;
import org.chocosolver.solver.search.restart.GeometricalCutoff;
import org.chocosolver.solver.search.restart.ICutoff;
import org.chocosolver.solver.search.restart.InnerOuterCutoff;
import org.chocosolver.solver.search.restart.LubyCutoff;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.Random;

/**
 * <br/>
 *
 * @author Charles Prud'homme
 * @since 13/05/11
 */
public class RestartTest {

    private final static long[] LUBY_2 = {1, 1, 2, 1, 1, 2, 4, 1, 1, 2, 1, 1, 2, 4, 8, 1, 1, 2, 1, 1, 2, 4, 1, 1, 2, 1, 1, 2, 4, 8, 16};

    private final static long[] GEOMETRIC_1_1_3 = {1, 2, 2, 3, 3, 4, 5, 7, 9, 11, 14, 18, 24, 31, 40};

    private final static long[] GEOMETRIC_4_1_3 = {4, 6, 7, 9, 12, 15, 20, 26, 33, 43, 56, 72, 94, 122, 158, 205, 267, 347, 450, 585, 761, 989, 1285, 1671, 2172, 2823, 3670, 4771, 6202, 8062, 10480};

    private final static long[] GEOMETRIC_2_2 = {
            1, 2, 4, 8, 16, 32, 64, 128, 256, 512, 1024, 2048, 4096, 8192, 16384, 32768, 65536, 131072,
            262144, 524288,
            1048576, 2097152, 4194304, 8388608, 16777216, 33554432, 67108864, 134217728, 268435456,
            536870912, 1073741824,
            2147483648L, 4294967296L, 8589934592L, 17179869184L, 34359738368L, 68719476736L,
            137438953472L,
            274877906944L, 549755813888L,
            1099511627776L, 2199023255552L, 4398046511104L, 8796093022208L, 17592186044416L,
            35184372088832L,
            70368744177664L,
            140737488355328L,
            281474976710656L, 562949953421312L, 1125899906842624L
    };

    private final static long[] INNER_OUTER_1_11_11 = {10, 10, 11, 10, 11, 12, 10, 11, 12, 13, 10, 11, 12, 13, 14};

    @Test(timeOut = 60000, groups = "1s")
    public void testLubyRestarts() {
        testCutoffs(new LubyCutoff(1), LUBY_2, 1);
        testCutoffs(new LubyCutoff(4), LUBY_2, 4);
        testCutoffs(new LubyCutoff(Integer.MAX_VALUE), LUBY_2, Integer.MAX_VALUE);
    }

    @Test(timeOut = 60000, groups = "1s")
    public void testGeomRestarts() {
        testCutoffs(new GeometricalCutoff(1, 1.3), GEOMETRIC_1_1_3, 1);
        testCutoffs(new GeometricalCutoff(4, 1.3), GEOMETRIC_4_1_3, 1);
        testCutoffs(new GeometricalCutoff(1, 2), GEOMETRIC_2_2, 1);
    }

    @Test(groups = "1s")
    public void testInnerOuterRestarts() {
        testCutoffs(new InnerOuterCutoff(10, 1.1, 1.1), INNER_OUTER_1_11_11, 1);
    }

    private static void testCutoffs(ICutoff strat, long[] expected, long scale) {
        for (long l : expected) {
			Assert.assertEquals(strat.getNextCutoff(), scale * l);
//            System.out.println(strat.getNextCutoff());
        }
    }

    /**
     * Knapsack over n items, weights and values drawn from n: sum(w.x) <= capacity, objective = sum(v.x).
     */
    private static IntVar[] knapsack(Model model, String name, int n, IntVar objective) {
        Random rnd = new Random(n);
        IntVar[] x = model.intVarArray(name, n, 0, 3);
        int[] w = rnd.ints(n, 5, 40).toArray();
        int[] v = rnd.ints(n, 5, 40).toArray();
        model.scalar(x, w, "<=", 4 * Arrays.stream(w).sum() / 5).post();
        model.scalar(x, v, "=", objective).post();
        return x;
    }

    /**
     * A resolution after {@link Solver#reset()} starts again from the first cutoff: two identical and independent
     * sub-problems A and B, the objective on B is optimized after the one on A, once fixed.
     * Both resolutions restart about as often (without the fix: 386 then 3 restarts).
     */
    @Test(groups = "1s")
    public void testRestartsAfterReset() {
        int n = 12;
        Model model = new Model();
        IntVar o1 = model.intVar("o1", 0, 10_000);
        IntVar o2 = model.intVar("o2", 0, 10_000);
        IntVar[] a = knapsack(model, "a", n, o1);
        IntVar[] b = knapsack(model, "b", n, o2);
        Solver solver = model.getSolver();
        solver.setSearch(Search.inputOrderUBSearch(ArrayUtils.append(a, b)));
        solver.setRestarts(new FailCounter(model, 1), new GeometricalCutoff(2, 1.2), Integer.MAX_VALUE, true);
        Solution s1 = solver.findOptimalSolution(o1, Model.MAXIMIZE);
        long r1 = solver.getRestartCount();
        int best1 = s1.getIntVal(o1);
        solver.reset();
        model.arithm(o1, "=", best1).post();
        Solution s2 = solver.findOptimalSolution(o2, Model.MAXIMIZE);
        long r2 = solver.getRestartCount();
        Assert.assertEquals(s2.getIntVal(o2), best1); // identical sub-problems
        Assert.assertTrue(r1 > 100, r1 + " restarts only");
        Assert.assertTrue(r2 > r1 / 2, "first resolution: " + r1 + " restarts, after reset: " + r2);
    }

    /**
     * Geometrical cutoffs that count their resets.
     */
    private static final class CountingCutoff extends GeometricalCutoff {
        int resets;

        CountingCutoff() {
            super(2, 1.2);
        }

        @Override
        public void reset() {
            super.reset();
            resets++;
        }
    }

    /**
     * After {@link Solver#reset()}, the cutoff sequence is reset on each solution again, as in the first
     * resolution, and not only once more solutions than in the first resolution are found.
     */
    @Test(groups = "1s")
    public void testResetCutoffOnSolutionAfterReset() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 4, 0, 3);
        model.allDifferent(x).post();
        Solver solver = model.getSolver();
        CountingCutoff cutoff = new CountingCutoff();
        solver.setSearch(Search.inputOrderLBSearch(x));
        solver.setRestarts(new FailCounter(model, 1_000), cutoff, Integer.MAX_VALUE, true);
        long n1 = solver.streamSolutions().count();
        int resets1 = cutoff.resets;
        solver.reset();
        cutoff.resets = 0;
        model.arithm(x[0], "!=", 0).post();
        long n2 = solver.streamSolutions().count();
        Assert.assertTrue(n2 > 0 && n2 < n1);
        // one reset when the resolution starts, then one per solution
        Assert.assertEquals(resets1, n1 + 1);
        Assert.assertEquals(cutoff.resets, n2 + 1);
    }
}
