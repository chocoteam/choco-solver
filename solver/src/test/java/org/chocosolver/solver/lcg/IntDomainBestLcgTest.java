/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.lcg;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.assignments.DecisionOperator;
import org.chocosolver.solver.search.strategy.assignments.DecisionOperatorFactory;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainBest;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMin;
import org.chocosolver.solver.search.strategy.selectors.variables.InputOrder;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Tests {@link IntDomainBest} with LCG.
 * <p>
 * The look-ahead of {@link IntDomainBest} pauses LCG during search (see
 * {@link Solver#deactivateLcg()}), then cancels its deductions. These tests check that the optimum
 * found with LCG is the same as without LCG, and as the known optimum.
 * </p>
 * <p>
 * In LCG, an {@code =} decision on a bounded variable cannot be turned into a literal, so
 * bounded variables are branched on with {@code <=} decisions.
 * </p>
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class IntDomainBestLcgTest {

    private static final int[] GOLOMB_OPTIMUM = {0, 0, 1, 3, 6, 11, 17, 25, 34, 44};

    private static final int ASSIGNMENT_LARGE_TASKS = 20;

    private static final int ASSIGNMENT_LARGE_AGENTS = 20;

    private static DecisionOperator<IntVar> decisionOperator(boolean bounded) {
        return bounded ? DecisionOperatorFactory.makeIntSplit() : DecisionOperatorFactory.makeIntEq();
    }

    /**
     * Branches on {@code vars} in input order, with {@link IntDomainBest}.
     */
    private static void setInputOrderBestSearch(Model model, boolean bounded, IntVar[] vars) {
        DecisionOperator<IntVar> dop = decisionOperator(bounded);
        IntDomainBest valSel = new IntDomainBest(100, new IntDomainMin(), v -> true, dop, (k, v) -> false);
        model.getSolver().setSearch(Search.intVarSearch(new InputOrder<>(model), valSel, dop, vars));
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////  GOLOMB RULER  ////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////

    @DataProvider
    public static Object[][] golomb() {
        List<Object[]> params = new ArrayList<>();
        for (boolean lcg : new boolean[]{true, false}) {
            for (boolean bounded : new boolean[]{false, true}) {
                for (int m = 4; m <= 8; m++) {
                    params.add(new Object[]{lcg, bounded, m});
                }
            }
        }
        return params.toArray(new Object[0][]);
    }

    @Test(groups = "lcg", dataProvider = "golomb", timeOut = 60000)
    public void testGolombRuler(boolean lcg, boolean bounded, int m) {
        solveGolombRuler(lcg, bounded, m, (1 << (m + 1)) - 1);
    }

    @DataProvider
    public static Object[][] golombSmallDomains() {
        return new Object[][]{{8, 40}, {9, 50}};
    }

    /**
     * The domains of the ticks are smaller than the {@code maxdom} of {@link IntDomainBest} (100),
     * so each decision runs a look-ahead on every value of the domain, LCG being paused.
     */
    @Test(groups = "lcg", dataProvider = "golombSmallDomains", timeOut = 60000)
    public void testGolombRulerSmallDomains(int m, int ub) {
        solveGolombRuler(true, false, m, ub);
    }

    private static void solveGolombRuler(boolean lcg, boolean bounded, int m, int ub) {
        Model model = new Model("Golomb ruler", SettingsBuilder.init().setLCG(lcg));
        IntVar[] ticks = model.intVarArray("a", m, 0, ub, bounded);
        IntVar[] diffs = model.intVarArray("d", (m * m - m) / 2, 0, ub, bounded);
        model.arithm(ticks[0], "=", 0).post();
        for (int i = 0; i < m - 1; i++) {
            model.arithm(ticks[i + 1], ">", ticks[i]).post();
        }
        for (int k = 0, i = 0; i < m - 1; i++) {
            for (int j = i + 1; j < m; j++, k++) {
                // d[k] is m[j]-m[i] and must be at least sum of first j-i integers
                model.arithm(ticks[j], "-", ticks[i], "=", diffs[k]).post();
                model.arithm(diffs[k], ">=", (j - i) * (j - i + 1) / 2).post();
                model.arithm(diffs[k], "<=", ticks[m - 1], "-", ((m - 1 - j + i) * (m - j + i)) / 2).post();
            }
        }
        model.allDifferent(diffs, "BC").post();
        // break symmetries
        model.arithm(diffs[0], "<", diffs[diffs.length - 1]).post();
        model.setObjective(Model.MINIMIZE, ticks[m - 1]);
        setInputOrderBestSearch(model, bounded, ticks);
        Solver solver = model.getSolver();
        while (solver.solve()) ;
        Assert.assertTrue(solver.getSolutionCount() > 0);
        Assert.assertEquals(solver.getBestSolutionValue().intValue(), GOLOMB_OPTIMUM[m],
                "lcg=" + lcg + ", bounded=" + bounded + ", m=" + m);
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////  KNAPSACK  ////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////

    @DataProvider
    public static Object[][] knapsack() {
        List<Object[]> params = new ArrayList<>();
        for (boolean lcg : new boolean[]{true, false}) {
            for (boolean bounded : new boolean[]{false, true}) {
                for (int maxQuantity : new int[]{1, 3}) {
                    for (long seed = 0; seed < 10; seed++) {
                        params.add(new Object[]{lcg, bounded, maxQuantity, seed});
                    }
                }
            }
        }
        return params.toArray(new Object[0][]);
    }

    /**
     * Bounded knapsack: each item can be taken from 0 to {@code maxQuantity} times.
     */
    @Test(groups = "lcg", dataProvider = "knapsack", timeOut = 60000)
    public void testKnapsack(boolean lcg, boolean bounded, int maxQuantity, long seed) {
        solveKnapsack(lcg, bounded, 10, maxQuantity, seed);
    }

    private static void solveKnapsack(boolean lcg, boolean bounded, int n, int maxQuantity, long seed) {
        Random rnd = new Random(seed);
        int capacity = 30 * n / maxQuantity;
        int[] weights = new int[n];
        int[] profits = new int[n];
        for (int i = 0; i < n; i++) {
            weights[i] = 5 + rnd.nextInt(30);
            profits[i] = 5 + rnd.nextInt(30);
        }
        Model model = new Model("knapsack", SettingsBuilder.init().setLCG(lcg));
        IntVar[] quantities = maxQuantity == 1 && !bounded
                ? model.boolVarArray("q", n)
                : model.intVarArray("q", n, 0, maxQuantity, bounded);
        IntVar profit = model.intVar("profit", 0, maxQuantity * 35 * n, bounded);
        model.scalar(quantities, weights, "<=", capacity).post();
        model.scalar(quantities, profits, "=", profit).post();
        model.setObjective(Model.MAXIMIZE, profit);
        setInputOrderBestSearch(model, bounded, quantities);
        Solver solver = model.getSolver();
        while (solver.solve()) ;
        String msg = "lcg=" + lcg + ", bounded=" + bounded + ", n=" + n + ", maxQuantity=" + maxQuantity
                + ", seed=" + seed;
        Assert.assertTrue(solver.getSolutionCount() > 0, msg);
        Assert.assertEquals(solver.getBestSolutionValue().intValue(),
                knapsackOptimum(weights, profits, maxQuantity, capacity), msg);
    }

    /**
     * @return the optimum of the bounded knapsack, by dynamic programming
     */
    private static int knapsackOptimum(int[] weights, int[] profits, int maxQuantity, int capacity) {
        int[] best = new int[capacity + 1];
        for (int i = 0; i < weights.length; i++) {
            for (int k = 0; k < maxQuantity; k++) {
                for (int c = capacity; c >= weights[i]; c--) {
                    best[c] = Math.max(best[c], best[c - weights[i]] + profits[i]);
                }
            }
        }
        return best[capacity];
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////  ASSIGNMENT  //////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////////////////////

    @DataProvider
    public static Object[][] assignment() {
        List<Object[]> params = new ArrayList<>();
        for (boolean lcg : new boolean[]{true, false}) {
            for (long seed = 0; seed < 10; seed++) {
                params.add(new Object[]{lcg, seed});
            }
        }
        return params.toArray(new Object[0][]);
    }

    @Test(groups = "lcg", dataProvider = "assignment", timeOut = 60000)
    public void testAssignment(boolean lcg, long seed) {
        solveAssignment(lcg, 6, 8, seed);
    }

    /**
     * Each decision runs a look-ahead on every agent still available for the task, LCG being paused:
     * the {@code element} constraints give a different cost for each of them.
     */
    @Test(groups = "lcg", timeOut = 60000)
    public void testAssignmentLarge() {
        solveAssignment(true, ASSIGNMENT_LARGE_TASKS, ASSIGNMENT_LARGE_AGENTS, 0);
    }

    /**
     * Assigns {@code n} tasks to {@code m} agents (at most one task per agent), minimizing the total cost.
     * The cost of a task is given by an {@code element} constraint indexed by its agent.
     */
    private static void solveAssignment(boolean lcg, int n, int m, long seed) {
        Random rnd = new Random(seed);
        int[][] costs = new int[n][m];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                costs[i][j] = 1 + rnd.nextInt(100);
            }
        }
        Model model = new Model("assignment", SettingsBuilder.init().setLCG(lcg));
        IntVar[] agents = model.intVarArray("x", n, 0, m - 1, false);
        IntVar[] taskCosts = model.intVarArray("c", n, 1, 100, false);
        for (int i = 0; i < n; i++) {
            model.element(taskCosts[i], costs[i], agents[i]).post();
        }
        model.allDifferent(agents).post();
        IntVar total = model.intVar("total", 0, 100 * n, true);
        model.sum(taskCosts, "=", total).post();
        model.setObjective(Model.MINIMIZE, total);
        setInputOrderBestSearch(model, false, agents);
        Solver solver = model.getSolver();
        while (solver.solve()) ;
        String msg = "lcg=" + lcg + ", n=" + n + ", m=" + m + ", seed=" + seed;
        Assert.assertTrue(solver.getSolutionCount() > 0, msg);
        Assert.assertEquals(solver.getBestSolutionValue().intValue(), assignmentOptimum(costs), msg);
    }

    /**
     * @param costs an n x m cost matrix, with n &lt;= m
     * @return the optimum of the assignment problem, by the Hungarian algorithm
     */
    private static int assignmentOptimum(int[][] costs) {
        int n = costs.length;
        int m = costs[0].length;
        int[] u = new int[n + 1];
        int[] v = new int[m + 1];
        int[] p = new int[m + 1]; // p[j]: row assigned to column j (1-based), 0 if none
        int[] way = new int[m + 1];
        for (int i = 1; i <= n; i++) {
            p[0] = i;
            int j0 = 0;
            int[] minv = new int[m + 1];
            boolean[] used = new boolean[m + 1];
            Arrays.fill(minv, Integer.MAX_VALUE);
            do {
                used[j0] = true;
                int i0 = p[j0];
                int delta = Integer.MAX_VALUE;
                int j1 = 0;
                for (int j = 1; j <= m; j++) {
                    if (!used[j]) {
                        int cur = costs[i0 - 1][j - 1] - u[i0] - v[j];
                        if (cur < minv[j]) {
                            minv[j] = cur;
                            way[j] = j0;
                        }
                        if (minv[j] < delta) {
                            delta = minv[j];
                            j1 = j;
                        }
                    }
                }
                for (int j = 0; j <= m; j++) {
                    if (used[j]) {
                        u[p[j]] += delta;
                        v[j] -= delta;
                    } else {
                        minv[j] -= delta;
                    }
                }
                j0 = j1;
            } while (p[j0] != 0);
            do {
                int j1 = way[j0];
                p[j0] = p[j1];
                j0 = j1;
            } while (j0 != 0);
        }
        int total = 0;
        for (int j = 1; j <= m; j++) {
            if (p[j] != 0) {
                total += costs[p[j] - 1][j - 1];
            }
        }
        return total;
    }
}
