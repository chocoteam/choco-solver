/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / What to do with a constraint?"
 * (docs/content/guides/Modeling/UseConstraint.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class UseConstraintExamples {

    @Test(groups = "1s")
    public void actions() {
        // tag::actions[]
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);

        // 1. Post: the constraint must hold
        model.arithm(x, "<", y).post();

        // 2. Reify: b is 1 if and only if x + y = 5
        BoolVar b = model.arithm(x, "+", y, "=", 5).reify();

        // 3. Implication: if b is 1, then x >= 2
        model.ifThen(b, model.arithm(x, ">=", 2));
        // end::actions[]
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertFalse(sols.isEmpty());
        for (Solution s : sols) {
            int vx = s.getIntVal(x);
            int vy = s.getIntVal(y);
            Assert.assertTrue(vx < vy);
            Assert.assertEquals(s.getIntVal(b) == 1, vx + vy == 5);
            if (s.getIntVal(b) == 1) {
                Assert.assertTrue(vx >= 2);
            }
        }
    }

    @Test(groups = "1s", expectedExceptions = SolverException.class)
    public void postThenReify() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        Constraint c = model.arithm(x, "<", y);
        c.post();
        c.reify();
    }
}
