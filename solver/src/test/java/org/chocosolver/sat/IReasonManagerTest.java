/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.sat;

import gnu.trove.list.array.TIntArrayList;
import org.chocosolver.memory.IEnvironment;
import org.chocosolver.memory.trailing.EnvironmentTrailing;
import org.chocosolver.solver.Providers;
import org.testng.Assert;
import org.testng.annotations.Test;

import static org.testng.Assert.*;

public class IReasonManagerTest {

    @Test(groups = "1s", dataProvider = "random", dataProviderClass = Providers.class)
    @Providers.Arguments(values = {"2", "16", "1"})
    public void testGather(int shift) {
        System.setProperty("reason.manager.chunk.shift", Integer.toString(shift));
        IEnvironment env = new EnvironmentTrailing();
        IReasonManager manager = IReasonManager.makeManager(env, 2);
        Reason r = manager.r(0,1,2,3,4);
        assertEquals(r.getConflict().size(), 5);
        for(int i = 0; i < 5; i++){
            assertEquals(r.getConflict()._g(i), i);
        }
        env.worldPush();
        Reason r2 = manager.gather(r, 5);
        assertEquals(r2.getConflict().size(), 6);
        for(int i = 0; i < 6; i++){
            assertEquals(r2.getConflict()._g(i), i);
        }
        env.worldPop();
        env.worldPush();
        Reason r3 = manager.r(0,7,8);
        Reason r4 = manager.gather(r3, 9);
        assertEquals(r4.getConflict().size(), 4);
        for(int i = 1; i < 3; i++){
            assertEquals(r4.getConflict()._g(i), i + 6);
        }
    }


    @Test(groups = "1s", dataProvider = "random", dataProviderClass = Providers.class)
    @Providers.Arguments(values = {"2", "16", "1"})
    public void testGather2(int shift) {
        System.setProperty("reason.manager.chunk.shift", Integer.toString(shift));
        IEnvironment env = new EnvironmentTrailing();
        IReasonManager manager = IReasonManager.makeManager(env, 2);
        manager.r(0,0,62);
        manager.r(0,0,305,371);
        Reason r = manager.r(0,0,305);
        manager.gather(r, 33);
        Reason r2 = manager.gather(r, 153);
        manager.r(0,0,305,371);
        Assert.assertEquals(r2.getConflict()._g(3), 153);

    }

    /**
     * An explainer that records its calls and explains with the literals <code>info + 1</code> and <code>info + 2</code>.
     */
    private static final class RecordingExplainer implements LazyExplainer {
        int calls;
        int lastP;
        int lastInfo;

        @Override
        public void explain(int p, int info, TIntArrayList lits) {
            calls++;
            lastP = p;
            lastInfo = info;
            assertEquals(lits.size(), 1);
            assertEquals(lits.getQuick(0), 0);
            lits.add(info + 1);
            lits.add(info + 2);
        }
    }

    private static void assertLits(Clause c, int... lits) {
        assertEquals(c.size(), lits.length);
        for (int i = 0; i < lits.length; i++) {
            assertEquals(c._g(i), lits[i]);
        }
    }

    @Test(groups = "1s")
    public void testLazyIsExplainedOnDemand() {
        for (int version = 0; version < 3; version++) {
            IEnvironment env = new EnvironmentTrailing();
            IReasonManager manager = IReasonManager.makeManager(env, version);
            RecordingExplainer explainer = new RecordingExplainer();
            Reason r = manager.lazy(explainer, 10);
            assertTrue(r instanceof LazyReason);
            assertEquals(explainer.calls, 0, "explained before being needed");
            assertLits(r.getConflict(42), 0, 11, 12);
            assertEquals(explainer.calls, 1);
            assertEquals(explainer.lastP, 42);
            assertEquals(explainer.lastInfo, 10);
            // explained again on each call, with the literal to explain
            assertLits(r.getConflict(43), 0, 11, 12);
            assertEquals(explainer.calls, 2);
            assertEquals(explainer.lastP, 43);
        }
    }

    @Test(groups = "1s", expectedExceptions = UnsupportedOperationException.class)
    public void testLazyNeedsTheLiteral() {
        IReasonManager manager = IReasonManager.makeManager(new EnvironmentTrailing(), 1);
        manager.lazy(new RecordingExplainer(), 0).getConflict();
    }

    @Test(groups = "1s")
    public void testLazyGather() {
        for (int version = 0; version < 3; version++) {
            IEnvironment env = new EnvironmentTrailing();
            IReasonManager manager = IReasonManager.makeManager(env, version);
            RecordingExplainer explainer = new RecordingExplainer();
            Reason r = manager.lazy(explainer, 10);
            Reason r1 = manager.gather(r, 20);
            Reason r2 = manager.gather(r1, 30);
            Reason r3 = manager.gather(r, 40);
            assertEquals(explainer.calls, 0, "explained before being needed");
            assertLits(r.getConflict(1), 0, 11, 12);
            assertLits(r1.getConflict(1), 0, 11, 12, 20);
            assertLits(r2.getConflict(1), 0, 11, 12, 20, 30);
            assertLits(r3.getConflict(1), 0, 11, 12, 40);
        }
    }

    @Test(groups = "1s")
    public void testLazyRecycledOnBacktrack() {
        for (int version = 1; version < 3; version++) {
            IEnvironment env = new EnvironmentTrailing();
            IReasonManager manager = IReasonManager.makeManager(env, version);
            RecordingExplainer explainer = new RecordingExplainer();
            Reason r0 = manager.lazy(explainer, 0);
            env.worldPush();
            Reason r1 = manager.gather(manager.lazy(explainer, 10), 20);
            env.worldPop();
            env.worldPush();
            Reason r2 = manager.lazy(explainer, 100);
            Reason r3 = manager.lazy(explainer, 200);
            // the reasons created in the popped world are reused, the older one is kept
            assertNotSame(r2, r0);
            assertNotSame(r3, r0);
            assertTrue(r2 == r1 || r3 == r1);
            assertLits(r0.getConflict(1), 0, 1, 2);
            assertLits(r2.getConflict(1), 0, 101, 102);
            assertLits(r3.getConflict(1), 0, 201, 202);
        }
    }
}
