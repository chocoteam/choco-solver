/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.set;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.SetVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;

/**
 * @author Dimitri Justeau-Allaire
 */
public class SortedSetIntsChannelTest {

    @Test(groups = "1s", timeOut=60000)
    public void testSimpleEnumeration() {
        Model model = new Model();
        IntVar[] ints = model.intVarArray(5, 0, 5);
        SetVar s = model.setVar(new int[] {}, new int[] {1, 2, 3, 4, 5});
        model.sortedSetIntsChanneling(s, ints, 0, 0).post();
        while (model.getSolver().solve()) {
            int[] values = s.getValue().toArray();
            Arrays.sort(values);
            for (int i = 0; i < ints.length; i++) {
                if (i < values.length) {
                    Assert.assertEquals(ints[i].getValue(), values[i]);
                } else {
                    Assert.assertEquals(ints[i].getValue(), 0);
                }
            }
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), Math.pow(2, 5));
    }

    // #1335: a smaller optional element can be added, which shifts the rank of a mandatory element.
    @Test(groups = "1s", timeOut=60000)
    public void testOptionalSmallerElementShiftsMandatoryElement() {
        Model model = new Model();
        SetVar s = model.setVar("s", new int[]{2}, new int[]{1, 2});
        IntVar[] x = model.intVarArray("x", 2, new int[]{0, 1, 2});
        model.sortedSetIntsChanneling(s, x, 0, 0).post();
        x[0].eq(1).post();
        Assert.assertTrue(model.getSolver().solve());
        Assert.assertEquals(s.getValue().toArray(), new int[]{1, 2});
        Assert.assertEquals(x[1].getValue(), 2);
    }

    @Test(groups = "1s", timeOut=60000)
    public void testOptionalSmallerElementShiftsMandatoryElementWithOffset() {
        Model model = new Model();
        SetVar s = model.setVar("s", new int[]{2}, new int[]{1, 2});
        IntVar[] x = model.intVarArray("x", 2, new int[]{0, 2, 3});
        model.sortedSetIntsChanneling(s, x, 0, 1).post();
        x[0].eq(2).post();
        Assert.assertTrue(model.getSolver().solve());
        Assert.assertEquals(s.getValue().toArray(), new int[]{1, 2});
        Assert.assertEquals(x[1].getValue(), 3);
    }

    @Test(groups = "1s", timeOut=60000)
    public void testSetLtWithOptionalSmallerElement() {
        Model model = new Model();
        SetVar a = model.setVar("a", new int[]{}, new int[]{1, 2});
        SetVar b = model.setVar("b", new int[]{2}, new int[]{2});
        model.member(2, a).post();
        model.setLt(a, b).post();
        Assert.assertTrue(model.getSolver().solve());
        Assert.assertEquals(a.getValue().toArray(), new int[]{1, 2});
    }

    @Test(groups = "1s", timeOut=60000)
    public void testOneValueCannotBelongToTheSet() {
        Model model = new Model();
        IntVar[] ints = model.intVarArray(5, 0, 4);
        SetVar s = model.setVar(new int[] {}, new int[] {1, 2, 3, 4, 5});
        model.sortedSetIntsChanneling(s, ints, 0, 0).post();
        while (model.getSolver().solve()) {
            int[] values = s.getValue().toArray();
            Arrays.sort(values);
            for (int i = 0; i < ints.length; i++) {
                if (i < values.length) {
                    Assert.assertEquals(ints[i].getValue(), values[i]);
                } else {
                    Assert.assertEquals(ints[i].getValue(), 0);
                }
            }
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), Math.pow(2, 4));
    }

    @Test(groups = "1s", timeOut=60000)
    public void testNullValueNotInDomain() {
        Model model = new Model();
        IntVar[] ints = model.intVarArray(5, 1, 5);
        SetVar s = model.setVar(new int[] {}, new int[] {1, 2, 3, 4, 5});
        model.sortedSetIntsChanneling(s, ints, 0, 0).post();
        while (model.getSolver().solve()) {
            int[] values = s.getValue().toArray();
            Arrays.sort(values);
            for (int i = 0; i < ints.length; i++) {
                if (i < values.length) {
                    Assert.assertEquals(ints[i].getValue(), values[i]);
                } else {
                    Assert.assertEquals(ints[i].getValue(), 0);
                }
            }
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
    }

    @Test(groups = "1s", timeOut=60000)
    public void testLessIntsThanMaxSetSize() {
        Model model = new Model();
        IntVar[] ints = model.intVarArray(5, 0, 8);
        SetVar s = model.setVar(new int[] {}, new int[] {1, 2, 3, 4, 5, 6, 7, 8});
        model.sortedSetIntsChanneling(s, ints, 0, 0).post();
        while (model.getSolver().solve()) {
            int[] values = s.getValue().toArray();
            Arrays.sort(values);
            for (int i = 0; i < ints.length; i++) {
                if (i < values.length) {
                    Assert.assertEquals(ints[i].getValue(), values[i]);
                } else {
                    Assert.assertEquals(ints[i].getValue(), 0);
                }
            }
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), Math.pow(2, 8));
    }

    @Test(groups = "1s", timeOut=60000)
    public void testMoreIntsThanMaxSetSize() {
        Model model = new Model();
        IntVar[] ints = model.intVarArray(10, 0, 5);
        SetVar s = model.setVar(new int[] {}, new int[] {1, 2, 3, 4, 5});
        model.sortedSetIntsChanneling(s, ints, 0, 0).post();
        while (model.getSolver().solve()) {
            int[] values = s.getValue().toArray();
            Arrays.sort(values);
            for (int i = 0; i < ints.length; i++) {
                if (i < values.length) {
                    Assert.assertEquals(ints[i].getValue(), values[i]);
                } else {
                    Assert.assertEquals(ints[i].getValue(), 0);
                }
            }
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), Math.pow(2, 5));
    }
}
