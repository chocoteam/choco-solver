/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.nary.sum.PropSum;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Tests {@link OnPostDecompositionConstraint}: the decomposition replaces the propagators only when the constraint is
 * posted permanently before the resolution starts.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class OnPostDecompositionConstraintTest {

    /**
     * x + y = 1, with a decomposition that posts x != y (equivalent on booleans), counting its applications.
     */
    private static OnPostDecompositionConstraint xorConstraint(BoolVar x, BoolVar y, int[] applied) {
        return new OnPostDecompositionConstraint("XOR", m -> {
            applied[0]++;
            m.arithm(x, "!=", y).post();
        }, new PropSum(new IntVar[]{x, y}, 2, Operator.EQ, 1));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testPostedBeforeResolution() throws ContradictionException {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        BoolVar y = model.boolVar("y");
        int[] applied = {0};
        OnPostDecompositionConstraint c = xorConstraint(x, y, applied);
        Assert.assertEquals(applied[0], 0, "nothing at creation");
        c.post();
        Assert.assertEquals(applied[0], 1);
        Assert.assertTrue(c.isDecomposed());
        // the propagator is not linked to the variables (only the propagator of x != y is) and never propagated
        Assert.assertEquals(x.getNbProps(), 1);
        model.getSolver().propagate();
        Assert.assertTrue(c.getPropagator(0).isStateLess());
        while (model.getSolver().solve()) {
            Assert.assertEquals(x.getValue() + y.getValue(), 1);
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 2);
        Assert.assertThrows(SolverException.class, () -> model.unpost(c));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testNotPosted() {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        BoolVar y = model.boolVar("y");
        int[] applied = {0};
        xorConstraint(x, y, applied).ignore();
        while (model.getSolver().solve()) ;
        Assert.assertEquals(model.getSolver().getSolutionCount(), 4);
        Assert.assertEquals(applied[0], 0);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testReified() {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        BoolVar y = model.boolVar("y");
        int[] applied = {0};
        OnPostDecompositionConstraint c = xorConstraint(x, y, applied);
        BoolVar r = c.reify();
        while (model.getSolver().solve()) {
            Assert.assertEquals(r.getValue() == 1, x.getValue() + y.getValue() == 1);
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 4);
        Assert.assertEquals(applied[0], 0);
        Assert.assertFalse(c.isDecomposed());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testPostedTemporarily() throws ContradictionException {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        BoolVar y = model.boolVar("y");
        int[] applied = {0};
        OnPostDecompositionConstraint c = xorConstraint(x, y, applied);
        // a temporary constraint is posted once the resolution has begun
        model.getSolver().propagate();
        model.getEnvironment().worldPush();
        model.postTemp(c);
        Assert.assertEquals(applied[0], 0);
        model.getSolver().getEngine().propagate();
        Assert.assertFalse(c.isDecomposed());
        model.getEnvironment().worldPop();
        // unposted: x = y = 1 is allowed
        model.arithm(x, "=", 1).post();
        model.arithm(y, "=", 1).post();
        Assert.assertTrue(model.getSolver().solve());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testPostedDuringResolution() throws ContradictionException {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        BoolVar y = model.boolVar("y");
        int[] applied = {0};
        model.getSolver().propagate();
        OnPostDecompositionConstraint c = xorConstraint(x, y, applied);
        c.post();
        Assert.assertEquals(applied[0], 0);
        Assert.assertFalse(c.isDecomposed());
        while (model.getSolver().solve()) {
            Assert.assertEquals(x.getValue() + y.getValue(), 1);
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 2);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testManyConstraintsPostedAtOnce() {
        // decompositions post constraints while the model stores the posted ones
        Model model = new Model();
        BoolVar[] b = model.boolVarArray("b", 200);
        OnPostDecompositionConstraint[] cs = new OnPostDecompositionConstraint[b.length - 1];
        int[] applied = {0};
        for (int i = 0; i < cs.length; i++) {
            cs[i] = xorConstraint(b[i], b[i + 1], applied);
        }
        model.post(cs);
        Assert.assertEquals(applied[0], cs.length);
        Assert.assertEquals(model.getNbCstrs(), 2 * cs.length);
        while (model.getSolver().solve()) ;
        Assert.assertEquals(model.getSolver().getSolutionCount(), 2);
    }
}
