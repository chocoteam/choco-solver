/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.variables;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Settings;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.assignments.DecisionOperatorFactory;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMin;
import org.chocosolver.solver.search.strategy.selectors.variables.Random;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Predicate;

/**
 * Tests the domain type chosen by {@code intVar(name, lb, ub)} with LCG
 * ({@link Settings#getEnumeratedDomainSizeThresholdWithLcg()}), and that models whose variables become bounded
 * have the same solutions and the same optimum as with enumerated variables, or without LCG.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class IntVarDomainTypeLcgTest {

    /**
     * How a model is built and solved.
     */
    private enum Conf {
        /**
         * without LCG
         */
        NO_LCG,
        /**
         * with LCG and the default threshold: large domains are bounded
         */
        LCG,
        /**
         * with LCG and the threshold set to its maximum: all domains are enumerated, as before
         */
        LCG_ENUM;

        Model model() {
            switch (this) {
                case NO_LCG:
                    return new Model("no lcg");
                case LCG:
                    return new Model("lcg", SettingsBuilder.init().setLCG(true));
                default:
                    return new Model("lcg enum", SettingsBuilder.init().setLCG(true)
                            .setEnumeratedDomainSizeThresholdWithLcg(Integer.MAX_VALUE));
            }
        }
    }

    // ************************************************************************************
    // SETTINGS AND FACTORY
    // ************************************************************************************

    @Test(groups = "1s", timeOut = 60000)
    public void testSettings() {
        Assert.assertEquals(SettingsBuilder.init().getEnumeratedDomainSizeThresholdWithLcg(), 1000);
        Assert.assertEquals(SettingsBuilder.init().build().getEnumeratedDomainSizeThresholdWithLcg(), 1000);
        Assert.assertEquals(SettingsBuilder.init().getEnumeratedDomainSizeThreshold(), 1 << 16);
        Assert.assertEquals(SettingsBuilder.init().setEnumeratedDomainSizeThresholdWithLcg(16).build()
                .getEnumeratedDomainSizeThresholdWithLcg(), 16);
        Properties props = new Properties();
        props.setProperty("enumeratedDomainSizeThresholdWithLcg", "50");
        Assert.assertEquals(SettingsBuilder.init().fromProperties(props).getEnumeratedDomainSizeThresholdWithLcg(), 50);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testDomainTypeWithoutLcg() {
        Model model = Conf.NO_LCG.model();
        Assert.assertTrue(model.intVar("x", 0, 999).hasEnumeratedDomain());
        Assert.assertTrue(model.intVar("x", 0, (1 << 16) - 2).hasEnumeratedDomain());
        Assert.assertFalse(model.intVar("x", 0, (1 << 16) - 1).hasEnumeratedDomain());
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testDomainTypeWithLcg() {
        Model model = Conf.LCG.model();
        // bounded from 1000 values
        Assert.assertTrue(model.intVar("x", 0, 998).hasEnumeratedDomain());
        Assert.assertFalse(model.intVar("x", 0, 999).hasEnumeratedDomain());
        Assert.assertFalse(model.intVar(-500, 500).hasEnumeratedDomain());
        Assert.assertTrue(model.intVar(-5, 5).hasEnumeratedDomain());
        for (IntVar v : model.intVarArray("a", 3, 0, 1999)) {
            Assert.assertFalse(v.hasEnumeratedDomain());
        }
        for (IntVar v : ArrayUtils.flatten(model.intVarMatrix("m", 2, 2, 0, 1999))) {
            Assert.assertFalse(v.hasEnumeratedDomain());
        }
        // explicit choices are kept
        Assert.assertTrue(model.intVar("x", 0, 1999, false).hasEnumeratedDomain());
        Assert.assertTrue(model.intVarArray("a", 2, 0, 1999, false)[0].hasEnumeratedDomain());
        Assert.assertTrue(model.intVar("x", new int[]{0, 5, 1999}).hasEnumeratedDomain());
        Assert.assertFalse(model.intVar("x", 0, 10, true).hasEnumeratedDomain());
        // maximum threshold: enumerated, as before
        Model enumModel = Conf.LCG_ENUM.model();
        Assert.assertTrue(enumModel.intVar("x", 0, 1999).hasEnumeratedDomain());
        Assert.assertTrue(enumModel.intVar("x", 0, 99_999).hasEnumeratedDomain());
    }

    // ************************************************************************************
    // RANDOM MODELS WITH LARGE DOMAINS
    // ************************************************************************************

    private static final int D = 1500;

    /**
     * A random model over four integer variables of domain [0, D-1] (bounded with LCG and the default threshold)
     * and two booleans, built from a seed. The integer variables are created by {@code intVar(name, lb, ub)}.
     * Holes in the domains (!=), table, allDifferent, conditional linear constraints and an {@code isEq} view
     * are involved. x0 and x1 range over a few tuples and x2, x3 are functions of them, so that solutions can be
     * enumerated by brute force.
     */
    private static final class RandomModel {
        final Model model;
        final IntVar[] x = new IntVar[4];
        final BoolVar[] b = new BoolVar[2];
        final IntVar obj;
        final int[][] tuples;
        final int c2;
        final int s3;
        final List<Predicate<int[]>> checks = new ArrayList<>();
        final int[] objCoeffs;

        RandomModel(Conf conf, long seed) {
            java.util.Random rnd = new java.util.Random(seed);
            model = conf.model();
            for (int i = 0; i < 4; i++) {
                x[i] = model.intVar("x" + i, 0, D - 1);
            }
            b[0] = model.boolVar("b0");
            b[1] = model.boolVar("b1");
            // values: v[0..3] = x, v[4..5] = b
            tuples = new int[12][];
            Tuples t = new Tuples(true);
            for (int i = 0; i < tuples.length; i++) {
                tuples[i] = new int[]{rnd.nextInt(D), rnd.nextInt(D)};
                t.add(tuples[i]);
            }
            model.table(new IntVar[]{x[0], x[1]}, t).post();
            // x2 = x0 + c2, x3 = s3 - x1
            c2 = rnd.nextInt(401) - 200;
            s3 = D / 2 + rnd.nextInt(D);
            model.arithm(x[2], "-", x[0], "=", c2).post();
            model.arithm(x[3], "+", x[1], "=", s3).post();
            // holes
            int v0 = tuples[rnd.nextInt(tuples.length)][0];
            model.arithm(x[0], "!=", v0).post();
            checks.add(v -> v[0] != v0);
            model.arithm(x[2], "!=", x[3]).post();
            checks.add(v -> v[2] != v[3]);
            model.allDifferent(x).post();
            checks.add(v -> v[0] != v[1] && v[0] != v[2] && v[0] != v[3] && v[1] != v[2] && v[1] != v[3]);
            // conditional linear constraints
            int[] coeffs = {1 + rnd.nextInt(3), -1 - rnd.nextInt(3), 1 + rnd.nextInt(3), 1};
            int c = rnd.nextInt(2 * D);
            model.ifThen(b[0], model.scalar(x, coeffs, "<=", c));
            checks.add(v -> v[4] == 0 || coeffs[0] * v[0] + coeffs[1] * v[1] + coeffs[2] * v[2] + v[3] <= c);
            model.ifThen(b[1], model.arithm(x[0], ">", x[3]));
            checks.add(v -> v[5] == 0 || v[0] > v[3]);
            int w = tuples[rnd.nextInt(tuples.length)][0] + c2;
            model.ifThen(b[1].not(), model.arithm(x[2], "!=", w));
            checks.add(v -> v[5] == 1 || v[2] != w);
            // isEq: x1 = t1 => b0
            int t1 = tuples[rnd.nextInt(tuples.length)][1];
            model.arithm(model.isEq(x[1], t1), "<=", b[0]).post();
            checks.add(v -> v[1] != t1 || v[4] == 1);
            // objective
            objCoeffs = new int[]{rnd.nextInt(7) - 3, rnd.nextInt(7) - 3, rnd.nextInt(7) - 3, rnd.nextInt(7) - 3,
                    rnd.nextInt(2001) - 1000, rnd.nextInt(2001) - 1000};
            obj = model.intVar("obj", -100_000, 100_000);
            model.scalar(vars(), objCoeffs, "=", obj).post();
        }

        IntVar[] vars() {
            return ArrayUtils.append(x, b);
        }

        /**
         * @return the number of solutions and the best objective value (Integer.MIN_VALUE if none)
         */
        long[] bruteForce() {
            long count = 0;
            long best = Integer.MIN_VALUE;
            for (int[] t : tuples) {
                int[] v = new int[6];
                v[0] = t[0];
                v[1] = t[1];
                v[2] = t[0] + c2;
                v[3] = s3 - t[1];
                if (v[2] < 0 || v[2] >= D || v[3] < 0 || v[3] >= D) {
                    continue;
                }
                for (int bb = 0; bb < 4; bb++) {
                    v[4] = bb & 1;
                    v[5] = bb >> 1;
                    if (checks.stream().allMatch(p -> p.test(v))) {
                        count++;
                        long o = 0;
                        for (int i = 0; i < 6; i++) {
                            o += (long) objCoeffs[i] * v[i];
                        }
                        best = Math.max(best, o);
                    }
                }
            }
            return new long[]{count, best};
        }

        /**
         * Without seed: default search. Otherwise, random variable selection and bound splits
         * (= decisions on bounded variables cannot be explained with LCG).
         */
        void setSearch(long seed, boolean defaultSearch) {
            if (!defaultSearch) {
                model.getSolver().setSearch(Search.intVarSearch(new Random<>(seed), new IntDomainMin(),
                        DecisionOperatorFactory.makeIntSplit(), vars()));
            }
        }
    }

    @DataProvider
    public static Object[][] confs() {
        List<Object[]> params = new ArrayList<>();
        for (Conf conf : Conf.values()) {
            for (boolean defaultSearch : new boolean[]{true, false}) {
                for (long seed = 0; seed < 30; seed++) {
                    params.add(new Object[]{conf, defaultSearch, seed});
                }
            }
        }
        return params.toArray(new Object[0][]);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "confs")
    public void testEnumeration(Conf conf, boolean defaultSearch, long seed) {
        RandomModel rm = new RandomModel(conf, seed);
        if (conf == Conf.LCG) {
            for (IntVar v : rm.x) {
                Assert.assertFalse(v.hasEnumeratedDomain());
            }
        } else {
            for (IntVar v : rm.x) {
                Assert.assertTrue(v.hasEnumeratedDomain());
            }
        }
        rm.setSearch(seed, defaultSearch);
        Solver solver = rm.model.getSolver();
        while (solver.solve()) {
            int[] v = new int[6];
            for (int i = 0; i < 6; i++) {
                v[i] = rm.vars()[i].getValue();
            }
            Assert.assertTrue(rm.checks.stream().allMatch(p -> p.test(v)), conf + ", seed=" + seed);
        }
        Assert.assertEquals(solver.getSolutionCount(), rm.bruteForce()[0], conf + ", seed=" + seed);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "confs")
    public void testOptimization(Conf conf, boolean defaultSearch, long seed) {
        RandomModel rm = new RandomModel(conf, seed);
        rm.setSearch(seed, defaultSearch);
        Solution s = rm.model.getSolver().findOptimalSolution(rm.obj, true);
        long expected = rm.bruteForce()[1];
        Assert.assertEquals(s == null ? Integer.MIN_VALUE : s.getIntVal(rm.obj), expected, conf + ", seed=" + seed);
    }
}
