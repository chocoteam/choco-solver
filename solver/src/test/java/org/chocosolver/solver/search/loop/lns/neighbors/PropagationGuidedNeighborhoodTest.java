/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.search.loop.lns.neighbors;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tests of {@link PropagationGuidedNeighborhood} against "Propagation Guided Large Neighborhood
 * Search", Perron, Shaw and Furnon, CP 2004 (issue #647).
 *
 * @author Charles Prud'homme
 */
public class PropagationGuidedNeighborhoodTest {

    /**
     * A PGN whose first selections are forced, and which records the candidate list each time
     * a variable is selected.
     */
    private static class ForcedPGN extends PropagationGuidedNeighborhood {
        final int[] forced;
        int calls;
        final List<List<Integer>> seen = new ArrayList<>();

        ForcedPGN(IntVar[] vars, double desiredSize, int listSize, int... forced) {
            super(vars, desiredSize, listSize, 0L);
            this.forced = forced;
        }

        @Override
        int selectVariable() {
            seen.add(new ArrayList<>(candidates));
            if (calls < forced.length) {
                return forced[calls++];
            }
            calls++;
            return super.selectVariable();
        }
    }

    private static int nbInstantiated(IntVar[] vars) {
        return (int) Arrays.stream(vars).filter(IntVar::isInstantiated).count();
    }

    /**
     * The size of the search space is the sum of the base-2 logarithms of the domain sizes:
     * the same base must be used when it is initialized and when it is updated.
     * Four independent variables of size 16 (4 bits each), desired size 9: 16 bits, then 12 bits
     * after one freeze, then 8 bits after two freezes, so exactly two variables are frozen.
     */
    @Test(groups = "1s")
    public void testFreezeUntilSearchSpaceIsSmallEnough() throws ContradictionException {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 4, 0, 15);
        PropagationGuidedNeighborhood pgn = new PropagationGuidedNeighborhood(x, 9, 10, 0L);
        pgn.init();
        pgn.size = pgn.desiredSize; // recorded values are 0
        model.getEnvironment().worldPush();
        pgn.fixSomeVariables();
        Assert.assertEquals(nbInstantiated(x), 2);
    }

    /**
     * No variable is frozen when the search space is already small enough.
     * Four variables of size 16: 16 bits, below the desired size 17.
     */
    @Test(groups = "1s")
    public void testNoFreezeWhenSearchSpaceIsSmallEnough() throws ContradictionException {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 4, 0, 15);
        PropagationGuidedNeighborhood pgn = new PropagationGuidedNeighborhood(x, 17, 10, 0L);
        pgn.init();
        pgn.size = pgn.desiredSize; // recorded values are 0
        model.getEnvironment().worldPush();
        pgn.fixSomeVariables();
        Assert.assertEquals(nbInstantiated(x), 0);
    }

    /**
     * The candidate list is empty at the beginning of each freezing process (paper, Sect. 4.1),
     * the first variable is then chosen randomly.
     * Here, freezing any variable to 5 reduces the others without fixing them, and the
     * search space is small enough after the first freeze, so candidates remain at the end of
     * each fragment.
     */
    @Test(groups = "1s")
    public void testCandidateListEmptyAtStartOfEachFragment() throws ContradictionException {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 6, 0, 9);
        for (int i = 0; i < 5; i++) {
            model.arithm(x[i], "<=", x[i + 1]).post();
        }
        ForcedPGN pgn = new ForcedPGN(x, 10, 10);
        pgn.init();
        Arrays.fill(pgn.values, 5);
        pgn.size = pgn.desiredSize;
        for (int k = 0; k < 3; k++) {
            model.getEnvironment().worldPush();
            int before = pgn.seen.size();
            pgn.fixSomeVariables();
            Assert.assertTrue(pgn.seen.get(before).isEmpty(), "fragment " + k);
            model.getEnvironment().worldPop();
        }
    }

    /**
     * The effect of a freeze on a variable is the difference between the logarithms of its
     * domain size before and after propagation (paper, Sect. 5.2).
     * Freezing x0 to 0 reduces x1 from 100 to 50 values (1 bit) and x2 from 10 to 3 values
     * (log2 10/3 = 1.74 bits): x2 is the most affected variable.
     */
    @Test(groups = "1s")
    public void testEffectIsLogDifference() throws ContradictionException {
        Model model = new Model();
        IntVar x0 = model.intVar("x0", 0, 1);
        IntVar x1 = model.intVar("x1", 0, 99);
        IntVar x2 = model.intVar("x2", 0, 9);
        model.scalar(new IntVar[]{x1, x0}, new int[]{1, -50}, "<=", 49).post();
        model.scalar(new IntVar[]{x2, x0}, new int[]{1, -7}, "<=", 2).post();
        IntVar[] vars = {x0, x1, x2};
        ForcedPGN pgn = new ForcedPGN(vars, 0, 10, 0);
        pgn.init();
        pgn.size = pgn.desiredSize; // recorded values are 0
        model.getEnvironment().worldPush();
        pgn.fixSomeVariables();
        Assert.assertEquals(pgn.seen.get(1), List.of(2, 1));
    }

    /**
     * When a variable is affected again, the effects sum themselves (paper, Sect. 5.2).
     * Freezing x0 then x3: x1 goes from 100 to 50 then 25 values (2 bits in total), x2 from
     * 10 to 3 values (1.74 bits): x1 is the most affected variable.
     */
    @Test(groups = "1s")
    public void testEffectsAreCumulated() throws ContradictionException {
        Model model = new Model();
        IntVar x0 = model.intVar("x0", 0, 1);
        IntVar x1 = model.intVar("x1", 0, 99);
        IntVar x2 = model.intVar("x2", 0, 9);
        IntVar x3 = model.intVar("x3", 0, 1);
        model.scalar(new IntVar[]{x1, x0}, new int[]{1, -50}, "<=", 49).post();
        model.scalar(new IntVar[]{x2, x0}, new int[]{1, -7}, "<=", 2).post();
        model.scalar(new IntVar[]{x1, x3}, new int[]{1, -75}, "<=", 24).post();
        IntVar[] vars = {x0, x1, x2, x3};
        ForcedPGN pgn = new ForcedPGN(vars, 0, 10, 0, 3);
        pgn.init();
        pgn.size = pgn.desiredSize; // recorded values are 0
        model.getEnvironment().worldPush();
        pgn.fixSomeVariables();
        Assert.assertEquals(pgn.seen.get(2), List.of(1, 2));
    }
}
