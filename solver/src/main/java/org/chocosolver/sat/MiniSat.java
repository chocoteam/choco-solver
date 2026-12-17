/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.sat;

import gnu.trove.TCollections;
import gnu.trove.list.TIntList;
import gnu.trove.list.array.TIntArrayList;
import gnu.trove.stack.TIntStack;
import gnu.trove.stack.array.TIntArrayStack;
import org.chocosolver.solver.variables.Variable;
import org.chocosolver.solver.variables.impl.LitVar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

/**
 * <p>A MiniSat solver.</p>
 * <p>This is a transposition in Java of <a href="http://minisat.se/">MiniSat</a>.</p>
 * <p><blockquote cite="http://minisat.se">MiniSat is a minimalistic, open-source SAT solver,
 * developed to help researchers and developers alike to get started on SAT.
 * It is released under the MIT licence.</blockquote></p>
 * <p></p>
 * <p><pre>
 * <code>MiniSat sat = new MiniSat();
 * int a = sat.newVariable();
 * int b = sat.newVariable();
 * sat.addClause(a, b);
 * sat.solve();
 * </code>
 * </pre></p>
 *
 * @author Charles Prud'homme
 * @since 12/07/13
 */
@SuppressWarnings("FieldCanBeLocal")
public class MiniSat implements SatFactory {

    private static final class MinimaList<E> {
        E[] content = (E[]) new Object[16];
        int size = 0;

        public void ensureCapacity(int newSize) {
            while (newSize >= this.content.length) {
                this.content = Arrays.copyOf(this.content, (int) (this.content.length * 1.5));
            }
        }

        public void add(E e) {
            ensureCapacity(size + 1);
            this.content[size++] = e;
        }

        public E get(int i) {
            return this.content[i];
        }

        public void set(int i, E e){
            this.content[i] = e;
        }

        public void remove(int i) {
            final int newSize;
            if ((newSize = size - 1) > i)
                System.arraycopy(this.content, i + 1, this.content, i, newSize - i);
            this.content[size = newSize] = null;
        }

        public int size(){
            return this.size;
        }

        public void resize(int j) {
            if (size >= 32 && size >= j * 2) {
                this.content = Arrays.copyOf(this.content, Math.max(16, j+1));
            }
            this.size = j;
        }
    }

    static final int DEBUG = 0;
    // Value of an undefined variable
    static final int varUndef = -1;
    // value of an undefined literal
    static final int litUndef = -2;

    public static final int lTrue = 0b01;
    public static final int lFalse = 0b10;
    public static final int lUndef = 0b11;
    private final Comparator<Clause> comp = Comparator.<Clause>comparingInt(c -> -c.getLBD())
            .thenComparingDouble(Clause::getActivity);
    public static final Clause C_Undef = Clause.undef();
    static final Clause R_Undef = Reason.undef();
    static final VarData VD_Undef = new VarData(R_Undef, -1, -1);
    public Clause confl = C_Undef;

    public static final ArrayClause C_Fail = new ArrayClause(new int[]{0, 0});
    static final ChannelInfo CI_Null = new ChannelInfo(null, 0, 0, 0);

    // If false, the constraints are already unsatisfiable. No part of
    // the solver state may be used!
    public boolean ok_;
    // List of problem addClauses.
    public final ArrayList<Clause> clauses = new ArrayList<>();
    // List of learnt addClauses.
    final ArrayList<Clause> learnts = new ArrayList<>();
    // 'watches_[lit]' is a list of constraints watching 'lit'(will go
    // there if literal becomes true).
    // Indexed by literal; a list is created on first use, so an entry may be null.
    @SuppressWarnings("unchecked")
    private MinimaList<Watcher>[] watches_ = new MinimaList[16];
    // The current assignments.
    final TIntArrayList assignment_ = new TIntArrayList();
    // Assignment stack; stores all assignments made in the order they
    // were made.
    final TIntArrayList trail_ = new TIntArrayList();
    // Separator indices for different decision levels in 'trail_'.
    final TIntArrayList trail_markers_ = new TIntArrayList();
    // Head of queue(as index into the trail_).
    int qhead_;
    // Number of variables
    int num_vars_;
    int rootlvl = 0;
    private final int ccmin_mode; // Controls conflict clause minimization (0=none, 1=local, 2=recursive)
    private double cla_inc = 1;
    private final double clause_decay = 0.999;
    int learnt_first_removable = 0; // index of first removable learnt clause (related to #reduceDB only).

    double learntsize_adjust_confl = 100;
    int learntsize_adjust_cnt = 100;
    final double learntsize_adjust_inc = 1.5;
    final double learntsize_inc = 1.1;
    final double learntsize_factor = 1 / 3d;
    int propagations;
    final ArrayList<VarData> vardata = new ArrayList<>();
    final ArrayList<ChannelInfo> cinfo = new ArrayList<>();
    private static final ConflictAnalysisListener[] NO_LISTENER = new ConflictAnalysisListener[0];
    /**
     * Listeners of the conflict analysis, see {@link #addConflictAnalysisListener(ConflictAnalysisListener)}.
     */
    private ConflictAnalysisListener[] analysisListeners = NO_LISTENER;
    private int max_literals;
    private int tot_literals;
    private int clauses_literals;
    private int learnts_literals;
    double max_learnts;
    private final TIntArrayList analyze_stack = new TIntArrayList();
    private final TIntArrayList temporary_add_vector_ = new TIntArrayList();
    public final TIntStack temporary_variables = new TIntArrayStack();
    private long[] levels;
    private int[] minRank;
    private long analysisRound;
    private long notKeep;
    private long keep;

    /**
     * Create a new instance of MiniSat solver.
     */
    public MiniSat(boolean addTautology, int ccmin_mode) {
        this.ccmin_mode = ccmin_mode;
        this.levels = new long[ccmin_mode == 2 ? 1 << 8 : 0];
        this.minRank = new int[ccmin_mode == 2 ? 1 << 8 : 0];
        this.ok_ = true;
        this.qhead_ = 0;
        num_vars_ = 0;
        assignment_.add(lUndef); // required because variable are numbered from 1
        if (addTautology) {
            // true literal
            int v = newVariable();
            int l = makeLiteral(v, true);
            assignment_.set(v, makeBoolean(sgn(l)));
            vardata.set(v, new VarData(R_Undef, trailMarker(), trail_.size()));
            trail_.add(l);
            // false literal
            v = newVariable();
            l = makeLiteral(v, false);
            assignment_.set(v, makeBoolean(sgn(l)));
            vardata.set(v, new VarData(R_Undef, trailMarker(), trail_.size()));
            trail_.add(l);
        }
        analysisRound = 1; // Starts at 1 so that 0 means unvisited
    }

