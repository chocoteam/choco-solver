/*
 * This file is part of choco-parsers, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.flatzinc;

import org.chocosolver.parser.SetUpException;
import org.chocosolver.parser.flatzinc.Flatzinc;
import org.chocosolver.solver.search.SearchState;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * <br/>
 *
 * @author Charles Prud'homme
 * @since 30/09/2020
 */
public class RegressionTest {
    private static final String ROOT = "/flatzinc/";
    private static final String COMMENT = "#";
    private static final String DELIMITER = ",";

    @DataProvider()
    public Object[][] instances() throws URISyntaxException, IOException {
        List<Object[]> parameters = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(
                Paths.get(this.getClass().getResource(
                        ROOT + "basics.csv").getPath()))) {
            // read the file line by line
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(COMMENT))
                    continue;
                // convert line into columns
                String[] columns = line.split(DELIMITER);
                parameters.add(new Object[]{
                        ROOT + columns[0] + File.separator + columns[1], // path
                        Integer.parseInt(columns[2]), // solutions
                        Integer.getInteger(columns[3]), // best
                        Integer.parseInt(columns[4]), // nodes
                        Integer.parseInt(columns[5]) // failures
                });
            }

        } catch (IOException ex) {
            ex.printStackTrace();
        }
        return parameters.toArray(new Object[0][0]);
    }

    @Test(groups = "mzn", dataProvider = "instances", timeOut = 60000, priority = 1)
    public void testThemAll(String path, int solutions, Integer bst, int nodes, int failures) throws SetUpException {
        String file = this.getClass().getResource(path).getFile();
        String[] args = new String[]{
                file,
                "-limit", "[50s]", // but, problems are expected to end within 30s max
                "-lvl", "SILENT",
                "-p", "1"
        };
        Flatzinc fzn = new Flatzinc();
        fzn.setUp(args);
        fzn.createSolver();
        fzn.buildModel();
        fzn.configureSearch();
        //fzn.getModel().displayVariableOccurrences();
        //fzn.getModel().displayPropagatorOccurrences();
        fzn.solve();
        Assert.assertEquals(fzn.getModel().getSolver().getSearchState(), SearchState.TERMINATED, "Unexpected search state");
        Assert.assertEquals(fzn.getModel().getSolver().getSolutionCount(), solutions, "Unexpected number of solutions");
        Assert.assertEquals(fzn.getModel().getSolver().getNodeCount(), nodes, "Unexpected number of nodes");
        Assert.assertEquals(fzn.getModel().getSolver().getFailCount(), failures, "Unexpected number of failures");
        if (bst != null) {
            Assert.assertEquals(fzn.getModel().getSolver().getObjectiveManager().getBestSolutionValue(), bst, "Unexpected best solution");
        }
    }

    /** Regression for chocoteam/choco-solver#1321 (non-1-based load array indices). */
    @Test(groups = "mzn", timeOut = 60000)
    public void testIssue1321BinPackingLoadOffset() throws SetUpException {
        Flatzinc fzn = new Flatzinc();
        String file = this.getClass().getResource("/flatzinc/regression/issue1321_bin_packing_load_offset.fzn").getFile();
        fzn.setUp(new String[]{file, "-lvl", "SILENT", "-p", "1"});
        fzn.createSolver();
        fzn.buildModel();
        fzn.configureSearch();
        fzn.solve();
        Assert.assertEquals(fzn.getModel().getSolver().getSolutionCount(), 1, "Expected SAT with load[1]=0 and load[2]=1");
    }

    @Test(groups = "mzn", timeOut = 60000)
    public void testIssue1321BinPackingCapaSat() throws SetUpException {
        String file = this.getClass().getResource("/flatzinc/regression/issue1321_bin_packing_capa_sat.fzn").getFile();
        Flatzinc fzn = new Flatzinc();
        fzn.setUp(new String[]{file, "-lvl", "SILENT", "-p", "1"});
        fzn.createSolver();
        fzn.buildModel();
        fzn.configureSearch();
        fzn.solve();
        Assert.assertEquals(fzn.getModel().getSolver().getSolutionCount(), 1, "Expected SAT (item in bin 1, capacity 2)");
    }

    @Test(groups = "mzn", timeOut = 60000)
    public void testIssue1321BinPackingCapaUnsat() throws SetUpException {
        String file = this.getClass().getResource("/flatzinc/regression/issue1321_bin_packing_capa_unsat.fzn").getFile();
        Flatzinc fzn = new Flatzinc();
        fzn.setUp(new String[]{file, "-lvl", "SILENT", "-p", "1"});
        fzn.createSolver();
        fzn.buildModel();
        fzn.configureSearch();
        fzn.solve();
        Assert.assertEquals(fzn.getModel().getSolver().getSolutionCount(), 0, "Expected UNSAT (bin 1 has capacity 0)");
    }
}
