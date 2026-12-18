/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete.relational;

import java.util.Arrays;

/**
 * Key of the cache of {@link ReExpression#unaryBoolVar()}: a variable and the values satisfying an expression.
 *
 * @author Charles Prud'homme
 */
final class UnaryKey {
    /**
     * Name of the model hook storing the cache
     */
    static final String HOOK = "unaryBoolVars";

    private final int id;
    private final int[] values;
    private final int hash;

    UnaryKey(int id, int[] values) {
        this.id = id;
        this.values = values;
        this.hash = 31 * id + Arrays.hashCode(values);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof UnaryKey)) {
            return false;
        }
        UnaryKey k = (UnaryKey) o;
        return id == k.id && Arrays.equals(values, k.values);
    }

    @Override
    public int hashCode() {
        return hash;
    }
}
