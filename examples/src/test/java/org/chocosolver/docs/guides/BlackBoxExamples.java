/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.strategy.BlackBoxConfigurator;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / A black-box configuration"
 * (docs/content/guides/Solving/BlackBox.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class BlackBoxExamples {

    private static IntVar model(Model model) {
        IntVar[] x = model.intVarArray("x", 6, 0, 10);
        model.allDifferent(x).post();
        IntVar sum = model.intVar("sum", 0, 60);
        model.sum(x, "=", sum).post();
        model.setObjective(Model.MINIMIZE, sum);
        return sum;
    }

    @Test(groups = "1s")
    public void prepare() {
        Model model = new Model();
        model(model);
        // tag::prepare[]
        // after the model is built, and its objective declared if any:
        // forCSP() or forCOP(), depending on the problem
        BlackBoxConfigurator.prepare(model).make(model);
        // end::prepare[]
        Solver solver = model.getSolver();
        while (solver.solve()) ;
        Assert.assertEquals(solver.getBestSolutionValue().intValue(), 15);
    }

    @Test(groups = "1s")
    public void custom() {
        Model model = new Model();
        model(model);
        // tag::custom[]
        BlackBoxConfigurator.forCOP()
                .setIntVarStrategy(vars -> Search.minDomLBSearch(vars))   // replace the strategy only
                .make(model);
        // end::custom[]
        Solver solver = model.getSolver();
        while (solver.solve()) ;
        Assert.assertEquals(solver.getBestSolutionValue().intValue(), 15);
    }
}
