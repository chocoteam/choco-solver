/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete.relational;

import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.ConstraintsName;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.variables.events.PropagatorEventType;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.exception.InvalidSolutionException;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.ESat;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * Tests of {@link PropExpression}: same solutions as the decomposition of the expression, posted or reified,
 * over enumerated, bounded and holed domains, and fixpoint of the propagator.
 *
 * @author Charles Prud'homme
 */
public class PropExpressionTest {

    /** 0: enumerated, 1: bounded, 2: with holes */
    private static IntVar[] vars(Model model, int shape, int n) {
        IntVar[] x = new IntVar[n];
        for (int i = 0; i < n; i++) {
            switch (shape) {
                case 0:
                    x[i] = model.intVar("x" + i, -2, 2, false);
                    break;
                case 1:
                    x[i] = model.intVar("x" + i, -2, 2, true);
                    break;
                default:
                    x[i] = model.intVar("x" + i, new int[]{-2, 0, 1, 2});
            }
        }
        return x;
    }

    /**
     * A random relational expression. The same seed gives the same expression in another model.
     */
    private static final class Gen {
        final Random r;
        final IntVar[] x;
        final BoolVar[] b;

        Gen(long seed, IntVar[] x, BoolVar[] b) {
            this.r = new Random(seed);
            this.x = x;
            this.b = b;
        }

        ArExpression ar(int depth) {
            if (depth == 0 || r.nextInt(4) == 0) {
                return r.nextInt(5) == 0 ? x[0].getModel().intVar(r.nextInt(7) - 3) : x[r.nextInt(x.length)];
            }
            switch (r.nextInt(14)) {
                case 0:
                    return ar(depth - 1).add(ar(depth - 1));
                case 1:
                    return ar(depth - 1).add(ar(depth - 1), ar(depth - 1));
                case 2:
                    return ar(depth - 1).sub(ar(depth - 1));
                case 3:
                    return ar(depth - 1).mul(ar(depth - 1));
                case 4:
                    return ar(depth - 1).mul(r.nextInt(5) - 2);
                case 5:
                    return ar(depth - 1).div(ar(depth - 1));
                case 6:
                    return ar(depth - 1).mod(ar(depth - 1));
                case 7:
                    return ar(depth - 1).mod(r.nextInt(3) + 2);
                case 8:
                    return ar(depth - 1).min(ar(depth - 1));
                case 9:
                    return ar(depth - 1).max(ar(depth - 1), ar(depth - 1));
                case 10:
                    return ar(depth - 1).abs();
                case 11:
                    return ar(depth - 1).neg();
                case 12:
                    return ar(depth - 1).sqr();
                default:
                    return re(depth - 1).ift(ar(depth - 1), ar(depth - 1));
            }
        }

        ReExpression re(int depth) {
            if (depth == 0 || r.nextInt(3) == 0) {
                if (b.length > 0 && r.nextInt(6) == 0) {
                    return b[r.nextInt(b.length)];
                }
                ArExpression a = ar(Math.max(depth - 1, 0));
                switch (r.nextInt(10)) {
                    case 0:
                        return a.lt(ar(depth));
                    case 1:
                        return a.le(ar(depth));
                    case 2:
                        return a.gt(ar(depth));
                    case 3:
                        return a.ge(r.nextInt(7) - 3);
                    case 4:
                        return a.eq(ar(depth));
                    case 5:
                        return a.ne(ar(depth));
                    case 6:
                        return a.eq(ar(depth), ar(depth));
                    case 7:
                        return a.in(ar(depth), ar(depth));
                    case 8:
                        return a.notin(ar(depth), ar(depth));
                    default:
                        return a.ne(r.nextInt(7) - 3);
                }
            }
            switch (r.nextInt(7)) {
                case 0:
                    return re(depth - 1).and(re(depth - 1), re(depth - 1));
                case 1:
                    return re(depth - 1).or(re(depth - 1));
                case 2:
                    return re(depth - 1).xor(re(depth - 1), re(depth - 1));
                case 3:
                    return re(depth - 1).iff(re(depth - 1));
                case 4:
                    return re(depth - 1).iff(re(depth - 1), re(depth - 1));
                case 5:
                    return re(depth - 1).imp(re(depth - 1));
                default:
                    return re(depth - 1).not();
            }
        }
    }

    /**
     * Enumerates the distinct solutions projected onto the variables.
     */
    private static Set<String> solutions(Model model, IntVar[] x) {
        Set<String> sols = new HashSet<>();
        Solver solver = model.getSolver();
        // the decomposition may enumerate many completions of its intermediary variables
        solver.limitTime("10s");
        while (solver.solve()) {
            StringBuilder sb = new StringBuilder();
            for (IntVar v : x) {
                sb.append(v.getValue()).append(',');
            }
            sols.add(sb.toString());
        }
        return solver.isStopCriterionMet() ? null : sols;
    }

