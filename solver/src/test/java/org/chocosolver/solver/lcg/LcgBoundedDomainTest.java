/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.lcg;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.assignments.DecisionOperatorFactory;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMin;
import org.chocosolver.solver.search.strategy.selectors.variables.Random;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import org.chocosolver.solver.variables.view.integer.IntAffineView;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * With LCG, a bounded integer variable has no equality literal. These tests check that the constraints whose
 * clauses or explanations use equality literals accept bounded variables: same number of solutions
 * with and without LCG, and as a brute force enumeration.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class LcgBoundedDomainTest {

    /**
     * Counts the solutions of a model built on bounded variables, with a random variable selection and
     * bound splits (= decisions on bounded variables cannot be explained with LCG).
     */
    private static long count(boolean lcg, long seed, Function<Model, IntVar[]> builder) {
        Model model = new Model(lcg ? "lcg" : "no lcg", SettingsBuilder.init().setLCG(lcg));
        IntVar[] vars = builder.apply(model);
        model.getSolver().setSearch(Search.intVarSearch(new Random<>(seed), new IntDomainMin(),
                DecisionOperatorFactory.makeIntSplit(), vars));
        while (model.getSolver().solve()) ;
        return model.getSolver().getSolutionCount();
    }

    private static void compare(long seed, long expected, Function<Model, IntVar[]> builder) {
        Assert.assertEquals(count(false, seed, builder), expected, "no lcg, seed=" + seed);
        Assert.assertEquals(count(true, seed, builder), expected, "lcg, seed=" + seed);
    }

    private static IntVar bounded(Model m, String name, int lb, int ub) {
        IntVar v = m.intVar(name, lb, ub, true);
        Assert.assertFalse(v.hasEnumeratedDomain());
        return v;
    }

    private static IntVar[] bounded(Model m, String name, int size, int lb, int ub) {
        IntVar[] vars = new IntVar[size];
        for (int i = 0; i < size; i++) {
            vars[i] = bounded(m, name + i, lb, ub);
        }
        return vars;
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testTable(int seed) {
        // all pairs (x, y) of [0, 5]^2 with x + y in {3, 7}: 8 pairs, 6 with x != 2
        compare(seed, 6, m -> {
            IntVar x = bounded(m, "x", 0, 5);
            IntVar y = bounded(m, "y", 0, 5);
            Tuples t = new Tuples(true);
            for (int i = 0; i <= 5; i++) {
                for (int j = 0; j <= 5; j++) {
                    if (i + j == 3 || i + j == 7) {
                        t.add(i, j);
                    }
                }
            }
            m.table(x, y, t).post();
            m.arithm(x, "!=", 2).post();
            return new IntVar[]{x, y};
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testNaryTable(int seed) {
        long expected = 0;
        Tuples t = new Tuples(true);
        for (int i = 0; i <= 3; i++) {
            for (int j = 0; j <= 3; j++) {
                for (int k = 0; k <= 3; k++) {
                    if ((i + 2 * j + k) % 3 == 0) {
                        t.add(i, j, k);
                        if (i != j) {
                            expected++;
                        }
                    }
                }
            }
        }
        compare(seed, expected, m -> {
            IntVar[] x = bounded(m, "x", 3, 0, 3);
            m.table(x, t).post();
            m.arithm(x[0], "!=", x[1]).post();
            return x;
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testElement(int seed) {
        int[] table = {4, 1, 3, 1, 0, 2};
        // y = table[i] and y != 1: 4 solutions
        compare(seed, 4, m -> {
            IntVar i = bounded(m, "i", 0, 5);
            IntVar y = bounded(m, "y", 0, 4);
            m.element(y, table, i).post();
            m.arithm(y, "!=", 1).post();
            return new IntVar[]{i, y};
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testElementOfVariables(int seed) {
        // y = t[i], with i bounded: 5 values of i, t[i] = y
        long expected = 0;
        for (int i = 0; i < 5; i++) {
            for (int[] tv : allTuples(5, 3)) {
                if (tv[i] == 1) {
                    expected++;
                }
            }
        }
        compare(seed, expected, m -> {
            IntVar[] t = m.intVarArray("t", 5, 0, 2, false);
            IntVar i = bounded(m, "i", 0, 4);
            IntVar y = m.intVar("y", 1);
            m.element(y, t, i, 0).post();
            return ArrayUtils.append(t, new IntVar[]{i});
        });
    }

    private static int[][] allTuples(int n, int d) {
        int nb = (int) Math.pow(d, n);
        int[][] res = new int[nb][n];
        for (int k = 0; k < nb; k++) {
            int c = k;
            for (int i = 0; i < n; i++) {
                res[k][i] = c % d;
                c /= d;
            }
        }
        return res;
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testIsEq(int seed) {
        // b <=> x = 2, b <=> y != 1
        long expected = 0;
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) {
                if ((x == 2) == (y != 1)) {
                    expected++;
                }
            }
        }
        compare(seed, expected, m -> {
            IntVar x = bounded(m, "x", 0, 4);
            IntVar y = bounded(m, "y", 0, 4);
            m.arithm(m.isEq(x, 2), "=", m.isNeq(y, 1)).post();
            return new IntVar[]{x, y};
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testIsEqOverAffineView(int seed) {
        // the view 2.x claims holes; its literals are those of x, bounded
        long expected = 0;
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) {
                if ((2 * x == 4) == (y != 1) && (3 * y - 1 != 5 || x > 1)) {
                    expected++;
                }
            }
        }
        compare(seed, expected, m -> {
            IntVar x = bounded(m, "x", 0, 4);
            IntVar y = bounded(m, "y", 0, 4);
            m.arithm(m.isEq(m.intView(2, x, 0), 4), "=", m.isNeq(y, 1)).post();
            m.arithm(m.isEq(m.intView(3, y, -1), 5), "<=", m.isGeq(x, 2)).post();
            return new IntVar[]{x, y};
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testInverseChanneling(int seed) {
        // permutations of 5 elements
        compare(seed, 120, m -> {
            IntVar[] x = bounded(m, "x", 5, 0, 4);
            IntVar[] y = bounded(m, "y", 5, 0, 4);
            m.inverseChanneling(x, y).post();
            return ArrayUtils.append(x, y);
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testIntValuePrecedeChain(int seed) {
        // 4 variables in [0, 2], 1 precedes 2 (and 0 precedes 1 for the chain)
        long expected = 0;
        long expectedChain = 0;
        for (int[] v : allTuples(4, 3)) {
            boolean seen0 = false;
            boolean seen1 = false;
            boolean ok = true;
            boolean okChain = true;
            for (int a : v) {
                if (a == 2 && !seen1) {
                    ok = false;
                    okChain = false;
                }
                if (a == 1 && !seen0) {
                    okChain = false;
                }
                seen0 |= a == 0;
                seen1 |= a == 1;
            }
            expected += ok ? 1 : 0;
            expectedChain += okChain ? 1 : 0;
        }
        compare(seed, expected, m -> {
            IntVar[] x = bounded(m, "x", 4, 0, 2);
            m.intValuePrecedeChain(x, 1, 2).post();
            return x;
        });
        // LCG only: without LCG, PropIntValuePrecedeChain does not handle bounded domains
        // (interior value removals are ignored), which is out of the scope of these tests
        Assert.assertEquals(count(true, seed, m -> {
            IntVar[] x = bounded(m, "x", 4, 0, 2);
            m.intValuePrecedeChain(x, new int[]{0, 1, 2}).post();
            return x;
        }), expectedChain, "lcg, seed=" + seed);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testDiv(int seed) {
        long expected = 0;
        for (int x = -4; x <= 4; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -4; z <= 4; z++) {
                    if (y != 0 && x / y == z) {
                        expected++;
                    }
                }
            }
        }
        compare(seed, expected, m -> {
            IntVar x = bounded(m, "x", -4, 4);
            IntVar y = bounded(m, "y", -3, 3);
            IntVar z = bounded(m, "z", -4, 4);
            m.div(x, y, z).post();
            return new IntVar[]{x, y, z};
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "10"})
    public void testCumulativeBoundedDuration(int seed) {
        // 3 tasks, start in [0, 3], duration in [1, 2], height in [1, 2], capacity 2
        long expected = 0;
        for (int k = 0; k < (int) Math.pow(16, 3); k++) {
            int[] s = new int[3];
            int[] d = new int[3];
            int[] h = new int[3];
            int c = k;
            for (int i = 0; i < 3; i++) {
                s[i] = c % 4;
                d[i] = 1 + (c / 4) % 2;
                h[i] = 1 + (c / 8) % 2;
                c /= 16;
            }
            boolean ok = true;
            for (int t = 0; t < 6 && ok; t++) {
                int load = 0;
                for (int i = 0; i < 3; i++) {
                    if (s[i] <= t && t < s[i] + d[i]) {
                        load += h[i];
                    }
                }
                ok = load <= 2;
            }
            expected += ok ? 1 : 0;
        }
        compare(seed, expected, m -> {
            IntVar[] s = bounded(m, "s", 3, 0, 3);
            IntVar[] d = bounded(m, "d", 3, 1, 2);
            IntVar[] h = bounded(m, "h", 3, 1, 2);
            Task[] tasks = new Task[3];
            for (int i = 0; i < 3; i++) {
                tasks[i] = m.taskVar(s[i], d[i]);
            }
            m.cumulative(tasks, h, m.intVar(2)).post();
            return ArrayUtils.append(s, d, h);
        });
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testForbiddenTableOnBoundedVar() {
        Model model = new Model(SettingsBuilder.init().setLCG(true));
        IntVar x = model.intVar("x", 0, 99, true); // bounded domain -> IntVarLazyLit under LCG
        IntVar y = model.intVar("y", 0, 6);
        Tuples forbidden = new Tuples(false);
        forbidden.add(3, 2);
        model.table(x, y, forbidden).post();
        Assert.assertTrue(model.getSolver().solve());
        Assert.assertFalse(x.getValue() == 3 && y.getValue() == 2);
        while (model.getSolver().solve()) {
            Assert.assertFalse(x.getValue() == 3 && y.getValue() == 2);
        }
        // 100 * 7 pairs, one forbidden
        Assert.assertEquals(model.getSolver().getSolutionCount(), 699);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testElementOnBoundedIndex() {
        Model model = new Model(SettingsBuilder.init().setLCG(true));
        int[] table = new int[100];
        for (int i = 0; i < table.length; i++) {
            table[i] = i % 7;
        }
        IntVar index = model.intVar("index", 0, 99, true); // bounded domain -> IntVarLazyLit under LCG
        IntVar value = model.intVar("value", 0, 6);
        model.element(value, table, index, 0).post();
        Assert.assertTrue(model.getSolver().solve());
        Assert.assertEquals(value.getValue(), table[index.getValue()]);
        while (model.getSolver().solve()) {
            Assert.assertEquals(value.getValue(), table[index.getValue()]);
        }
        // one solution per index
        Assert.assertEquals(model.getSolver().getSolutionCount(), 100);
    }

    /**
     * As with FlatZinc (#1286): all-constant table of variables, index given as an offset view over a bounded variable.
     */
    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testElementOnBoundedIndexView() {
        for (boolean lcg : new boolean[]{false, true}) {
            Model model = new Model(SettingsBuilder.init().setLCG(lcg));
            IntVar[] table = new IntVar[100];
            for (int i = 0; i < table.length; i++) {
                table[i] = model.intVar(i % 7);
            }
            IntVar x = model.intVar("x", 0, 99, true);
            IntVar index = model.intView(1, x, 1); // values 1..100
            IntVar value = model.intVar("value", 0, 6);
            model.element(value, table, index, 1).post();
            model.arithm(value, "!=", 3).post();
            while (model.getSolver().solve()) {
                Assert.assertEquals(value.getValue(), x.getValue() % 7);
            }
            // indices whose value is 3: 3, 10, ..., 94 (14 of them)
            Assert.assertEquals(model.getSolver().getSolutionCount(), 86, "lcg=" + lcg);
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testAllowedTableRestrictsCopy() {
        Model model = new Model(SettingsBuilder.init().setLCG(true));
        IntVar x = model.intVar("x", 0, 99_999, true);
        IntVar y = model.intVar("y", 0, 6);
        Tuples allowed = new Tuples(true);
        allowed.add(5, 1);
        allowed.add(70_000, 2);
        allowed.add(70_000, 4);
        allowed.add(123_456, 3); // out of the bounds of x
        model.table(x, y, allowed).post();
        // the enumerated copy of x only holds the values of the tuples
        IntVar[] copies = Arrays.stream(model.retrieveIntVars(true))
                .filter(v -> v.getName().startsWith("ENUM_")).toArray(IntVar[]::new);
        Assert.assertEquals(copies.length, 1);
        Assert.assertEquals(copies[0].getDomainSize(), 2);
        while (model.getSolver().solve()) {
            Assert.assertTrue(x.getValue() == 5 && y.getValue() == 1 || x.getValue() == 70_000 && y.getValue() % 2 == 0);
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 3);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testTableWithUniversalValueOnBoundedVar() {
        Model model = new Model(SettingsBuilder.init().setLCG(true));
        IntVar x = model.intVar("x", 0, 99, true);
        IntVar y = model.intVar("y", 0, 6);
        Tuples allowed = new Tuples(-1); // allowed tuples, -1 is the universal value
        allowed.add(-1, 2); // any x with y = 2
        allowed.add(42, 5);
        model.table(x, y, allowed).post();
        while (model.getSolver().solve()) {
            Assert.assertTrue(y.getValue() == 2 || x.getValue() == 42 && y.getValue() == 5);
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 101);
    }

    // ************************************************************************************
    // TABLE SUBSTITUTION WITH A BOUNDED RESULT
    // ************************************************************************************

    /**
     * Enumerates the assignments of <i>x</i> and <i>y</i> (<i>y</i> may be null), with table substitution on,
     * checks that <i>z</i> is the expected value and counts the solutions.
     */
    private static long countWithTables(boolean lcg, Function<Model, IntVar[]> builder, ToIntFunction<int[]> expected) {
        Model model = new Model(lcg ? "lcg" : "no lcg",
                SettingsBuilder.init().setLCG(lcg).setEnableTableSubstitution(true));
        IntVar[] xyz = builder.apply(model);
        IntVar[] decision = xyz[1] == null ? new IntVar[]{xyz[0], xyz[2]} : xyz;
        model.getSolver().setSearch(Search.inputOrderLBSearch(decision));
        while (model.getSolver().solve()) {
            int[] v = {xyz[0].getValue(), xyz[1] == null ? 0 : xyz[1].getValue()};
            Assert.assertEquals(xyz[2].getValue(), expected.applyAsInt(v));
        }
        return model.getSolver().getSolutionCount();
    }

    /**
     * @return the number of assignments of x and y (dy may be null) such that f(x, y) is defined and in [dz[0], dz[1]]
     */
    private static long bruteForce(int[] dx, int[] dy, int[] dz, ToIntFunction<int[]> f, boolean yNotZero) {
        long count = 0;
        int ylb = dy == null ? 0 : dy[0];
        int yub = dy == null ? 0 : dy[1];
        for (int x = dx[0]; x <= dx[1]; x++) {
            for (int y = ylb; y <= yub; y++) {
                if (yNotZero && y == 0) {
                    continue;
                }
                int z = f.applyAsInt(new int[]{x, y});
                if (dz[0] <= z && z <= dz[1]) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testSquareExpression() {
        // x * x is a power constraint, whose bounds [0, 1764] would give a bounded result with LCG
        for (boolean lcg : new boolean[]{false, true}) {
            int[] dx = {0, 42};
            boolean withLcg = lcg;
            long n = countWithTables(lcg, m -> {
                IntVar x = m.intVar("x", dx[0], dx[1]);
                IntVar z = x.mul(x).intVar();
                // with LCG, the result is created over the reachable values (the 43 squares), otherwise over [0, 1764]
                Assert.assertEquals(z.getDomainSize(), withLcg ? 43 : 1765);
                return new IntVar[]{x, null, z};
            }, v -> v[0] * v[0]);
            Assert.assertEquals(n, 43, "lcg=" + lcg);
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testPowExponent3() {
        // with LCG, the table was the one of the square, whatever the exponent
        int[] dx = {-5, 12};
        int[] dz = {-100, 2000};
        long expected = bruteForce(dx, null, dz, v -> v[0] * v[0] * v[0], false);
        for (boolean lcg : new boolean[]{false, true}) {
            long n = countWithTables(lcg, m -> {
                IntVar x = m.intVar("x", dx[0], dx[1]);
                IntVar z = m.intVar("z", dz[0], dz[1], true);
                m.pow(x, 3, z).post();
                return new IntVar[]{x, null, z};
            }, v -> v[0] * v[0] * v[0]);
            Assert.assertEquals(n, expected, "lcg=" + lcg);
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testTablesWithBoundedResult() {
        int[] dx = {-6, 9};
        int[] dy = {-4, 5};
        int[] dz = {-12, 30};
        ToIntFunction<int[]> times = v -> v[0] * v[1];
        ToIntFunction<int[]> modXYZ = v -> v[0] % v[1];
        ToIntFunction<int[]> modXcZ = v -> v[0] % 4;
        long eTimes = bruteForce(dx, dy, dz, times, false);
        long eModXYZ = bruteForce(dx, dy, dz, modXYZ, true);
        long eModXcZ = bruteForce(dx, null, dz, modXcZ, false);
        for (boolean lcg : new boolean[]{false, true}) {
            Assert.assertEquals(countWithTables(lcg, m -> {
                IntVar[] xyz = {m.intVar("x", dx[0], dx[1]), m.intVar("y", dy[0], dy[1]),
                        m.intVar("z", dz[0], dz[1], true)};
                m.times(xyz[0], xyz[1], xyz[2]).post();
                return xyz;
            }, times), eTimes, "times, lcg=" + lcg);
            Assert.assertEquals(countWithTables(lcg, m -> {
                IntVar[] xyz = {m.intVar("x", dx[0], dx[1]), m.intVar("y", dy[0], dy[1]),
                        m.intVar("z", dz[0], dz[1], true)};
                m.mod(xyz[0], xyz[1], xyz[2]).post();
                return xyz;
            }, modXYZ), eModXYZ, "mod(X, Y, Z), lcg=" + lcg);
            Assert.assertEquals(countWithTables(lcg, m -> {
                IntVar x = m.intVar("x", dx[0], dx[1]);
                IntVar z = m.intVar("z", dz[0], dz[1], true);
                m.mod(x, 4, z).post();
                return new IntVar[]{x, null, z};
            }, modXcZ), eModXcZ, "mod(X, 4, Z), lcg=" + lcg);
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testTimesResultVariable() {
        for (boolean lcg : new boolean[]{false, true}) {
            for (boolean tables : new boolean[]{false, true}) {
                Model m = new Model(SettingsBuilder.init().setLCG(lcg).setEnableTableSubstitution(tables));
                IntVar x = m.intVar("x", -3, 4);
                IntVar y = m.intVar("y", 2, 5);
                IntVar z = m.times("z", x, y);
                if (tables) {
                    // the values reached by x * y
                    Assert.assertEquals(z.getDomainSize(), 23, "lcg=" + lcg);
                } else {
                    Assert.assertEquals(new int[]{z.getLB(), z.getUB()}, new int[]{-15, 20}, "lcg=" + lcg);
                }
                m.getSolver().setSearch(Search.inputOrderLBSearch(x, y, z));
                while (m.getSolver().solve()) {
                    Assert.assertEquals(z.getValue(), x.getValue() * y.getValue());
                }
                Assert.assertEquals(m.getSolver().getSolutionCount(), 32, "lcg=" + lcg + ", tables=" + tables);
            }
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testSquareResultVariable() {
        for (boolean lcg : new boolean[]{false, true}) {
            for (boolean tables : new boolean[]{false, true}) {
                Model m = new Model(SettingsBuilder.init().setLCG(lcg).setEnableTableSubstitution(tables));
                IntVar x = m.intVar("x", -3, 4);
                if (lcg && !tables) {
                    // with LCG, the power constraint needs a table
                    Assert.assertThrows(SolverException.class, () -> m.square("z", x));
                    continue;
                }
                IntVar z = m.square("z", x);
                IntVar sqr = x.sqr().intVar();
                Assert.assertEquals(new int[]{sqr.getLB(), sqr.getUB(), sqr.getDomainSize()},
                        new int[]{z.getLB(), z.getUB(), z.getDomainSize()});
                if (lcg && tables) {
                    // 0, 1, 4, 9, 16
                    Assert.assertEquals(z.getDomainSize(), 5, "lcg=" + lcg);
                } else {
                    Assert.assertEquals(new int[]{z.getLB(), z.getUB()}, new int[]{0, 16}, "lcg=" + lcg);
                }
                m.getSolver().setSearch(Search.inputOrderLBSearch(x, z));
                while (m.getSolver().solve()) {
                    Assert.assertEquals(z.getValue(), x.getValue() * x.getValue());
                }
                Assert.assertEquals(m.getSolver().getSolutionCount(), 8, "lcg=" + lcg + ", tables=" + tables);
            }
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testTimesByConstantIsView() {
        // with a constant factor, the result is an affine view: no table, no enumerated domain
        Model m = new Model(SettingsBuilder.init().setLCG(true).setEnableTableSubstitution(true));
        IntVar x = m.intVar("x", 0, 2000, false);
        IntVar z = m.times("z", x, m.intVar(3));
        Assert.assertTrue(z instanceof IntAffineView);
        Assert.assertSame(m.times("t", m.intVar(3), x), z);
        Assert.assertSame(m.times("u", x, m.intVar(1)), x);
        Assert.assertEquals(m.square("s", m.intVar(-4)).getValue(), 16);
        Assert.assertEquals(m.getNbCstrs(), 0);
    }
}
