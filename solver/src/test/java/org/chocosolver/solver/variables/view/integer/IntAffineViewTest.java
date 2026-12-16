/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.variables.view.integer;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.iterators.DisposableRangeIterator;
import org.chocosolver.util.iterators.DisposableValueIterator;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.chocosolver.solver.search.strategy.Search.inputOrderLBSearch;
import static org.testng.Assert.assertEquals;

/**
 * <br/>
 *
 * @author Charles Prud'homme
 * @author Aditya Nikam <adityanikam9502@gmail.com>
 * @since 06/10/2023
 */
public class IntAffineViewTest {

    @DataProvider(name = "configurations")
    public Object[][] configurations() {
        return new Object[][]{
                {1, 0, 1, 2, 3},
                {1, 0, -3, -2, -1},
                {-1, 0, 1, 2, 3},
                {-1, 0, -3, -2, -1},
                {2, 3, 1, 4, 7},
                {2, -3, 1, 4, 7},
                {-2, 3, 1, 4, 7},
                {-2, -3, 1, 4, 7},
                {2, 3, 1, 4, 7},
                {2, -3, -3, 0, 3},
                {-2, 3, -3, 0, 3},
                {-2, -3, -3, 0, 3},
                {2, 3, -7, -4, -1},
                {2, -3, -7, -4, -1},
                {-2, 3, -7, -4, -1},
                {-2, -3, -7, -4, -1},
                {5, 7, 7, 8, 9},
                {-5, 7, 7, 8, 9},
                {5, -7, 7, 8, 9},
                {-5, -7, 7, 8, 9},
                {5, 7, -9, -8, -7},
                {-5, 7, -9, -8, -7},
                {5, -7, -9, -8, -7},
                {-5, -7, -9, -8, -7},
        };
    }

    @Test(groups = "1s", dataProvider = "configurations")
    public void testNextValue(int a, int b, int... domain) {
        Model model = new Model();
        IntVar x = model.intVar("x", domain);
        IntVar y = new IntAffineView<>(x, a, b);

        int[] values = Arrays.stream(domain).map(i -> (a * i) + b).sorted().toArray();

        Assert.assertEquals(y.nextValue(values[0] - 3), values[0]);
        Assert.assertEquals(y.nextValue(values[0] - 1), values[0]);
        Assert.assertEquals(y.nextValue(values[0]), values[1]);
        Assert.assertEquals(y.nextValue(values[1] - 1), values[1]);
        Assert.assertEquals(y.nextValue(values[1]), values[2]);
        Assert.assertEquals(y.nextValue(values[2] - 1), values[2]);
        Assert.assertEquals(y.nextValue(values[2]), Integer.MAX_VALUE);
    }

    @Test(groups = "1s", dataProvider = "configurations")
    public void testPreviousValue(int a, int b, int... domain) {
        Model model = new Model();
        IntVar x = model.intVar("x", domain);
        IntVar y = new IntAffineView<>(x, a, b);

        int[] values = Arrays.stream(domain).map(i -> a * i + b).sorted().toArray();

        Assert.assertEquals(y.previousValue(values[2] + 3), values[2]);
        Assert.assertEquals(y.previousValue(values[2] + 1), values[2]);
        Assert.assertEquals(y.previousValue(values[2]), values[1]);
        Assert.assertEquals(y.previousValue(values[1] + 1), values[1]);
        Assert.assertEquals(y.previousValue(values[1]), values[0]);
        Assert.assertEquals(y.previousValue(values[0] + 1), values[0]);
        Assert.assertEquals(y.previousValue(values[0]), Integer.MIN_VALUE);
    }

    @Test(groups = "1s", dataProvider = "configurations")
    public void testNextValueOut(int a, int b, int... domain) {
        Model model = new Model();
        IntVar x = model.intVar("x", domain);
        IntVar y = new IntAffineView<>(x, a, b);

        int[] values = Arrays.stream(domain).map(i -> (a * i) + b).sorted().toArray();
        BitSet valuesOut = new BitSet();
        int offset = values[0] - 1;
        for (int i = 0; i < values.length; i++) {
            valuesOut.set(values[i] - offset);
        }
        Assert.assertEquals(y.nextValueOut(values[0] - 2), values[0] - 1);
        Assert.assertEquals(y.nextValueOut(values[0] - 1), valuesOut.nextClearBit(values[0] - offset) + offset);
        Assert.assertEquals(y.nextValueOut(values[0]), valuesOut.nextClearBit(values[0] - offset) + offset);
        Assert.assertEquals(y.nextValueOut(values[1] - 1), valuesOut.nextClearBit(values[1] - offset) + offset);
        Assert.assertEquals(y.nextValueOut(values[1]), valuesOut.nextClearBit(values[1] - offset) + offset);
        Assert.assertEquals(y.nextValueOut(values[2] - 1), valuesOut.nextClearBit(values[2] - offset) + offset);
        Assert.assertEquals(y.nextValueOut(values[2]), values[2] + 1);
    }