    @Override
    public MiniSat _me() {
        return this;
    }

    /**
     * Create and return a new variable
     *
     * @return a variable
     */
    public int newVariable() {
        return newVariable(CI_Null);
    }

    /**
     * Create and return a new variable
     *
     * @param ci channel info
     * @return a variable
     */
    public int newVariable(ChannelInfo ci) {
        int v = incrementVariableCounter();
        assert assignment_.size() == v + 1;
        assignment_.add(lUndef);
        vardata.add(VD_Undef);
        cinfo.add(ci);
        int maxLit = 2 * v + 2;
        if (maxLit > watches_.length) {
            watches_ = Arrays.copyOf(watches_, Math.max(maxLit, watches_.length * 3 / 2));
        }
        return v;
    }


    public void beforeAddingClauses() {
        // nothing to do by default.
    }

    public void afterAddingClauses() {
        // nothing to do by default.
    }


    /**
     * Add a clause to the solver.
     *
     * @param ps a list of literals
     * @return {@code false} if the Boolean formula is unsatisfiable.
     */
    public boolean addClause(TIntList ps) {
        assert 0 == trailMarker();
        if (!ok_) return false;

        // Check if the clause is satisfied and remove false/duplicated literals:
        ps.sort();
        int lit = litUndef;
        int j = 0;
        for (int i = 0; i < ps.size(); i++) {
            if (valueLit(ps.get(i)) == lTrue || ps.get(i) == neg(lit)) {
                return true;
            } else if (valueLit(ps.get(i)) != lFalse && ps.get(i) != lit) {
                lit = ps.get(i);
                ps.set(j++, lit);
            }
        }
        if (j < ps.size()) {
            ps.remove(j, ps.size() - j);
        }


        switch (ps.size()) {
            case 0:
                return (ok_ = false);
            case 1:
                uncheckedEnqueue(ps.get(0));
                propagate();
                return (ok_ = (confl == C_Undef));
            default:
                ArrayClause cr = new ArrayClause(ps);
                clauses.add(cr);
                attachClause(cr);
                break;

        }
        return true;
    }


    /**
     * Add a unit clause to the solver.
     *
     * @param l a literal
     * @return {@code false} if the Boolean formula is unsatisfiable.
     */
    public boolean addClause(int l) {
        temporary_add_vector_.resetQuick();
        temporary_add_vector_.add(l);
        return addClause(temporary_add_vector_);
    }

    /**
     * Add a binary clause to the solver.
     *
     * @param p a literal
     * @param q a literal
     * @return {@code false} if the Boolean formula is unsatisfiable.
     */
    public boolean addClause(int p, int q) {
        temporary_add_vector_.resetQuick();
        temporary_add_vector_.add(p);
        temporary_add_vector_.add(q);
        return addClause(temporary_add_vector_);
    }

    /**
     * Add a ternary clause to the solver.
     *
     * @param p a literal
     * @param q a literal
     * @return {@code false} if the Boolean formula is unsatisfiable.
     */
    public boolean addClause(int p, int q, int r) {
        temporary_add_vector_.resetQuick();
        temporary_add_vector_.add(p);
        temporary_add_vector_.add(q);
        temporary_add_vector_.add(r);
        return addClause(temporary_add_vector_);
    }

    /**
     * Moves the literal with the highest decision level to position 1 in the clause.
     * This ensures that the second watched literal (at position 1) is the one with the highest
     * decision level, which can improve propagation efficiency.
     * The literal at position 0 (the asserting literal) is left unchanged.
     * 
     * The method performs an early exit if a literal at the current decision level is found,
     * as no literal can have a higher level than the current one.
     *
     * @param cr the clause to reorganize
     */
    private void moveHighestDecisionLitToPos1(ArrayClause cr) {
        if (cr.size() <= 2) {
            return; // Nothing to do for binary clauses
        }
        
        int currentLevel = trailMarker();
        int highestPos = 1;
        int highestLevel = level(var(cr._g(1)));
        
        // Find the literal with the highest decision level (excluding position 0)
        for (int i = 2; i < cr.size(); i++) {
            int litLevel = level(var(cr._g(i)));
            if (litLevel > highestLevel) {
                highestLevel = litLevel;
                highestPos = i;
                // Early exit: if we found a literal at the current level, no need to continue
                if (highestLevel == currentLevel) {
                    break;
                }
            }
        }
        
        // If a literal with higher level was found, swap it with position 1
        if (highestPos != 1) {
            int temp = cr._g(1);
            cr._s(1, cr._g(highestPos));
            cr._s(highestPos, temp);
        }
    }

    /**
     * Add a learnt clause to the solver.
     * If the param unforgettable is true, the clause will not be removed during {@link #doReduceDB()}.
     * This is useful for clauses that prohibit certain parts of the search space (e.g. solution clauses).
     *
     * @param learnt_clause the clause to add
     * @param unforgettable if true, the clause will not be removed during {@link #doReduceDB()}
     */
    public void addLearnt(TIntList learnt_clause, boolean unforgettable) {
        if (learnt_clause.size() == 1) {
            uncheckedEnqueue(learnt_clause.get(0));
        } else {
            ArrayClause cr = new ArrayClause(learnt_clause, true);
            moveHighestDecisionLitToPos1(cr);
            learnts.add(cr);
            if (unforgettable) { // in the case of a solution, for instance.
                makeUnforgettable(cr);
            }
            attachClause(cr);
            claBumpActivity(cr);
            uncheckedEnqueue(learnt_clause.get(0), cr);
        }
        claDecayActivity();

        if (--learntsize_adjust_cnt == 0) {
            learntsize_adjust_confl *= learntsize_adjust_inc;
            learntsize_adjust_cnt = (int) learntsize_adjust_confl;
            max_learnts *= learntsize_inc;
        }
    }

    /**
     * Move the last learnt clause among the unforgettable ones, which a reduction of the database does not remove.
     *
     * @param cr the last learnt clause
     */
    private void makeUnforgettable(Clause cr) {
        if (learnts.size() > 1) {
            // swap the clause with the first removable clause
            learnts.set(learnts.size() - 1, learnts.get(learnt_first_removable));
            // replace it by the new clause
            learnts.set(learnt_first_removable, cr);
        }
        // increment the index
        learnt_first_removable++;
    }

