/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.sat;

import gnu.trove.list.array.TIntArrayList;
import org.chocosolver.memory.IEnvironment;
import org.chocosolver.memory.IStateInt;

import java.util.Arrays;

/**
 * A reason whose literals are computed on demand by a {@link LazyExplainer}, during the conflict analysis.
 * <br/>
 * It only stores the explainer, the integer given by the explainer and, if any,
 * the literals added with {@link IReasonManager#gather(Reason, int)}.
 * Instances are built by {@link IReasonManager#lazy(LazyExplainer, int)} and recycled on backtrack.
 *
 * @author Charles Prud'homme
 */
public final class LazyReason extends Reason {

    private final Pool pool;
    private LazyExplainer explainer;
    private int info;
    private int[] gathered = new int[0];
    private int nGathered;

    private LazyReason(Pool pool) {
        this.pool = pool;
    }

    private void setUp(LazyExplainer explainer, int info) {
        this.explainer = explainer;
        this.info = info;
        this.nGathered = 0;
    }

    private void setUp(LazyReason from, int p) {
        this.explainer = from.explainer;
        this.info = from.info;
        if (gathered.length < from.nGathered + 1) {
            gathered = Arrays.copyOf(gathered, from.nGathered + 1);
        }
        System.arraycopy(from.gathered, 0, gathered, 0, from.nGathered);
        gathered[from.nGathered] = p;
        this.nGathered = from.nGathered + 1;
    }

    /**
     * @throws UnsupportedOperationException always, since a lazy reason needs the literal to explain
     */
    @Override
    Clause getConflict() {
        throw new UnsupportedOperationException("A lazy reason needs the literal to explain");
    }

    /**
     * @implNote the returned clause is shared: it is only valid until the next call to this method,
     * on any lazy reason built by the same manager.
     */
    @Override
    Clause getConflict(int p) {
        ListClause c = pool.shared;
        TIntArrayList lits = c.lits;
        lits.resetQuick();
        lits.add(0); // place for the asserting literal
        explainer.explain(p, info, lits);
        assert lits.getQuick(0) == 0 : "The first literal should be left empty for the asserting literal";
        for (int i = 0; i < nGathered; i++) {
            lits.add(gathered[i]);
        }
        return c;
    }

    @Override
    public String toString() {
        StringBuilder st = new StringBuilder();
        st.append("lazy(").append(explainer).append(", ").append(info).append(')');
        for (int i = 0; i < nGathered; i++) {
            st.append(" ∨ ").append(gathered[i]);
        }
        return st.toString();
    }

    /**
     * A pool of lazy reasons, recycled on backtrack when an environment is given,
     * and the clause shared by the lazy reasons it builds.
     */
    static final class Pool {
        private final IStateInt top;
        private LazyReason[] reasons;
        private final ListClause shared = new ListClause();

        /**
         * @param environment the environment used to recycle lazy reasons on backtrack,
         *                    or <i>null</i> to create a new lazy reason on each call
         */
        Pool(IEnvironment environment) {
            if (environment != null) {
                this.top = environment.makeInt(0);
                this.reasons = new LazyReason[64];
            } else {
                this.top = null;
                this.reasons = null;
            }
        }

        private LazyReason next() {
            if (top == null) {
                return new LazyReason(this);
            }
            int t = top.get();
            if (t >= reasons.length) {
                reasons = Arrays.copyOf(reasons, (int) (reasons.length * 1.5));
            }
            LazyReason r = reasons[t];
            if (r == null) {
                r = new LazyReason(this);
                reasons[t] = r;
            }
            top.set(t + 1);
            return r;
        }

        Reason make(LazyExplainer explainer, int info) {
            LazyReason r = next();
            r.setUp(explainer, info);
            return r;
        }

        Reason gather(LazyReason from, int p) {
            LazyReason r = next();
            r.setUp(from, p);
            return r;
        }
    }
}
