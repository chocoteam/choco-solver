/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.search.loop.lns.neighbors;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.limits.FailCounter;
import org.chocosolver.solver.search.loop.lns.INeighborFactory;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Tests of {@link ReversePropagationGuidedNeighborhood}.
 *
 * @author Charles Prud'homme
 */
public class ReversePropagationGuidedNeighborhoodTest {

    /**
     * The neighborhood built by the factory relaxes variables until the relaxed part reaches the
     * desired size (30, in log2 of the domain sizes): with 20 free variables of size 10
     * (log2 10 = 3.32 each), 10 variables are relaxed and the 10 others are frozen.
     * It used to be built with a desired size of 0, so every variable was frozen.
     */
    @Test(groups = "1s")
    public void testFactoryRelaxesSomeVariables() throws ContradictionException {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 20, 0, 9);
        ReversePropagationGuidedNeighborhood rpgn =
                (ReversePropagationGuidedNeighborhood) INeighborFactory.reversedPropagationGuided(x);
        rpgn.init();
        Arrays.fill(rpgn.values, 3);
        model.getEnvironment().worldPush();
        rpgn.fixSomeVariables();
        Assert.assertEquals(Arrays.stream(x).filter(IntVar::isInstantiated).count(), 10);
    }

    /**
     * The candidate list and the measured reductions are reset at the beginning of each fragment,
     * so that its first variable is chosen randomly (paper, Algorithm 3). They used to be kept
     * from the previous fragment: on this problem, only 2 different neighborhoods were built
     * and the LNS got stuck far from the optimum.
     */
    @Test(groups = "1s")
    public void testNeighborhoodsAreDiverse() {
        Model model = new Model();
        int n = 40;
        IntVar[] y = model.intVarArray("y", n, 0, 9);
        for (int i = 0; i < n - 1; i++) {
            model.arithm(y[i], "!=", y[i + 1]).post();
        }
        IntVar obj = model.intVar("obj", 0, 10 * n);
        model.sum(y, "=", obj).post();
        model.setObjective(Model.MAXIMIZE, obj);
        Solver solver = model.getSolver();
        solver.setSearch(Search.inputOrderLBSearch(y));
        Set<String> relaxed = new HashSet<>();
        ReversePropagationGuidedNeighborhood rpgn = new ReversePropagationGuidedNeighborhood(y, 30, 10, 0L) {
            @Override
            public void fixSomeVariables() throws ContradictionException {
                super.fixSomeVariables();
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < n; i++) {
                    if (!y[i].isInstantiated()) {
                        sb.append(i).append(',');
                    }
                }
                relaxed.add(sb.toString());
            }
        };
        solver.setLNS(rpgn, new FailCounter(model, 100));
        solver.limitRestart(500);
        while (solver.solve()) {
            // improve
        }
        Assert.assertTrue(relaxed.size() > 20, "distinct neighborhoods: " + relaxed.size());
    }
}
