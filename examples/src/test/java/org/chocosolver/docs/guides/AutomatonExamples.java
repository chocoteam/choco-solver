/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.constraints.nary.automata.FA.FiniteAutomaton;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Examples shown in the user documentation, page "Quick guides / Sequences and automata: regular"
 * (docs/content/guides/Modeling/Automaton.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class AutomatonExamples {

    @Test(groups = "1s")
    public void regexp() {
        Model model = new Model();
        // tag::regexp[]
        // 7 days: 0 = off, 1 = day shift, 2 = night shift.
        // At most two nights in a row, and a night is never followed by a day shift.
        IntVar[] shift = model.intVarArray("shift", 7, 0, 2);
        FiniteAutomaton rules = new FiniteAutomaton("(0|1|20|220)*(2|22)?");
        model.regular(shift, rules).post();
        // end::regexp[]
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertFalse(sols.isEmpty());
        for (Solution s : sols) {
            String w = Arrays.stream(shift).map(v -> String.valueOf(s.getIntVal(v)))
                    .collect(Collectors.joining());
            Assert.assertFalse(w.contains("222"), w);
            Assert.assertFalse(w.contains("21"), w);
        }
        // every sequence satisfying both rules is accepted
        int expected = 0;
        for (int code = 0; code < Math.pow(3, 7); code++) {
            StringBuilder w = new StringBuilder();
            for (int c = code, k = 0; k < 7; k++, c /= 3) {
                w.append(c % 3);
            }
            if (!w.toString().contains("222") && !w.toString().contains("21")) {
                expected++;
            }
        }
        Assert.assertEquals(sols.size(), expected);
    }

    @Test(groups = "1s")
    public void manual() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 5, 0, 1);
        // tag::manual[]
        // the same kind of rule, built state by state: no two consecutive 1s
        FiniteAutomaton fa = new FiniteAutomaton();
        int last0 = fa.addState();         // the last value read is 0 (or nothing was read)
        int last1 = fa.addState();         // the last value read is 1
        fa.setInitialState(last0);
        fa.setFinal(last0, last1);
        fa.addTransition(last0, last0, 0);
        fa.addTransition(last0, last1, 1);
        fa.addTransition(last1, last0, 0);
        model.regular(x, fa).post();
        // end::manual[]
        Assert.assertEquals(model.getSolver().findAllSolutions().size(), 13);
    }
}
