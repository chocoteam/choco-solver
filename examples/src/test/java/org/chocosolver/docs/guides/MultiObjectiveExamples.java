/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / Optimizing several objectives"
 * (docs/content/guides/Solving/MultiObjective.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class MultiObjectiveExamples {

    /**
     * Choose projects: maximize the profit and the number of happy customers, budget 10.
     */
    private static IntVar[] model(Model model) {
        int[] cost = {4, 3, 5, 2, 6};
        int[] profit = {7, 4, 9, 2, 8};
        int[] customers = {1, 3, 2, 3, 4};
        BoolVar[] take = model.boolVarArray("take", 5);
        model.scalar(take, cost, "<=", 10).post();
        IntVar gain = model.intVar("gain", 0, 30);
        IntVar happy = model.intVar("happy", 0, 13);
        model.scalar(take, profit, "=", gain).post();
        model.scalar(take, customers, "=", happy).post();
        return new IntVar[]{gain, happy};
    }

    @Test(groups = "1s")
    public void pareto() {
        Model model = new Model();
        IntVar[] o = model(model);
        IntVar gain = o[0], happy = o[1];
        // tag::pareto[]
        // all the non-dominated solutions, both objectives maximized
        List<Solution> front = model.getSolver().findParetoFront(new IntVar[]{gain, happy}, Model.MAXIMIZE);
        for (Solution s : front) {
            System.out.println("gain = " + s.getIntVal(gain) + ", happy = " + s.getIntVal(happy));
        }
        // end::pareto[]
        Assert.assertTrue(front.size() > 1);
        for (Solution a : front) {
            for (Solution b : front) {
                boolean dominates = a.getIntVal(gain) >= b.getIntVal(gain) && a.getIntVal(happy) >= b.getIntVal(happy)
                        && (a.getIntVal(gain) > b.getIntVal(gain) || a.getIntVal(happy) > b.getIntVal(happy));
                Assert.assertFalse(dominates);
            }
        }
    }

    @Test(groups = "1s")
    public void lexico() {
        Model model = new Model();
        IntVar[] o = model(model);
        IntVar gain = o[0], happy = o[1];
        // tag::lexico[]
        // first the gain, then, among the best gains, the number of happy customers
        Solution best = model.getSolver().findLexOptimalSolution(new IntVar[]{gain, happy}, Model.MAXIMIZE);
        // end::lexico[]
        Assert.assertEquals(best.getIntVal(gain), 16);
    }

    @Test(groups = "1s")
    public void weighted() {
        Model model = new Model();
        IntVar[] o = model(model);
        IntVar gain = o[0], happy = o[1];
        // tag::weighted[]
        // a single objective: 2 * gain + 3 * happy
        IntVar score = model.intVar("score", 0, 2 * 30 + 3 * 13);
        model.scalar(new IntVar[]{gain, happy}, new int[]{2, 3}, "=", score).post();
        Solution best = model.getSolver().findOptimalSolution(score, Model.MAXIMIZE);
        // end::weighted[]
        Assert.assertNotNull(best);
    }
}