    /**
     * Add an unforgettable learnt clause at the root level, typically right after a restart.
     * Unlike {@link #addLearnt(TIntList, boolean)}, no literal is asserted: all literals must be unassigned.
     * As other learnt clauses, it is removed by {@link #deleteAllLearnedClauses()}.
     *
     * @param ps literals of the clause, at least two, all unassigned
     */
    public void addUnforgettableLearnt(TIntList ps) {
        assert ps.size() > 1 : "a learnt clause added at root needs two literals at least";
        assert java.util.Arrays.stream(ps.toArray()).allMatch(l -> valueLit(l) == lUndef) : "literals must be unassigned";
        ArrayClause cr = new ArrayClause(ps, true);
        learnts.add(cr);
        makeUnforgettable(cr);
        attachClause(cr);
    }

    /**
     * Compute the literals blocks distance of the current clause
     *
     * @param cr a clause
     */
    private void computeLBD(Clause cr) {
        if (cr.size() == 1) {
            cr.setLBD(1);
        } else if (cr.size() == 2) {
            cr.setLBD(level(var(cr._g(0))) == level(var(cr._g(1))) ? 1 : 2);
        } else {
            int maxLvl = level(var(cr._g(0))) + 1;
            if (levels.length <= maxLvl) {
                levels = new long[(int) (maxLvl * 1.2)];
            }
            analysisRound++;
            assert analysisRound > 0;
            int lbd = 0;
            for (int i = 0; i < cr.size(); i++) {
                if (levels[level(var(cr._g(i)))] != analysisRound) {
                    lbd++;
                    levels[level(var(cr._g(i)))] = analysisRound;
                }
            }
            cr.setLBD(Math.min(lbd, cr.getLBD()));
        }
    }


    // Backtrack to the previous level.
    public void cancel() {
        cancelUntil(trailMarker() - 1);
    }

    // Backtrack until a certain level.
    public void cancelUntil(int level) {
        if (trailMarker() > level) {
            for (int c = trail_.size() - 1; c >= trail_markers_.get(level); c--) {
                int x = var(trail_.get(c));
                assignment_.set(x, lUndef);
                if (DEBUG > 0) {
                    if (DEBUG > 1)
                        System.out.printf("Unfix %s\n", printLit(trail_.get(c)));
                    else
                        System.out.printf("Unfix %d\n", trail_.get(c));
                }
            }
            qhead_ = trail_markers_.get(level);
            trail_.remove(trail_markers_.get(level), trail_.size() - trail_markers_.get(level));
            trail_markers_.remove(level, trail_markers_.size() - level);
        }
    }

    // Gives the current decisionlevel.
    public int trailMarker() {
        return trail_markers_.size();
    }

    /**
     * @return the root level: the conflict analysis ignores the literals assigned at or below this level
     */
    public int getRootLevel() {
        return rootlvl;
    }

    // Overwrite the default root level (namely 0) -- for lcg
    public void setRootLevel() {
        rootlvl = trailMarker();
        if (DEBUG > 1) System.out.println("root level: " + rootlvl);
        topLevelCleanUp();
    }

    public void topLevelCleanUp() {
        max_learnts = nClauses() * learntsize_factor;
        learntsize_adjust_confl = 100;
        learntsize_adjust_cnt = (int) learntsize_adjust_confl;
        simplify();
        // todo: reset analysisRound and related structures
    }

    // The current value of a variable.
    public int valueVar(int x) {
        return assignment_.getQuick(x);
    }

    // The current value of a literal.
    public int valueLit(int l) {
        return value(l, assignment_.getQuick(var(l)));
    }

    private int value(int l, int b) {
        if (b != lUndef) {
            if ((l & 1) != 0) {
                return b;
            } else {
                // not b
                //return (b == lTrue) ? lFalse : lTrue;
                return b ^ lUndef;
            }
        }
        return b;
    }

    // The current number of original clauses.
    public int nClauses() {
        return clauses.size();
    }

    /**
     * The current number of learnt clauses.
     */
    public int nLearnts() {
        return learnts.size();
    }


    int incrementVariableCounter() {
        return num_vars_++;
    }

    public int nVars() {
        return num_vars_;
    }

    // Begins a new decision level.
    public void pushTrailMarker() {
        trail_markers_.add(trail_.size());
    }

    /**
     * Indicates if all literals but one are false in the clause.
     * By implication, the remaining literal is the asserting literal.
     * By construction, the literal at index 0 is the asserting literal and should not be considered.
     *
     * @param sat the solver
     * @param c   the clause to consider
     * @return true if all literals but one (at index 0) are false, false otherwise
     * @implNote This method can only be called on clauses learnt during propagation.
     * Indeed, the method assumes that the literal at index 0 is the asserting literal and all other literals are false.
     * In such situation, the clause is a reason (i.e. it is the reason of a propagation).
     * If the clause has been propagated once (ie, is not a reason anymore), the clause may be in any order
     * or may not be unit anymore.
     */
    private static boolean isAssertingClause(MiniSat sat, Clause c) {
        for (int i = 1; i < c.size(); i++) {
            if (sat.valueLit(c._g(i)) != MiniSat.lFalse) {
                return false;
            }
        }
        return true;
    }

    // Enqueue a literal. Assumes value of literal is undefined.
    public void uncheckedEnqueue(int l, Clause from) {
        assert valueLit(l) == lUndef : "l: " + printLit(l) + " from: " + from;
        assert isAssertingClause(this, from.getConflict()) : "the reason " + showReason(from) + " is not asserting under propagation";
        int v = var(l);
        if (assignment_.getQuick(v) == lUndef) {
            onLiteralPushed(l);
        }
        assignment_.set(v, makeBoolean(sgn(l)));
        //System.out.printf("Fix %d to %d @ %d due to %s\n", v, sgn(l) ? 1 : 0, trailMarker(), from);
        if (DEBUG > 0) {
            if (DEBUG > 1)
                System.out.printf("uncheckedEnqueue:: Fix %s at %d due to %s\n", printLit(l), trailMarker(), showReason(from));
            else
                System.out.printf("uncheckedEnqueue:: Fix %d at %d due to %s\n", l, sgn(l) ? 0 : 1, showReason(from));
        }
        // ensure capacity of vardata
        assert vardata.size() >= v;
        VarData vd = vardata.get(v);
        if (vd != VD_Undef) {
            vd.set(from, trailMarker(), trail_.size());
        } else {
            vardata.set(v, new VarData(from, trailMarker(), trail_.size()));
        }
        if (from.learnt()) {
            computeLBD(from);
        }
        trail_.add(l);
        cinfo.get(v).channel(sgn(l));
    }

    public void onLiteralPushed(int l) {
        // nothing to do by default.
    }

    public void uncheckedEnqueue(int l) {
        uncheckedEnqueue(l, R_Undef);
    }

