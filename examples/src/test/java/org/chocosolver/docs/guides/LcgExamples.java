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
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Lazy Clause Generation"
 * (docs/content/guides/Solving/Lcg.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class LcgExamples {

    private static long pigeons(boolean lcg) {
        int n = 7;
        // tag::enable[]
        Model model = new Model("pigeons", SettingsBuilder.init().setLCG(lcg));
        // end::enable[]
        IntVar[] x = model.intVarArray("x", n + 1, 1, n);
        for (int i = 0; i < x.length; i++) {
            for (int j = i + 1; j < x.length; j++) {
                model.arithm(x[i], "!=", x[j]).post();
            }
        }
        Solver solver = model.getSolver();
        Assert.assertFalse(solver.solve());
        Assert.assertEquals(solver.isLCG(), lcg);
        return solver.getFailCount();
    }

    @Test(groups = "1s")
    public void enable() {
        long withoutLcg = pigeons(false);
        long withLcg = pigeons(true);
        Assert.assertTrue(withLcg < withoutLcg, withLcg + " vs " + withoutLcg);
    }

    @Test(groups = "1s", expectedExceptions = SolverException.class)
    public void unsupported() {
        Model model = new Model("m", SettingsBuilder.init().setLCG(true));
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        model.distance(x, y, "=", 2);
    }
}