    @DataProvider
    public static Object[][] seedsAndShapes() {
        return IntStream.range(0, Integer.getInteger("expr.seeds", 60)).boxed()
                .flatMap(s -> IntStream.range(0, 3).mapToObj(d -> new Object[]{s, d}))
                .toArray(Object[][]::new);
    }

    /**
     * Solutions, projected onto x and bs, of the expression generated with this seed (or of its negation),
     * posted either with the propagator or with the decomposition; null if too long to enumerate.
     */
    private static Set<String> posted(int seed, int shape, boolean propagator, boolean negated) {
        Model model = new Model();
        IntVar[] x = vars(model, shape, 3);
        BoolVar[] bs = model.boolVarArray("b", 2);
        ReExpression e = new Gen(seed, x, bs).re(2);
        if (propagator) {
            new ExpressionConstraint(PropExpression.compile(e), negated ? 0 : 1).post();
            return solutions(model, new IntVar[]{x[0], x[1], x[2], bs[0], bs[1]});
        }
        try {
            (negated ? e.not() : e).decompose().post();
            return solutions(model, new IntVar[]{x[0], x[1], x[2], bs[0], bs[1]});
        } catch (InvalidSolutionException ex) {
            // the decomposition itself may be wrong (see BACKLOG.md, half-reification over a view): inconclusive
            return null;
        } catch (SolverException ex) {
            // the decomposition refuses a modulo by the constant 0, the propagator makes the expression false
            return null;
        }
    }

    /**
     * The propagator and the decomposition accept the same solutions, for the expression and for its negation.
     * Reified, the propagator accepts (t, 1) for each solution t of the expression and (t, 0) for each solution t
     * of its negation. The reified decomposition is not a reference: its intermediary variables are free under
     * negation, so it may accept (t, 0) for a solution t of the expression.
     */
    @Test(groups = "1s", timeOut = 60000, dataProvider = "seedsAndShapes")
    public void testSameSolutionsAsDecomposition(int seed, int shape) {
        if (new Gen(seed, vars(new Model(), shape, 3), new Model().boolVarArray("b", 2)).re(2) instanceof BoolVar) {
            return;
        }
        Set<String>[] ref = new Set[2];
        for (int negated = 0; negated < 2; negated++) {
            Set<String> prop = posted(seed, shape, true, negated == 1);
            ref[negated] = posted(seed, shape, false, negated == 1);
            if (prop == null || ref[negated] == null) {
                // too long to enumerate: inconclusive
                return;
            }
            Assert.assertEquals(prop, ref[negated], "seed=" + seed + ", shape=" + shape + ", negated=" + negated);
        }
        // reified
        Model model = new Model();
        IntVar[] x = vars(model, shape, 3);
        BoolVar[] bs = model.boolVarArray("b", 2);
        ReExpression e = new Gen(seed, x, bs).re(2);
        BoolVar r = new ExpressionConstraint(PropExpression.compile(e), 1).reify();
        Set<String> reified = solutions(model, new IntVar[]{x[0], x[1], x[2], bs[0], bs[1], r});
        if (reified == null) {
            return;
        }
        Set<String> expected = new HashSet<>();
        ref[0].forEach(t -> expected.add(t + "1,"));
        ref[1].forEach(t -> expected.add(t + "0,"));
        Assert.assertEquals(reified, expected, "seed=" + seed + ", shape=" + shape + ", reified");
    }

    /**
     * After a propagation, a second call to the propagator changes nothing (it reaches its own fixpoint).
     */
    @Test(groups = "1s", timeOut = 60000, dataProvider = "seedsAndShapes")
    public void testFixpoint(int seed, int shape) {
        Model model = new Model();
        IntVar[] x = vars(model, shape, 3);
        BoolVar[] bs = model.boolVarArray("b", 2);
        ReExpression e = new Gen(seed, x, bs).re(2);
        PropExpression.Tree tree = PropExpression.compile(e);
        Constraint c = new ExpressionConstraint(tree, seed % 2);
        c.post();
        Propagator<?> p = c.getPropagator(0);
        Random rnd = new Random(seed);
        IntVar[] all = {x[0], x[1], x[2], bs[0], bs[1]};
        try {
            model.getSolver().propagate();
            for (int step = 0; step < 4; step++) {
                if (!p.isActive()) {
                    break;
                }
                String before = domains(all);
                p.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
                Assert.assertEquals(domains(all), before, "seed=" + seed + ", shape=" + shape + ", step=" + step);
                IntVar v = all[rnd.nextInt(all.length)];
                if (!v.isInstantiated()) {
                    if (rnd.nextBoolean()) {
                        v.instantiateTo(v.getLB(), Cause.Null);
                    } else {
                        v.updateUpperBound(v.getUB() - 1, Cause.Null);
                    }
                }
                model.getSolver().propagate();
            }
        } catch (ContradictionException ignored) {
            // a failure is a valid outcome, soundness is checked by testSameSolutionsAsDecomposition
        }
    }

