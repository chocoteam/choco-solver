/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.expression.discrete.relational.ReExpression;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.stream.IntStream;

/**
 * <p>
 * Project: choco-solver.
 *
 * @author Charles Prud'homme
 * @since 29/04/2016.
 */
public class ExpressionTest {

    @DataProvider(name = "post")
    public Object[][] provider() {
        return new Object[][]{{0}, {1}, {2}};
    }

    private void eval(Model model, ReExpression ex, int postAs, int nbsol) {
        switch (postAs) {
            case 0:
                ex.decompose().post();
                break;
            case 1:
                ex.extension().post();
                break;
            case 2:
                ex.boolVar().eq(1).post();
                break;
        }
        model.displayVariableOccurrences();
        model.displayPropagatorOccurrences();
        Assert.assertEquals(model.getSolver().streamSolutions().count(), nbsol);

    }


    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test1(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.eq(1), p, 1);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test2(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.ne(1), p, 5);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test3(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.lt(1), p, 1);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test4(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.le(1), p, 2);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test5(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.gt(1), p, 4);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test6(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.ge(1), p, 5);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test7(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.add(y).eq(1), p, 2);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test8(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.sub(1).eq(y), p, 5);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test9(int p) {
        Model model = new Model();
        IntVar x = model.intVar(1, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.mul(2).eq(y), p, 2);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test10(int p) {
        Model model = new Model();
        IntVar x = model.intVar(1, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.div(2).eq(y), p, 5);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test11(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.mod(2).eq(y), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test112(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 7);
        IntVar y = model.intVar(0, 7);
        IntVar z = model.intVar(0, 9);
        eval(model, x.add(y).mod(10).eq(z), p, 64);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test12(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.min(2).eq(y), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test13(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.max(2).eq(y), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test14(int p) {
        Model model = new Model();
        IntVar x = model.intVar(-2, 2);
        IntVar y = model.intVar(0, 5);
        eval(model, x.abs().eq(y), p, 5);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test15(int p) {
        Model model = new Model();
        IntVar x = model.intVar(-2, 2);
        IntVar y = model.intVar(0, 5);
        eval(model, x.neg().eq(y), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test16(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.sqr().eq(y), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test17(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.pow(3).eq(y), p, 2);
    }

    @Test(groups = "10s", timeOut = 60000, dataProvider = "post")
    public void testLongExpression(int p) {
        Model model = new Model();
        IntVar[] XS = model.intVarArray("X", 10, 0, 4);
        IntVar Y = model.intVar("Y", 0, 2);
        final ArExpression[] r = {XS[0]};
        IntStream.range(1, XS.length).forEach(i -> r[0] = r[0].add(XS[i]));
        eval(model, Y.eq(r[0]), p, 66);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test18(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar[] y = model.intVarArray(2, 0, 5);
        eval(model, x.add(y).eq(10), p, 21);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test19(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar[] y = model.intVarArray(2, 0, 5);
        eval(model, x.mul(y).eq(20), p, 9);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test19_1(int p) {
        Model model = new Model();
        IntVar x = model.intVar(-5, 5);
        IntVar[] y = model.intVarArray(2, 0, 5);
        eval(model, x.mul(y).eq(-2), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test20(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar[] y = model.intVarArray(2, 0, 5);
        eval(model, x.min(y).eq(1), p, 61);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test21(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar[] y = model.intVarArray(2, 0, 5);
        eval(model, x.max(y).eq(1), p, 7);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test22(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.add(2).eq(4), p, 1);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test23(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.sub(y).eq(3), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test24(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.mul(y).eq(4), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test25(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.div(y).eq(1), p, 9);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test26(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.mod(y).eq(1), p, 8);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test27(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.pow(y).eq(4), p, 2);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test28(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.min(y).eq(1), p, 9);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test29(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.max(y).eq(1), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test30(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.dist(y).eq(1), p, 10);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test31(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.dist(2).eq(y), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test32(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.lt(y), p, 15);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test33(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.le(y), p, 21);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test34(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.gt(y), p, 15);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test35(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.ge(y), p, 21);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test36(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.ne(y), p, 30);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test37(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.eq(y.add(1)).or(x.eq(y)), p, 11);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test38(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.eq(y.add(1)).or(x.eq(y).and(x.eq(1))), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test39(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.eq(y.add(1)).and(x.add(2).le(6)), p, 4);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test40(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.eq(y.add(1)).iff(x.add(2).le(6)), p, 9);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test40_0(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 2);
        IntVar y = model.intVar(0, 2);
        eval(model, x.eq(1).iff(y.eq(2)), p, 5);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test41(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.eq(y.add(1)).imp(x.add(2).le(6)), p, 35);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test41_0(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 2);
        IntVar y = model.intVar(0, 2);
        eval(model, x.eq(1).imp(y.eq(2)), p, 7);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test42(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        IntVar y = model.intVar(0, 5);
        eval(model, x.eq(y.add(1)).xor(x.add(2).le(6)), p, 27);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test42_0(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 2);
        IntVar y = model.intVar(0, 2);
        eval(model, x.eq(1).xor(y.eq(2)), p, 4);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test43(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 3);
        IntVar y = model.intVar(0, 3);
        eval(model, x.ge(2).add(y.ge(2)).eq(1), p, 8);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test44(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 3);
        IntVar y = model.intVar(0, 3);
        eval(model, x.ge(2).not().add(y.ge(2)).eq(1), p, 8);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test45(int p) {
        Model model = new Model();
        BoolVar x = model.boolVar();
        IntVar y = model.intVar(0, 3);
        eval(model, x.eq(y.eq(1).not().and(y.eq(2).not())), p, 4);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test46(int p) {
        Model model = new Model();
        IntVar y = model.intVar(0, 3);
        IntVar w = model.intVar(0, 3);
        eval(model, y.eq(w.ge(2).ift(2, 3)), p, 4);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test47(int p) {
        Model model = new Model();
        IntVar y = model.intVar(0, 3);
        IntVar t = model.intVar(0, 3);
        IntVar w = model.intVar(0, 3);
        eval(model, y.eq(w.ge(2).ift(t.add(1), t.sub(1))), p, 12);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test48(int p) {
        Model model = new Model();
        IntVar y = model.intVar(0, 3);
        IntVar t = model.intVar(0, 3);
        BoolVar b = model.boolVar();
        eval(model, y.eq(b.ift(t.add(1), t.sub(1))), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test481(int p) {
        Model model = new Model();
        IntVar n = model.intVar("n", 1, 3);
        IntVar a = model.intVar("a", new int[]{2});
        BoolVar q = model.boolVar("q");
        IntVar b = model.intVar("b", new int[]{1, 2, 3});
        eval(model, n.eq(q.ift(a, b)), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test49(int p) {
        Model model = new Model();
        //variables
        IntVar d = model.intVar("D", 0, 100);
        IntVar x1 = model.intVar("X1", 0, 2);
        IntVar y1 = model.intVar("Y1", 0, 2);
        IntVar x2 = model.intVar("X2", 0, 2);
        IntVar y2 = model.intVar("Y2", 0, 2);
        model.getSolver().showSolutions(() -> String.format("%d = V[(%d - %d)^2 + (%d - %d)^2]",
                d.getValue(), x1.getValue(), x2.getValue(), y1.getValue(), y2.getValue()));
        eval(model, d.eq(((x1.sub(x2)).pow(2).add((y1.sub(y2)).pow(2))).sqr()), p, 81);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test50(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.in(1, 2, 3), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test51(int p) {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", -2, 2);
        IntVar z = model.intVar("z", 1, 3);
        model.getSolver().showSolutions();
        eval(model, x.in(y, z), p, 22);
    }

    @Test(groups = "1s", timeOut = 600000)
    public void test511() {
        Model model = new Model();
        int[] marginDomain = new int[]{4}; // id slot in margin
        IntVar slotAssigned = model.intVar(0, 4);
        BoolVar inMarginVars = slotAssigned.in(marginDomain).boolVar(); // works with notin()
        Solver solver = model.getSolver();
        IntVar[] objectives = new IntVar[2];
        objectives[0] = inMarginVars./*neg().*/intVar(); // (if notin() l.17)
        objectives[1] = slotAssigned.neg().intVar();
        // Lexico Objective : 1. Minimize Id slot in margin; 2. Maximize Id Slot
        Solution sol = solver.findLexOptimalSolution(objectives, Model.MINIMIZE);
        Assert.assertEquals(sol.getIntVal(inMarginVars), 0);
        Assert.assertEquals(sol.getIntVal(slotAssigned), 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test52(int p) {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        model.getSolver().showSolutions();
        eval(model, x.add(1).eq(y)
                .or(x.eq(y, new ArExpression.IntPrimitive(5, model))), p, 6);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test53(int p) {
        Model model = new Model();
        IntVar x = model.intVar(0, 5);
        eval(model, x.notin(1, 2, 3), p, 3);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void test54(int p) {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", -2, 2);
        IntVar z = model.intVar("z", 1, 3);
        model.getSolver().showSolutions();
        eval(model, x.notin(y, z), p, 68);
    }

    @Test(groups = "1s")
    public void testJoao1() throws ContradictionException {
        Model model = new Model();
        IntVar qtdActive = model.intVar("qtdActive", 0, 2, true);
        BoolVar active = model.boolVar("active");
        IntVar qtd = model.intVar("qtd", 0, 2, true);

        qtdActive.ge(1).post();
        active.eq(1).post();
        active.eq(1).imp(qtd.eq(qtdActive)).post();

        model.getSolver().propagate();
        Assert.assertTrue(active.isInstantiatedTo(1));
        Assert.assertEquals(qtd.getLB(), 1);
        Assert.assertEquals(qtdActive.getLB(), 1);
    }

    @Test(groups = "1s")
    public void testJoao2_1() throws ContradictionException {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        IntVar y = model.intVar("y", new int[]{0, 1, 2});
        IntVar z = model.intVar("z", new int[]{0, 1, 2});

        z.ne(1).post();
        x.eq(1).imp(y.eq(z)).post(); // wrong -> y = {0..2}
        x.eq(1).post();

        model.getSolver().propagate();
        Assert.assertTrue(x.isInstantiatedTo(1));
        Assert.assertEquals(y.getLB(), 0);
        Assert.assertEquals(y.getUB(), 2);
        Assert.assertEquals(y.getDomainSize(), 2);
        Assert.assertEquals(z.getLB(), 0);
        Assert.assertEquals(z.getUB(), 2);
        Assert.assertEquals(z.getDomainSize(), 2);
    }

    @Test(groups = "1s")
    public void testJoao2_2() throws ContradictionException {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        IntVar y = model.intVar("y", new int[]{0, 1, 2});
        IntVar z = model.intVar("z", new int[]{0, 1, 2});

        z.ne(1).post();
        x.eq(1).imp(y.sub(z).eq(0)).extension().post(); // wrong -> y = {0..2}
        x.eq(1).post();

        model.getSolver().propagate();
        Assert.assertTrue(x.isInstantiatedTo(1));
        Assert.assertEquals(y.getLB(), 0);
        Assert.assertEquals(y.getUB(), 2);
        Assert.assertEquals(y.getDomainSize(), 2);
        Assert.assertEquals(z.getLB(), 0);
        Assert.assertEquals(z.getUB(), 2);
        Assert.assertEquals(z.getDomainSize(), 2);
    }

    @Test(groups = "1s")
    public void testJoao2_3() throws ContradictionException {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        IntVar y = model.intVar("y", new int[]{0, 1, 2});
        IntVar z = model.intVar("z", new int[]{0, 1, 2});

        z.ne(1).post();
        y.eq(z).post(); // right -> y = {0,2}
        x.eq(1).post();

        model.getSolver().propagate();
        Assert.assertTrue(x.isInstantiatedTo(1));
        Assert.assertEquals(y.getLB(), 0);
        Assert.assertEquals(y.getUB(), 2);
        Assert.assertEquals(y.getDomainSize(), 2);
        Assert.assertEquals(z.getLB(), 0);
        Assert.assertEquals(z.getUB(), 2);
        Assert.assertEquals(z.getDomainSize(), 2);
    }

    @Test(groups = "1s")
    public void testJoao2_4() throws ContradictionException {
        Model model = new Model();
        BoolVar x = model.boolVar("x");
        IntVar y = model.intVar("y", new int[]{0, 1, 2});
        IntVar z = model.intVar("z", new int[]{0, 1, 2});

        z.ne(1).post();
        y.sub(z).eq(0).post(); // right -> y = {0,2}
        x.eq(1).post();

        model.getSolver().propagate();
        Assert.assertTrue(x.isInstantiatedTo(1));
        Assert.assertEquals(y.getLB(), 0);
        Assert.assertEquals(y.getUB(), 2);
        Assert.assertEquals(y.getDomainSize(), 2);
        Assert.assertEquals(z.getLB(), 0);
        Assert.assertEquals(z.getUB(), 2);
        Assert.assertEquals(z.getDomainSize(), 2);
    }

    @Test(groups = "1s")
    public void testGadavidd1() {
        // OUT OF MEMORY WHEN USING TABLE --> NOW INTENSION CONSTRAINT IS USED
        Model model = new Model();
        IntVar xvar = model.intVar("xvar", -10000, 10000, true);
        IntVar yvar = model.intVar("yvar", -10000, 10000, true);
        yvar.eq(xvar.pow(2)).post();
        Assert.assertTrue(model.getSolver().solve());
    }

    @Test(groups = "1s")
    public void testGadavidd2() {
        // OUT OF MEMORY WHEN USING TABLE --> NOW INTENSION CONSTRAINT IS USED
        Model model = new Model();
        IntVar xvar = model.intVar("xvar", -1000, 1000, true);
        IntVar yvar = model.intVar("yvar", -1000, 1000, true);
        yvar.eq(xvar.pow(3)).post();
        Assert.assertTrue(model.getSolver().solve());
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void testNaryIff(int p) {
        // all the arguments are equivalent: (F, F, 0) or (T, T, 1)
        Model model = new Model();
        IntVar x = model.intVar(-3, 3);
        IntVar y = model.intVar(-3, 3);
        BoolVar b = model.boolVar();
        eval(model, x.gt(0).iff(y.gt(0), b), p, 25);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void testNotNaryIff(int p) {
        Model model = new Model();
        IntVar x = model.intVar(-3, 3);
        IntVar y = model.intVar(-3, 3);
        BoolVar b = model.boolVar();
        eval(model, x.gt(0).iff(y.gt(0), b).not(), p, 73);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void testNaryXor(int p) {
        // an odd number of arguments are true
        Model model = new Model();
        IntVar x = model.intVar(-3, 3);
        IntVar y = model.intVar(-3, 3);
        BoolVar b = model.boolVar();
        eval(model, x.gt(0).xor(y.gt(0), b), p, 49);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void testNotNaryXor(int p) {
        Model model = new Model();
        IntVar x = model.intVar(-3, 3);
        IntVar y = model.intVar(-3, 3);
        BoolVar b = model.boolVar();
        eval(model, x.gt(0).xor(y.gt(0), b).not(), p, 49);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testNoVariableForConstants() {
        // #743: comparing to a constant must not add a variable to the model
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 4, 1, 2);
        int nbVars = model.getNbVars();
        for (int j = 0; j < 3; j++) {
            x[j].eq(j % 2 + 1).post();
        }
        x[0].add(x[1]).le(3).post();
        model.sum(x, ">=", 5).post();
        model.scalar(x, new int[]{1, 2, 3, 4}, "<=", 15).post();
        Assert.assertEquals(model.getNbVars(), nbVars);
        // brute force: x0 = 1, x1 = 2, x2 = 1, x3 in [1,2], and the three other constraints
        int count = 0;
        for (int x3 = 1; x3 <= 2; x3++) {
            if (1 + 2 <= 3 && 1 + 2 + 1 + x3 >= 5 && 1 + 2 * 2 + 3 + 4 * x3 <= 15) {
                count++;
            }
        }
        Assert.assertEquals(model.getSolver().findAllSolutions().size(), count);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testEmbodyNegativeTable() {
        // |x - y| != 3 is almost always true: the forbidden tuples (598) fit in a table,
        // the allowed ones (89 402) do not
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 299);
        IntVar y = model.intVar("y", 0, 299);
        Constraint c = x.dist(y).ne(3).embody();
        Assert.assertEquals(c.getPropagator(0).getClass().getSimpleName(), "PropCompactTableNeg");
        c.post();
        Assert.assertEquals(model.getSolver().streamSolutions().count(), 300 * 300 - 2 * 297);
    }

    private static long nbRealVars(Model model) {
        return java.util.Arrays.stream(model.getVars())
                .filter(v -> !org.chocosolver.util.tools.VariableUtils.isView(v)
                        && !org.chocosolver.util.tools.VariableUtils.isConstant(v))
                .count();
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "post")
    public void testUnaryBoolVarCoprime(int p) {
        // x mod 2 != 0 or y mod 2 != 0: each side only depends on one variable
        Model model = new Model();
        IntVar x = model.intVar("x", 1, 60);
        IntVar y = model.intVar("y", 1, 60);
        eval(model, x.mod(2).ne(0).or(y.mod(2).ne(0)), p, 60 * 60 - 30 * 30);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testUnaryBoolVarNoIntermediaryVariable() {
        Model model = new Model();
        IntVar x = model.intVar("x", 1, 60);
        IntVar y = model.intVar("y", 1, 60);
        long before = nbRealVars(model);
        x.mod(2).ne(0).or(y.mod(2).ne(0)).decompose().post();
        Assert.assertEquals(nbRealVars(model), before + 2); // the two reified memberships, no mod variable
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testUnaryBoolVarShared() {
        // x mod 2 != 0 appears in both expressions: its reified membership is created once
        Model model = new Model();
        IntVar x = model.intVar("x", 1, 60);
        IntVar y = model.intVar("y", 1, 60);
        IntVar z = model.intVar("z", 1, 60);
        long before = nbRealVars(model);
        x.mod(2).ne(0).or(y.mod(2).ne(0)).decompose().post();
        x.mod(2).ne(0).or(z.mod(2).ne(0)).decompose().post();
        Assert.assertEquals(nbRealVars(model), before + 3);
        Assert.assertEquals(model.getSolver().streamSolutions().count(), 30L * 60 * 60 + 30L * 30 * 30);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testUnaryBoolVarShapes() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 9);
        // constants
        Assert.assertTrue(x.mul(2).ge(0).boolVar().isInstantiatedTo(1));
        Assert.assertTrue(x.mul(2).gt(18).boolVar().isInstantiatedTo(0));
        // views
        long before = nbRealVars(model);
        BoolVar prefix = x.mul(2).le(10).boolVar(); // x <= 5
        BoolVar suffix = x.mul(3).ge(10).boolVar(); // x >= 4
        BoolVar single = x.sqr().eq(16).boolVar(); // x = 4
        BoolVar allButOne = x.sqr().ne(16).boolVar(); // x != 4
        Assert.assertEquals(nbRealVars(model), before);
        // reified membership
        BoolVar even = x.mod(2).eq(0).boolVar();
        Assert.assertEquals(nbRealVars(model), before + 1);
        Solver solver = model.getSolver();
        while (solver.solve()) {
            int v = x.getValue();
            Assert.assertEquals(prefix.getValue(), v <= 5 ? 1 : 0, "prefix " + v);
            Assert.assertEquals(suffix.getValue(), v >= 4 ? 1 : 0, "suffix " + v);
            Assert.assertEquals(single.getValue(), v == 4 ? 1 : 0, "single " + v);
            Assert.assertEquals(allButOne.getValue(), v != 4 ? 1 : 0, "allButOne " + v);
            Assert.assertEquals(even.getValue(), v % 2 == 0 ? 1 : 0, "even " + v);
        }
        Assert.assertEquals(solver.getSolutionCount(), 10);
    }

    private static long bruteForce(IntVar[] vars, java.util.function.Predicate<int[]> p) {
        long n = 0;
        int[] t = new int[vars.length];
        for (int i = 0; i < t.length; i++) t[i] = vars[i].getLB();
        while (true) {
            if (p.test(t)) n++;
            int k = t.length - 1;
            while (k >= 0 && t[k] == vars[k].getUB()) {
                t[k] = vars[k].getLB();
                k--;
            }
            if (k < 0) return n;
            t[k]++;
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testCnfWarOrPeace() {
        // x = 1 or (y = 2 and (z = 3 or w = 4) and (z = 0 or w = 0)): 3 clauses, no intermediary variable
        Model model = new Model();
        IntVar[] v = model.intVarArray("v", 4, 0, 4);
        long before = nbRealVars(model);
        Constraint c = v[0].eq(1).or(v[1].eq(2).and(v[2].eq(3).or(v[3].eq(4)), v[2].eq(0).or(v[3].eq(0)))).embody();
        Assert.assertEquals(c.getName(), org.chocosolver.solver.constraints.ConstraintsName.CNF);
        Assert.assertEquals(c.getPropagators().length, 3);
        Assert.assertEquals(nbRealVars(model), before);
        c.post();
        Assert.assertEquals(model.getSolver().streamSolutions().count(),
                bruteForce(v, t -> t[0] == 1 || (t[1] == 2 && (t[2] == 3 || t[3] == 4) && (t[2] == 0 || t[3] == 0))));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testCnfImpIffXorNot() {
        Model model = new Model();
        IntVar[] v = model.intVarArray("v", 3, 0, 5);
        // RoomMate: x > 3 -> y < 2
        Constraint c1 = v[0].gt(3).imp(v[1].lt(2)).embody();
        // not(y = 1 <-> z mod 2 = 0), z mod 2 = 0 being an unary literal
        Constraint c2 = v[1].eq(1).iff(v[2].mod(2).eq(0)).not().embody();
        // x = 0 xor z >= 4
        Constraint c3 = v[0].eq(0).xor(v[2].ge(4)).embody();
        Assert.assertEquals(c1.getPropagators().length, 1); // a single clause
        Assert.assertEquals(c2.getName(), org.chocosolver.solver.constraints.ConstraintsName.CNF);
        Assert.assertEquals(c3.getName(), org.chocosolver.solver.constraints.ConstraintsName.CNF);
        Assert.assertEquals(nbRealVars(model), 3 + 1); // the variables and the reified membership of z mod 2 = 0
        c1.post();
        c2.post();
        c3.post();
        Assert.assertEquals(model.getSolver().streamSolutions().count(),
                bruteForce(v, t -> (t[0] <= 3 || t[1] < 2) && ((t[1] == 1) != (t[2] % 2 == 0)) && ((t[0] == 0) != (t[2] >= 4))));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testCnfTooManyClauses() {
        // (a1 and b1) or ... or (a7 and b7) needs 2^7 = 128 clauses
        Model model = new Model();
        BoolVar[] a = model.boolVarArray("a", 7);
        BoolVar[] b = model.boolVarArray("b", 7);
        ReExpression[] ands = IntStream.range(0, 7).mapToObj(i -> a[i].and(b[i])).toArray(ReExpression[]::new);
        ReExpression e = ands[0].or(java.util.Arrays.copyOfRange(ands, 1, 7));
        Assert.assertNull(org.chocosolver.solver.expression.discrete.logical.CNF.toConstraint(e, 64));
        Assert.assertNotNull(org.chocosolver.solver.expression.discrete.logical.CNF.toConstraint(e, 128));
        // its clauses have 7 literals
        Assert.assertNull(org.chocosolver.solver.expression.discrete.logical.CNF.toConstraint(e, 128, 6));
        e.embody().post();
        Assert.assertEquals(model.getSolver().streamSolutions().count(), (1L << 14) - (long) Math.pow(3, 7));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testCnfBooleanEquivalence() {
        // TankAllocation2: b = (x1 = 1 or ... or x80 = 80) needs 81 clauses, linear in the number of literals
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 80, 0, 80);
        BoolVar b = model.boolVar("b");
        ReExpression[] eqs = IntStream.range(0, 80).mapToObj(i -> x[i].eq(i + 1)).toArray(ReExpression[]::new);
        long before = nbRealVars(model);
        Constraint c = b.eq(eqs[0].or(java.util.Arrays.copyOfRange(eqs, 1, 80))).embody();
        Assert.assertEquals(c.getName(), org.chocosolver.solver.constraints.ConstraintsName.CNF);
        // the long clause is a sum, which may be split into blocks with intermediary variables
        before = nbRealVars(model);
        // the difference of two relational expressions is their exclusive or
        // (81^3 combinations: too large for a table, so its ternary clauses are kept)
        Constraint d = x[0].le(3).ne(x[1].ge(5).and(x[2].eq(0))).embody();
        Assert.assertEquals(d.getName(), org.chocosolver.solver.constraints.ConstraintsName.CNF);
        Assert.assertEquals(nbRealVars(model), before);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testCnfBooleanEquivalenceSolutions() {
        Model model = new Model();
        IntVar[] v = model.intVarArray("v", 4, 0, 3);
        BoolVar b = model.boolVar("b");
        // small enough to be tables, with clauses of more than 2 literals: tables
        // b = (v0 = 1 or v1 = 2 or v2 = 3) ; (v0 <= 1) != (v1 >= 2 and v3 = 0)
        Constraint c1 = b.eq(v[0].eq(1).or(v[1].eq(2), v[2].eq(3))).embody();
        Constraint c2 = v[0].le(1).ne(v[1].ge(2).and(v[3].eq(0))).embody();
        Assert.assertEquals(c1.getName(), org.chocosolver.solver.constraints.ConstraintsName.TABLE);
        Assert.assertEquals(c2.getName(), org.chocosolver.solver.constraints.ConstraintsName.TABLE);
        // MetabolicNetwork: b = (v3 >= 2) and (v1 = 0) != (v2 <= 2) are binary clauses
        long before = nbRealVars(model);
        Constraint c3 = b.eq(v[3].ge(2)).embody();
        Constraint c4 = v[1].eq(0).ne(v[2].le(2)).embody();
        Assert.assertEquals(c3.getName(), org.chocosolver.solver.constraints.ConstraintsName.CNF);
        Assert.assertEquals(c4.getName(), org.chocosolver.solver.constraints.ConstraintsName.CNF);
        Assert.assertEquals(nbRealVars(model), before);
        c1.post();
        c2.post();
        c3.post();
        c4.post();
        long expected = 0;
        for (int vb = 0; vb <= 1; vb++) {
            final int fb = vb;
            expected += bruteForce(v, t -> (fb == 1) == (t[0] == 1 || t[1] == 2 || t[2] == 3)
                    && ((t[0] <= 1) != (t[1] >= 2 && t[3] == 0))
                    && (fb == 1) == (t[3] >= 2) && ((t[1] == 0) != (t[2] <= 2)));
        }
        Assert.assertEquals(model.getSolver().streamSolutions().count(), expected);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testEmbodyLinear() {
        // AverageAvoiding: 2.z != x + y is a scalar constraint, neither a table nor intermediary variables
        Model model = new Model();
        IntVar[] v = model.intVarArray("v", 3, 0, 44);
        long before = nbRealVars(model);
        Constraint c = v[2].mul(2).ne(v[0].add(v[1])).embody();
        Assert.assertNotEquals(c.getName(), org.chocosolver.solver.constraints.ConstraintsName.TABLE);
        Assert.assertEquals(nbRealVars(model), before);
        c.post();
        Assert.assertEquals(model.getSolver().streamSolutions().count(), bruteForce(v, t -> 2 * t[2] != t[0] + t[1]));
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testLinearForm() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 9);
        IntVar y = model.intVar("y", 0, 9);
        // 3.(x - 2) + y.2 - (x + 1) = 2.x + 2.y - 7
        org.chocosolver.solver.expression.discrete.arithmetic.LinearForm lf =
                org.chocosolver.solver.expression.discrete.arithmetic.LinearForm.ofDifference(
                        x.sub(2).mul(3).add(y.mul(model.intVar(2))), x.add(1));
        Assert.assertNotNull(lf);
        Assert.assertEquals(lf.vars, new IntVar[]{x, y});
        Assert.assertEquals(lf.coefs, new int[]{2, 2});
        Assert.assertEquals(lf.constant, -7);
        // with primitive constants (CarpetCutting)
        org.chocosolver.solver.expression.discrete.arithmetic.LinearForm lp =
                org.chocosolver.solver.expression.discrete.arithmetic.LinearForm.ofDifference(
                        x.add(new ArExpression.IntPrimitive(3, model)), y.mul(new ArExpression.IntPrimitive(2, model)));
        Assert.assertNotNull(lp);
        Assert.assertEquals(lp.coefs, new int[]{1, -2});
        Assert.assertEquals(lp.constant, 3);
        // not linear
        Assert.assertNull(org.chocosolver.solver.expression.discrete.arithmetic.LinearForm.ofDifference(x.mul(y), y));
        // no variable left
        Assert.assertNull(org.chocosolver.solver.expression.discrete.arithmetic.LinearForm.ofDifference(x.add(1), x));
    }
}
