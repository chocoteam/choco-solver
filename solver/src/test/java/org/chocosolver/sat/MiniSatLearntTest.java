/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.sat;

import gnu.trove.list.array.TIntArrayList;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Learnt clauses of {@link MiniSat}, and the unforgettable ones in particular.
 *
 * @author Jean-Guillaume Fages
 * @since 17/12/2026
 */
public class MiniSatLearntTest {

    /**
     * Two unforgettable clauses satisfied at the root: removing them must bring the index of the first
     * removable learnt clause back to 0 (it was decremented once only).
     */
    @Test(groups = "1s")
    public void testRemoveSatisfiedKeepsTheUnforgettableIndex() {
        MiniSat sat = new MiniSat(false, 0);
        int a = MiniSat.makeLiteral(sat.newVariable());
        int b = MiniSat.makeLiteral(sat.newVariable());
        int c = MiniSat.makeLiteral(sat.newVariable());
        int d = MiniSat.makeLiteral(sat.newVariable());
        sat.addUnforgettableLearnt(new TIntArrayList(new int[]{a, b}));
        sat.addUnforgettableLearnt(new TIntArrayList(new int[]{a, c}));
        Assert.assertEquals(sat.learnt_first_removable, 2);
        sat.uncheckedEnqueue(a); // both clauses satisfied at the root
        sat.topLevelCleanUp(); // simplify -> removeSatisfied(learnts)
        Assert.assertEquals(sat.nLearnts(), 0);
        Assert.assertEquals(sat.learnt_first_removable, 0);
        sat.addUnforgettableLearnt(new TIntArrayList(new int[]{b, c}));
        sat.addUnforgettableLearnt(new TIntArrayList(new int[]{b, d}));
        Assert.assertEquals(sat.nLearnts(), 2);
        Assert.assertEquals(sat.learnt_first_removable, 2);
    }

    /**
     * An unforgettable clause and a removable one, both satisfied, around a kept unforgettable clause.
     */
    @Test(groups = "1s")
    public void testRemoveSatisfiedMixed() {
        MiniSat sat = new MiniSat(false, 0);
        int a = MiniSat.makeLiteral(sat.newVariable());
        int b = MiniSat.makeLiteral(sat.newVariable());
        int c = MiniSat.makeLiteral(sat.newVariable());
        int d = MiniSat.makeLiteral(sat.newVariable());
        sat.addUnforgettableLearnt(new TIntArrayList(new int[]{a, b}));
        sat.addUnforgettableLearnt(new TIntArrayList(new int[]{c, d}));
        // a removable learnt clause, added as learnt by the conflict analysis
        ArrayClause cr = new ArrayClause(new TIntArrayList(new int[]{a, d}), true);
        sat.learnts.add(cr);
        sat.attachClause(cr);
        Assert.assertEquals(sat.learnt_first_removable, 2);
        sat.uncheckedEnqueue(a);
        sat.topLevelCleanUp();
        Assert.assertEquals(sat.nLearnts(), 1);
        Assert.assertEquals(sat.learnt_first_removable, 1);
    }
}
