/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary.sum;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.ConstraintsName;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.Random;

import static org.chocosolver.solver.search.strategy.Search.inputOrderLBSearch;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Linear constraints whose coefficients share a common divisor g are divided by g when posted
 * (e.g., 2.x + 2.y <= 31 is x + y <= 15).
 *
 * @author Jean-Guillaume Fages
 */
public class ScalarGcdTest {

    private static final String[] OPS = {"=", "!=", "<", "<=", ">", ">="};

    private static Model lcgModel() {
        return new Model(SettingsBuilder.init().setLCG(true).setEnableTableSubstitution(true));
    }

    /**
     * 2.(b1 + ... + b156) <= 30 is b1 + ... + b156 <= 15. Before the normalization, each partial sum of the
     * decomposition was turned into a table, then into clauses with LCG: 1,376,736 clauses.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testNoTableBlowUpWithLcg() {
        Model model = lcgModel();
        BoolVar[] b = model.boolVarArray("b", 156);
        int[] w = new int[156];
        Arrays.fill(w, 2);
        model.scalar(b, w, "<=", 30).post();
        assertEquals(model.getSolver().getSat().nClauses(), 0);
        for (int i = 0; i < 15; i++) {
            model.arithm(b[i], "=", 1).post();
        }
        assertTrue(model.getSolver().solve());
    }

    /**
     * The partial sums of the decomposition group the variables by coefficient, and are divided by the gcd of
     * their coefficients: 60 x 2 + 40 x 4 gives sums only, and no table even when table substitution is enabled.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testDecompositionGroupsCoefficients() {
        Model model = new Model(SettingsBuilder.init().setEnableTableSubstitution(true));
        BoolVar[] b = model.boolVarArray("b", 100);
        int[] w = new int[100];
        for (int i = 0; i < 100; i++) {
            w[i] = i % 5 < 3 ? 2 : 4; // mixed order
        }
        model.scalar(b, w, "<=", 60).post();
        for (Constraint c : model.getCstrs()) {
            assertEquals(c.getName(), ConstraintsName.SUM, c.toString());
        }
        model.getSolver().setSearch(inputOrderLBSearch(b));
        while (model.getSolver().solve()) {
            int s = 0;
            for (int i = 0; i < 100; i++) {
                s += w[i] * b[i].getValue();
            }
            assertTrue(s <= 60);
            if (model.getSolver().getSolutionCount() == 1000) {
                break;
            }
        }
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testBoundIsRoundedDown(boolean lcg) {
        Model model = new Model(SettingsBuilder.init().setLCG(lcg).setEnableTableSubstitution(true));
        BoolVar[] b = model.boolVarArray("b", 156);
        int[] w = new int[156];
        Arrays.fill(w, 2);
        model.scalar(b, w, "<=", 31).post(); // floor(31 / 2) = 15
        for (int i = 0; i < 16; i++) {
            model.arithm(b[i], "=", 1).post();
        }
        assertFalse(model.getSolver().solve());
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testNonDivisibleEqualityAndDisequality(boolean lcg) {
        for (String op : new String[]{"=", "!="}) {
            Model model = new Model(SettingsBuilder.init().setLCG(lcg));
            IntVar x = model.intVar("x", -5, 5, false);
            IntVar y = model.intVar("y", -5, 5, false);
            model.scalar(new IntVar[]{x, y}, new int[]{3, 6}, op, 10).post();
            model.getSolver().setSearch(inputOrderLBSearch(x, y));
            assertEquals(model.getSolver().findAllSolutions().size(), op.equals("=") ? 0 : 121, op);
        }
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testNonDivisibleReified(boolean lcg) {
        for (String op : new String[]{"=", "!="}) {
            Model model = new Model(SettingsBuilder.init().setLCG(lcg));
            IntVar x = model.intVar("x", -2, 2, false);
            IntVar y = model.intVar("y", -2, 2, false);
            BoolVar r = model.scalar(new IntVar[]{x, y}, new int[]{3, 6}, op, 10).reify();
            model.getSolver().setSearch(inputOrderLBSearch(x, y, r));
            int n = 0;
            while (model.getSolver().solve()) {
                assertEquals(r.getValue(), op.equals("=") ? 0 : 1, op);
                n++;
            }
            assertEquals(n, 25, op);
        }
    }

    /**
     * Small random instances, compared with brute force: every operator, coefficients in {+-2, +-4, +-6} or
     * {+-3, +-6, +-9}, constants divisible or not by the gcd, boolean and integer variables, a repeated variable,
     * with and without LCG, posted and reified, decomposed into partial sums or not.
     */
    @Test(groups = "1s", timeOut = 120000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testEquivalenceWithBruteForce(boolean lcg) {
        Random rnd = new Random(0);
        int[][] bases = {{2, 4, 6}, {3, 6, 9}};
        for (int it = 0; it < 120; it++) {
            int n = 3 + rnd.nextInt(4);
            int[] base = bases[it % 2];
            int[] coeffs = new int[n];
            int[][] doms = new int[n][];
            for (int i = 0; i < n; i++) {
                coeffs[i] = base[rnd.nextInt(3)] * (rnd.nextBoolean() ? 1 : -1);
                doms[i] = rnd.nextBoolean() ? new int[]{0, 1} : new int[]{-1 - rnd.nextInt(2), 1 + rnd.nextInt(2)};
            }
            boolean repeat = rnd.nextInt(4) == 0;
            int cst = rnd.nextInt(21) - 10;
            String op = OPS[it % OPS.length];
            boolean reify = it % 3 == 0;
            int minCard = (it / 2) % 2 == 0 ? 2 : 50;
            check(lcg, coeffs, doms, repeat, op, cst, reify, minCard, it);
        }
    }

    private static void check(boolean lcg, int[] coeffs, int[][] doms, boolean repeat, String op, int cst,
                              boolean reify, int minCard, int it) {
        int n = coeffs.length;
        Model model = new Model(SettingsBuilder.init().setLCG(lcg).setEnableTableSubstitution(true)
                .setMinCardinalityForSumDecomposition(minCard));
        IntVar[] vars = new IntVar[n];
        for (int i = 0; i < n; i++) {
            vars[i] = doms[i][0] == 0 && doms[i][1] == 1
                    ? model.boolVar("v" + i)
                    : model.intVar("v" + i, doms[i][0], doms[i][1], false);
        }
        IntVar[] svars = vars.clone();
        if (repeat) {
            svars[n - 1] = vars[0]; // vars[n - 1] is left free
        }
        Constraint c = model.scalar(svars, coeffs, op, cst);
        BoolVar r = null;
        if (reify) {
            r = c.reify();
        } else {
            c.post();
        }
        IntVar[] dec = reify ? Arrays.copyOf(vars, n + 1) : vars;
        if (reify) {
            dec[n] = r;
        }
        Solver solver = model.getSolver();
        solver.setSearch(inputOrderLBSearch(dec));
        String msg = "it=" + it + ", lcg=" + lcg + ", " + Arrays.toString(coeffs) + " " + op + " " + cst
                + ", repeat=" + repeat + ", reify=" + reify + ", minCard=" + minCard;
        long count = 0;
        while (solver.solve()) {
            long sum = 0;
            for (int i = 0; i < n; i++) {
                sum += (long) coeffs[i] * svars[i].getValue();
            }
            boolean sat = holds(sum, op, cst);
            if (reify) {
                assertEquals(r.getValue() == 1, sat, msg);
            } else {
                assertTrue(sat, msg);
            }
            count++;
        }
        assertEquals(count, reify ? total(doms) : bruteForce(coeffs, doms, repeat, op, cst), msg);
    }

    private static long total(int[][] doms) {
        long t = 1;
        for (int[] d : doms) {
            t *= d[1] - d[0] + 1;
        }
        return t;
    }

    private static long bruteForce(int[] coeffs, int[][] doms, boolean repeat, String op, int cst) {
        int n = coeffs.length;
        int[] val = new int[n];
        for (int i = 0; i < n; i++) {
            val[i] = doms[i][0];
        }
        long count = 0;
        while (true) {
            long sum = 0;
            for (int i = 0; i < n; i++) {
                sum += (long) coeffs[i] * val[repeat && i == n - 1 ? 0 : i];
            }
            if (holds(sum, op, cst)) {
                count++;
            }
            int i = 0;
            while (i < n && val[i] == doms[i][1]) {
                val[i] = doms[i][0];
                i++;
            }
            if (i == n) {
                return count;
            }
            val[i]++;
        }
    }

    private static boolean holds(long sum, String op, int cst) {
        switch (op) {
            case "=":
                return sum == cst;
            case "!=":
                return sum != cst;
            case "<":
                return sum < cst;
            case "<=":
                return sum <= cst;
            case ">":
                return sum > cst;
            default:
                return sum >= cst;
        }
    }
}