    public void cEnqueue(int l, Reason r) {
        assert valueLit(l) != lTrue : l + " not true, reason is " + r;
        assert r != null : "reason is null for " + printLit(l);
        assert isAssertingClause(this, r.getConflict()) : "the reason " + showReason(r) + " is not asserting under propagation";
        int v = var(l);
        if (valueLit(l) == lFalse) {
            if (r == R_Undef) {
                // assert(decisionLevel() == 0);
                confl = C_Fail; // todo: check
            } else {
                confl = r.getConflict();
                confl._s(0, l);
            }
            return;
        }
        assignment_.set(v, makeBoolean(sgn(l)));
        //System.out.printf("Fix %d to %d @ %d due to %s\n", v, sgn(l) ? 1 : 0, trailMarker(), r);
        if (DEBUG > 0) {
            if (DEBUG > 1)
                System.out.printf("cEnqueue:: Fix %s at %d due to %s\n", printLit(l), trailMarker(), showReason(r));
            else
                System.out.printf("cEnqueue:: Fix %d at %d due to %s\n", l, sgn(l) ? 0 : 1, showReason(r));
        }
        assert vardata.size() >= v;
        VarData vd = vardata.get(v);
        if (vd != VD_Undef) {
            vd.set(r, trailMarker(), trail_.size());
        } else {
            vardata.set(v, new VarData(r, trailMarker(), trail_.size()));
        }
        trail_.add(l);
    }

    // Attach a clause to watcher lists.
    void attachClause(ArrayClause cr) {
        assert cr.size() > 1;
        MinimaList<Watcher> l0 = watchList(neg(cr._g(0)));
        MinimaList<Watcher> l1 = watchList(neg(cr._g(1)));
        l0.add(new Watcher(cr, cr._g(1)));
        l1.add(new Watcher(cr, cr._g(0)));
        if (cr.learnt()) learnts_literals += cr.size();
        else clauses_literals += cr.size();
    }

    void detachClause(Clause cr) {
        MinimaList<Watcher> ws = watches_[neg(cr._g(0))];
        int i = ws.size() - 1;
        while (i >= 0 && ws.get(i).clause != cr) {
            i--;
        }
        assert i > -1;
        ws.remove(i);
        ws = watches_[neg(cr._g(1))];
        i = ws.size() - 1;
        while (i >= 0 && ws.get(i).clause != cr) {
            i--;
        }
        assert i > -1;
        ws.remove(i);
    }

    // Perform unit propagation. returns true upon success.
    public boolean propagate() {
        confl = C_Undef;
        int num_props = 0;
        while (qhead_ < trail_.size()) {
            int p = trail_.get(qhead_++);
            num_props++;
            propagateLit(p);
        }
        propagations += num_props;
        return (confl == C_Undef);
    }

    private void propagateLit(int p) {
        // 'p' is enqueued fact to propagate.
        MinimaList<Watcher> ws = watches_[p];

        int i = 0;
        int j = 0;
        while (ws != null && i < ws.size()) {
            Watcher w = ws.get(i);
            // Try to avoid inspecting the clause:
            int blocker = w.blocker;
            if (valueLit(blocker) == lTrue) {
                ws.set(j++, w);
                i++;
                continue;
            }

            // Make sure the false literal is data[1]:
            ArrayClause cr = w.clause;
            final int false_lit = neg(p);
            if (cr._g(0) == false_lit) {
                cr._s(0, cr._g(1));
                cr._s(1, false_lit);
            }
            assert (cr._g(1) == false_lit);
            i++;

            // If 0th watch is true, then clause is already satisfied.
            final int first = cr._g(0);
//            Watcher w = new Watcher(cr, first);
            /* ws.set(i - 1, null); // now w can be used
            w.clause = cr; */
            w.blocker = first;
            if (first != blocker && valueLit(first) == lTrue) {
                ws.set(j++, w);
                continue;
            }

            boolean cont = newWatchCircular(cr, false_lit, w);

            // Did not find watch -- clause is unit under assignment:
            if (!cont) {
                ws.set(j++, w);
                if (valueLit(first) == lFalse) {
                    confl = cr;
                    qhead_ = trail_.size();
                    // Copy the remaining watches_:
                    while (i < ws.size()) {
                        ws.set(j++, ws.get(i++));
                    }
                    onLiteralPushed(first);
                } else {
                    uncheckedEnqueue(first, cr);
                }
            }
        }
        if (ws != null && ws.size() > j) {
//            for (int k = ws.size() - 1; k >= j; k--) {
//                ws.remove(j);
//            }
//            ws.subList(j, ws.size()).clear();
            ws.resize(j);
        }
    }

    private void changeWatchedLiteral(ArrayClause cr, int false_lit, Watcher w, int k) {
        // Swap: place the new literal in position 1
        cr._s(1, cr._g(k));
        cr._s(k, false_lit);
        // Attach the watcher to the new position
        watchList(neg(cr._g(1))).add(w);
    }

    // Return the watch list of 'lit', creating it if needed.
    private MinimaList<Watcher> watchList(int lit) {
        MinimaList<Watcher> l = watches_[lit];
        if (l == null) {
            l = new MinimaList<>();
            watches_[lit] = l;
        }
        return l;
    }

    /**
     * Implements the circular approach for finding a new watched literal in a clause.
     * This method is based on the optimal implementation of watched literals as described in:
     * <p>
     * <i>Optimal Implementation of Watched Literals and More General Techniques</i>
     * by Ian P. Gent, Journal of Artificial Intelligence Research (JAIR), Volume 48, 2013.
     * </p>
     * <p>
     * The circular approach maintains a pointer ({@code lastScannedLit}) to the last scanned position
     * in the clause. When searching for a new acceptable literal (one that is not false), it starts
     * from the position after the last scanned one, and wraps around to the beginning (position 2)
     * when reaching the end of the clause. The search stops when it returns to the starting position,
     * ensuring that each literal is checked at most twice per node in the search tree.
     * </p>
     * <p>
     * This approach is proven to be big-O optimal when amortized across the entire search tree,
     * with a worst-case constant factor of only 2. In contrast to the state restoration method,
     * this approach is backtrack-stable: it does not require restoring the search position during
     * backtracking, relying instead on the monotonicity property of acceptability (if a literal
     * is unacceptable at a node, it remains unacceptable at all descendant nodes).
     * </p>
     * <p>
     * Empirical results from the paper show a 29% speedup in unit propagation when using this
     * circular approach in MiniSat, though this does not translate to a statistically significant
     * improvement in overall solver runtime.
     * </p>
     *
     * @param cr the clause in which to find a new watched literal
     * @param false_lit the literal that has become false (the negated watched literal)
     * @param w the watcher associated with this clause
     * @return {@code true} if a new acceptable literal was found and set as the new watched literal,
     *         {@code false} if no acceptable literal exists in the clause
     * @see <a href="https://doi.org/10.1613/jair.10772">JAIR Paper DOI</a>
     */
    private boolean newWatchCircular(ArrayClause cr, int false_lit, Watcher w) {
        int last = cr.getLastScannedLit();
        int lastCache = last;
        int n = cr.size();
        // Look for new watch:
        do {
            last++;
            // If we return to the starting position, there are no valid literals
            if (last == n) {
                // By convention, the false literal is at 1 before calling this method
                last = 1;
            }
            // Checks whether the literal at position k is valid
            if (valueLit(cr._g(last)) != lFalse) {
                changeWatchedLiteral(cr, false_lit, w, last);
                // Updates the latest search position
                cr.setLastScannedLit(last);
                return true;
            }
        } while (lastCache != last);
        return false;
    }

