/*
 * This file is part of choco-parsers, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.parser.flatzinc;

import org.chocosolver.solver.Model;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/*
 * User : CPRUDHOM
 * Mail : cprudhom(a)emn.fr
 * Date : 13 janv. 2010
 * Since : Choco 2.1.1
 *
 */
public class FlatzincModelTest {


    @Test(groups = "1s")
    public void test1() {

        InputStream in = new ByteArrayInputStream(("var 1 .. 2: a::output_var;" + "constraint int_ne(a, 1);" + "solve satisfy;").getBytes());

        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test2() {
        InputStream in = new ByteArrayInputStream(("var 1 .. 2: a::output_var;\n" +
                "constraint int_ne(a, 1);\n" +
                "solve satisfy;").getBytes());

        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test3() {

        InputStream in = new ByteArrayInputStream(("array[1 .. 2] of var 1 .. \n" +
                "2: q;\n" +
                "constraint int_ne(q[1], q[2]);\n" +
                "solve satisfy;").getBytes());

        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test11() {

        InputStream in = new ByteArrayInputStream(("array[1 .. 3] of int: covers = [1,5,8];\n" +
                "array[1 .. 3] of int: lbound = [0,1,0];\n" +
                "array[1 .. 3] of int: ubound = [1,1,1];\n" +
                "array[1 .. 3] of var 1 .. 10: vars;\n" +
                "constraint globalCardinalityLowUpChoco(vars, covers, lbound, ubound,false);\n" +
                "solve satisfy;").getBytes());

        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test12() {

        InputStream in = new ByteArrayInputStream(("var set of 1..10: x:: output_var;\n" +
                "var 0..10: X_INTRODUCED_1_ ::var_is_introduced ;\n" +
                "constraint set_card(x,X_INTRODUCED_1_);\n" +
                "solve  maximize X_INTRODUCED_1_;").getBytes());

        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void testWarmStart() {
        InputStream in = new ByteArrayInputStream(("array [1..10] of int: X_INTRODUCED_11_ = [1,1,1,1,1,1,1,1,1,1];\n" +
                "array [1..10] of int: X_INTRODUCED_12_ = [1,0,0,1,0,0,1,0,0,0];\n" +
                "var 0..1: X_INTRODUCED_0_;\n" +
                "var 0..1: X_INTRODUCED_1_;\n" +
                "var 0..1: X_INTRODUCED_2_;\n" +
                "var 0..1: X_INTRODUCED_3_;\n" +
                "var 0..1: X_INTRODUCED_4_;\n" +
                "var 0..1: X_INTRODUCED_5_;\n" +
                "var 0..1: X_INTRODUCED_6_;\n" +
                "var 0..1: X_INTRODUCED_7_;\n" +
                "var 0..1: X_INTRODUCED_8_;\n" +
                "var 0..1: X_INTRODUCED_9_;\n" +
                "array [1..10] of var int: x:: output_array([1..10]) = [X_INTRODUCED_0_,X_INTRODUCED_1_,X_INTRODUCED_2_,X_INTRODUCED_3_,X_INTRODUCED_4_,X_INTRODUCED_5_,X_INTRODUCED_6_,X_INTRODUCED_7_,X_INTRODUCED_8_,X_INTRODUCED_9_];\n" +
                "constraint int_lin_le(X_INTRODUCED_11_,[X_INTRODUCED_0_,X_INTRODUCED_1_,X_INTRODUCED_2_,X_INTRODUCED_3_,X_INTRODUCED_4_,X_INTRODUCED_5_,X_INTRODUCED_6_,X_INTRODUCED_7_,X_INTRODUCED_8_,X_INTRODUCED_9_],3);\n" +
                "solve :: warm_start_int(x,X_INTRODUCED_12_) satisfy;").getBytes());
        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        fzn.configureSearch();
        Model model = fzn.getModel();
        //model.getSolver().showDecisions();
        //model.getSolver().limitSolution(3);
        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 176);
    }

    @Test(groups = "1s")
    public void testEmptyListOfVariablesInSearch() {
        InputStream in = new ByteArrayInputStream(("solve :: int_search([], largest, indomain_random, complete) satisfy;").getBytes());
        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        fzn.configureSearch();
        Model model = fzn.getModel();
        model.getSolver().solve();
        // expecting no error
    }

    @Test(groups = "1s")
    public void testAllEquals() {
        InputStream in = new ByteArrayInputStream(("predicate fzn_all_equal_int_reif(array [int] of var int: x,var bool: b);\n" +
                "constraint fzn_all_equal_int_reif([2,2],false);\n" +
                "solve  satisfy;\n").getBytes());
        Flatzinc fzn = new Flatzinc(false, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        fzn.configureSearch();
        Model model = fzn.getModel();
        Assert.assertFalse(model.getSolver().solve());
    }


    @Test(groups = "1s")
    public void testMats1() {
        InputStream in = new ByteArrayInputStream((
                "predicate fzn_maximum_arg_int(array [int] of var int: x,var int: z);\n" +
                        "var 1..2: A:: output_var;\n" +
                        "var 3..4: B:: output_var;\n" +
                        "var 3..4: E:: output_var;\n" +
                        "array [1..4] of var int: X_INTRODUCED_0_ ::var_is_introduced  = [E,B,1,4];\n" +
                        "constraint fzn_maximum_arg_int(X_INTRODUCED_0_,A);\n" +
                        "solve  satisfy;\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 3);
    }

    @Test(groups = "1s")
    public void testMats2() {
        InputStream in = new ByteArrayInputStream((
                "predicate fzn_minimum_arg_int(array [int] of var int: x,var int: z);\n" +
                        "var 1..2: A:: output_var;\n" +
                        "var {1,6}: B:: output_var;\n" +
                        "var {1,6}: D:: output_var;\n" +
                        "array [1..4] of var int: X_INTRODUCED_0_ ::var_is_introduced  = [D,B,7,5];\n" +
                        "constraint fzn_minimum_arg_int(X_INTRODUCED_0_,A);\n" +
                        "solve  satisfy;\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 3);
    }

    @Test(groups = "1s")
    public void testMats3() {
        InputStream in = new ByteArrayInputStream((
                "predicate fzn_minimum_arg_int(array [int] of var int: x,var int: z);\n" +
                        "var {1,7}: B:: output_var;\n" +
                        "var 1..4: C:: output_var;\n" +
                        "var {1,7}: E:: output_var;\n" +
                        "array [1..5] of var int: X_INTRODUCED_0_ ::var_is_introduced  = [B,E,B,1,7];\n" +
                        "constraint fzn_minimum_arg_int(X_INTRODUCED_0_,C);\n" +
                        "solve :: int_search([B,C,E],occurrence,indomain_reverse_split,complete) satisfy;" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 4);
    }

    @Test(groups = "1s")
    public void testMats4() {
        InputStream in = new ByteArrayInputStream((
                "predicate fzn_maximum_arg_int(array [int] of var int: x,var int: z);\n" +
                        "var {4,5,7}: C:: output_var;\n" +
                        "array [1..5] of var int: X_INTRODUCED_0_ ::var_is_introduced  = [1,1,1,C,C];\n" +
                        "constraint fzn_maximum_arg_int(X_INTRODUCED_0_,5);\n" +
                        "solve  satisfy;\n" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 0);
    }

    @Test(groups = "1s")
    public void testMats5() {
        InputStream in = new ByteArrayInputStream((
                "var -1..-1: A;\n" +
                        "var {-8,-7,-2}: B:: output_var;\n" +
                        "constraint int_mod(B,B,-1);\n" +
                        "solve  satisfy;" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 0);
    }

    @Test(groups = "1s")
    public void testMats6() {
        InputStream in = new ByteArrayInputStream((
                "predicate choco_fzn_lex_less(array [int] of var int: x,array [int] of var int: y,bool: strict);\n" +
                        "var 1..3: A:: output_var;\n" +
                        "array [1..2] of var int: X_INTRODUCED_0_ ::var_is_introduced :: promise_ctx_antitone = [A,0];\n" +
                        "constraint choco_fzn_lex_less(X_INTRODUCED_0_,X_INTRODUCED_0_,true);\n" +
                        "solve  satisfy;" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 0);
    }

    @Test(groups = "1s")
    public void testMats7() {
        InputStream in = new ByteArrayInputStream((
                "predicate choco_fzn_table(array [int] of var int: x,array [int] of int: t);\n" +
                        "array [1..12] of int: X_INTRODUCED_2_ = [1,4,2,1,4,7,7,2,7,7,18,18];\n" +
                        "var {1,2,4,7,18}: A:: output_var;\n" +
                        "array [1..2] of var int: X_INTRODUCED_1_ ::var_is_introduced  = [A,A];\n" +
                        "constraint choco_fzn_table(X_INTRODUCED_1_,X_INTRODUCED_2_);\n" +
                        "solve :: int_search([A],largest,indomain_interval,complete) satisfy;" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 2);
    }

    @Test(groups = "1s")
    public void testMats8() {
        InputStream in = new ByteArrayInputStream((
                "predicate fzn_count_eq_reif(array [int] of var int: x,var int: y,var int: c,var bool: b);\n" +
                        "var {1,3}: A:: output_var;\n" +
                        "constraint fzn_count_eq_reif([1],A,4,false);\n" +
                        "solve  satisfy;" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 2);
    }

    @Test(groups = "1s")
    public void testMats9() {
        InputStream in = new ByteArrayInputStream((
                "array [1..2] of int: X_INTRODUCED_3_ = [1,3];\n" +
                        "var {-2,0}: A:: output_var;\n" +
                        "var -1..1: x1:: is_defined_var:: output_var;\n" +
                        "var -1..5: x2:: output_var:: is_defined_var;\n" +
                        "var 0..32: X_INTRODUCED_4_ ::var_is_introduced :: is_defined_var;\n" +
                        "constraint int_pow(-1,A,x1):: defines_var(x1);\n" +
                        "constraint int_lin_eq(X_INTRODUCED_3_,[x2,x1],2):: defines_var(x2);\n" +
                        "constraint int_pow(2,x2,X_INTRODUCED_4_):: defines_var(X_INTRODUCED_4_);\n" +
                        "solve  satisfy;" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 2);
    }

    @Test(groups = "1s")
    public void testMats10() {
        InputStream in = new ByteArrayInputStream((
                "predicate fzn_count_eq(array [int] of var int: x,var int: y,var int: c);\n" +
                        "var 1..2: B:: output_var;\n" +
                        "var {0,3}: E:: output_var;\n" +
                        "var {1,3}: F:: output_var;\n" +
                        "array [1..5] of var int: X_INTRODUCED_17_ ::var_is_introduced  = [0,1,F,E,1];\n" +
                        "constraint fzn_count_eq(X_INTRODUCED_17_,B,F);\n" +
                        "solve  satisfy;" +
                        "\n").getBytes());

        Flatzinc fzn = new Flatzinc(true, false, 1);
        fzn.createSolver();
        fzn.parse(fzn.getModel(), fzn.datas[0], in);
        Model model = fzn.getModel();

        while (model.getSolver().solve()) {
            fzn.datas[0].onSolution();
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 0);
    }

    private static long countSolutions(String fzn) {
        InputStream in = new ByteArrayInputStream(fzn.getBytes());
        Flatzinc flatzinc = new Flatzinc(true, false, 1);
        flatzinc.createSolver();
        flatzinc.parse(flatzinc.getModel(), flatzinc.datas[0], in);
        Model model = flatzinc.getModel();
        while (model.getSolver().solve()) {
            flatzinc.datas[0].onSolution();
        }
        return model.getSolver().getSolutionCount();
    }

    @Test(groups = "1s")
    public void testSetDiffSubtrahendOutsideUniverse() {
        // Issue #1304: r = s \ {0, 2}, with 0 outside the universe of s
        Assert.assertEquals(countSolutions(
                "var set of 2..3: s:: output_var;\n" +
                        "var set of 2..3: r:: output_var;\n" +
                        "constraint set_diff(s,{0,2},r);\n" +
                        "constraint set_in(3,s);\n" +
                        "solve satisfy;\n"), 2);
    }

    @Test(groups = "1s")
    public void testSetDiffSubtrahendNotSubset() {
        // Issue #1304: solutions where 2 is not in s were lost
        Assert.assertEquals(countSolutions(
                "var set of 2..3: s:: output_var;\n" +
                        "var set of 2..3: r:: output_var;\n" +
                        "constraint set_diff(s,{2},r);\n" +
                        "solve satisfy;\n"), 4);
    }

    @Test(groups = "1s")
    public void testSetDiffVariables() {
        // r = s \ t for every s, t subsets of 1..3: 8 * 8 solutions
        Assert.assertEquals(countSolutions(
                "var set of 1..3: s:: output_var;\n" +
                        "var set of 1..3: t:: output_var;\n" +
                        "var set of 0..4: r:: output_var;\n" +
                        "constraint set_diff(s,t,r);\n" +
                        "solve satisfy;\n"), 64);
    }

    @Test(groups = "1s")
    public void testSetSymdiffVariables() {
        // r = s symdiff t for every s, t subsets of 1..3: 8 * 8 solutions
        Assert.assertEquals(countSolutions(
                "var set of 1..3: s:: output_var;\n" +
                        "var set of 1..3: t:: output_var;\n" +
                        "var set of 1..3: r:: output_var;\n" +
                        "constraint set_symdiff(s,t,r);\n" +
                        "solve satisfy;\n"), 64);
    }

    @Test(groups = "1s")
    public void testSetSymdiffDifferentUniverses() {
        // r is free to hold every value of s symdiff t, with s in 1..3 and t in 2..4
        Assert.assertEquals(countSolutions(
                "var set of 1..3: s:: output_var;\n" +
                        "var set of 2..4: t:: output_var;\n" +
                        "var set of 0..5: r:: output_var;\n" +
                        "constraint set_symdiff(s,t,r);\n" +
                        "solve satisfy;\n"), 64);
    }

    @Test(groups = "1s")
    public void testSetSymdiffConstant() {
        // r = s symdiff {0, 2} with s in 2..3: r is {0} plus (s symdiff {2})
        Assert.assertEquals(countSolutions(
                "var set of 2..3: s:: output_var;\n" +
                        "var set of 0..3: r:: output_var;\n" +
                        "constraint set_symdiff(s,{0,2},r);\n" +
                        "constraint set_in(3,r);\n" +
                        "solve satisfy;\n"), 2);
    }

    @DataProvider(name = "lex2")
    public Object[][] lex2() {
        // rows, columns, strict, number of solutions with values in 1..3 (from a brute-force enumeration)
        return new Object[][]{
                {2, 2, false, 29},
                {2, 2, true, 20},
                {2, 3, false, 112},
                {2, 3, true, 59},
                {3, 2, false, 112},
                {3, 2, true, 59},
                {1, 3, false, 10},
                {1, 3, true, 1},
                {3, 1, false, 10},
                {3, 1, true, 1},
        };
    }

    @Test(groups = "1s", dataProvider = "lex2", timeOut = 60000)
    public void testLex2(int rows, int cols, boolean strict, int solutions) {
        // Issue #1323: the columns were not ordered, and the matrix was read as a square one
        Assert.assertEquals(countSolutions(
                "predicate choco_fzn_lex2(array [int] of var int: x,int: cols,bool: strict);\n" +
                        "array [1.." + rows * cols + "] of var 1..3: x:: output_array([1.." + rows + ",1.." + cols + "]);\n" +
                        "constraint choco_fzn_lex2(x," + cols + "," + strict + ");\n" +
                        "solve satisfy;\n"), solutions);
    }

    @DataProvider(name = "strict")
    public Object[][] strict() {
        return new Object[][]{{false}, {true}};
    }

    @Test(groups = "1s", dataProvider = "strict", timeOut = 60000)
    public void testLex2ColumnOrder(boolean strict) {
        // Issue #1323, case 1: the first column starts with 2 and the second one with 1
        Assert.assertEquals(countSolutions(
                "predicate choco_fzn_lex2(array [int] of var int: x,int: cols,bool: strict);\n" +
                        "var 1..2: x21;\n" +
                        "var 1..2: x22;\n" +
                        "array [1..4] of var int: x:: output_array([1..2,1..2]) = [2,1,x21,x22];\n" +
                        "constraint choco_fzn_lex2(x,2," + strict + ");\n" +
                        "solve satisfy;\n"), 0);
    }

    @Test(groups = "1s", dataProvider = "strict", timeOut = 60000)
    public void testLex2RectangularUnsat(boolean strict) {
        // Issue #1323, case 2: the first row starts with 2 and the second one with 1
        Assert.assertEquals(countSolutions(
                "predicate choco_fzn_lex2(array [int] of var int: x,int: cols,bool: strict);\n" +
                        "var 1..2: x12;\n" +
                        "var 1..2: x13;\n" +
                        "var 1..2: x22;\n" +
                        "var 1..2: x23;\n" +
                        "array [1..6] of var int: x:: output_array([1..2,1..3]) = [2,x12,x13,1,x22,x23];\n" +
                        "constraint choco_fzn_lex2(x,3," + strict + ");\n" +
                        "solve satisfy;\n"), 0);
    }

    @Test(groups = "1s", dataProvider = "strict", timeOut = 60000)
    public void testLex2RectangularSat(boolean strict) {
        // Issue #1323, case 3: the rows and the columns of this 3x4 matrix are strictly ordered
        Assert.assertEquals(countSolutions(
                "predicate choco_fzn_lex2(array [int] of var int: x,int: cols,bool: strict);\n" +
                        "array [1..12] of var int: x:: output_array([1..3,1..4]) = [1,2,3,3,2,3,1,2,3,3,3,3];\n" +
                        "constraint choco_fzn_lex2(x,4," + strict + ");\n" +
                        "solve satisfy;\n"), 1);
    }
}
