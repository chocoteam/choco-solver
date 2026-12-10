/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Modeling an objective"
 * (docs/content/guides/Modeling/Objective.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class ObjectiveExamples {

    @Test(groups = "1s")
    public void objective() {
        Model model = new Model();
        // tag::objective[]
        int[] cost = {12, 8, 15, 10, 6};
        BoolVar[] chosen = model.boolVarArray("chosen", 5);

        // 1. Create the variable, with a computed domain: from 0 to the sum of the costs
        IntVar total = model.intVar("total", 0, 51);

        // 2. Define it with an EQUALITY
        model.scalar(chosen, cost, "=", total).post();

        // 3. State the direction of the optimization
        model.setObjective(Model.MINIMIZE, total);
        // end::objective[]
        // at least two items, so that the optimum is not trivial
        model.sum(chosen, ">=", 2).post();
        Solver solver = model.getSolver();
        int best = -1;
        while (solver.solve()) {
            best = total.getValue();
        }
        Assert.assertEquals(best, 14);
    }

    @Test(groups = "1s")
    public void inequalityPitfall() {
        // Linking with "<=" while maximizing: the objective climbs to its upper bound
        Model model = new Model();
        BoolVar[] x = model.boolVarArray("x", 3);
        model.sum(x, "=", 0).post();
        IntVar obj = model.intVar("obj", 0, 100);
        model.scalar(x, new int[]{1, 2, 3}, "<=", obj).post();
        model.setObjective(Model.MAXIMIZE, obj);
        Solver solver = model.getSolver();
        int best = -1;
        while (solver.solve()) {
            best = obj.getValue();
        }
        Assert.assertEquals(best, 100);
    }
}
