/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
/**
 * @author Jean-Guillaume Fages
 * @since 19/09/14
 * Created by IntelliJ IDEA.
 */
package org.chocosolver.solver.constraints.nary;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.nary.tree.PropAntiArborescences;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.stream.IntStream;

import static org.chocosolver.solver.search.strategy.Search.randomSearch;
import static org.testng.Assert.assertEquals;

public class TreeTest {

	@Test(groups="10s", timeOut=60000)
	public void test1() {
		Model s1 = model(true);
		Model s2 = model(false);
		while (s1.getSolver().solve()) ;
		while (s2.getSolver().solve()) ;
		assertEquals(s1.getSolver().getSolutionCount(), s2.getSolver().getSolutionCount());
		assertEquals(s1.getSolver().getNodeCount(), s2.getSolver().getNodeCount());
	}

	private Model model(boolean defaultCstr) {
		Model model = new Model();
		IntVar[] VS = model.intVarArray("VS", 6, -1, 6, false);
		IntVar NT = model.intVar("NT", 2, 3, false);
		if (defaultCstr) {
			model.tree(VS, NT, 0).post();
		} else {
			new Constraint("tree",
					new PropAntiArborescences(VS, 0, false),
					new PropKLoops(VS, 0, NT)
			).post();
		}
		model.getSolver().setSearch(randomSearch(VS, 0));
		return model;
	}

	@Test(groups="1s", timeOut=60000)
	public void testOffsetTwoNodes() {
		// two nodes, one tree: both nodes point to the root, which is either 1 or 2
		Model model = new Model();
		IntVar[] succs = model.intVarArray("succs", 2, 1, 2);
		model.tree(succs, model.intVar(1), 1).post();
		int nb = 0;
		while (model.getSolver().solve()) {
			assertEquals(succs[0].getValue(), succs[1].getValue());
			nb++;
		}
		assertEquals(nb, 2);
	}

	@DataProvider(name = "offsets")
	public Object[][] offsets() {
		return new Object[][]{{-1}, {0}, {1}, {2}, {5}};
	}

	@Test(groups="1s", timeOut=60000, dataProvider = "offsets")
	public void testOffsetPosted(int offset) {
		for (int shape = 0; shape < 3; shape++) {
			Model model = new Model();
			IntVar[] succs = succs(model, 4, offset, shape);
			IntVar nbTrees = model.intVar("nbTrees", 0, 4);
			model.tree(succs, nbTrees, offset).post();
			int nb = 0;
			while (model.getSolver().solve()) {
				assertEquals(nbTrees.getValue(), nbTrees(succs, offset), model.toString());
				nb++;
			}
			assertEquals(nb, shape == 2 ? 48 : 125, "offset=" + offset + " shape=" + shape);
		}
	}

	@Test(groups="1s", timeOut=60000, dataProvider = "offsets")
	public void testOffsetReified(int offset) {
		for (int shape = 0; shape < 3; shape++) {
			Model model = new Model();
			IntVar[] succs = succs(model, 4, offset, shape);
			BoolVar b = model.tree(succs, model.intVar(2), offset).reify();
			int nb = 0;
			while (model.getSolver().solve()) {
				assertEquals(b.getValue() == 1, nbTrees(succs, offset) == 2, model.toString());
				nb++;
			}
			assertEquals(nb, shape == 2 ? 81 : 256, "offset=" + offset + " shape=" + shape);
		}
	}

	/** Successors with enumerated (shape 0) or bounded (1) domains, or with holes (2): node 1 is nobody's successor */
	private static IntVar[] succs(Model model, int n, int offset, int shape) {
		if (shape == 2) {
			int[] values = IntStream.range(0, n).filter(j -> j != 1).map(j -> j + offset).toArray();
			return model.intVarArray("succs", n, values);
		}
		return model.intVarArray("succs", n, offset, n - 1 + offset, shape == 1);
	}

	/** @return the number of roots, or -1 if a node does not lead to a root */
	private static int nbTrees(IntVar[] succs, int offset) {
		int roots = 0;
		for (int i = 0; i < succs.length; i++) {
			int x = i;
			for (int k = 0; k < succs.length; k++) {
				x = succs[x].getValue() - offset;
			}
			if (succs[x].getValue() - offset != x) {
				return -1;
			}
			if (succs[i].getValue() - offset == i) {
				roots++;
			}
		}
		return roots;
	}
}
