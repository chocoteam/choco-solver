/*
 * This file is part of choco-parsers, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.parser.flatzinc.parser;

import org.chocosolver.parser.flatzinc.Flatzinc4Parser;
import org.chocosolver.parser.flatzinc.ast.Datas;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.constraints.Arithmetic;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.unary.BooleanConstraint;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.IOException;

/**
 * <br/>
 *
 * @author Charles Prud'homme
 * @since 18/10/12
 */
public class ConstraintTest extends GrammarTest {

    Model mSolver;
    Datas map;

    @BeforeMethod(alwaysRun = true)
    public void before() {
        mSolver = new Model();
        map = new Datas();
    }

    @Test(groups = "1s")
    public void test0() throws IOException {
        map.register("x", mSolver.intVar("x", 0, 2, true));
        Flatzinc4Parser fp = parser("constraint int_le(0,x); % 0<= x\n", mSolver, map);
        fp.constraint();
        Assert.assertEquals(mSolver.getCstrs().length, 1);
        Constraint c = mSolver.getCstrs()[0];
        Assert.assertTrue(c instanceof BooleanConstraint);
    }

    @Test(groups = "1s")
    public void test1() throws IOException {
        map.register("x", mSolver.intVar("x", -1, 2, true));
        Flatzinc4Parser fp = parser("constraint int_le(0,x); % 0<= x\n", mSolver, map);
        fp.constraint();
        Assert.assertEquals(mSolver.getCstrs().length, 1);
        Constraint c = mSolver.getCstrs()[0];
        Assert.assertTrue(c instanceof Arithmetic);
    }

    @Test(groups = "1s")
    public void test2() throws IOException {
        map.register("x", mSolver.intVar("x", 0, 2, true));
        map.register("y", mSolver.intVar("y", 0, 2, true));
        Flatzinc4Parser fp = parser("constraint int_lt(x,y); % x <= y\n", mSolver, map);
        fp.constraint();
        Assert.assertEquals(mSolver.getCstrs().length, 1);
        Constraint c = mSolver.getCstrs()[0];
        Assert.assertTrue(c instanceof Arithmetic);
    }


    @Test(groups = "1s")
    public void test3() throws IOException {
        map.register("x", mSolver.intVar("x", 0, 2, true));
        map.register("y", mSolver.intVar("y", 0, 2, true));
        Flatzinc4Parser fp = parser("constraint int_lin_eq([2,3],[x,y],10); % 0<= x\n", mSolver, map);
        fp.constraint();
        Assert.assertEquals(mSolver.getCstrs().length, 1);
        Constraint c = mSolver.getCstrs()[0];
//		// not even true (can be Arithmetic or Scalar)
//        Assert.assertTrue(c instanceof Sum);
    }

    @Test(groups = "1s")
    public void test4() throws IOException {
        map.register("q", mSolver.intVarArray("q", 2, 0, 2, true));
        Flatzinc4Parser fp = parser("constraint int_lin_eq([ 1, -1 ], [ q[1], q[2] ], -1);", mSolver, map);
        fp.constraint();
        Assert.assertEquals(mSolver.getCstrs().length, 1);
        Constraint c = mSolver.getCstrs()[0];
//		// not even true (can be Arithmetic or Scalar)
//        Assert.assertTrue(c instanceof Sum);
    }



    @Test(groups = "1s")
    public void disjunctiveStrictWithNegativeStarts() throws IOException {
        checkDisjunctiveStrict(-2, -1, 1, 1);
    }

    @Test(groups = "1s")
    public void disjunctiveStrictWithUnequalDurations() throws IOException {
        checkDisjunctiveStrict(-2, 1, 1, 2);
        checkDisjunctiveStrict(0, 3, 1, 2);
    }

    @Test(groups = "1s")
    public void disjunctiveStrictWithoutFeasibleSchedule() throws IOException {
        checkDisjunctiveStrict(-2, -1, 2, 2);
    }

    private void checkDisjunctiveStrict(int lb, int ub, int duration0, int duration1) throws IOException {
        int expected = 0;
        for (int start0 = lb; start0 <= ub; start0++) {
            for (int start1 = lb; start1 <= ub; start1++) {
                if (start0 + duration0 <= start1 || start1 + duration1 <= start0) {
                    expected++;
                }
            }
        }
        for (boolean lcg : new boolean[]{false, true}) {
            Model model = new Model(SettingsBuilder.init().setLCG(lcg));
            Datas datas = new Datas();
            IntVar[] starts = model.intVarArray("s", 2, lb, ub);
            datas.register("s", starts);
            Flatzinc4Parser fp = parser("constraint fzn_disjunctive_strict(s,["
                    + duration0 + "," + duration1 + "]);", model, datas);
            fp.constraint();

            int solutions = 0;
            while (model.getSolver().solve()) {
                int start0 = starts[0].getValue();
                int start1 = starts[1].getValue();
                Assert.assertTrue(start0 + duration0 <= start1 || start1 + duration1 <= start0);
                solutions++;
            }
            Assert.assertEquals(solutions, expected, "LCG = " + lcg);
        }
    }
}