    public int findConflictLevel() {
        int lvl = -1;
        for (int i = 0; i < confl.size(); i++) {
            int l = vardata.get(var(confl._g(i))).level;
            if (l > lvl) {
                lvl = l;
            }
        }
        return lvl;
    }

    public int analyze(Clause confl, TIntArrayList out_learnt) {
        int level = findConflictLevel();
        cancelUntil(level);
        if (level <= rootlvl) return level;
        int p = litUndef;

        // Generate conflict clause:
        analysisRound += 2; // Reset the marks
        notKeep = analysisRound;
        keep = analysisRound + 1;
        assert analysisRound > 0; // no underflow allowed
        analyseConflict(confl, out_learnt, p);
        replaceUnreliableLits(out_learnt);
        int j;
        if (DEBUG > 1) System.out.printf("Before minimisation (%d) : %s\n", ccmin_mode, out_learnt);
        max_literals += out_learnt.size();

        // Simplify conflict clause:
        if (ccmin_mode == 1) {
            j = localMinimisation(out_learnt);
            out_learnt.remove(j, out_learnt.size() - j);
        } else if (ccmin_mode == 2) {
            j = recursiveMinimisation(out_learnt);
            out_learnt.remove(j, out_learnt.size() - j);
        }
        tot_literals += out_learnt.size();

        // Find correct backtrack level:
        int btLevel = getBacktrackLevel(out_learnt);
        if (analysisListeners.length > 0) {
            TIntList learnt = TCollections.unmodifiableList(out_learnt);
            for (ConflictAnalysisListener l : analysisListeners) {
                l.afterAnalysis(learnt);
            }
        }
        return btLevel;
    }

    private void analyseConflict(Clause confl, TIntList out_learnt, int p) {
        int pathC = 0;
        out_learnt.add(litUndef);      // (leave room for the asserting literal)
        int index = trail_.size() - 1;

        do {
            assert (confl != C_Undef); // (otherwise should be UIP)
            pathC = updateNogood(confl, out_learnt, p, pathC);
            // Select next clause to look at:
            //noinspection StatementWithEmptyBody
            while (vardata.get(var(trail_.get(index--))).mark != analysisRound) ;
            p = trail_.get(index + 1);
            confl = getConfl(p);
            vardata.get(var(p)).mark--;
            if (DEBUG > 1) System.out.printf("clear %d l:%d\n", var(p), p);
            pathC--;
            if (DEBUG > 1) System.out.printf("path-- (%d)\n", pathC);
        } while (pathC > 0 || !cinfo.get(var(p)).reliable);
        out_learnt.set(0, neg(p));
    }

    private int updateNogood(Clause c, TIntList out_learnt, int lit_p, int pathC) {
        if (DEBUG > 0) {
            if (lit_p != litUndef) {
                c._s(0, lit_p);
            }
            if (DEBUG > 1)
                System.out.printf("%s\n", c.toString(this));
            else System.out.printf("%s\n", c.toString());
        }
        if (c.learnt())
            claBumpActivity(c);
        for (int j = (lit_p == litUndef) ? 0 : 1; j < c.size(); j++) {
            int lit_q = c._g(j);
            int var_q = var(lit_q);
            if (level(var_q) > rootlvl) {
                assert lit_p == litUndef || pos(var(lit_p)) > pos(var_q) : "chronological inconsistency :(" + printLit(lit_q) + " @ " + pos(lit_q) +
                        ") is explained by an older event (" + printLit(lit_q) + " @ " + pos(var_q) + ") " + c;
                pathC = updateNogoodRec(out_learnt, lit_q, pathC);
            }
        }
        return pathC;
    }

    private int updateNogoodRec(TIntList out_learnt, int lit_p, int pathC) {
        int var_p = var(lit_p);
        if (vardata.get(var_p).mark != analysisRound) {
            if (DEBUG > 1) System.out.printf("mark %d\n", var_p);
            vardata.get(var_p).mark = analysisRound;
                bump(var_p);
                if (level(var_p) >= trailMarker()) {
                    if (DEBUG > 1) System.out.printf("path++ (%d -- %d >= %d)\n", pathC, level(var_p), trailMarker());
                    pathC++;
                } else {
                    out_learnt.add(lit_p);
                    if (DEBUG > 1) System.out.printf("out %d\n", lit_p);
                }
        }
        return pathC;
    }

    /**
     * Some lits cannot be used in clause (the ones related to instantiation in lazy lits vars).
     * They need to be replaced by their explanation.
     *
     * @param out_learnt the current clause
     */
    private void replaceUnreliableLits(TIntList out_learnt) {
        temporary_add_vector_.resetQuick();
        for (int i = 1; i < out_learnt.size(); i++) {
            int p = out_learnt.get(i);
            if (cinfo.get(var(p)).reliable) {
                continue;
            }
            if (DEBUG > 0) {
                System.out.printf("replacing %s in %s\n", p, out_learnt);
            }
            i = replaceUnreliableLit(out_learnt, p, i);
        }
        while (!temporary_add_vector_.isEmpty()) {
            vardata.get(var(temporary_add_vector_.removeAt(temporary_add_vector_.size() - 1))).mark--;
        }
    }

    private int replaceUnreliableLit(TIntList out_learnt, int p, int i) {
        Clause c = getConfl(neg(p));
        temporary_add_vector_.add(p);
        int at = out_learnt.size() - 1;
        out_learnt.set(i, out_learnt.get(at));
        out_learnt.removeAt(at);
        i--;
        for (int j = 1; j < c.size(); j++) {
            int q = c._g(j);
            if (vardata.get(var(q)).mark != analysisRound) {
                vardata.get(var(q)).mark = analysisRound;
                bump(var(q));
                out_learnt.add(q);
            }
        }
        return i;
    }

