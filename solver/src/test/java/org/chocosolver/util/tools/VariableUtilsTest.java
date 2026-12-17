/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.util.tools;

import static org.chocosolver.solver.constraints.extension.TuplesFactory.generateTuples;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * <p> Project: choco-solver.
 *
 * @author Charles Prud'homme
 * @since 30/01/2017.
 */
public class VariableUtilsTest {

    @Test(groups = "1s")
    public void testBoundsForDivision() throws Exception {
        int[] values = {-10,-2,-1,0,1,2,10};
        int n = values.length;
        for(int l1 = 0; l1 < n; l1++){
            for(int u1 = l1; u1 < n; u1++){
                for(int l2 = 0; l2 < n; l2++){
                    for(int u2 = l2; u2 < n; u2++){
                        Model model = new Model();
                        IntVar x = model.intVar(values[l1], values[u1]);
                        IntVar y = model.intVar(values[l2], values[u2]);
                        int[] bounds = VariableUtils.boundsForDivision( x, y);
                        IntVar z = model.intVar(bounds[0], bounds[1]);
                        model.div(x, y, z).post();
                        model.getSolver().findAllSolutions();
                        Assert.assertEquals(model.getSolver().getSolutionCount(),
                                listForDivision(values[l1],values[u1],values[l2],values[u2]).size());
                    }
                }
            }
        }
    }

    private List<Integer> listForDivision(int l1, int u1, int l2, int u2){
        List<Integer> values = new ArrayList<>();
        for(int i = l1; i <= u1; i++){
            for(int j = l2; j <= u2; j++){
                if(j!=0)values.add(i/j);
            }
        }
        return values;
    }

    @Test(groups = "1s")
    public void testBoundsForAddition() throws Exception {
        int[] values = {-10,-2,-1,0,1,2,10};
        int n = values.length;
        for(int l1 = 0; l1 < n; l1++){
            for(int u1 = l1; u1 < n; u1++){
                for(int l2 = 0; l2 < n; l2++){
                    for(int u2 = l2; u2 < n; u2++){
                        Model model = new Model();
                        IntVar x = model.intVar(values[l1], values[u1]);
                        IntVar y = model.intVar(values[l2], values[u2]);
                        int[] bounds = VariableUtils.boundsForAddition( x, y);
                        IntVar z = model.intVar(bounds[0], bounds[1]);
                        model.arithm(x, "+", y,"=", z).post();
                        model.getSolver().findAllSolutions();
                        Assert.assertEquals(model.getSolver().getSolutionCount(),
                                listForAddition(values[l1],values[u1],values[l2],values[u2]).size());
                    }
                }
            }
        }
    }

    private List<Integer> listForAddition(int l1, int u1, int l2, int u2){
        List<Integer> values = new ArrayList<>();
        for(int i = l1; i <= u1; i++){
            for(int j = l2; j <= u2; j++){
                values.add(i+j);
            }
        }
        return values;
    }

    @Test(groups = "1s")
    public void testBoundsForSubstraction() throws Exception {
        int[] values = {-10,-2,-1,0,1,2,10};
        int n = values.length;
        for(int l1 = 0; l1 < n; l1++){
            for(int u1 = l1; u1 < n; u1++){
                for(int l2 = 0; l2 < n; l2++){
                    for(int u2 = l2; u2 < n; u2++){
                        Model model = new Model();
                        IntVar x = model.intVar(values[l1], values[u1]);
                        IntVar y = model.intVar(values[l2], values[u2]);
                        int[] bounds = VariableUtils.boundsForSubstraction( x, y);
                        IntVar z = model.intVar(bounds[0], bounds[1]);
                        model.arithm(x, "-", y,"=", z).post();
                        model.getSolver().findAllSolutions();
                        Assert.assertEquals(model.getSolver().getSolutionCount(),
                                listForSubstraction(values[l1],values[u1],values[l2],values[u2]).size());
                    }
                }
            }
        }
    }

    private List<Integer> listForSubstraction(int l1, int u1, int l2, int u2){
        List<Integer> values = new ArrayList<>();
        for(int i = l1; i <= u1; i++){
            for(int j = l2; j <= u2; j++){
                values.add(i+j);
            }
        }
        return values;
    }

    @Test(groups = "1s")
    public void testBoundsForMultiplication() throws Exception {
        int[] values = {-10,-2,-1,0,1,2,10};
        int n = values.length;
        for(int l1 = 0; l1 < n; l1++){
            for(int u1 = l1; u1 < n; u1++){
                for(int l2 = 0; l2 < n; l2++){
                    for(int u2 = l2; u2 < n; u2++){
                        Model model = new Model();
                        IntVar x = model.intVar(values[l1], values[u1]);
                        IntVar y = model.intVar(values[l2], values[u2]);
                        int[] bounds = VariableUtils.boundsForMultiplication( x, y);
                        IntVar z = model.intVar(bounds[0], bounds[1]);
                        model.arithm(x, "*", y,"=", z).post();
                        model.getSolver().findAllSolutions();
                        Assert.assertEquals(model.getSolver().getSolutionCount(),
                                listForMultiplication(values[l1],values[u1],values[l2],values[u2]).size());
                    }
                }
            }
        }
    }

    private List<Integer> listForMultiplication(int l1, int u1, int l2, int u2){
        List<Integer> values = new ArrayList<>();
        for(int i = l1; i <= u1; i++){
            for(int j = l2; j <= u2; j++){
                values.add(i*j);
            }
        }
        return values;
    }

