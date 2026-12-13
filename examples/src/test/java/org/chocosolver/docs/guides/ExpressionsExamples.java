/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / Writing expressions"
 * (docs/content/guides/Modeling/Expressions.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class ExpressionsExamples {

    @Test(groups = "1s")
    public void expression() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        IntVar z = model.intVar("z", 0, 10);
        // tag::expression[]
        // x + y = z
        x.add(y).eq(z).post();
        // 2x - y <= 3, or z is even
        x.mul(2).sub(y).le(3).or(z.mod(2).eq(0)).post();
        // end::expression[]
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertFalse(sols.isEmpty());
        for (Solution s : sols) {
            int vx = s.getIntVal(x), vy = s.getIntVal(y), vz = s.getIntVal(z);
            Assert.assertEquals(vx + vy, vz);
            Assert.assertTrue(2 * vx - vy <= 3 || vz % 2 == 0);
        }
    }

    @Test(groups = "1s")
    public void dedicated() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        IntVar z = model.intVar("z", 0, 10);
        IntVar[] v = model.intVarArray("v", 4, 0, 5);
        IntVar total = model.intVar("total", 0, 50);
        int nbVars = model.getNbVars();
        // tag::dedicated[]
        // the same x + y = z, with a dedicated constraint
        model.arithm(x, "+", y, "=", z).post();
        // a weighted sum: one constraint, whatever the number of terms
        model.scalar(v, new int[]{3, 1, 4, 1}, "=", total).post();
        // end::dedicated[]
        Assert.assertEquals(model.getNbVars(), nbVars);
        Assert.assertTrue(model.getSolver().solve());
    }

    @Test(groups = "1s")
    public void toVariables() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        int nbVars = model.getNbVars();
        // tag::toVariables[]
        // an arithmetic expression turned into a variable
        IntVar dist = x.dist(y).intVar();
        // a relational expression turned into a Boolean variable
        BoolVar big = x.add(y).gt(6).boolVar();
        model.sum(new IntVar[]{dist, big}, ">=", 3).post();
        // end::toVariables[]
        Assert.assertTrue(model.getNbVars() > nbVars);
        for (Solution s : model.getSolver().findAllSolutions()) {
            int vx = s.getIntVal(x), vy = s.getIntVal(y);
            Assert.assertTrue(Math.abs(vx - vy) + (vx + vy > 6 ? 1 : 0) >= 3);
        }
    }
}