    private int localMinimisation(TIntArrayList out_learnt) {
        int j;
        int i;

        for (i = j = 1; i < out_learnt.size(); i++) {
            // If the reason of the literal is not included in the initial no-good, then keep it in the no-good
            if (reason(var(out_learnt.get(i))) == C_Undef
                    || !isIncludedIterativeVersion(out_learnt.get(i))) {
                assert level(var(out_learnt.get(i))) > rootlvl : "Not supposed to keep literals from the initial propagation";
                out_learnt.set(j++, out_learnt.get(i));
            }
            // If the reason of the literal is included in the initial no-good, then remove it from the no-good
        }
        return j;
    }

    private boolean isIncludedRecursiveVersion(int p) {
        Clause c = getConfl(p);
        for (int k = 1; k < c.size(); k++) {
            int q = c._g(k); // The literal (either negative or positive)
            int v = var(q); // The boolean variable associated with the literal
                if (level(v) > rootlvl && vardata.get(v).mark < analysisRound) { // The literal is neither a factor nor from the initial propagation but is not present in the initial no-good
                return false;
            }
        }
        return true;
    }

    private boolean isIncludedIterativeVersion(int p_start) {
        analyze_stack.resetQuick();
        analyze_stack.add(p_start);
        while (!analyze_stack.isEmpty()) {
            int p = analyze_stack.removeAt(analyze_stack.size() - 1);
            int v_p = var(p);
            if ((p != p_start && vardata.get(v_p).mark >= analysisRound) || (level(v_p) <= rootlvl)) continue;
            Clause c = getConfl(p);
            for (int k = 1; k < c.size(); k++) {
                int q = c._g(k); // The literal (either negative or positive)
                int v_q = var(q); // The boolean variable associated with the literal
                if (level(v_q) <= rootlvl) continue;
                if (vardata.get(v_q).mark < analysisRound) { // The literal is neither a factor nor from the initial propagation but is not present in the initial no-good
                        int cur = v_p;
                        while (cur != var(p_start)) {
                            vardata.get(cur).mark = keep;
                            cur = vardata.get(cur).parent;
                        }
                        return false;
                }
            }
            if (p != p_start) {
                vardata.get(v_p).mark = notKeep;
            }
        }
        return true;
    }

    private int recursiveMinimisation(TIntArrayList out_learnt) {
        int i;
        int j;
        // adapt size if needed //TODO: change this at some point ?
        if (minRank.length < trailMarker()) {
            levels = new long[(int) (trailMarker() * 1.2)];
            minRank = new int[(int) (trailMarker() * 1.2)];
        }

        // Reset minRank (only concerned levels)
        for (i = 1; i < out_learnt.size(); i++) {
            int v = var(out_learnt.get(i));
            minRank[level(v)] = Integer.MAX_VALUE;
        }
        // Update the required structures
        for (i = 1; i < out_learnt.size(); i++) {
            int v = var(out_learnt.get(i));
            levels[level(v)] = analysisRound;
            minRank[level(v)] = Math.min(minRank[level(v)], pos(v));
//            vardata.get(v).mark = notKeep;
        }

        for (i = j = 1; i < out_learnt.size(); i++) {
            // If the literal is not dominated by the initial no-good, then keep it in the no-good
            if (reason(var(out_learnt.get(i))) == C_Undef
                    || !isDominatedIterativeVersion(out_learnt.get(i))) {
                out_learnt.set(j++, out_learnt.get(i));
            }
            // If the literal is dominated by the initial no-good, then remove it from the no-good
        }
        return j;
    }

    /**
     * Check if 'p' is dominated by the no-good in the implication graph. 'levels' and 'minRank' are used to abort early if the algorithm is
     * visiting literals that can not be dominated by the no-good.
     */
    boolean isDominatedRecursiveVersion(int p, int root) {
        int v = var(p);
        // IF the literal is marked as dominated and is not the root OR the literal is from the initial propagation THEN we may remove the root from the no-good
        if ((p != root && vardata.get(v).mark == notKeep) || (level(v) <= rootlvl)) {
            return true;
        }
        // ELSE-IF the literal is marked as notDominated OR it is a decision OR it can not be dominated by literals from the no-good THEN we must keep the root in the no-good
        else if (vardata.get(v).mark == keep
                || reason(v) == C_Undef
                || levels[level(v)] != analysisRound
                || pos(v) < minRank[level(v)]) {
            vardata.get(v).mark = keep; // It is not necessary to mark the literal here, this is just an optimisation to avoid testing the other assertions in the future
            return false;
        }
        // ELSE check the predecessors, but ignore the literals from the initial propagation
        else {
            Clause c = getConfl(p);
            // quick fix for recursive version -- no need to adapt to binary clause
            // TODO: remove
            if (c.size() == 3) {
                c = new ArrayClause(new int[]{0, c._g(1), c._g(2)});
            }
            for (int i = 1; i < c.size(); i++) {
                int r = c._g(i);
                if (level(var(r)) > rootlvl
                        && !isDominatedRecursiveVersion(r, root)) {
                    if (p != root) { // The root is from the initial no-good, and literals from the initial no-good must remain marked as dominated
                        assert vardata.get(v).mark < analysisRound : "Not supposed to re-mark literals";
                        vardata.get(v).mark = keep;
                    }
                    return false;
                }
            }
            if (p != root) { // The root is from the initial no-good, and literals from the initial no-good are already marked as dominated
                assert vardata.get(v).mark < analysisRound : "Not supposed to re-mark literals";
                vardata.get(v).mark = notKeep;
            }
            return true;
        }
    }

    private boolean isDominatedIterativeVersion(int p_start) {
        analyze_stack.resetQuick();
        analyze_stack.add(p_start);
        while (!analyze_stack.isEmpty()) {
            int p = analyze_stack.removeAt(analyze_stack.size() - 1);
            int v_p = var(p);
            // IF the literal is marked as dominated and is not the root OR the literal is from the initial propagation THEN we may remove the root from the no-good
            if ((p != p_start && vardata.get(v_p).mark >= analysisRound) || (level(v_p) <= rootlvl)) continue;
            Clause c = getConfl(p);
            for (int k = 1; k < c.size(); k++) {
                int q = c._g(k); // The literal (either negative or positive)
                int v_q = var(q); // The boolean variable associated with the literal
                // IF the literal is marked as dominated and is not the root OR the literal is from the initial propagation THEN we may remove the root from the no-good
                if ((vardata.get(v_q).mark == notKeep) || (level(v_q) <= rootlvl)) continue;
                // ELSE-IF the literal is marked as notDominated OR it is a decision OR it can not be dominated by literals from the no-good THEN we must keep the root in the no-good
                if (vardata.get(v_q).mark == keep
                        || reason(v_q) == C_Undef
                        || levels[level(v_q)] != analysisRound
                        || pos(v_q) < minRank[level(v_q)]) {
                    vardata.get(v_q).mark = keep;
                    int cur = v_p;
                    while (cur != var(p_start)) {
                        vardata.get(cur).mark = keep;
                        cur = vardata.get(cur).parent;
                    }
                    return false;
                } else if (vardata.get(v_q).mark < analysisRound) { // not marked
                    analyze_stack.add(q);
                    vardata.get(v_q).parent = v_p;
                }
            }
            if (p != p_start) {
                vardata.get(v_p).mark = notKeep;
            }
        }
        return true;
    }


