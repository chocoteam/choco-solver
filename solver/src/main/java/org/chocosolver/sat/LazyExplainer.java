/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.sat;

import gnu.trove.list.array.TIntArrayList;

/**
 * An object able to explain one of its inferences on demand, that is, only when the conflict analysis needs it.
 * <br/>
 * An inference is recorded with a {@link LazyReason}, built by {@link IReasonManager#lazy(LazyExplainer, int)},
 * which only stores the explainer and an integer, <code>info</code>, chosen by the explainer.
 * The explanation itself is computed by {@link #explain(int, int, TIntArrayList)}, during the conflict analysis.
 *
 * @author Charles Prud'homme
 */
public interface LazyExplainer {

    /**
     * Explain an inference recorded with a {@link LazyReason}.
     * <p>
     * This method is called during the conflict analysis, before any backtrack,
     * possibly several times for the same inference.
     * The domains may then be smaller than when the inference was made:
     * the explanation must only rely on literals that were already true when the inference was made.
     * In particular, it must not create new literals.
     * </p>
     *
     * @param p    the literal to explain, as enqueued in the SAT solver.
     *             It may differ from the literal the explainer had in mind, for instance when the inference
     *             was made through a view, or when the reason was shared by several literals.
     * @param info the integer given to {@link IReasonManager#lazy(LazyExplainer, int)} when the inference was made
     * @param lits a shared list, which already contains a placeholder (<code>0</code>) at index 0 for <code>p</code>.
     *             The explainer appends the literals explaining <code>p</code>, all false,
     *             in the same form as {@link IReasonManager#r(int...)} expects them.
     */
    void explain(int p, int info, TIntArrayList lits);
}
