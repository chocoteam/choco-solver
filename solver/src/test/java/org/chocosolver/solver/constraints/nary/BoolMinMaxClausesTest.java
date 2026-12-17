/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.ConstraintsName;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.nary.min_max.PropBoolMax;
import org.chocosolver.solver.constraints.nary.min_max.PropMax;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Tests min and max over boolean variables, turned into clauses with LCG.
 * Random models are enumerated and compared to a brute force enumeration, with and without SAT solver.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class BoolMinMaxClausesTest {

    /**
     * How clauses are managed.
     */
    public enum Conf {
        /**
         * no SAT solver
         */
        NO_SAT,
        /**
         * LCG: boolean min/max into clauses
         */
        LCG,
        /**
         * enableSAT without LCG
         */
        SAT;

        Model model() {
            SettingsBuilder sb = SettingsBuilder.init();
            if (this == LCG) {
                sb.setLCG(true);
            } else if (this == SAT) {
                sb.setEnableSAT(true);
            }
            return new Model(name(), sb);
        }
    }

    // ************************************************************************************
    // RANDOM MODELS VS BRUTE FORCE
    // ************************************************************************************

    /**
     * A random model built from a seed. Decision variables (enumerated by the brute force): booleans b0..b3,
     * an integer z in [1, 2] (the view z - 1 has domain {0, 1} but is not a boolean variable), an integer w in
     * [-1, 2] (a target wider than {0, 1}) and, for reified constraints, their reifying booleans.
     * Each constraint is target = max(args) or target = min(args); arguments are booleans, negations, constants
     * 0 / 1 or the view z - 1; the target is a boolean, a negation, a constant, the view z - 1 or w.
     */
    private static final class RandomModel {
        final Model model;
        final List<IntVar> decision = new ArrayList<>();
        // values of the decision variables -> value of an expression
        final List<ToIntFunction<int[]>> argEvals = new ArrayList<>();
        final List<int[]> domains = new ArrayList<>();
        final List<Predicate<int[]>> checks = new ArrayList<>();
        // the root propagation before a dynamic post failed
        boolean rootFailure;

        RandomModel(Conf conf, long seed) {
            Random rnd = new Random(seed);
            model = conf.model();
            BoolVar[] b = new BoolVar[4];
            for (int i = 0; i < b.length; i++) {
                b[i] = model.boolVar("b" + i);
                addDecision(b[i], 0, 1);
            }
            IntVar z = model.intVar("z", 1, 2);
            int iz = addDecision(z, 1, 2);
            IntVar zView = model.intView(1, z, -1);
            Assert.assertFalse(zView instanceof BoolVar);
            IntVar w = model.intVar("w", -1, 2);
            int iw = addDecision(w, -1, 2);
            int nbCstrs = 1 + rnd.nextInt(3);
            boolean dynamic = rnd.nextInt(5) == 0;
            List<Runnable> toPost = new ArrayList<>();
            for (int k = 0; k < nbCstrs; k++) {
                boolean max = rnd.nextBoolean();
                int n = 1 + rnd.nextInt(5);
                IntVar[] args = new IntVar[n];
                List<ToIntFunction<int[]>> evals = new ArrayList<>();
                boolean allBool = rnd.nextInt(4) != 0;
                for (int i = 0; i < n; i++) {
                    int kind = rnd.nextInt(10);
                    if (kind < 4) {
                        int j = rnd.nextInt(b.length);
                        args[i] = b[j];
                        evals.add(v -> v[j]);
                    } else if (kind < 6) {
                        int j = rnd.nextInt(b.length);
                        args[i] = b[j].not();
                        evals.add(v -> 1 - v[j]);
                    } else if (kind == 6) {
                        args[i] = model.intVar(0);
                        evals.add(v -> 0);
                    } else if (kind == 7) {
                        args[i] = model.intVar(1);
                        evals.add(v -> 1);
                    } else {
                        args[i] = zView;
                        evals.add(v -> v[iz] - 1);
                    }
                }
                IntVar target;
                ToIntFunction<int[]> tEval;
                switch (allBool ? rnd.nextInt(5) : 5) {
                    case 0: {
                        int j = rnd.nextInt(b.length);
                        target = b[j];
                        tEval = v -> v[j];
                        break;
                    }
                    case 1: {
                        int j = rnd.nextInt(b.length);
                        target = b[j].not();
                        tEval = v -> 1 - v[j];
                        break;
                    }
                    case 2: {
                        int c = rnd.nextInt(2);
                        target = model.intVar(c);
                        tEval = v -> c;
                        break;
                    }
                    case 3: {
                        target = zView;
                        tEval = v -> v[iz] - 1;
                        break;
                    }
                    case 4: {
                        BoolVar t = model.boolVar("t" + k);
                        int it = addDecision(t, 0, 1);
                        target = t;
                        tEval = v -> v[it];
                        break;
                    }
                    default: {
                        target = w;
                        tEval = v -> v[iw];
                        break;
                    }
                }
                Constraint c = max ? model.max(target, args) : model.min(target, args);
                ToIntFunction<int[]> te = tEval;
                Predicate<int[]> relation = v -> {
                    int m = max ? Integer.MIN_VALUE : Integer.MAX_VALUE;
                    for (ToIntFunction<int[]> e : evals) {
                        m = max ? Math.max(m, e.applyAsInt(v)) : Math.min(m, e.applyAsInt(v));
                    }
                    return te.applyAsInt(v) == m;
                };
                // turned into clauses by enableSAT for the BoolVar variants: not reifiable
                if (rnd.nextInt(3) == 0 && c.getPropagators().length > 0) {
                    BoolVar r = c.reify();
                    int ir = addDecision(r, 0, 1);
                    checks.add(v -> (v[ir] == 1) == relation.test(v));
                } else if (dynamic) {
                    toPost.add(c::post);
                    checks.add(relation);
                } else {
                    c.post();
                    checks.add(relation);
                }
            }
            // fix a boolean after the constraints are posted
            if (rnd.nextBoolean()) {
                int j = rnd.nextInt(b.length);
                int val = rnd.nextInt(2);
                model.arithm(b[j], "=", val).post();
                domains.set(j, new int[]{val, val});
            }
            model.getSolver().setSearch(Search.inputOrderLBSearch(decision.toArray(new IntVar[0])));
            if (!toPost.isEmpty()) {
                // post during the resolution
                try {
                    model.getSolver().propagate();
                } catch (ContradictionException e) {
                    rootFailure = true;
                    return;
                }
                toPost.forEach(Runnable::run);
            }
        }

        int addDecision(IntVar v, int lb, int ub) {
            decision.add(v);
            domains.add(new int[]{lb, ub});
            return decision.size() - 1;
        }

        long bruteForce() {
            int n = decision.size();
            int[] v = new int[n];
            for (int i = 0; i < n; i++) {
                v[i] = domains.get(i)[0];
            }
            long count = 0;
            while (true) {
                if (checks.stream().allMatch(p -> p.test(v))) {
                    count++;
                }
                int i = 0;
                while (i < n && ++v[i] > domains.get(i)[1]) {
                    v[i] = domains.get(i)[0];
                    i++;
                }
                if (i == n) {
                    return count;
                }
            }
        }
    }

    @DataProvider
    public static Object[][] confSeeds() {
        List<Object[]> params = new ArrayList<>();
        for (Conf conf : Conf.values()) {
            for (long seed = 0; seed < 150; seed++) {
                params.add(new Object[]{conf, seed});
            }
        }
        return params.toArray(new Object[0][]);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProvider = "confSeeds")
    public void testEnumeration(Conf conf, long seed) {
        RandomModel rm = new RandomModel(conf, seed);
        long expected = rm.bruteForce();
        if (rm.rootFailure) {
            Assert.assertEquals(expected, 0, conf + ", seed=" + seed);
            return;
        }
        while (rm.model.getSolver().solve()) {
            int[] v = rm.decision.stream().mapToInt(IntVar::getValue).toArray();
            Assert.assertTrue(rm.checks.stream().allMatch(p -> p.test(v)), conf + ", seed=" + seed);
        }
        Assert.assertEquals(rm.model.getSolver().getSolutionCount(), expected, conf + ", seed=" + seed);
    }

    // ************************************************************************************
    // STRUCTURE
    // ************************************************************************************

    private static Propagator<?> prop(Constraint c) {
        Assert.assertEquals(c.getPropagators().length, 1);
        return c.getPropagators()[0];
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testClausesWithLcg() throws ContradictionException {
        Model model = Conf.LCG.model();
        BoolVar[] b = model.boolVarArray("b", 3);
        BoolVar t = model.boolVar("t");
        BoolVar u = model.boolVar("u");
        // the IntVar overloads too, and two arguments
        Constraint max = model.max(t, new IntVar[]{b[0], b[1], b[2]});
        Constraint min = model.min(u, new IntVar[]{b[0], b[1].not()});
        max.post();
        min.post();
        // turned into clauses when posted: the propagators are never propagated
        model.getSolver().propagate();
        Assert.assertTrue(max.isDecomposed() && max.getPropagator(0).isStateLess());
        Assert.assertTrue(min.isDecomposed() && min.getPropagator(0).isStateLess());
        // t = or(b), u = and(b0, not(b1))
        model.getSolver().setSearch(Search.inputOrderLBSearch(b));
        while (model.getSolver().solve()) {
            Assert.assertEquals(t.getValue(), Math.max(b[0].getValue(), Math.max(b[1].getValue(), b[2].getValue())));
            Assert.assertEquals(u.getValue(), Math.min(b[0].getValue(), 1 - b[1].getValue()));
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 8);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testReifiedWithLcg() {
        // a reified constraint is not turned into clauses: its propagator filters
        for (int n = 2; n <= 3; n++) {
            Model model = Conf.LCG.model();
            BoolVar[] b = model.boolVarArray("b", n);
            BoolVar t = model.boolVar("t");
            BoolVar r = model.max(t, b).reify();
            model.arithm(r, "=", 0).post();
            // t != or(b): t is the other value
            while (model.getSolver().solve()) {
                int or = 0;
                for (BoolVar v : b) {
                    or = Math.max(or, v.getValue());
                }
                Assert.assertNotEquals(t.getValue(), or);
            }
            Assert.assertEquals(model.getSolver().getSolutionCount(), 1L << n);
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testNothingHoldsWhenNotPosted() {
        // the clauses are added when the constraint is posted, not when it is created
        for (int n = 2; n <= 3; n++) {
            Model model = Conf.LCG.model();
            BoolVar[] b = model.boolVarArray("b", n);
            BoolVar t = model.boolVar("t");
            model.max(t, b);
            model.getSolver().setSearch(Search.inputOrderLBSearch(model.retrieveBoolVars()));
            while (model.getSolver().solve()) ;
            Assert.assertEquals(model.getSolver().getSolutionCount(), 2L << n);
        }
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testConstants() {
        Model model = Conf.LCG.model();
        BoolVar a = model.boolVar("a");
        BoolVar c = model.boolVar("c");
        BoolVar t = model.boolVar("t");
        // an absorbing constant fixes the target
        Constraint c1 = model.max(t, new IntVar[]{a, model.intVar(1), c});
        Assert.assertEquals(c1.getName(), ConstraintsName.ARITHM);
        // neutral constants are ignored, a single variable gives an equality
        Constraint c2 = model.min(t, new IntVar[]{model.intVar(1), a, model.intVar(1)});
        Assert.assertEquals(c2.getName(), ConstraintsName.ARITHM);
        // only neutral constants
        Constraint c3 = model.max(t, new IntVar[]{model.intVar(0), model.intVar(0)});
        Assert.assertEquals(c3.getName(), ConstraintsName.ARITHM);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000)
    public void testNotApplicable() {
        // without SAT solver: former propagators
        Model model = Conf.NO_SAT.model();
        BoolVar[] b = model.boolVarArray("b", 3);
        Assert.assertTrue(prop(model.max(model.boolVar(), b)) instanceof PropBoolMax);
        Assert.assertSame(prop(model.max(model.boolVar(), new IntVar[]{b[0], b[1], b[2]})).getClass(), PropMax.class);
        // enableSAT: IntVar variants unchanged
        model = Conf.SAT.model();
        b = model.boolVarArray("b", 3);
        Assert.assertSame(prop(model.max(model.boolVar(), new IntVar[]{b[0], b[1], b[2]})).getClass(), PropMax.class);
        // target wider than {0, 1}
        model = Conf.LCG.model();
        b = model.boolVarArray("b", 3);
        Assert.assertSame(prop(model.max(model.intVar(-1, 2), new IntVar[]{b[0], b[1], b[2]})).getClass(),
                PropMax.class);
    }
}
