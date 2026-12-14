/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.reification;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.ConstraintsName;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * Tests of {@code IReificationFactory#ifThen}, which half-reifies the constraint
 * ({@link Constraint#impliedBy(BoolVar)}) instead of fully reifying it.
 * Random models are solved with {@code ifThen} and with the former formulation,
 * {@code arithm(ifVar, "<=", thenCstr.reify())}, and both are compared to a brute force enumeration.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class IfThenTest {

    private static final String[] OPS = {"=", "!=", "<", "<=", ">", ">="};

    /**
     * How the implications of a random model are posted.
     */
    private enum Mode {
        /**
         * with {@code ifThen}
         */
        IF_THEN,
        /**
         * with the former full reification: {@code arithm(ifVar, "<=", thenCstr.reify())}
         */
        FULL_REIF
    }

    /**
     * A random model: its decision variables (bools then ints), the domains used by the brute force,
     * the implications as predicates over the values of the decision variables and an objective.
     */
    private static final class RandomModel {
        final Model model;
        final IntVar[] vars;
        final int[][] domains;
        final List<Predicate<int[]>> checks = new ArrayList<>();
        final int[] objCoeffs;
        final IntVar obj;
        // predicate of the last constraint built by randomConstraint
        private Predicate<int[]> lastCheck;

        RandomModel(long seed, Mode mode, boolean lcg) {
            Random rnd = new Random(seed);
            model = lcg ? new Model("ifThen", SettingsBuilder.init().setLCG(true)) : new Model("ifThen");
            int nb = 3;
            int ni = 3;
            BoolVar[] bools = new BoolVar[nb];
            domains = new int[nb + ni][];
            for (int i = 0; i < nb; i++) {
                switch (rnd.nextInt(6)) {
                    case 0: // constant 0
                        bools[i] = model.boolVar(false);
                        domains[i] = new int[]{0};
                        break;
                    case 1: // constant 1
                        bools[i] = model.boolVar(true);
                        domains[i] = new int[]{1};
                        break;
                    default: // free, may be fixed by a constraint once the implications are posted
                        bools[i] = model.boolVar("b" + i);
                        domains[i] = new int[]{0, 1};
                        break;
                }
            }
            IntVar[] ints = new IntVar[ni];
            ints[0] = model.intVar("x0", -1, 2, false);
            domains[nb] = new int[]{-1, 0, 1, 2};
            // LCG: no bounded domain, the random search makes equality decisions
            ints[1] = model.intVar("x1", 0, 3, !lcg && rnd.nextBoolean());
            domains[nb + 1] = new int[]{0, 1, 2, 3};
            ints[2] = model.intVar("x2", new int[]{-1, 1, 2});
            domains[nb + 2] = new int[]{-1, 1, 2};
            vars = ArrayUtils.append(bools, ints);

            int nbImp = 2 + rnd.nextInt(3);
            for (int k = 0; k < nbImp; k++) {
                Constraint thenCstr = randomConstraint(rnd, lcg, ints, nb);
                Predicate<int[]> thenCheck = lastCheck;
                // pre-reify the constraint before calling ifThen
                boolean preReified = rnd.nextInt(4) == 0;
                switch (rnd.nextInt(3)) {
                    case 0: { // ifVar is a boolean
                        int i = rnd.nextInt(nb);
                        postImplication(mode, bools[i], thenCstr, preReified);
                        checks.add(v -> v[i] == 0 || thenCheck.test(v));
                        break;
                    }
                    case 1: { // ifVar is a view: not(b)
                        int i = rnd.nextInt(nb);
                        postImplication(mode, bools[i].not(), thenCstr, preReified);
                        checks.add(v -> v[i] == 1 || thenCheck.test(v));
                        break;
                    }
                    default: { // ifThen(Constraint, Constraint)
                        int j = rnd.nextInt(ni);
                        String op = OPS[rnd.nextInt(OPS.length)];
                        int c = rnd.nextInt(4) - 1;
                        Constraint ifCstr = model.arithm(ints[j], op, c);
                        if (preReified) {
                            thenCstr.reify();
                        }
                        if (mode == Mode.IF_THEN) {
                            model.ifThen(ifCstr, thenCstr);
                        } else {
                            model.arithm(ifCstr.reify(), "<=", thenCstr.reify()).post();
                        }
                        checks.add(v -> !eval(v[nb + j], op, c) || thenCheck.test(v));
                        break;
                    }
                }
            }
            // fix some booleans once the implications are posted
            for (int i = 0; i < nb; i++) {
                if (!bools[i].isInstantiated() && rnd.nextInt(3) == 0) {
                    int val = rnd.nextInt(2);
                    model.arithm(bools[i], "=", val).post();
                    domains[i] = new int[]{val};
                }
            }
            objCoeffs = IntStream.range(0, vars.length).map(i -> rnd.nextInt(7) - 3).toArray();
            obj = model.intVar("obj", -100, 100);
            model.scalar(vars, objCoeffs, "=", obj).post();
        }

        private void postImplication(Mode mode, BoolVar ifVar, Constraint thenCstr, boolean preReified) {
            if (preReified) {
                thenCstr.reify();
            }
            if (mode == Mode.IF_THEN) {
                model.ifThen(ifVar, thenCstr);
            } else {
                model.arithm(ifVar, "<=", thenCstr.reify()).post();
            }
        }

        private Constraint randomConstraint(Random rnd, boolean lcg, IntVar[] ints, int nb) {
            int ni = ints.length;
            // table is decomposed with LCG, hence not reifiable
            int type = rnd.nextInt(lcg ? 4 : 5);
            String op = OPS[rnd.nextInt(OPS.length)];
            switch (type) {
                case 0: { // arithm(x, op, c)
                    int j = rnd.nextInt(ni);
                    int c = rnd.nextInt(4) - 1;
                    lastCheck = v -> eval(v[nb + j], op, c);
                    return model.arithm(ints[j], op, c);
                }
                case 1: { // arithm(x, op, y)
                    int j1 = rnd.nextInt(ni);
                    int j2 = (j1 + 1 + rnd.nextInt(ni - 1)) % ni;
                    lastCheck = v -> eval(v[nb + j1], op, v[nb + j2]);
                    return model.arithm(ints[j1], op, ints[j2]);
                }
                case 2: { // sum
                    int[] idx = subset(rnd, ni);
                    int c = rnd.nextInt(5) - 1;
                    lastCheck = v -> eval(Arrays.stream(idx).map(j -> v[nb + j]).sum(), op, c);
                    return model.sum(Arrays.stream(idx).mapToObj(j -> ints[j]).toArray(IntVar[]::new), op, c);
                }
                case 3: { // scalar or allDifferent
                    if (rnd.nextBoolean()) {
                        int[] idx = subset(rnd, ni);
                        int[] coeffs = Arrays.stream(idx).map(j -> rnd.nextBoolean() ? 1 + rnd.nextInt(2) : -1 - rnd.nextInt(2)).toArray();
                        int c = rnd.nextInt(5) - 2;
                        lastCheck = v -> {
                            int s = 0;
                            for (int t = 0; t < idx.length; t++) {
                                s += coeffs[t] * v[nb + idx[t]];
                            }
                            return eval(s, op, c);
                        };
                        return model.scalar(Arrays.stream(idx).mapToObj(j -> ints[j]).toArray(IntVar[]::new), coeffs, op, c);
                    } else {
                        int[] idx = subset(rnd, ni);
                        lastCheck = v -> Arrays.stream(idx).map(j -> v[nb + j]).distinct().count() == idx.length;
                        return model.allDifferent(Arrays.stream(idx).mapToObj(j -> ints[j]).toArray(IntVar[]::new));
                    }
                }
                default: { // table over two variables
                    int j1 = rnd.nextInt(ni);
                    int j2 = (j1 + 1 + rnd.nextInt(ni - 1)) % ni;
                    Tuples tuples = new Tuples(true);
                    List<int[]> allowed = new ArrayList<>();
                    for (int a = -1; a <= 3; a++) {
                        for (int b = -1; b <= 3; b++) {
                            if (rnd.nextInt(3) == 0) {
                                tuples.add(a, b);
                                allowed.add(new int[]{a, b});
                            }
                        }
                    }
                    lastCheck = v -> allowed.stream().anyMatch(t -> t[0] == v[nb + j1] && t[1] == v[nb + j2]);
                    return model.table(new IntVar[]{ints[j1], ints[j2]}, tuples);
                }
            }
        }

        /**
         * @return the number of solutions and the best objective value (Integer.MIN_VALUE if none), by brute force
         */
        long[] bruteForce() {
            long count = 0;
            long best = Integer.MIN_VALUE;
            int[] v = new int[vars.length];
            int[] pos = new int[vars.length];
            while (true) {
                for (int i = 0; i < v.length; i++) {
                    v[i] = domains[i][pos[i]];
                }
                if (checks.stream().allMatch(c -> c.test(v))) {
                    count++;
                    int o = 0;
                    for (int i = 0; i < v.length; i++) {
                        o += objCoeffs[i] * v[i];
                    }
                    best = Math.max(best, o);
                }
                int i = 0;
                while (i < pos.length && ++pos[i] == domains[i].length) {
                    pos[i++] = 0;
                }
                if (i == pos.length) {
                    break;
                }
            }
            return new long[]{count, best};
        }
    }

    private static int[] subset(Random rnd, int n) {
        int size = 2 + rnd.nextInt(n - 1);
        List<Integer> l = new ArrayList<>();
        IntStream.range(0, n).forEach(l::add);
        java.util.Collections.shuffle(l, rnd);
        return l.subList(0, size).stream().mapToInt(Integer::intValue).sorted().toArray();
    }

    private static boolean eval(int a, String op, int b) {
        switch (op) {
            case "=":
                return a == b;
            case "!=":
                return a != b;
            case "<":
                return a < b;
            case "<=":
                return a <= b;
            case ">":
                return a > b;
            default:
                return a >= b;
        }
    }

    private static void setSearch(RandomModel rm, long seed) {
        if (seed % 2 == 0) {
            rm.model.getSolver().setSearch(Search.inputOrderLBSearch(rm.vars));
        } else {
            rm.model.getSolver().setSearch(Search.randomSearch(rm.vars, seed));
        }
    }

    private static long countSolutions(long seed, Mode mode, boolean lcg) {
        RandomModel rm = new RandomModel(seed, mode, lcg);
        setSearch(rm, seed);
        Solver solver = rm.model.getSolver();
        while (solver.solve()) {
            int[] v = Arrays.stream(rm.vars).mapToInt(IntVar::getValue).toArray();
            Assert.assertTrue(rm.checks.stream().allMatch(c -> c.test(v)),
                    "seed=" + seed + ", " + mode + ", wrong solution " + Arrays.toString(v));
        }
        return solver.getSolutionCount();
    }

    private static long optimum(long seed, Mode mode, boolean lcg) {
        RandomModel rm = new RandomModel(seed, mode, lcg);
        setSearch(rm, seed);
        Solution s = rm.model.getSolver().findOptimalSolution(rm.obj, true);
        return s == null ? Integer.MIN_VALUE : s.getIntVal(rm.obj);
    }

    private static void checkEnumeration(long seed, boolean lcg) {
        long[] expected = new RandomModel(seed, Mode.IF_THEN, lcg).bruteForce();
        Assert.assertEquals(countSolutions(seed, Mode.IF_THEN, lcg), expected[0], "seed=" + seed + ", ifThen");
        Assert.assertEquals(countSolutions(seed, Mode.FULL_REIF, lcg), expected[0], "seed=" + seed + ", full reif");
    }

    private static void checkOptimization(long seed, boolean lcg) {
        long[] expected = new RandomModel(seed, Mode.IF_THEN, lcg).bruteForce();
        Assert.assertEquals(optimum(seed, Mode.IF_THEN, lcg), expected[1], "seed=" + seed + ", ifThen");
        Assert.assertEquals(optimum(seed, Mode.FULL_REIF, lcg), expected[1], "seed=" + seed + ", full reif");
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "200"})
    public void testEnumeration(int seed) {
        checkEnumeration(seed, false);
    }

    @Test(groups = "lcg", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "200"})
    public void testEnumerationLcg(int seed) {
        checkEnumeration(seed, true);
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "200"})
    public void testOptimization(int seed) {
        checkOptimization(seed, false);
    }

    @Test(groups = "lcg", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "200"})
    public void testOptimizationLcg(int seed) {
        checkOptimization(seed, true);
    }

    @DataProvider
    public static Object[][] lcg() {
        return Providers.trueOrFalse();
    }

    private static Model model(boolean lcg) {
        return lcg ? new Model("ifThen", SettingsBuilder.init().setLCG(true)) : new Model("ifThen");
    }

    private static long count(Model model, IntVar... vars) {
        model.getSolver().setSearch(Search.inputOrderLBSearch(vars));
        while (model.getSolver().solve()) ;
        return model.getSolver().getSolutionCount();
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg")
    public void testIfVarFree(boolean lcg) {
        Model model = model(lcg);
        BoolVar b = model.boolVar("b");
        IntVar x = model.intVar("x", 0, 3, false);
        int nbVars = model.getNbVars();
        Constraint c = model.arithm(x, "=", 2);
        model.ifThen(b, c);
        // half-reification: no new variable, one implied constraint, no full reification
        Assert.assertEquals(model.getNbVars(), nbVars);
        Assert.assertEquals(model.getNbCstrs(), 1);
        Assert.assertEquals(model.getCstrs()[0].getName(), ConstraintsName.IMPLIEDCONSTRAINT);
        Assert.assertEquals(c.getStatus(), Constraint.Status.REIFIED);
        // b = 0: 4 values of x; b = 1: x = 2
        Assert.assertEquals(count(model, b, x), 5);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg")
    public void testIfVarFreeNoNegation(boolean lcg) throws ContradictionException {
        Model model = model(lcg);
        BoolVar b = model.boolVar("b");
        IntVar x = model.intVar("x", 0, 3, false);
        model.ifThen(b, model.arithm(x, "=", 2));
        b.eq(0).post();
        // b = 0 imposes nothing on x
        model.getSolver().propagate();
        Assert.assertEquals(x.getDomainSize(), 4);
        // x != 2 forces b = 0
        Model m2 = model(lcg);
        BoolVar b2 = m2.boolVar("b");
        IntVar x2 = m2.intVar("x", 0, 3, false);
        m2.ifThen(b2, m2.arithm(x2, "=", 2));
        x2.ne(2).post();
        m2.getSolver().propagate();
        Assert.assertTrue(b2.isInstantiatedTo(0));
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg")
    public void testIfVarFixedTo0(boolean lcg) {
        Model model = model(lcg);
        IntVar x = model.intVar("x", 0, 3, false);
        model.ifThen(model.boolVar(false), model.arithm(x, "=", 2));
        Assert.assertEquals(model.getNbCstrs(), 0);
        Assert.assertEquals(count(model, x), 4);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg")
    public void testIfVarFixedTo1(boolean lcg) {
        Model model = model(lcg);
        IntVar x = model.intVar("x", 0, 3, false);
        Constraint c = model.arithm(x, "=", 2);
        model.ifThen(model.boolVar(true), c);
        Assert.assertEquals(c.getStatus(), Constraint.Status.POSTED);
        Assert.assertEquals(count(model, x), 1);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg")
    public void testIfVarIsAView(boolean lcg) {
        Model model = model(lcg);
        BoolVar b = model.boolVar("b");
        IntVar x = model.intVar("x", 0, 3, false);
        IntVar y = model.intVar("y", 0, 3, false);
        model.ifThen(b.not(), model.arithm(x, "<", y));
        model.ifThen(b, model.arithm(x, ">", y));
        // b = 0: x < y (6 solutions); b = 1: x > y (6 solutions)
        model.getSolver().setSearch(Search.inputOrderLBSearch(b, x, y));
        while (model.getSolver().solve()) {
            Assert.assertTrue(b.getValue() == 1 ? x.getValue() > y.getValue() : x.getValue() < y.getValue());
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 12);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg")
    public void testThenAlreadyReified(boolean lcg) {
        Model model = model(lcg);
        BoolVar b = model.boolVar("b");
        IntVar x = model.intVar("x", 0, 3, false);
        Constraint c = model.arithm(x, "=", 2);
        BoolVar r = c.reify();
        model.ifThen(b, c);
        Assert.assertTrue(Arrays.stream(model.getCstrs())
                .noneMatch(k -> k.getName().equals(ConstraintsName.IMPLIEDCONSTRAINT)));
        model.getSolver().setSearch(Search.inputOrderLBSearch(b, x, r));
        while (model.getSolver().solve()) {
            Assert.assertEquals(r.getValue() == 1, x.getValue() == 2);
            Assert.assertTrue(b.getValue() == 0 || x.getValue() == 2);
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 5);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg")
    public void testThenAlreadyReifiedWithIfVar(boolean lcg) {
        Model model = model(lcg);
        BoolVar b = model.boolVar("b");
        IntVar x = model.intVar("x", 0, 3, false);
        Constraint c = model.arithm(x, "=", 2);
        c.reifyWith(b);
        model.ifThen(b, c);
        Assert.assertEquals(count(model, b, x), 4);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "lcg",
            expectedExceptions = SolverException.class)
    public void testThenAlreadyImpliedByAnotherVar(boolean lcg) {
        Model model = model(lcg);
        IntVar x = model.intVar("x", 0, 3, false);
        Constraint c = model.arithm(x, "=", 2);
        c.impliedBy(model.boolVar("b1"));
        // as before: an explicit exception rather than an implication silently dropped
        model.ifThen(model.boolVar("b2"), c);
    }

    @Test(groups = "lcg", timeOut = 60000, expectedExceptions = SolverException.class)
    public void testLcgDecomposedConstraint() {
        Model model = model(true);
        IntVar[] x = model.intVarArray("x", 2, 0, 3);
        Tuples tuples = new Tuples(true);
        tuples.add(0, 1);
        // table is decomposed with LCG (no propagator, holds whatever happens): it cannot be implied
        model.ifThen(model.boolVar("b"), model.table(x, tuples));
    }

    /**
     * With LCG, the implied constraint must explain both the activation of the constraint (by ifVar)
     * and its filtering: with nogood learning, a wrong explanation prunes solutions.
     */
    @Test(groups = "lcg", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"0", "20"})
    public void testLcgExplanations(int seed) {
        int n = 6;
        // brute force: b[i] => x0 + x1 = i, b[i] => x2 != i, not(b[i]) => x0 != i, sum(b) <= 2
        long expected = 0;
        for (int mask = 0; mask < (1 << n); mask++) {
            if (Integer.bitCount(mask) > 2) {
                continue;
            }
            for (int x0 = 0; x0 < n; x0++) {
                for (int x1 = 0; x1 < n; x1++) {
                    for (int x2 = 0; x2 < n; x2++) {
                        boolean ok = true;
                        for (int i = 0; i < n && ok; i++) {
                            boolean bi = (mask & (1 << i)) != 0;
                            ok = bi ? x0 + x1 == i && x2 != i : x0 != i;
                        }
                        if (ok) {
                            expected++;
                        }
                    }
                }
            }
        }
        Assert.assertTrue(expected > 0);
        for (boolean lcg : new boolean[]{false, true}) {
            Model model = model(lcg);
            BoolVar[] b = model.boolVarArray("b", n);
            IntVar[] x = model.intVarArray("x", 3, 0, n - 1, false);
            for (int i = 0; i < n; i++) {
                model.ifThen(b[i], model.sum(new IntVar[]{x[0], x[1]}, "=", i));
                model.ifThen(b[i], model.arithm(x[2], "!=", i));
                model.ifThen(b[i].not(), model.arithm(x[0], "!=", i));
            }
            model.sum(b, "<=", 2).post();
            model.getSolver().setSearch(Search.randomSearch(ArrayUtils.append(x, b), seed));
            while (model.getSolver().solve()) {
                for (int i = 0; i < n; i++) {
                    if (b[i].getValue() == 1) {
                        Assert.assertEquals(x[0].getValue() + x[1].getValue(), i);
                        Assert.assertNotEquals(x[2].getValue(), i);
                    } else {
                        Assert.assertNotEquals(x[0].getValue(), i);
                    }
                }
            }
            Assert.assertEquals(model.getSolver().getSolutionCount(), expected, "seed=" + seed + ", lcg=" + lcg);
        }
    }
}