    @Test(groups = "1s", dataProvider = "configurations")
    public void testPreviousValueOut(int a, int b, int... domain) {
        Model model = new Model();
        IntVar x = model.intVar("x", domain);
        IntVar y = new IntAffineView<>(x, a, b);

        int[] values = Arrays.stream(domain).map(i -> (a * i) + b).sorted().toArray();
        BitSet valuesOut = new BitSet();
        int offset = values[0] - 1;
        for (int i = 0; i < values.length; i++) {
            valuesOut.set(values[i] - offset);
        }
        //todo 
        Assert.assertEquals(y.previousValueOut(values[2] + 2), values[2] + 1);
        Assert.assertEquals(y.previousValueOut(values[2] + 1), valuesOut.previousClearBit(values[2] - offset) + offset);
        Assert.assertEquals(y.previousValueOut(values[2]), valuesOut.previousClearBit(values[2] - offset) + offset);
        Assert.assertEquals(y.previousValueOut(values[1] + 1), valuesOut.previousClearBit(values[1] - offset) + offset);
        Assert.assertEquals(y.previousValueOut(values[1]), valuesOut.previousClearBit(values[1] - offset) + offset);
        Assert.assertEquals(y.previousValueOut(values[0] + 1), valuesOut.previousClearBit(values[0] - offset) + offset);
        Assert.assertEquals(y.previousValueOut(values[0]), values[0] - 1);
    }

    @Test(groups = "1s", dataProvider = "configurations")
    public void testValueIterator(int a, int b, int... domain) {
        Model model = new Model();
        IntVar x = model.intVar("x", domain);
        IntVar y = new IntAffineView<>(x, a, b);

        int[] values = Arrays.stream(domain).map(i -> a * i + b).sorted().toArray();

        DisposableValueIterator it = y.getValueIterator(true);
        Assert.assertTrue(it.hasNext());
        Assert.assertEquals(it.next(), values[0]);
        Assert.assertTrue(it.hasNext());
        Assert.assertEquals(it.next(), values[1]);
        Assert.assertTrue(it.hasNext());
        Assert.assertEquals(it.next(), values[2]);
        Assert.assertFalse(it.hasNext());
        it.dispose();
        it = y.getValueIterator(false);
        Assert.assertTrue(it.hasPrevious());
        Assert.assertEquals(it.previous(), values[2]);
        Assert.assertTrue(it.hasPrevious());
        Assert.assertEquals(it.previous(), values[1]);
        Assert.assertTrue(it.hasPrevious());
        Assert.assertEquals(it.previous(), values[0]);
        Assert.assertFalse(it.hasPrevious());
    }

