/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.search.loop.lns.neighbors;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.loop.lns.INeighborFactory;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;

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
}
