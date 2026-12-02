/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Getting reproducible results"
 * (docs/content/guides/Practice/Reproducibility.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class ReproducibilityExamples {

    private static long run(long seed) {
        // tag::seed[]
        // the seed of the model, used by the randomized parts of the solver
        Model model = new Model("queens", SettingsBuilder.init().setSeed(seed));
        // end::seed[]
        int n = 20;
        IntVar[] q = model.intVarArray("q", n, 1, n);
        IntVar[] d1 = new IntVar[n];
        IntVar[] d2 = new IntVar[n];
        for (int i = 0; i < n; i++) {
            d1[i] = model.offset(q[i], i);
            d2[i] = model.offset(q[i], -i);
        }
        model.allDifferent(q).post();
        model.allDifferent(d1).post();
        model.allDifferent(d2).post();
        Solver solver = model.getSolver();
        // tag::strategy[]
        // a random strategy with an explicit seed
        solver.setSearch(Search.randomSearch(q, seed));
        // a limit that does not depend on the machine
        solver.limitNode(100_000);
        // end::strategy[]
        solver.solve();
        return solver.getNodeCount();
    }

    @Test(groups = "1s")
    public void sameSeed() {
        Assert.assertEquals(run(42), run(42));
    }
}
