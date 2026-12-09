/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver;

import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.RealVar;
import org.chocosolver.solver.variables.SetVar;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SolutionTest {

    @Test
    public void testCopyEmptySolutionSuccess() {
        final Solution emptySolution = new Solution(null);
        Assert.assertNotSame(emptySolution, emptySolution.copySolution());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExistsVarOnEmptySolution() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        Solution solution = new Solution(model, x);
        Assert.assertFalse(solution.exists());
        Assert.assertFalse(solution.exists(x));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExistsVarOnPartialSolution() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        Solution solution = new Solution(model, x, y);
        solution.setIntVal(x, 3);
        Assert.assertTrue(solution.exists());
        Assert.assertTrue(solution.exists(x));
        Assert.assertFalse(solution.exists(y));
        Assert.assertEquals(solution.getIntVal(x), 3);
        // getters are unchanged: a missing value still throws
        Assert.assertThrows(SolverException.class, () -> solution.getIntVal(y));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExistsVarAfterRecord() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        model.arithm(x, "<", y).post();
        Solution solution = new Solution(model, x);
        Assert.assertTrue(model.getSolver().solve());
        solution.record();
        Assert.assertTrue(solution.exists(x));
        Assert.assertEquals(solution.getIntVal(x), x.getValue());
        // y is not declared in varsToStore
        Assert.assertFalse(solution.exists(y));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExistsVarNotInstantiatedAtRecord() throws ContradictionException {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        model.arithm(x, "=", 2).post();
        Solution solution = new Solution(model, x, y);
        model.getSolver().propagate();
        // x is instantiated by propagation, y is not
        solution.record();
        Assert.assertTrue(solution.exists());
        Assert.assertTrue(solution.exists(x));
        Assert.assertFalse(solution.exists(y));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExistsVarOnConstant() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar cst = model.intVar(3);
        Solution solution = new Solution(model, x);
        Assert.assertFalse(solution.exists(cst));
        solution.setIntVal(x, 1);
        // a constant always has a value, once a solution exists
        Assert.assertTrue(solution.exists(cst));
        Assert.assertEquals(solution.getIntVal(cst), 3);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExistsVarOtherKinds() {
        Model model = new Model();
        BoolVar b1 = model.boolVar("b1");
        BoolVar b2 = model.boolVar("b2");
        SetVar s1 = model.setVar("s1", new int[]{}, new int[]{1, 2, 3});
        SetVar s2 = model.setVar("s2", new int[]{}, new int[]{1, 2, 3});
        RealVar r1 = model.realVar("r1", 0., 1., 0.01);
        RealVar r2 = model.realVar("r2", 0., 1., 0.01);
        Solution solution = new Solution(model, b1, b2, s1, s2, r1, r2);
        solution.setIntVal(b1, 1);
        solution.setSetVal(s1, new int[]{1, 3});
        solution.setRealBounds(r1, new double[]{0.5, 0.51});
        Assert.assertTrue(solution.exists(b1));
        Assert.assertFalse(solution.exists(b2));
        Assert.assertTrue(solution.exists(s1));
        Assert.assertFalse(solution.exists(s2));
        Assert.assertTrue(solution.exists(r1));
        Assert.assertFalse(solution.exists(r2));
        // an int value does not make a set or real value available, and vice versa
        Solution onlyInt = new Solution(model, b1, s1, r1);
        onlyInt.setIntVal(b1, 0);
        Assert.assertFalse(onlyInt.exists(s1));
        Assert.assertFalse(onlyInt.exists(r1));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testExistsVarAfterCopy() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        Solution solution = new Solution(model, x, y);
        solution.setIntVal(x, 4);
        Solution copy = solution.copySolution();
        Assert.assertTrue(copy.exists(x));
        Assert.assertFalse(copy.exists(y));
        Assert.assertEquals(copy.getIntVal(x), 4);
    }
}
