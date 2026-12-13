# Examples shown in the user documentation, page "Quick guides / Sequences and automata: regular"
# (docs/content/guides/Modeling/Automaton.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model
from pychoco.objects.automaton.finite_automaton import FiniteAutomaton


def test_regexp():
    model = Model()
    # tag::regexp[]
    # 7 days: 0 = off, 1 = day shift, 2 = night shift.
    # At most two nights in a row, and a night is never followed by a day shift.
    shift = model.intvars(7, 0, 2, "shift")
    rules = FiniteAutomaton("(0|1|20|220)*(2|22)?")
    model.regular(shift, rules).post()
    # end::regexp[]
    sols = model.get_solver().find_all_solutions()
    for s in sols:
        w = "".join(str(s.get_int_val(v)) for v in shift)
        assert "222" not in w and "21" not in w
    assert len(sols) > 0


def test_manual():
    model = Model()
    x = model.intvars(5, 0, 1, "x")
    # tag::manual[]
    # the same kind of rule, built state by state: no two consecutive 1s
    fa = FiniteAutomaton()
    last0 = fa.add_state()        # the last value read is 0 (or nothing was read)
    last1 = fa.add_state()        # the last value read is 1
    fa.set_initial_state(last0)
    fa.set_final(last0, last1)
    fa.add_transition(last0, last0, 0)
    fa.add_transition(last0, last1, 1)
    fa.add_transition(last1, last0, 0)
    model.regular(x, fa).post()
    # end::manual[]
    assert len(model.get_solver().find_all_solutions()) == 13
