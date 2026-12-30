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
import org.chocosolver.solver.constraints.ConstraintsName;
import org.chocosolver.solver.constraints.unary.BooleanConstraint;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    @Test(groups = "1s")
    public void disjunctiveStrictUsesTightBigMWithVariableDurations() throws IOException {
        checkDisjunctiveStrictDomains(new int[]{-3, 1}, new int[]{-2, 2},
                new int[]{1, 2}, new int[]{1, 3}, true);
    }

    @Test(groups = "1s")
    public void disjunctiveStrictWithAlreadyOrderedDomains() throws IOException {
        checkDisjunctiveStrictDomains(new int[]{-4, -3}, new int[]{0, 1},
                new int[]{1, 2}, new int[]{1, 1}, false);
        checkDisjunctiveStrictDomains(new int[]{0, 1}, new int[]{-4, -3},
                new int[]{1, 1}, new int[]{1, 2}, false);
        checkDisjunctiveStrictDomains(new int[]{-1, -1}, new int[]{-1, -1},
                new int[]{0, 0}, new int[]{0, 0}, false);
    }

    @Test(groups = "1s")
    public void disjunctiveStrictWithZeroDuration() throws IOException {
        checkDisjunctiveStrictDomains(new int[]{-2, 0}, new int[]{-1, 1},
                new int[]{0, 0}, new int[]{1, 2}, true);
    }

    @Test(groups = "1s")
    public void disjunctiveStrictWithLargeBounds() throws IOException {
        checkDisjunctiveStrictDomains(new int[]{1_400_000_000, 1_400_000_002}, new int[]{-10, -8},
                new int[]{900_000_000, 900_000_000}, new int[]{1_400_000_010, 1_400_000_012}, false);
        checkDisjunctiveStrictDomains(new int[]{-10, -8}, new int[]{1_400_000_000, 1_400_000_002},
                new int[]{1_400_000_010, 1_400_000_012}, new int[]{900_000_000, 900_000_000}, false);
    }

    private void checkDisjunctiveStrictDomains(int[] start0Domain, int[] start1Domain,
                                               int[] duration0Domain, int[] duration1Domain,
                                               boolean expectBigM) throws IOException {
        Set<List<Integer>> expected = new HashSet<>();
        for (int start0 = start0Domain[0]; start0 <= start0Domain[1]; start0++) {
            for (int start1 = start1Domain[0]; start1 <= start1Domain[1]; start1++) {
                for (int duration0 = duration0Domain[0]; duration0 <= duration0Domain[1]; duration0++) {
                    for (int duration1 = duration1Domain[0]; duration1 <= duration1Domain[1]; duration1++) {
                        if ((long) start0 + duration0 <= start1 || (long) start1 + duration1 <= start0) {
                            expected.add(List.of(start0, start1, duration0, duration1));
                        }
                    }
                }
            }
        }
        for (boolean lcg : new boolean[]{false, true}) {
            Model model = new Model(SettingsBuilder.init().setLCG(lcg));
            IntVar[] starts = {model.intVar("s0", start0Domain[0], start0Domain[1]),
                    model.intVar("s1", start1Domain[0], start1Domain[1])};
            IntVar[] durations = {model.intVar("d0", duration0Domain[0], duration0Domain[1]),
                    model.intVar("d1", duration1Domain[0], duration1Domain[1])};
            Datas datas = new Datas();
            datas.register("s", starts);
            datas.register("d", durations);
            parser("constraint fzn_disjunctive_strict(s,d);", model, datas).constraint();
            if (expectBigM) {
                Assert.assertFalse(Arrays.stream(model.getCstrs()).anyMatch(c ->
                        ConstraintsName.IMPLIEDCONSTRAINT.equals(c.getName())),
                        "Representable Big-M bounds should keep scalar filtering");
            }
            Set<List<Integer>> actual = new HashSet<>();
            while (model.getSolver().solve()) {
                Assert.assertTrue(actual.add(List.of(starts[0].getValue(), starts[1].getValue(),
                        durations[0].getValue(), durations[1].getValue())), "Duplicate schedule, LCG = " + lcg);
            }
            Assert.assertEquals(actual, expected, "LCG = " + lcg);
        }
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