    private int getBacktrackLevel(TIntList out_learnt) {
        int i;
        int p;
        int out_btlevel;
        if (out_learnt.size() == 1)
            out_btlevel = rootlvl;
        else {
            int max_i = 1;
            // Find the first literal assigned at the next-highest level:
            for (i = 2; i < out_learnt.size(); i++)
                if (level(var(out_learnt.get(i))) > level(var(out_learnt.get(max_i))))
                    max_i = i;
            // Swap-in this literal at index 1:
            p = out_learnt.get(max_i);
            out_learnt.set(max_i, out_learnt.get(1));
            out_learnt.set(1, p);
            out_btlevel = level(var(p));
        }
        return out_btlevel;
    }


    boolean simplify() {
        assert (trailMarker() == rootlvl);
        if (ok_) propagate();
        if (!ok_ || (confl != C_Undef))
            return ok_ = false;
        // TODO
//        if (nAssigns() == simpDB_assigns || (simpDB_props > 0))
//            return true;

        // Remove satisfied clauses:
        removeSatisfied(learnts);
//        if (remove_satisfied)        // Can be turned off.
//            removeSatisfied(clauses);

        return true;
    }

    void removeSatisfied(ArrayList<Clause> cs) {
        int i, j;
        // compared with the index before any removal: the unforgettable learnt clauses are the first ones
        int firstRemovable = cs == learnts ? learnt_first_removable : 0;
        for (i = j = 0; i < cs.size(); i++) {
            Clause c = cs.get(i);
            if (satisfied(c)) {
                removeClause(cs.get(i));
                if (i < firstRemovable) { // maintain the index
                    learnt_first_removable--;
                    assert learnt_first_removable >= 0;
                }
            } else {
                cs.set(j++, cs.get(i));

            }
        }
//        cs.shrink(i - j);
        if (cs.size() > j) {
            cs.subList(j, cs.size()).clear();
        }
    }

    boolean satisfied(Clause c) {
        for (int i = 0; i < c.size(); i++)
            if (valueLit(c._g(i)) == lTrue) {
                return true;
            }
        return false;
    }

    public void deleteAllLearnedClauses() {
        for (int i = 0; i < learnts.size(); i++) {
            Clause c = learnts.get(i);
            removeClause(c);
        }
        learnts.clear();
        learnt_first_removable = 0;
    }

    public void doReduceDB() {
        int i, j;
        learnts.subList(learnt_first_removable, learnts.size())  // only removable clauses
                .sort(comp);
        // Don't delete binary or locked clauses or unforgettable clauses.
        // From the rest, delete clauses from the first half
        // and clauses with activity smaller than 'extra_lim':
        int deleted = (learnts.size() - learnt_first_removable) / 2;
        for (i = j = learnt_first_removable; i < learnts.size(); i++) {
            Clause c = learnts.get(i);
            if (c.size() > 2 && !locked(c) && deleted >= 0) { //&& (c.activity < extra_lim)) {
                removeClause(learnts.get(i));
                deleted--;
            } else {
                learnts.set(j++, learnts.get(i));
            }
        }
        int n = learnts.size();
        learnts.subList(j, n).clear();
        // System.out.printf("reduceDB removed %d clauses\n", n - j);
    }

    Clause getConfl(int p) {
        Reason r = reason(var(p));
        return r.getConflict();
    }

    Reason reason(int x) {
        return vardata.get(x).cr;
    }

    public int level(int x) {
        return vardata.get(x).level;
    }

    int pos(int x) {
        return vardata.get(x).pos;
    }

    boolean locked(Clause c) {
        Clause cr = getConfl(c._g(0));
        return valueLit(c._g(0)) == lTrue
                && cr != C_Undef
                && cr == c;
    }

    void removeClause(Clause cr) {
        detachClause(cr);
        // Don't leave pointers to free'd memory!
        if (locked(cr)) {
            vardata.get(var(cr._g(0))).clearReason();
        }
    }


    void claBumpActivity(Clause c) {
        c.setActivity(c.getActivity() + cla_inc);
        if ((c.getActivity()) > 1e20d) {
            // Rescale, only clauses that can be removed with reduceDB
            for (int i = learnt_first_removable; i < learnts.size(); i++) {
                learnts.get(i).setActivity(c.getActivity() * 1e-20d);
            }
            cla_inc *= 1e-20d;
        }
    }

    void varBumpActivity(int v) {
        // empty
    }

    /**
     * Bump the activity of a variable marked by the conflict analysis, and notify the listeners.
     *
     * @param v a variable
     */
    private void bump(int v) {
        varBumpActivity(v);
        if (analysisListeners.length > 0) {
            for (ConflictAnalysisListener l : analysisListeners) {
                l.onVarBump(v);
            }
        }
    }

    /**
     * Listener of the conflict analysis ({@link #analyze(Clause, TIntArrayList)}), for instance to follow
     * the activity of the variables (VSIDS) from a variable selector.
     * <p>
     * Listeners are attached to the SAT solver: they survive {@link org.chocosolver.solver.Solver#reset()}
     * and the replacement of the learner. They are notified by any analysis: on a failure, and with LCG on a
     * solution of a satisfaction problem; also by {@link MiniSatSolver}. A conflict at the root level is not analyzed,
     * so it notifies nothing.
     * </p>
     */
    public interface ConflictAnalysisListener {
        /**
         * Called once per SAT variable marked by the conflict analysis: the variables of the learnt clause
         * (before and after its minimization) and those of the last decision level eliminated by resolution.
         *
         * @param satVar a SAT variable, see {@link #variableOf(int)}
         */
        void onVarBump(int satVar);

        /**
         * Called once at the end of each analysis, after the last {@link #onVarBump(int)}.
         *
         * @param learntClause the learnt clause, read only and only valid during the call;
         *                     its first literal is the asserting one
         */
        default void afterAnalysis(TIntList learntClause) {
        }
    }

