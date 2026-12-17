/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.presolve;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Tests the removal of dominated variables in min and max ({@link MinMaxPresolve#undominated(IntVar[], boolean)}),
 * through {@code min/max(IntVar, IntVar[])} and {@code min/max(String, IntVar[])},
 * against a brute force enumeration, with and without LCG.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class MinMaxPresolveTest {

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testUndominated() {
        Model model = new Model();
        IntVar a = model.intVar("a", 0, 3);
        IntVar b = model.intVar("b", 4, 6);
        IntVar c = model.intVar("c", 2, 4);
        IntVar d = model.intVar("d", 5, 9);
        // max: largest lower bound 5 (d); a and c have an upper bound <= 5, not b
        Assert.assertEquals(MinMaxPresolve.undominated(new IntVar[]{a, b, c, d}, true), new IntVar[]{b, d});
        // max: largest lower bound 4 (b); a is removed, c has the upper bound 4 and is removed too
        Assert.assertEquals(MinMaxPresolve.undominated(new IntVar[]{a, b, c}, true), new IntVar[]{b});
        // min: smallest upper bound 3 (a); b and d have a lower bound >= 3, not c
        Assert.assertEquals(MinMaxPresolve.undominated(new IntVar[]{a, b, c, d}, false), new IntVar[]{a, c});
        // ties: two equal constants, the first one is kept
        IntVar five = model.intVar(5);
        IntVar five2 = model.intVar("five", 5);
        Assert.assertEquals(MinMaxPresolve.undominated(new IntVar[]{five, five2}, true), new IntVar[]{five});
        // ties: a constant is dominated by a variable of the same lower bound (max) / upper bound (min)
        IntVar zero = model.intVar(0);
        IntVar one = model.intVar(1);
        IntVar bool = model.boolVar("bool");
        Assert.assertEquals(MinMaxPresolve.undominated(new IntVar[]{zero, bool}, true), new IntVar[]{bool});
        Assert.assertEquals(MinMaxPresolve.undominated(new IntVar[]{one, bool, one}, false), new IntVar[]{bool});
                // nothing removed: same array
        IntVar[] none = {a, c};
        Assert.assertSame(MinMaxPresolve.undominated(none, true), none);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testResultVariable() {
        Model model = new Model();
        IntVar a = model.intVar("a", 0, 3);
        IntVar b = model.intVar("b", 4, 6);
        IntVar c = model.intVar("c", 1, 5);
        // a single undominated variable is returned
        Assert.assertSame(model.max("m", new IntVar[]{a, b}), b);
        Assert.assertSame(model.min("m", a, b), a);
        // exact bounds: max in [4, 6], min in [0, 3]
        IntVar max = model.max("max", new IntVar[]{a, b, c});
        Assert.assertEquals(max.getName(), "max");
        Assert.assertEquals(new int[]{max.getLB(), max.getUB()}, new int[]{4, 6});
        IntVar min = model.min("min", a, b, c);
        Assert.assertEquals(new int[]{min.getLB(), min.getUB()}, new int[]{0, 3});
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testExpressionAndTernary() throws ContradictionException {
        Model model = new Model("m", SettingsBuilder.init().setLCG(true));
        IntVar x = model.intVar("x", 6, 9);
        IntVar y = model.intVar("y", 0, 5);
        // y is dominated: the expression is x itself
        Assert.assertSame(x.max(y).intVar(), x);
        Assert.assertSame(x.min(y, model.intVar(7)).intVar(), y);
        // ternary form: same presolve as the n-ary one
        BoolVar a = model.boolVar("a");
        BoolVar b = model.boolVar("b");
        BoolVar t = model.boolVar("t");
        Constraint c1 = model.max(t, a, b);
        Constraint c2 = model.min(model.boolVar("u"), new BoolVar[]{a, b});
        c1.post();
        c2.post();
        model.getSolver().propagate();
        Assert.assertTrue(c1.isDecomposed() && c1.getPropagator(0).isStateLess(), "clauses with LCG");
        Assert.assertTrue(c2.isDecomposed() && c2.getPropagator(0).isStateLess(), "clauses with LCG");
        // the constant 10 dominates x: z = 10
        Assert.assertEquals(model.max(model.intVar("z", 0, 20), x, model.intVar(10)).getName(), "ARITHM");
    }

    /**
     * @return the variable of the expression max(vars) or min(vars), with a binary expression for two variables
     */
    private static IntVar expression(IntVar[] vars, boolean max) {
        if (vars.length == 1) {
            return vars[0];
        }
        ArExpression e;
        if (vars.length == 2) {
            e = max ? vars[0].max(vars[1]) : vars[0].min(vars[1]);
        } else {
            IntVar[] others = Arrays.copyOfRange(vars, 1, vars.length);
            e = max ? vars[0].max(others) : vars[0].min(others);
        }
        return e.intVar();
    }

    @DataProvider
    public static Object[][] lcgSeeds() {
        List<Object[]> params = new ArrayList<>();
        for (boolean lcg : new boolean[]{false, true}) {
            for (long seed = 0; seed < 200; seed++) {
                params.add(new Object[]{lcg, seed});
            }
        }
        return params.toArray(new Object[0][]);
    }

    /**
     * Random variables of small overlapping domains (some fixed, some binary),
     * target = max(vars) or min(vars), as a constraint or as a result variable.
     */
    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcgSeeds")
    public void testRandom(boolean lcg, long seed) {
        Random rnd = new Random(seed);
        Model model = new Model("m", SettingsBuilder.init().setLCG(lcg));
        int n = 1 + rnd.nextInt(4);
        IntVar[] vars = new IntVar[n];
        for (int i = 0; i < n; i++) {
            int lb = rnd.nextInt(5) - 1;
            int ub = lb + (rnd.nextInt(4) == 0 ? 0 : rnd.nextInt(3));
            vars[i] = model.intVar("x" + i, lb, ub);
        }
        boolean max = rnd.nextBoolean();
        // 0: constraint, 1: result variable, 2: expression, 3: ternary constraint (two variables)
        int form = rnd.nextInt(4);
        if (form == 3 && n != 2) {
            form = 0;
        }
        IntVar target;
        if (form == 1) {
            target = max ? model.max("t", vars) : model.min("t", vars);
        } else if (form == 2) {
            target = expression(vars, max);
        } else if (form == 3) {
            target = model.intVar("t", -1, 4);
            (max ? model.max(target, vars[0], vars[1]) : model.min(target, vars[0], vars[1])).post();
        } else {
            target = model.intVar("t", -1, 4);
            (max ? model.max(target, vars) : model.min(target, vars)).post();
        }
        List<IntVar> decision = new ArrayList<>(List.of(vars));
        if (!decision.contains(target)) {
            decision.add(target);
        }
        model.getSolver().setSearch(Search.inputOrderLBSearch(decision.toArray(new IntVar[0])));
        while (model.getSolver().solve()) {
            int m = max ? Integer.MIN_VALUE : Integer.MAX_VALUE;
            for (IntVar v : vars) {
                m = max ? Math.max(m, v.getValue()) : Math.min(m, v.getValue());
            }
            Assert.assertEquals(target.getValue(), m, "seed=" + seed);
        }
        // brute force: every assignment of vars, the target is determined
        // (for a constraint, it must also be in [-1, 4], which always holds here)
        long expected = 1;
        for (IntVar v : vars) {
            expected *= v.getUB() - v.getLB() + 1;
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), expected, "lcg=" + lcg + ", seed=" + seed);
    }

    /**
     * {@code max/min(BoolVar, BoolVar[])} with boolean variables, negations and constants, with and without LCG:
     * every assignment of the booleans is a solution, where t is the maximum (resp. minimum).
     */
    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcgSeeds")
    public void testRandomBool(boolean lcg, long seed) {
        Random rnd = new Random(seed);
        Model model = new Model("m", SettingsBuilder.init().setLCG(lcg));
        BoolVar[] b = model.boolVarArray("b", 3);
        int n = 1 + rnd.nextInt(5);
        BoolVar[] vars = new BoolVar[n];
        for (int i = 0; i < n; i++) {
            int k = rnd.nextInt(4);
            int j = rnd.nextInt(b.length);
            if (k < 2) {
                vars[i] = b[j];
            } else if (k == 2) {
                vars[i] = b[j].not();
            } else {
                vars[i] = model.boolVar(rnd.nextBoolean());
            }
        }
        boolean max = rnd.nextBoolean();
        BoolVar t = model.boolVar("t");
        (max ? model.max(t, vars) : model.min(t, vars)).post();
        model.getSolver().setSearch(Search.inputOrderLBSearch(b));
        while (model.getSolver().solve()) {
            int m = max ? 0 : 1;
            for (BoolVar v : vars) {
                m = max ? Math.max(m, v.getValue()) : Math.min(m, v.getValue());
            }
            Assert.assertEquals(t.getValue(), m, "lcg=" + lcg + ", seed=" + seed);
        }
        // every assignment of b, t is determined
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1L << b.length, "lcg=" + lcg + ", seed=" + seed);
    }
}
