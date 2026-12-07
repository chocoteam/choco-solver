/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.sat;

import gnu.trove.list.array.TIntArrayList;

/**
 * A reusable clause backed by a list of literals.
 * It is used to present the explanation of a {@link LazyReason} to the conflict analysis.
 *
 * @author Charles Prud'homme
 */
final class ListClause extends Clause {

    /**
     * The literals of the clause, the one at index 0 is the asserting literal.
     */
    final TIntArrayList lits = new TIntArrayList();

    /**
     * Replace the literals of this clause by the ones of <i>c</i>.
     *
     * @param c a clause
     */
    void copyFrom(Clause c) {
        lits.resetQuick();
        for (int i = 0; i < c.size(); i++) {
            lits.add(c._g(i));
        }
    }

    @Override
    public int size() {
        return lits.size();
    }

    @Override
    public double getActivity() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void setActivity(double activity) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int getLBD() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void setLBD(int lbd) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int _g(int i) {
        return lits.getQuick(i);
    }

    @Override
    public void _s(int pos, int l) {
        lits.setQuick(pos, l);
    }
}
