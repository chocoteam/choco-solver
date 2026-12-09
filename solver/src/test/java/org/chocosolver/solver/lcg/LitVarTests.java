/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.lcg;

import org.chocosolver.sat.MiniSat;
import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.impl.BitsetIntVarImpl;
import org.chocosolver.solver.variables.impl.IntVarEagerLit;
import org.chocosolver.solver.variables.view.bool.BoolEqView;
import org.chocosolver.solver.variables.view.bool.BoolGeqView;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.chocosolver.solver.variables.IntVar.*;

/**
 * <br/>
 *
 * @author Charles Prud'homme
 * @since 27/11/2023
 */
public class LitVarTests {

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar0() {
        Model model = new Model("LCG testBoolVar0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar b = model.boolVar("b");
        Assert.assertEquals(b.satVar(), 2);

        Assert.assertEquals(b.getLit(-42, LR_EQ), 0);
        Assert.assertEquals(b.getLit(-1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(0, LR_EQ), 4);
        Assert.assertEquals(b.getLit(1, LR_EQ), 5);
        Assert.assertEquals(b.getLit(2, LR_EQ), 0);
        Assert.assertEquals(b.getLit(42, LR_EQ), 0);

        Assert.assertEquals(b.getLit(-42, LR_NE), 1);
        Assert.assertEquals(b.getLit(-1, LR_NE), 1);
        Assert.assertEquals(b.getLit(0, LR_NE), 5);
        Assert.assertEquals(b.getLit(1, LR_NE), 4);
        Assert.assertEquals(b.getLit(2, LR_NE), 1);
        Assert.assertEquals(b.getLit(42, LR_NE), 1);

        Assert.assertEquals(b.getLit(-42, LR_GE), 1);
        Assert.assertEquals(b.getLit(-1, LR_GE), 1);
        Assert.assertEquals(b.getLit(0, LR_GE), 1);
        Assert.assertEquals(b.getLit(1, LR_GE), b.getLit(1, LR_EQ));
        Assert.assertEquals(b.getLit(2, LR_GE), 0);
        Assert.assertEquals(b.getLit(42, LR_GE), 0);

        Assert.assertEquals(b.getLit(-42, LR_LE), 0);
        Assert.assertEquals(b.getLit(-1, LR_LE), 0);
        Assert.assertEquals(b.getLit(0, LR_LE), b.getLit(0, LR_EQ));
        Assert.assertEquals(b.getLit(1, LR_LE), 1);
        Assert.assertEquals(b.getLit(2, LR_LE), 1);
        Assert.assertEquals(b.getLit(42, LR_LE), 1);

        Assert.assertEquals(b.getMinLit(), b.getLit(-1, LR_LE));
        Assert.assertEquals(b.getMaxLit(), b.getLit(2, LR_GE));
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar1() throws ContradictionException {
        Model model = new Model("LCG testBoolVar1",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar b = model.boolVar("b");
        Assert.assertTrue(b.setToTrue(Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), b.getLit(0, LR_LE));
        Assert.assertEquals(b.getMaxLit(), b.getLit(2, LR_GE));
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar2() throws ContradictionException {
        Model model = new Model("LCG testBoolVar2",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar b = model.boolVar("b");
        Assert.assertTrue(b.setToFalse(Cause.Null));

        Assert.assertEquals(b.getValLit(), 5);
        Assert.assertEquals(b.getMinLit(), b.getLit(-1, LR_LE));
        Assert.assertEquals(b.getMaxLit(), b.getLit(1, LR_GE));
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar3() {
        Model model = new Model("LCG testBoolVar0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar a = model.boolVar("a");
        BoolVar b = a.not();
        Assert.assertEquals(b.satVar(), -3);

        Assert.assertEquals(b.getLit(-42, LR_EQ), 0);
        Assert.assertEquals(b.getLit(-1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(0, LR_EQ), 5);
        Assert.assertEquals(b.getLit(1, LR_EQ), 4);
        Assert.assertEquals(b.getLit(2, LR_EQ), 0);
        Assert.assertEquals(b.getLit(42, LR_EQ), 0);

        Assert.assertEquals(b.getLit(-42, LR_NE), 1);
        Assert.assertEquals(b.getLit(-1, LR_NE), 1);
        Assert.assertEquals(b.getLit(0, LR_NE), 4);
        Assert.assertEquals(b.getLit(1, LR_NE), 5);
        Assert.assertEquals(b.getLit(2, LR_NE), 1);
        Assert.assertEquals(b.getLit(42, LR_NE), 1);

        Assert.assertEquals(b.getLit(-42, LR_GE), 1);
        Assert.assertEquals(b.getLit(-1, LR_GE), 1);
        Assert.assertEquals(b.getLit(0, LR_GE), 1);
        Assert.assertEquals(b.getLit(1, LR_GE), b.getLit(1, LR_EQ));
        Assert.assertEquals(b.getLit(2, LR_GE), 0);
        Assert.assertEquals(b.getLit(42, LR_GE), 0);

        Assert.assertEquals(b.getLit(-42, LR_LE), 0);
        Assert.assertEquals(b.getLit(-1, LR_LE), 0);
        Assert.assertEquals(b.getLit(0, LR_LE), b.getLit(0, LR_EQ));
        Assert.assertEquals(b.getLit(1, LR_LE), 1);
        Assert.assertEquals(b.getLit(2, LR_LE), 1);
        Assert.assertEquals(b.getLit(42, LR_LE), 1);

        Assert.assertEquals(b.getMinLit(), b.getLit(-1, LR_LE));
        Assert.assertEquals(b.getMaxLit(), b.getLit(2, LR_GE));
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar4() throws ContradictionException {
        Model model = new Model("LCG testBoolVar1",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar a = model.boolVar("a");
        BoolVar b = a.not();
        Assert.assertTrue(b.setToTrue(Cause.Null));

        Assert.assertEquals(b.getValLit(), 5);
        Assert.assertEquals(b.getMinLit(), b.getLit(0, LR_LE));
        Assert.assertEquals(b.getMaxLit(), b.getLit(2, LR_GE));
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar5() throws ContradictionException {
        Model model = new Model("LCG testBoolVar2",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar a = model.boolVar("a");
        BoolVar b = a.not();
        Assert.assertTrue(b.setToFalse(Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), b.getLit(-1, LR_LE));
        Assert.assertEquals(b.getMaxLit(), b.getLit(1, LR_GE));
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar6() {
        Model model = new Model("LCG testBoolVar0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar b1 = model.boolVar("b1");
        BoolVar b2 = model.boolVar("b2");
        Assert.assertEquals(b1.satVar(), 2);
        Assert.assertEquals(b2.satVar(), 3);

        Assert.assertEquals(b1.getLit(0, LR_EQ), 4);
        Assert.assertEquals(b1.getLit(1, LR_EQ), 5);
        Assert.assertEquals(b1.getLit(0, LR_NE), 5);
        Assert.assertEquals(b1.getLit(1, LR_NE), 4);

        Assert.assertEquals(b2.getLit(0, LR_EQ), 6);
        Assert.assertEquals(b2.getLit(1, LR_EQ), 7);
        Assert.assertEquals(b2.getLit(0, LR_NE), 7);
        Assert.assertEquals(b2.getLit(1, LR_NE), 6);
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolVar7() {
        Model model = new Model("LCG testBoolVar0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        BoolVar b1 = model.boolVar("b1");
        IntVar v1 = new IntVarEagerLit(new BitsetIntVarImpl("b", 2, 3, model));
        BoolVar b2 = new BoolEqView<>(v1, 2);
        BoolVar b3 = new BoolEqView<>(v1, 3);

        Assert.assertEquals(b1.satVar(), 2);
        Assert.assertEquals(b2.satVar(), 3);
        Assert.assertEquals(b3.satVar(), 4);

        Assert.assertEquals(b1.getLit(0, LR_EQ), 4);
        Assert.assertEquals(b1.getLit(1, LR_EQ), 5);
        Assert.assertEquals(b1.getLit(0, LR_NE), 5);
        Assert.assertEquals(b1.getLit(1, LR_NE), 4);

        Assert.assertEquals(v1.getLit(2, LR_EQ), 7);
        Assert.assertEquals(v1.getLit(3, LR_EQ), 9);
        Assert.assertEquals(v1.getLit(2, LR_NE), 6);
        Assert.assertEquals(v1.getLit(3, LR_NE), 8);

        Assert.assertEquals(b2.getLit(0, LR_EQ), 6);
        Assert.assertEquals(b2.getLit(1, LR_EQ), 7);
        Assert.assertEquals(b2.getLit(0, LR_NE), 7);
        Assert.assertEquals(b2.getLit(1, LR_NE), 6);

        Assert.assertEquals(b3.getLit(0, LR_EQ), 8);
        Assert.assertEquals(b3.getLit(1, LR_EQ), 9);
        Assert.assertEquals(b3.getLit(0, LR_NE), 9);
        Assert.assertEquals(b3.getLit(1, LR_NE), 8);
    }

    @DataProvider(name = "range")
    private Object[][] range() {
        return new Object[][]{
                {1, 2},
                {11, 12},
                {-2, -1},
                {-12, -11},
                {0, 1},
                {-1, 0}
        };
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "range")
    public void testIntVarEL0(int l, int u) {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", l, u, model));

        Assert.assertEquals(b.getLit(l - 100, LR_EQ), 0);
        Assert.assertEquals(b.getLit(l - 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(l, LR_EQ), 5);
        Assert.assertEquals(b.getLit(u, LR_EQ), 7);
        Assert.assertEquals(b.getLit(u + 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(u + 100, LR_EQ), 0);

        Assert.assertEquals(b.getLit(l - 100, LR_NE), 1);
        Assert.assertEquals(b.getLit(l - 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(l, LR_NE), 4);
        Assert.assertEquals(b.getLit(u, LR_NE), 6);
        Assert.assertEquals(b.getLit(u + 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(u + 100, LR_NE), 1);

        Assert.assertEquals(b.getLit(l - 100, LR_GE), 1);
        Assert.assertEquals(b.getLit(l - 1, LR_GE), 1);
        Assert.assertEquals(b.getLit(l, LR_GE), 9);
        Assert.assertEquals(b.getLit(u, LR_GE), 11);
        Assert.assertEquals(b.getLit(u + 1, LR_GE), 0);
        Assert.assertEquals(b.getLit(u + 100, LR_GE), 0);

        Assert.assertEquals(b.getLit(l - 100, LR_LE), 0);
        Assert.assertEquals(b.getLit(l - 1, LR_LE), 0);
        Assert.assertEquals(b.getLit(l, LR_LE), 10);
        Assert.assertEquals(b.getLit(u, LR_LE), 12);
        Assert.assertEquals(b.getLit(u + 1, LR_LE), 1);
        Assert.assertEquals(b.getLit(u + 100, LR_LE), 1);

        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(u, LR_LE)));
        Assert.assertNotEquals(b.getLit(l - 1, LR_LE), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertNotEquals(b.getLit(u + 1, LR_GE), MiniSat.neg(b.getLit(u, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "range")
    public void testIntVarEL1(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL1",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", l, u, model));
        Assert.assertTrue(b.instantiateTo(u, Cause.Null));

        Assert.assertEquals(b.getValLit(), 6);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(u, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(u, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "range")
    public void testIntVarEL2(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", l, u, model));
        Assert.assertTrue(b.instantiateTo(l, Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(l, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"})
    public void testIntVarLL0() {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = model.intVar("a", 1, 3, true);
        // those fail
//        Assert.assertEquals(b.getEQLit(-42), 0);
//        Assert.assertEquals(b.getEQLit(0), 0);
//        Assert.assertEquals(b.getEQLit(1), 5);
//        Assert.assertEquals(b.getEQLit(2), 7);
//        Assert.assertEquals(b.getEQLit(3), 0);
//        Assert.assertEquals(b.getEQLit(42), 0);

//        Assert.assertEquals(b.getNELit(-42), 1);
//        Assert.assertEquals(b.getNELit(0), 1);
//        Assert.assertEquals(b.getNELit(1), 4);
//        Assert.assertEquals(b.getNELit(2), 6);
//        Assert.assertEquals(b.getNELit(3), 1);
//        Assert.assertEquals(b.getNELit(42), 1);

        Assert.assertEquals(b.getLit(-42, LR_GE), 1);
        Assert.assertEquals(b.getLit(0, LR_GE), 1);
        Assert.assertEquals(b.getLit(1, LR_GE), 1);
        Assert.assertEquals(b.getLit(2, LR_GE), 7);
        Assert.assertEquals(b.getLit(3, LR_GE), 9);
        Assert.assertEquals(b.getLit(4, LR_GE), 0);
        Assert.assertEquals(b.getLit(42, LR_GE), 0);

        Assert.assertEquals(b.getLit(-42, LR_LE), 0);
        Assert.assertEquals(b.getLit(0, LR_LE), 0);
        Assert.assertEquals(b.getLit(1, LR_LE), 6);
        Assert.assertEquals(b.getLit(2, LR_LE), 8);
        Assert.assertEquals(b.getLit(3, LR_LE), 1);
        Assert.assertEquals(b.getLit(4, LR_LE), 1);
        Assert.assertEquals(b.getLit(42, LR_LE), 1);

        Assert.assertEquals(b.getMinLit(), 0);
        Assert.assertEquals(b.getMaxLit(), 3);
    }

    @Test(groups = {"1s", "lcg"})
    public void testIntVarLL1() throws ContradictionException {
        Model model = new Model("LCG testIntVarEL1",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = model.intVar("a", 1, 3, true);
        Assert.assertTrue(b.instantiateTo(1, Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), 0);
        Assert.assertEquals(b.getMaxLit(), 7);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(1, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(1, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"})
    public void testIntVarLL2() throws ContradictionException {
        Model model = new Model("LCG testIntVarEL2",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = model.intVar("a", 1, 3, true);
        Assert.assertTrue(b.instantiateTo(2, Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), 6);
        Assert.assertEquals(b.getMaxLit(), 9);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(2, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(2, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"})
    public void testIntVarLL3() throws ContradictionException {
        Model model = new Model("LCG testIntVarEL3",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = model.intVar("a", 1, 3, true);
        Assert.assertTrue(b.instantiateTo(3, Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), 6);
        Assert.assertEquals(b.getMaxLit(), 3);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(3, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), 3);
    }

    @DataProvider(name = "holes")
    private Object[][] holes() {
        return new Object[][]{
                {10, 100},
                {-100, -10},
                {0, 100},
                {-100, 0},
                {-100, 100},
        };
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL0(int l, int u) {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));

        Assert.assertEquals(b.getLit(l - 100, LR_EQ), 0);
        Assert.assertEquals(b.getLit(l - 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(l, LR_EQ), 5);
        Assert.assertEquals(b.getLit(l + 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(u - 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(u, LR_EQ), 7);
        Assert.assertEquals(b.getLit(u + 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(u + 100, LR_EQ), 0);

        Assert.assertEquals(b.getLit(l - 100, LR_NE), 1);
        Assert.assertEquals(b.getLit(l - 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(l, LR_NE), 4);
        Assert.assertEquals(b.getLit(l + 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(u - 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(u, LR_NE), 6);
        Assert.assertEquals(b.getLit(u + 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(u + 100, LR_NE), 1);

        Assert.assertEquals(b.getLit(l - 100, LR_GE), 1);
        Assert.assertEquals(b.getLit(l - 1, LR_GE), 1);
        Assert.assertEquals(b.getLit(l, LR_GE), 9);
        Assert.assertEquals(b.getLit(l + 1, LR_GE), 11);
        Assert.assertEquals(b.getLit(u - 1, LR_GE), 11);
        Assert.assertEquals(b.getLit(u, LR_GE), 11);
        Assert.assertEquals(b.getLit(u + 1, LR_GE), 0);
        Assert.assertEquals(b.getLit(u + 100, LR_GE), 0);

        Assert.assertEquals(b.getLit(l - 100, LR_LE), 0);
        Assert.assertEquals(b.getLit(l - 1, LR_LE), 0);
        Assert.assertEquals(b.getLit(l, LR_LE), 10);
        Assert.assertEquals(b.getLit(l + 1, LR_LE), 10);
        Assert.assertEquals(b.getLit(u - 1, LR_LE), 10);
        Assert.assertEquals(b.getLit(u, LR_LE), 12);
        Assert.assertEquals(b.getLit(u + 1, LR_LE), 1);
        Assert.assertEquals(b.getLit(u + 100, LR_LE), 1);

        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(u, LR_LE)));
        Assert.assertNotEquals(b.getLit(l - 1, LR_LE), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertNotEquals(b.getLit(u + 1, LR_GE), MiniSat.neg(b.getLit(u, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL1(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));
        Assert.assertTrue(b.instantiateTo(u, Cause.Null));

        Assert.assertEquals(b.getValLit(), 6);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(u, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(u, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL2(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));
        Assert.assertTrue(b.instantiateTo(l, Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(l, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL4(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));
        Assert.assertTrue(b.updateLowerBound(l + (u - l) / 2, Cause.Null));

        Assert.assertEquals(b.getValLit(), 6);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(u, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(u, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL5(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));
        Assert.assertTrue(b.updateUpperBound(l + (u - l) / 2, Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(l, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL6(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));
        Assert.assertTrue(b.removeValue(l, Cause.Null));

        Assert.assertEquals(b.getValLit(), 6);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(u, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(u, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL7(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));
        Assert.assertTrue(b.removeValue(u, Cause.Null));

        Assert.assertEquals(b.getValLit(), 4);
        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(l, LR_LE)));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testIntVarSL8(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testIntVarEL0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", new int[]{l, u}, model));
        Assert.assertFalse(b.removeValue(l + (u - l) / 2, Cause.Null));
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testBoolEqView0(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testBoolEqView0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar x = new IntVarEagerLit(new BitsetIntVarImpl("b", l, u, model));
        int t = l + (u - l) / 2;
        BoolVar b = new BoolEqView<>(x, t);
        Assert.assertEquals(b.getLit(-1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(0, LR_EQ), x.getLit(t, LR_NE));
        Assert.assertEquals(b.getLit(1, LR_EQ), x.getLit(t, LR_EQ));
        Assert.assertEquals(b.getLit(2, LR_EQ), 0);

        Assert.assertEquals(b.getLit(-1, LR_NE), 1);
        Assert.assertEquals(b.getLit(0, LR_NE), x.getLit(t, LR_EQ));
        Assert.assertEquals(b.getLit(1, LR_NE), x.getLit(t, LR_NE));
        Assert.assertEquals(b.getLit(2, LR_NE), 1);

        Assert.assertEquals(b.getLit(-1, LR_GE), 1);
        Assert.assertEquals(b.getLit(0, LR_GE), 1);
        Assert.assertEquals(b.getLit(1, LR_GE), x.getLit(t, LR_EQ));
        Assert.assertEquals(b.getLit(2, LR_GE), 0);

        Assert.assertEquals(b.getLit(-1, LR_LE), 0);
        Assert.assertEquals(b.getLit(0, LR_LE), x.getLit(t, LR_NE));
        Assert.assertEquals(b.getLit(1, LR_LE), 1);
        Assert.assertEquals(b.getLit(2, LR_LE), 1);
    }

    @Test(groups = {"1s", "lcg"}, dataProvider = "holes")
    public void testBoolGeqView0(int l, int u) throws ContradictionException {
        Model model = new Model("LCG testBoolLeqView0",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        IntVar x = new IntVarEagerLit(new BitsetIntVarImpl("b", l, u, model));
        int t = l + (u - l) / 2;
        BoolVar b = new BoolGeqView<>(x, t);
        Assert.assertEquals(b.getLit(-1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(0, LR_EQ), x.getLit(t - 1, LR_LE));
        Assert.assertEquals(b.getLit(1, LR_EQ), x.getLit(t, LR_GE));
        Assert.assertEquals(b.getLit(2, LR_EQ), 0);

        Assert.assertEquals(b.getLit(-1, LR_NE), 1);
        Assert.assertEquals(b.getLit(0, LR_NE), x.getLit(t, LR_GE));
        Assert.assertEquals(b.getLit(1, LR_NE), x.getLit(t - 1, LR_LE));
        Assert.assertEquals(b.getLit(2, LR_NE), 1);

        Assert.assertEquals(b.getLit(-1, LR_GE), 1);
        Assert.assertEquals(b.getLit(0, LR_GE), 1);
        Assert.assertEquals(b.getLit(1, LR_GE), x.getLit(t, LR_GE));
        Assert.assertEquals(b.getLit(2, LR_GE), 0);

        Assert.assertEquals(b.getLit(-1, LR_LE), 0);
        Assert.assertEquals(b.getLit(0, LR_LE), x.getLit(t - 1, LR_LE));
        Assert.assertEquals(b.getLit(1, LR_LE), 1);
        Assert.assertEquals(b.getLit(2, LR_LE), 1);
    }

    @Test(groups = {"1s", "lcg"})
        public void testCste10() {
        Model model = new Model("LCG testCste10",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        int l = 10;
        IntVar b = new IntVarEagerLit(new BitsetIntVarImpl("b", l, l, model));

        Assert.assertEquals(b.getLit(l - 100, LR_EQ), 0);
        Assert.assertEquals(b.getLit(l - 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(l, LR_EQ), 1);
        Assert.assertEquals(b.getLit(l + 1, LR_EQ), 0);
        Assert.assertEquals(b.getLit(l + 100, LR_EQ), 0);

        Assert.assertEquals(b.getLit(l - 100, LR_NE), 1);
        Assert.assertEquals(b.getLit(l - 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(l, LR_NE), 0);
        Assert.assertEquals(b.getLit(l + 1, LR_NE), 1);
        Assert.assertEquals(b.getLit(l + 100, LR_NE), 1);

        Assert.assertEquals(b.getLit(l - 100, LR_GE), 1);
        Assert.assertEquals(b.getLit(l - 1, LR_GE), 1);
        Assert.assertEquals(b.getLit(l, LR_GE), 1);
        Assert.assertEquals(b.getLit(l + 1, LR_GE), 0);
        Assert.assertEquals(b.getLit(l + 100, LR_GE), 0);

        Assert.assertEquals(b.getLit(l - 100, LR_LE), 0);
        Assert.assertEquals(b.getLit(l - 1, LR_LE), 0);
        Assert.assertEquals(b.getLit(l, LR_LE), 1);
        Assert.assertEquals(b.getLit(l + 1, LR_LE), 1);
        Assert.assertEquals(b.getLit(l + 100, LR_LE), 1);

        Assert.assertEquals(b.getMinLit(), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getMaxLit(), MiniSat.neg(b.getLit(l, LR_LE)));
        Assert.assertEquals(b.getLit(l - 1, LR_LE), MiniSat.neg(b.getLit(l, LR_GE)));
        Assert.assertEquals(b.getLit(l + 1, LR_GE), MiniSat.neg(b.getLit(l, LR_LE)));
    }

    /**
     * Bound literals of a lazy-literal variable are created on demand, in any order, and kept in
     * a sorted chain ({@code StrongBound}). A value must always map to the same literal, two values
     * to two literals, and the literals of the current bounds must be true.
     */
    @Test(groups = {"1s", "lcg"})
    public void testIntVarLLRandomOrder() throws ContradictionException {
        Model model = new Model("LCG testIntVarLLRandomOrder",
                SettingsBuilder.init().setLCG(true)
                        .setWarnUser(true));
        int lb = -500;
        int ub = 500;
        IntVar x = model.intVar("x", lb, ub, true);
        MiniSat sat = model.getSolver().getSat();
        java.util.Random rnd = new java.util.Random(0);
        java.util.Map<Integer, Integer> ge = new java.util.HashMap<>();
        java.util.Map<Integer, Integer> owner = new java.util.HashMap<>();
        for (int round = 0; round < 200; round++) {
            if (rnd.nextInt(4) == 0) {
                model.getEnvironment().worldPush();
                sat.pushTrailMarker();
                int a = x.getLB() + rnd.nextInt(x.getUB() - x.getLB() + 1);
                int b = x.getLB() + rnd.nextInt(x.getUB() - x.getLB() + 1);
                x.updateLowerBound(Math.min(a, b), Cause.Null);
                x.updateUpperBound(Math.max(a, b), Cause.Null);
            } else if (rnd.nextInt(4) == 0 && model.getEnvironment().getWorldIndex() > 0) {
                model.getEnvironment().worldPop();
                sat.cancelUntil(sat.trailMarker() - 1);
            }
            for (int k = 0; k < 20; k++) {
                int v = x.getLB() + rnd.nextInt(x.getUB() - x.getLB() + 1);
                int lit = x.getLit(v, LR_GE);
                if (v == x.getLB()) {
                    Assert.assertEquals(sat.valueLit(lit), MiniSat.lTrue, "[x >= " + v + "]");
                    continue;
                }
                Assert.assertEquals(sat.valueLit(lit), MiniSat.lUndef, "[x >= " + v + "]");
                Integer prev = ge.putIfAbsent(v, lit);
                if (prev != null) {
                    Assert.assertEquals(lit, (int) prev, "[x >= " + v + "]");
                } else {
                    Integer other = owner.putIfAbsent(lit, v);
                    Assert.assertNull(other, "[x >= " + v + "] and [x >= " + other + "]");
                }
                Assert.assertEquals(x.getLit(v - 1, LR_LE), MiniSat.neg(lit));
            }
            Assert.assertEquals(sat.valueLit(x.getLit(x.getUB(), LR_LE)), MiniSat.lTrue);
        }
    }

    @Test(groups = {"1s", "lcg"})
    public void testSignedVar() {
        for (int v = 0; v < 10; v++) {
            int pos = MiniSat.makeLiteral(v, true);
            int neg = MiniSat.neg(pos);
            Assert.assertEquals(MiniSat.signedVar(pos), v);
            Assert.assertEquals(MiniSat.signedVar(neg), -v - 1);
            Assert.assertEquals(MiniSat.makeLiteral(MiniSat.signedVar(pos)), pos);
            Assert.assertEquals(MiniSat.makeLiteral(MiniSat.signedVar(neg)), neg);
        }
    }

    @DataProvider(name = "affine")
    public Object[][] affine() {
        List<Object[]> args = new ArrayList<>();
        for (int a : new int[]{1, -1, 2, -2, 3, -3, 7}) {
            for (int b : new int[]{0, 1, -3}) {
                for (int zl : new int[]{0, -2}) {
                    args.add(new Object[]{a, b, zl});
                }
            }
        }
        return args.toArray(new Object[0][0]);
    }

    /**
     * Literals of y = a.z + b, compared with the literals of z computed independently.
     * z in [0, 1] (a BoolVar) when zl = 0, z in [-2, 2] otherwise.
     */
    @Test(groups = {"1s", "lcg"}, dataProvider = "affine")
    public void testIntAffineViewLit(int a, int b, int zl) {
        Model model = new Model("LCG testIntAffineViewLit",
                SettingsBuilder.init().setLCG(true));
        int zu = zl == 0 ? 1 : 2;
        IntVar z = model.intVar("z", zl, zu);
        IntVar y = model.intView(a, z, b);
        int lo = Math.min(a * zl, a * zu) + b - Math.abs(a) - 1;
        int hi = Math.max(a * zl, a * zu) + b + Math.abs(a) + 1;
        for (int v = lo; v <= hi; v++) {
            String msg = "a=" + a + ", b=" + b + ", z in [" + zl + "," + zu + "], v=" + v;
            int d = v - b;
            if (d % a != 0) {
                // y can never be equal to v
                Assert.assertEquals(y.getLit(v, LR_EQ), 0, msg);
                Assert.assertEquals(y.getLit(v, LR_NE), 1, msg);
            } else {
                Assert.assertEquals(y.getLit(v, LR_EQ), z.getLit(d / a, LR_EQ), msg);
                Assert.assertEquals(y.getLit(v, LR_NE), z.getLit(d / a, LR_NE), msg);
            }
            if (a > 0) {
                // a.z >= d <=> z >= ceil(d / a) ; a.z <= d <=> z <= floor(d / a)
                Assert.assertEquals(y.getLit(v, LR_GE), z.getLit(-Math.floorDiv(-d, a), LR_GE), msg);
                Assert.assertEquals(y.getLit(v, LR_LE), z.getLit(Math.floorDiv(d, a), LR_LE), msg);
            } else {
                // a.z >= d <=> z <= floor(d / a) ; a.z <= d <=> z >= ceil(d / a)
                Assert.assertEquals(y.getLit(v, LR_GE), z.getLit(Math.floorDiv(d, a), LR_LE), msg);
                Assert.assertEquals(y.getLit(v, LR_LE), z.getLit(-Math.floorDiv(-d, a), LR_GE), msg);
            }
        }
    }

    /**
     * The literals of a boolean view must be consistent whatever the sign of the underlying
     * literal: e.g. [2.z = 0] with z a BoolVar is [z = 0], a negative literal.
     * The SAT variable of the view must also keep that sign.
     */
    @Test(groups = {"1s", "lcg"}, dataProvider = "affine")
    public void testBoolViewSatVarSign(int a, int b, int zl) {
        Model model = new Model("LCG testBoolViewSatVarSign",
                SettingsBuilder.init().setLCG(true));
        int zu = zl == 0 ? 1 : 2;
        IntVar z = model.intVar("z", zl, zu);
        IntVar y = model.intView(a, z, b);
        for (int vz = zl; vz <= zu; vz++) {
            int v = a * vz + b;
            String msg = "a=" + a + ", b=" + b + ", z in [" + zl + "," + zu + "], v=" + v;
            assertBoolLitsConsistent(model.isEq(y, v), "isEq: " + msg);
            assertBoolLitsConsistent(model.isGeq(y, v), "isGeq: " + msg);
        }
    }

    private static void assertBoolLitsConsistent(BoolVar b, String msg) {
        int l1 = b.getLit(1, LR_EQ);
        Assert.assertEquals(MiniSat.makeLiteral(b.satVar()), l1, msg);
        Assert.assertEquals(b.getLit(0, LR_EQ), MiniSat.neg(l1), msg);
        Assert.assertEquals(b.getLit(1, LR_NE), MiniSat.neg(l1), msg);
        Assert.assertEquals(b.getLit(0, LR_NE), l1, msg);
        Assert.assertEquals(b.getLit(1, LR_GE), l1, msg);
        Assert.assertEquals(b.getLit(0, LR_LE), MiniSat.neg(l1), msg);
        Assert.assertEquals(b.getLit(0, LR_GE), 1, msg);
        Assert.assertEquals(b.getLit(1, LR_LE), 1, msg);
    }

    @Test(groups = {"1s", "lcg"})
    public void testBoolViewLitSign() {
        Model model = new Model(SettingsBuilder.init().setLCG(true));
        IntVar z = model.intVar("z", 0, 1);
        IntVar x = model.intVar("x", 0, 5);
        BoolVar[] bs = {
                model.isEq(model.intView(2, z, 0), 0),    // [z = 0]: negative literal
                model.isGeq(model.intView(-1, x, 0), -2), // [x <= 2]: negative literal
        };
        for (BoolVar b : bs) {
            int l1 = b.getLit(1, LR_EQ);
            Assert.assertEquals(b.getLit(0, LR_EQ), MiniSat.neg(l1), b.toString());
            Assert.assertEquals(b.getLit(1, LR_NE), MiniSat.neg(l1), b.toString());
            Assert.assertEquals(b.getLit(0, LR_NE), l1, b.toString());
            Assert.assertEquals(b.getLit(0, LR_LE), MiniSat.neg(l1), b.toString());
        }
    }

    /**
     * Small random models with isEq / isGeq over affine views (negative literals),
     * combined with sum, clauses and arithm: same solutions with and without LCG.
     */
    @Test(groups = {"1s", "lcg"}, timeOut = 60000,
            dataProviderClass = Providers.class, dataProvider = "random")
    @Providers.Arguments(values = {"100"})
    public void testBoolViewsOverAffineViewsRandom(int seed) {
        Set<String> withoutLcg = solveBoolViewsOverAffineViews(seed, false);
        Set<String> withLcg = solveBoolViewsOverAffineViews(seed, true);
        Assert.assertEquals(withLcg, withoutLcg, "seed=" + seed);
    }

    private static Set<String> solveBoolViewsOverAffineViews(int seed, boolean lcg) {
        Random rnd = new Random(seed);
        Model model = new Model(SettingsBuilder.init().setLCG(lcg));
        IntVar z = model.intVar("z", 0, 1);
        IntVar x = model.intVar("x", 0, 5);
        IntVar w = model.intVar("w", -2, 3);
        IntVar[] views = {
                model.intView(2, z, 0), model.intView(-2, z, 1),
                model.intView(-1, x, 0), model.intView(-3, w, 2), model.intView(2, w, -1)
        };
        BoolVar[] bs = new BoolVar[4];
        for (int i = 0; i < bs.length; i++) {
            IntVar y = views[rnd.nextInt(views.length)];
            int c = y.getLB() - 1 + rnd.nextInt(y.getUB() - y.getLB() + 3);
            bs[i] = rnd.nextBoolean() ? model.isEq(y, c) : model.isGeq(y, c);
        }
        String[] ops = {"=", "<=", ">="};
        model.sum(bs, ops[rnd.nextInt(ops.length)], rnd.nextInt(bs.length + 1)).post();
        model.addClausesBoolOrArrayEqualTrue(new BoolVar[]{bs[rnd.nextInt(bs.length)], bs[rnd.nextInt(bs.length)]});
        model.arithm(bs[rnd.nextInt(bs.length)], "<=", bs[rnd.nextInt(bs.length)]).post();
        Solver solver = model.getSolver();
        solver.setSearch(Search.inputOrderLBSearch(z, x, w));
        Set<String> solutions = new HashSet<>();
        while (solver.solve()) {
            solutions.add(z.getValue() + "," + x.getValue() + "," + w.getValue());
        }
        return solutions;
    }
}