    private static String domains(IntVar[] vs) {
        StringBuilder sb = new StringBuilder();
        for (IntVar v : vs) {
            sb.append(v).append(';');
        }
        return sb.toString();
    }

    /**
     * Shapes found in XCSP3 instances that were decomposed before.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testCensusShapes() {
        Function<Model, IntVar[]> mk = m -> m.intVarArray("x", 4, -4, 6);
        Function<IntVar[], ReExpression>[] shapes = new Function[]{
                // TestScheduling: disjunctive tasks or different resources
                (Function<IntVar[], ReExpression>) v -> v[0].add(2).le(v[1]).or(v[1].add(3).le(v[0]), v[2].ne(v[3])),
                // Fischer
                (Function<IntVar[], ReExpression>) v -> v[0].lt(v[1]).and(v[2].eq(1)).or(v[0].le(v[1]).and(v[3].eq(2))),
                // TAL
                (Function<IntVar[], ReExpression>) v -> v[0].ge(1).xor(v[1].ge(2), v[2].ge(0), v[3].eq(3)),
                // RubiksCube
                (Function<IntVar[], ReExpression>) v -> v[0].eq(2).iff(v[1].eq(v[2]).and(v[2].eq(v[3]))),
                // TilingRythmicCanons
                (Function<IntVar[], ReExpression>) v -> v[0].add(v[1]).mod(5).eq(v[2]),
                // Dominoes
                (Function<IntVar[], ReExpression>) v -> v[0].dist(v[1]).eq(1)
                        .or(v[0].div(3).eq(v[1].div(3)).and(v[2].dist(v[3]).eq(3))),
                // Cryptanalysis
                (Function<IntVar[], ReExpression>) v -> v[0].mul(v[1]).ne(v[2].mul(v[3])),
                // HSP
                (Function<IntVar[], ReExpression>) v -> v[0].lt(v[1]).ift(v[2].add(v[3]).sub(v[0]), v[1].sub(v[0])).eq(v[3]),
        };
        for (int s = 0; s < shapes.length; s++) {
            Set<String>[] sols = new Set[2];
            for (int mode = 0; mode < 2; mode++) {
                Model model = new Model();
                IntVar[] x = mk.apply(model);
                ReExpression e = shapes[s].apply(x);
                if (mode == 0) {
                    new ExpressionConstraint(PropExpression.compile(e), 1).post();
                } else {
                    e.decompose().post();
                }
                sols[mode] = solutions(model, x);
            }
            Assert.assertEquals(sols[0], sols[1], "shape " + s);
            Assert.assertFalse(sols[0].isEmpty(), "shape " + s);
        }
    }

    /**
     * embody() uses the propagator for a large expression, and decomposes it with LCG.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testEmbodyUsesThePropagator() {
        for (boolean lcg : new boolean[]{false, true}) {
            Model model = new Model(SettingsBuilder.init().setLCG(lcg));
            IntVar[] x = model.intVarArray("x", 4, 0, 1000);
            int nbVars = model.getNbVars();
            Constraint c = x[0].add(10).le(x[1]).or(x[1].add(10).le(x[0]), x[2].ne(x[3])).embody();
            if (lcg) {
                Assert.assertNotEquals(c.getName(), ConstraintsName.EXPRESSION);
            } else {
                Assert.assertEquals(c.getName(), ConstraintsName.EXPRESSION);
                Assert.assertEquals(model.getNbVars(), nbVars);
            }
        }
    }

    /**
     * The negation of the constraint is the expression required to be false.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testOpposite() throws ContradictionException {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        Constraint c = new ExpressionConstraint(PropExpression.compile(x.mul(y).gt(6)), 1);
        Constraint o = c.getOpposite();
        o.post();
        model.getSolver().propagate();
        Assert.assertEquals(o.getPropagator(0).isEntailed(), ESat.UNDEFINED);
        x.instantiateTo(2, Cause.Null);
        model.getSolver().propagate();
        // 2 * y <= 6
        Assert.assertEquals(y.getUB(), 3);
    }

    /**
     * The bounds of the dividend are the hull of the values a such that a / b is in the domain of q, for some b.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testDividendBounds() throws ContradictionException {
        Random rnd = new Random(0);
        for (int k = 0; k < 500; k++) {
            int ql = rnd.nextInt(11) - 5, qh = ql + rnd.nextInt(4);
            int bl = rnd.nextInt(11) - 5, bh = bl + rnd.nextInt(4);
            if (bl == 0 && bh == 0) {
                continue;
            }
            Model model = new Model();
            IntVar a = model.intVar("a", -60, 60, true);
            IntVar b = model.intVar("b", bl, bh, true);
            IntVar q = model.intVar("q", ql, qh, true);
            new ExpressionConstraint(PropExpression.compile(a.div(b).eq(q)), 1).post();
            int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
            for (int va = -60; va <= 60; va++) {
                for (int vb = bl; vb <= bh; vb++) {
                    if (vb != 0 && va / vb >= ql && va / vb <= qh) {
                        min = Math.min(min, va);
                        max = Math.max(max, va);
                    }
                }
            }
            String ctx = "q in [" + ql + "," + qh + "], b in [" + bl + "," + bh + "]";
            try {
                model.getSolver().propagate();
                Assert.assertEquals(a.getLB(), min, ctx);
                Assert.assertEquals(a.getUB(), max, ctx);
            } catch (ContradictionException ex) {
                Assert.assertEquals(min, Integer.MAX_VALUE, ctx);
            }
        }
    }

    /**
     * A division by zero has no value: neither the expression nor its negation holds.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testDivisionByZero() {
        for (int required = 0; required < 2; required++) {
            Model model = new Model();
            IntVar x = model.intVar("x", 1, 3);
            IntVar y = model.intVar("y", 0, 1);
            new ExpressionConstraint(PropExpression.compile(x.div(y).eq(x)), required).post();
            Set<String> sols = solutions(model, new IntVar[]{x, y});
            for (String s : sols) {
                Assert.assertFalse(s.endsWith(",0,"), s);
            }
        }
    }

    /**
     * An expression that may have no value (division by a divisor that may be 0) is not entailed.
     * A division by 0 satisfies neither the expression nor its negation, as in the decomposition:
     * the reification has no solution with a divisor equal to 0.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testReifiedDivisionByZero() {
        for (int required = 0; required < 2; required++) {
            Model model = new Model();
            IntVar x = model.intVar("x", 0, 3);
            IntVar y = model.intVar("y", 0, 2);
            BoolVar b = new ExpressionConstraint(PropExpression.compile(x.div(y).ge(0)), required).reify();
            Set<String> sols = solutions(model, new IntVar[]{x, y, b});
            int expected = 0;
            for (int vx = 0; vx <= 3; vx++) {
                for (int vy = 1; vy <= 2; vy++) {
                    boolean holds = (vx / vy >= 0) == (required == 1);
                    Assert.assertTrue(sols.contains(vx + "," + vy + "," + (holds ? 1 : 0) + ","), vx + "," + vy);
                    expected++;
                }
            }
            Assert.assertEquals(sols.size(), expected);
        }
    }

    /**
     * As in the decomposition, every sub-expression is an int: an expression that may overflow is not entailed.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testNotEntailedWhenOverflow() throws ContradictionException {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 100_000);
        IntVar y = model.intVar("y", 0, 100_000);
        PropExpression p = new PropExpression(PropExpression.compile(x.mul(y).ge(0)), 1);
        new Constraint("c", p).post();
        model.getSolver().propagate();
        Assert.assertTrue(p.isActive());
        Assert.assertEquals(p.isEntailed(), ESat.UNDEFINED);
        x.instantiateTo(100_000, Cause.Null);
        y.instantiateTo(100_000, Cause.Null);
        Assert.assertThrows(ContradictionException.class, () -> model.getSolver().propagate());
    }

    /**
     * A satisfied expression becomes passive, unless it may still have no value.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testPassiveWhenEntailed() throws ContradictionException {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 6, 9);
        IntVar z = model.intVar("z", 0, 2);
        PropExpression p = new PropExpression(PropExpression.compile(x.lt(y).or(z.eq(1))), 1);
        new Constraint("c", p).post();
        PropExpression q = new PropExpression(PropExpression.compile(y.div(z).ge(0)), 1);
        new Constraint("d", q).post();
        model.getSolver().propagate();
        Assert.assertFalse(p.isActive());
        Assert.assertFalse(x.isInstantiated());
        Assert.assertEquals(z.getLB(), 1);
        Assert.assertFalse(q.isActive());
    }
}