    @Test(groups = "1s")
    public void testBoundsForPow() throws Exception {
        int[] values = {-10,-3,-2,-1,0,1,2,3,10};
        int n = values.length;
        for(int l1 = 0; l1 < n; l1++){
            for(int u1 = l1; u1 < n; u1++){
                for(int l2 = 4; l2 < n-1; l2++){
                    for(int u2 = l2; u2 < n-1; u2++){
                        Model model = new Model();
                        IntVar x = model.intVar(values[l1], values[u1]);
                        IntVar y = model.intVar(values[l2], values[u2]);
                        int[] bounds = VariableUtils.boundsForPow(x, y);

                        System.out.printf("[%d,%d]\n", values[l1], values[u1]);
                        System.out.printf("[%d,%d]\n", values[l2], values[u2]);
                        System.out.printf("[%d,%d]\n\n", bounds[0], bounds[1]);
                        IntVar z = model.intVar(bounds[0], bounds[1]);
                        model.table(new IntVar[]{x, y, z},
                            generateTuples(vs -> vs[2] == MathUtils.pow(vs[0], vs[1]),
                                true, x, y, z)).post();
//                        model.getSolver().showSolutions();
                        model.getSolver().findAllSolutions();
                        Assert.assertEquals(model.getSolver().getSolutionCount(),
                            listForPow(values[l1],values[u1],values[l2],values[u2]).size());
                    }
                }
            }
        }
    }

    private List<Integer> listForPow(int l1, int u1, int l2, int u2){
        List<Integer> values = new ArrayList<>();
        for(int i = l1; i <= u1; i++){
            for(int j = l2; j <= u2; j++){
                values.add((int)Math.pow(i,j));
            }
        }
        return values;
    }

    private static Model lcgModel() {
        return new Model(SettingsBuilder.init().setLCG(true).setWarnUser(false));
    }

    @Test(groups = {"1s", "lcg"})
    public void testEnumeratedCopiesWithoutLcg() {
        Model model = new Model();
        IntVar[] vars = {model.intVar("x", 0, 10, true), model.intVar("y", 0, 3, false)};
        Assert.assertSame(VariableUtils.enumeratedCopies(model, vars), vars);
        Assert.assertSame(VariableUtils.enumeratedCopies(model, vars, new Tuples(new int[][]{{1, 2}}, true, OptionalInt.empty())), vars);
    }

    @Test(groups = {"1s", "lcg"})
    public void testEnumeratedCopiesAllEnumerated() {
        Model model = lcgModel();
        IntVar[] vars = {model.intVar("x", 0, 3, false), model.intVar("y", 0, 3, false)};
        Assert.assertSame(VariableUtils.enumeratedCopies(model, vars), vars);
        Assert.assertEquals(model.getNbCstrs(), 0);
    }

    @Test(groups = {"1s", "lcg"})
    public void testEnumeratedCopiesOfBoundedVariable() throws ContradictionException {
        Model model = lcgModel();
        IntVar x = model.intVar("x", -2, 10, true);
        IntVar y = model.intVar("y", 0, 3, false);
        IntVar[] vars = {x, y};
        IntVar[] copies = VariableUtils.enumeratedCopies(model, vars);
        Assert.assertNotSame(copies, vars);
        Assert.assertSame(vars[0], x, "the given array is not modified");
        Assert.assertSame(copies[1], y, "an enumerated variable is kept");
        Assert.assertTrue(copies[0].hasEnumeratedDomain());
        Assert.assertEquals(copies[0].getLB(), -2);
        Assert.assertEquals(copies[0].getUB(), 10);
        Assert.assertEquals(model.getNbCstrs(), 1);
        // the copy is linked to the variable
        model.getSolver().propagate();
        copies[0].instantiateTo(4, Cause.Null);
        model.getSolver().propagate();
        Assert.assertTrue(x.isInstantiatedTo(4));
    }

    @Test(groups = {"1s", "lcg"})
    public void testEnumeratedCopiesForAllowedTuples() {
        Model model = lcgModel();
        IntVar x = model.intVar("x", 0, 10, true);
        IntVar y = model.intVar("y", 0, 10, true);
        Tuples tuples = new Tuples(new int[][]{{1, 2}, {5, 2}, {12, 3}}, true, OptionalInt.empty());
        IntVar[] copies = VariableUtils.enumeratedCopies(model, new IntVar[]{x, y}, tuples);
        // only the values of the column within the bounds of the variable
        Assert.assertEquals(copies[0].getDomainSize(), 2);
        Assert.assertTrue(copies[0].contains(1) && copies[0].contains(5));
        Assert.assertEquals(copies[1].getDomainSize(), 2);
        Assert.assertTrue(copies[1].contains(2) && copies[1].contains(3));
    }

    @Test(groups = {"1s", "lcg"})
    public void testEnumeratedCopiesForForbiddenOrUniversalTuples() {
        Model model = lcgModel();
        IntVar x = model.intVar("x", 0, 10, true);
        IntVar y = model.intVar("y", 0, 10, true);
        // forbidden tuples: the whole domain is kept
        IntVar[] copies = VariableUtils.enumeratedCopies(model, new IntVar[]{x, y},
                new Tuples(new int[][]{{1, 2}}, false, OptionalInt.empty()));
        Assert.assertEquals(copies[0].getDomainSize(), 11);
        Assert.assertEquals(copies[1].getDomainSize(), 11);
        // a universal value in the column of x: its whole domain is kept, not the one of y
        Tuples star = new Tuples(new int[][]{{-1, 2}, {3, 4}}, true, OptionalInt.of(-1));
        copies = VariableUtils.enumeratedCopies(model, new IntVar[]{x, y}, star);
        Assert.assertEquals(copies[0].getDomainSize(), 11);
        Assert.assertEquals(copies[1].getDomainSize(), 2);
    }
}
