/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.ParallelPortfolio;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Solving in parallel"
 * (docs/content/guides/Solving/Parallel.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class ParallelExamples {

    // tag::build[]
    /** Builds a new model at each call: a Golomb ruler with m marks, minimizing its length. */
    static Model golomb(int m) {
        Model model = new Model("Golomb " + m);
        IntVar[] x = model.intVarArray("x", m, 0, m * m);
        model.arithm(x[0], "=", 0).post();
        IntVar[] diffs = new IntVar[m * (m - 1) / 2];
        for (int k = 0, i = 0; i < m - 1; i++) {
            model.arithm(x[i + 1], ">", x[i]).post();
            for (int j = i + 1; j < m; j++, k++) {
                diffs[k] = model.intVar("d" + i + "_" + j, 1, m * m);
                model.arithm(diffs[k], "=", x[j], "-", x[i]).post();
            }
        }
        model.allDifferent(diffs).post();
        model.setObjective(Model.MINIMIZE, x[m - 1]);
        return model;
    }
    // end::build[]

    @Test(groups = "1s")
    public void portfolio() {
        // tag::portfolio[]
        ParallelPortfolio portfolio = new ParallelPortfolio();
        for (int i = 0; i < 4; i++) {
            portfolio.addModel(golomb(7));    // one model per thread, never shared
        }
        while (portfolio.solve()) {
            Model finder = portfolio.getBestModel();   // the model that found this solution
            System.out.println(finder.getSolver().getObjectiveManager().getBestSolutionValue());
        }
        // end::portfolio[]
        Assert.assertEquals(portfolio.getBestModel().getSolver().getObjectiveManager()
                .getBestSolutionValue().intValue(), 25);
    }
}