    /**
     * Add a listener of the conflict analysis.
     * Without listener, the analysis costs nothing more.
     *
     * @param l a listener
     */
    public void addConflictAnalysisListener(ConflictAnalysisListener l) {
        Objects.requireNonNull(l);
        analysisListeners = Arrays.copyOf(analysisListeners, analysisListeners.length + 1);
        analysisListeners[analysisListeners.length - 1] = l;
    }

    /**
     * Remove a listener of the conflict analysis (the first occurrence, compared by identity).
     *
     * @param l a listener
     * @return <i>true</i> if the listener was attached
     */
    public boolean removeConflictAnalysisListener(ConflictAnalysisListener l) {
        for (int i = 0; i < analysisListeners.length; i++) {
            if (analysisListeners[i] == l) {
                ConflictAnalysisListener[] ls = new ConflictAnalysisListener[analysisListeners.length - 1];
                System.arraycopy(analysisListeners, 0, ls, 0, i);
                System.arraycopy(analysisListeners, i + 1, ls, i, ls.length - i);
                analysisListeners = ls.length == 0 ? NO_LISTENER : ls;
                return true;
            }
        }
        return false;
    }

    /**
     * @param satVar a SAT variable
     * @return the variable whose literal <i>satVar</i> is (e.g., <i>[x &le; 3]</i> for <i>x</i>),
     * or <i>null</i> if <i>satVar</i> is internal to the SAT solver (no variable, as a literal created by a clause)
     */
    public Variable variableOf(int satVar) {
        if (satVar < 0 || satVar >= cinfo.size()) {
            return null;
        }
        ChannelInfo ci = cinfo.get(satVar);
        return ci == null || !(ci.var instanceof Variable) ? null : (Variable) ci.var;
    }


    void claDecayActivity() {
        cla_inc *= (1 / clause_decay);
    }

    ///////

    /**
     * Make a literal from a variable and a sign
     *
     * @param var  a variable
     * @param sign the required sign of the literal
     * @return a literal
     */
    public static int makeLiteral(int var, boolean sign) {
        if (var < 0) {
            return (2 * (-var - 1) + (sign ? 0 : 1));
        }
        return (2 * var + (sign ? 1 : 0));
    }

    /**
     * Make a positive literal from a variable
     *
     * @param var a variable
     * @return a positive literal
     * @implNote Equivalent to call {@code makeLiteral(var, true)}.
     */
    public static int makeLiteral(int var) {
        return makeLiteral(var, true);
    }


    /**
     * Negate the literal given as a parameter
     *
     * @param l a literal
     * @return its negation
     */
    public static int neg(int l) {
        return (l ^ 1);
    }


    /**
     * Returns the sign of a given literal
     *
     * @param l a literal
     * @return <tt>true</tt> if <i>l</i> is odd (<tt>false</tt> literal),
     * <tt>false</tt> if <i>l</i> is even (<tt>true<tt/> literal)
     */
    public static boolean sgn(int l) {
        // 1 is true, 0 is false
        return (l & 1) != 0;
    }

    /**
     * Returns the variable of a given literal
     *
     * @param l a literal
     * @return its variable
     */
    public static int var(int l) {
        return (l >> 1);
    }

    /**
     * Returns the signed variable of a given literal, that is, the inverse of
     * {@link #makeLiteral(int)}: a positive literal gives its variable <i>v</i>,
     * a negative literal gives <i>-(v + 1)</i> (the encoding of <i>&not;v</i>).
     *
     * @param l a literal
     * @return its signed variable
     */
    public static int signedVar(int l) {
        return sgn(l) ? var(l) : -var(l) - 1;
    }

    static int makeBoolean(boolean b) {
        return (b ? lTrue : lFalse);
    }

    public String printLit(int p) {
        ChannelInfo ci = cinfo.get(var(p));
        if (ci != null && ci != CI_Null) {
            if (ci.cons_type == 1) {
                int op = ci.val_type * 3 ^ (sgn(p) ? 1 : 0);
                switch (op) {
                    case 0:
                        return (ci.reliable ? "" : "*") + p + "|" + valueLit(p) + "|:" + ci.var + " != " + ci.val + " ";
                    case 1:
                        return (ci.reliable ? "" : "*") + p + "|" + valueLit(p) + "|:" + ci.var + " == " + ci.val;
                    case 2:
                        return (ci.reliable ? "" : "*") + p + "|" + valueLit(p) + "|:" + ci.var + " >= " + (ci.val + 1);
                    case 3:
                        return (ci.reliable ? "" : "*") + p + "|" + valueLit(p) + "|:" + ci.var + " <= " + ci.val;
                    case 6:
                        return "*" + p + ":~" + ci.var + " fixed";
                    case 7:
                        return "*" + p + ":" + ci.var + " fixed";
                }
            }
            return (ci.reliable ? "" : "*") + p;
        }
        return String.valueOf(p);
    }

    private String showReason(Reason r) {
        if (r == null || r == MiniSat.R_Undef) {
            return "no reason";
        }
        return String.valueOf(r);
    }

    /**
     * A watcher represent a clause attached to a literal.
     * <br/>
     * (or-tools, booleans.cc, ty L. Perron).
     * <p>
     * todo: recycle
     *
     * @author Charles Prud'homme
     * @since 12/07/13
     */
    private static final class Watcher {

        private final ArrayClause clause;
        private int blocker;

        Watcher(final ArrayClause cr, int l) {
            this.clause = cr;
            this.blocker = l;
        }
    }


    private static final class VarData {
        private Reason cr;
        private int level;
        private int pos;
        private long mark; // used in conflict analysis, denotes status of a lit (analysisRound, keep, notKeep)
        private int parent; // used in conflict minimisation, denotes the parent lit

        public VarData(Reason cr, int level, int pos) {
            this.cr = cr;
            this.level = level;
            this.pos = pos;
            this.mark = 0;
        }

        private void set(Reason cr, int level, int pos) {
            this.cr = cr;
            this.level = level;
            this.pos = pos;
        }

        private void clearReason() {
            this.cr = R_Undef;
        }
    }

    public interface Channeler {
        void channel(boolean sign);
    }

    public static final class ChannelInfo implements Channeler {
        private final LitVar var;
        private final int cons_type;
        private final int val_type;
        private final int val;
        private final boolean reliable;

        public ChannelInfo(LitVar var, int ct, int vt, int v) {
            this(var, ct, vt, v, true);
        }

        public ChannelInfo(LitVar var, int ct, int vt, int v, boolean reliable) {
            this.var = var;
            this.cons_type = ct;
            this.val_type = vt;
            this.val = v;
            this.reliable = reliable;
        }

        @Override
        public void channel(boolean sign) {
            if (cons_type == 1) {
                var.channel(val, val_type, sign ? 1 : 0);
            }
        }
    }
}