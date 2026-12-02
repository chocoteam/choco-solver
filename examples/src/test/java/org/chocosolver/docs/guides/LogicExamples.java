/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.constraints.nary.cnf.LogOp;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Combining constraints with logic"
 * (docs/content/guides/Modeling/Logic.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class LogicExamples {

    @Test(groups = "1s")
    public void constraints() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 10);
        IntVar y = model.intVar("y", 0, 10);
        // tag::constraints[]
        // x <= 2 or x >= 8
        model.or(model.arithm(x, "<=", 2), model.arithm(x, ">=", 8)).post();
        // not (x = y)
        model.not(model.arithm(x, "=", y)).post();
        // end::constraints[]
        for (Solution s : model.getSolver().findAllSolutions()) {
            int vx = s.getIntVal(x);
            Assert.assertTrue(vx <= 2 || vx >= 8);
            Assert.assertNotEquals(vx, s.getIntVal(y));
        }
    }

    @Test(groups = "1s")
    public void clauses() {
        Model model = new Model();
        // tag::clauses[]
        BoolVar a = model.boolVar("a");
        BoolVar b = model.boolVar("b");
        BoolVar c = model.boolVar("c");
        // a or not b
        model.addClauses(new BoolVar[]{a}, new BoolVar[]{b});
        // (a and b) => c
        model.addClauses(LogOp.implies(LogOp.and(a, b), c));
        // end::clauses[]
        for (Solution s : model.getSolver().findAllSolutions()) {
            int va = s.getIntVal(a), vb = s.getIntVal(b), vc = s.getIntVal(c);
            Assert.assertTrue(va == 1 || vb == 0);
            Assert.assertTrue(!(va == 1 && vb == 1) || vc == 1);
        }
    }
}
