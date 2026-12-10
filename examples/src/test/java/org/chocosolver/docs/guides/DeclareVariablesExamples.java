/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Declaring variables"
 * (docs/content/guides/Modeling/DeclareVariables.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class DeclareVariablesExamples {

    @Test(groups = "1s")
    public void bounded() throws Exception {
        Model model = new Model();
        // tag::bounded[]
        IntVar cost = model.intVar("cost", 0, 1_000_000, true); // true: bounded domain
        // end::bounded[]
        Assert.assertFalse(cost.hasEnumeratedDomain());
        IntVar x = model.intVar("x", 0, 10, true);
        IntVar y = model.intVar("y", 0, 10, false);
        x.removeValue(5, Cause.Null);
        y.removeValue(5, Cause.Null);
        Assert.assertEquals(x.getDomainSize(), 11);
        Assert.assertEquals(y.getDomainSize(), 10);
    }

    @Test(groups = "1s")
    public void defaultDomain() {
        Model model = new Model();
        Assert.assertTrue(model.intVar("small", 0, 10).hasEnumeratedDomain());
        Assert.assertFalse(model.intVar("large", 0, 1 << 16).hasEnumeratedDomain());
    }

    @Test(groups = "1s")
    public void views() {
        Model model = new Model();
        int n = 8;
        IntVar[] q = model.intVarArray("q", n, 1, n);
        IntVar[] diag1 = new IntVar[n];
        IntVar[] diag2 = new IntVar[n];
        for (int i = 0; i < n; i++) {
            diag1[i] = model.offset(q[i], i);
            diag2[i] = model.offset(q[i], -i);
        }
        model.allDifferent(q).post();
        model.allDifferent(diag1).post();
        model.allDifferent(diag2).post();
        Assert.assertEquals(model.getSolver().findAllSolutions().size(), 92);
    }
}
