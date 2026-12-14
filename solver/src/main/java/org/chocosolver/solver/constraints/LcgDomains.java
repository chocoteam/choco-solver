/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints;

import gnu.trove.set.hash.TIntHashSet;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.variables.IntVar;

import java.util.Arrays;

/**
 * With LCG, a bounded integer variable has no equality literal
 * (see {@link org.chocosolver.solver.variables.impl.IntVarLazyLit}).
 * This class provides enumerated copies of bounded variables to the factories whose propagators
 * or clauses need equality literals.
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
final class LcgDomains {

    private LcgDomains() {
    }

    /**
     * With LCG, replaces each bounded variable of <i>vars</i> by an enumerated copy, linked to it by a posted
     * equality constraint. Without LCG, or if all variables are enumerated, returns <i>vars</i>.
     * <p>
     * Posting the equality is safe, even if the caller's constraint is reified:
     * the copy has the same bounds as the original variable, so its definition is functional and total
     * and it does not restrict the original variable.
     * </p>
     *
     * @param model the model
     * @param vars  variables whose equality literals are required
     * @return <i>vars</i>, or a copy of <i>vars</i> in which bounded variables are replaced by enumerated copies
     */
    static IntVar[] enumeratedCopies(Model model, IntVar[] vars) {
        if (!model.getSolver().isLCG()) {
            return vars;
        }
        IntVar[] copies = vars;
        for (int i = 0; i < vars.length; i++) {
            if (!vars[i].hasEnumeratedDomain()) {
                if (copies == vars) {
                    copies = vars.clone();
                }
                copies[i] = model.intVar(model.generateName("ENUM_"), vars[i].getLB(), vars[i].getUB(), false);
                model.arithm(copies[i], "=", vars[i]).post();
            }
        }
        return copies;
    }

    /**
     * With LCG, replaces each bounded variable of <i>vars</i> by an enumerated copy, linked to it by a posted
     * equality constraint, for a table turned into clauses. Without LCG, or if all variables are enumerated,
     * returns <i>vars</i>.
     * <p>
     * When <i>tuples</i> are allowed tuples and the column of a variable has no universal value, the copy only
     * contains the values of the column (within the bounds of the variable): this avoids creating the equality
     * literals of values that no tuple supports. Restricting the variable this way is safe only because the clauses
     * of a table are posted unconditionally (with LCG, a table cannot be reified): they impose the same restriction.
     * </p>
     *
     * @param model  the model
     * @param vars   variables of the table
     * @param tuples tuples of the table
     * @return <i>vars</i>, or a copy of <i>vars</i> in which bounded variables are replaced by enumerated copies
     */
    static IntVar[] enumeratedCopies(Model model, IntVar[] vars, Tuples tuples) {
        if (!model.getSolver().isLCG()) {
            return vars;
        }
        IntVar[] copies = vars;
        for (int i = 0; i < vars.length; i++) {
            if (!vars[i].hasEnumeratedDomain()) {
                if (copies == vars) {
                    copies = vars.clone();
                }
                int[] values = supportedValues(vars[i], i, tuples);
                copies[i] = values == null || values.length == 0
                        ? model.intVar(model.generateName("ENUM_"), vars[i].getLB(), vars[i].getUB(), false)
                        : model.intVar(model.generateName("ENUM_"), values);
                model.arithm(copies[i], "=", vars[i]).post();
            }
        }
        return copies;
    }

    /**
     * @return the values of column <i>col</i> of the allowed <i>tuples</i> within the bounds of <i>var</i>,
     * sorted, or <i>null</i> if the tuples are forbidden ones or the column contains the universal value
     */
    private static int[] supportedValues(IntVar var, int col, Tuples tuples) {
        if (!tuples.isFeasible()) {
            return null;
        }
        TIntHashSet values = new TIntHashSet();
        for (int k = 0; k < tuples.nbTuples(); k++) {
            int v = tuples.get(k)[col];
            if (tuples.allowUniversalValue() && v == tuples.getStarValue()) {
                return null;
            }
            if (var.getLB() <= v && v <= var.getUB()) {
                values.add(v);
            }
        }
        int[] res = values.toArray();
        Arrays.sort(res);
        return res;
    }
}