    @Test(groups = "1s", dataProvider = "configurations")
    public void testRangeIterator(int a, int b, int... domain) {
        Model model = new Model();
        IntVar x = model.intVar("x", domain);
        IntVar y = new IntAffineView<>(x, a, b);

        int[] values = Arrays.stream(domain).map(i -> a * i + b).sorted().toArray();

        DisposableRangeIterator it = y.getRangeIterator(true);
        int v = y.getLB();
        while (it.hasNext()) {
            Assert.assertEquals(it.min(), v);
            v = y.nextValueOut(v);
            Assert.assertEquals(it.max(), v - 1);
            v = y.nextValue(v);
            it.next();
        }
        it.dispose();
        it = y.getRangeIterator(false);
        v = y.getUB();
        while (it.hasPrevious()) {
            Assert.assertEquals(it.max(), v);
            v = y.previousValueOut(v);
            Assert.assertEquals(it.min(), v + 1);
            v = y.previousValue(v);
            it.previous();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void test1() {
        Model m = new Model();
        IntVar X = m.intVar("X", 1, 3, false);
        IntVar Y = m.mul(X, 2);
        IntVar[] vars = {X, Y};
        m.arithm(Y, "!=", 4).post();
        m.getSolver().setSearch(inputOrderLBSearch(vars));
        while (m.getSolver().solve()) ;
        assertEquals(m.getSolver().getSolutionCount(), 2);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testNegIntAffineView() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 3, false);
        IntVar y = m.neg(m.offset(x, 5));
        assertEquals(-8, y.getLB());
        assertEquals(-6, y.getUB());
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testViewAndReification(boolean lcg) {
        Model m = new Model(SettingsBuilder.init().setLCG(lcg));
        IntVar x = m.intVar("x", -1, 6);
        IntVar y = m.intView(1, x, -5);
        BoolVar b = m.member(y, 0, 0).reify();
        m.member(x, 1,1).reifyWith(b.not());
        m.getSolver().setSearch(inputOrderLBSearch(x, y));
        while (m.getSolver().solve()) {
//            System.out.printf("x=%d, y=%d, b=%b%n", x.getValue(), y.getValue(), b.getValue());
        };
        assertEquals(m.getSolver().getSolutionCount(), 2);
        assertEquals(m.getSolver().getFailCount(), 2);
    }

    @DataProvider(name = "equalityWithAffineView")
    public Object[][] equalityWithAffineView() {
        List<Object[]> args = new ArrayList<>();
        for (boolean lcg : new boolean[]{true, false}) {
            for (int a : new int[]{2, -2, 7, -1}) {
                for (int b : new int[]{0, 1, -3}) {
                    // z in [0,1] is a BoolVar, z in [-1,2] is not
                    for (int zl : new int[]{0, -1}) {
                        for (boolean allEqual : new boolean[]{false, true}) {
                            for (boolean boundedX : new boolean[]{false, true}) {
                                if (lcg && allEqual && boundedX) {
                                    // not supported yet: allEqual is decomposed with isEq,
                                    // which needs [x = v] literals, absent from a bounded domain
                                    continue;
                                }
                                args.add(new Object[]{lcg, a, b, zl, allEqual, boundedX});
                            }
                        }
                    }
                }
            }
        }
        return args.toArray(new Object[0][0]);
    }

    /**
     * x = a.z + b, stated with arithm or allEqual on x and the view a.z + b, with z in [zl, zl + 2]
     * when zl = -1, or z in [0, 1] (a BoolVar) when zl = 0.
     * The domain of x contains values that the view cannot take (not of the form a.z + b),
     * so, under LCG, filtering x requires literals of the view on such values.
     * The solutions are compared with an exhaustive enumeration.
     */
    @Test(groups = "1s", timeOut = 60000, dataProvider = "equalityWithAffineView")
    public void testEqualityWithAffineView(boolean lcg, int a, int b, int zl, boolean allEqual, boolean boundedX) {
        String msg = "lcg=" + lcg + ", a=" + a + ", b=" + b + ", zl=" + zl
                + ", allEqual=" + allEqual + ", boundedX=" + boundedX;
        int zu = zl == 0 ? 1 : 2;
        int xl = Math.min(a * zl, a * zu) + b - 1;
        int xu = Math.max(a * zl, a * zu) + b + 1;
        Model model = new Model(SettingsBuilder.init().setLCG(lcg));
        IntVar x = model.intVar("x", xl, xu, boundedX);
        IntVar z = model.intVar("z", zl, zu);
        IntVar y = model.intView(a, z, b);
        if (allEqual) {
            model.allEqual(x, y).post();
        } else {
            model.arithm(x, "=", y).post();
        }
        Set<String> expected = new HashSet<>();
        for (int vz = zl; vz <= zu; vz++) {
            expected.add((a * vz + b) + "," + vz);
        }
        Set<String> actual = new HashSet<>();
        Solver solver = model.getSolver();
        while (solver.solve()) {
            actual.add(x.getValue() + "," + z.getValue());
        }
        assertEquals(actual, expected, msg);
        assertEquals(solver.getSolutionCount(), expected.size(), msg);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testNestedAffineViewOverflowKeepsSolution() {
        Model m = new Model();
        IntVar x = m.intVar("x", 46_341, 46_342, false);
        // Flattening (x - 46341) * 46341 gives b = 46341 * -46341, which does
        // not fit in an int, although the product itself is at most 46341.
        IntVar result = x.sub(46_341).mul(46_341).intVar();
        result.eq(0).post();
        assertEquals(m.getSolver().solve(), true);
        assertEquals(x.getValue(), 46_341);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testNestedAffineViewOverflowRejectsInvalidSolution() {
        Model m = new Model();
        IntVar x = m.intVar("x", 46_341, 46_342, false);
        IntVar result = x.sub(46_341).mul(46_341).intVar();
        result.ne(0).post();
        m.getSolver().setSearch(inputOrderLBSearch(x));
        while (m.getSolver().solve()) {
            assertEquals(x.getValue(), 46_342);
            assertEquals(result.getValue(), 46_341);
        }
        assertEquals(m.getSolver().getSolutionCount(), 1);
    }

    /**
     * A scaled view of a bounded variable cannot lose a value inside its domain, so it must not claim an
     * enumerated domain. notMember used to remove 2.x + 1 = 1 (a bound), fail silently to remove 5 (x = 2,
     * inside the bounds of x) and go passive, accepting y = 5.
     */
    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testScaledViewOfBoundedVarIsBounded(boolean lcg) {
        for (int a : new int[]{2, -2}) {
            Model m = new Model(SettingsBuilder.init().setLCG(lcg));
            IntVar x = m.intVar("x", 0, 5, true);
            IntVar y = m.intAffineView(a, x, 1);
            Assert.assertFalse(y.hasEnumeratedDomain());
            int[] forbidden = {1, a * 2 + 1};
            m.notMember(y, forbidden).post();
            m.getSolver().setSearch(inputOrderLBSearch(x));
            Set<Integer> actual = new HashSet<>();
            while (m.getSolver().solve()) {
                actual.add(x.getValue());
            }
            assertEquals(actual, new HashSet<>(Arrays.asList(1, 3, 4, 5)), "a=" + a + ", lcg=" + lcg);
        }
    }
}
