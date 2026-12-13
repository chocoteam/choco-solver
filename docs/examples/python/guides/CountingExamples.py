# Examples shown in the user documentation, page "Quick guides / Counting"
# (docs/content/guides/Modeling/Counting.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_counting():
    model = Model()
    # tag::counting[]
    # a week of shifts: 0 = off, 1 = morning, 2 = evening, 3 = night
    shift = model.intvars(7, 0, 3, "shift")

    # exactly 2 days off
    model.count(0, shift, model.intvar(2)).post()
    # at most 2 night or evening shifts
    late = model.intvar(0, 2, "late")
    model.among(late, shift, [2, 3]).post()
    # exactly 3 different kinds of day
    model.n_values(shift, model.intvar(3)).post()
    # end::counting[]
    sols = model.get_solver().find_all_solutions()
    assert len(sols) > 0
    for s in sols:
        v = [s.get_int_val(x) for x in shift]
        assert v.count(0) == 2
        assert sum(1 for i in v if i >= 2) <= 2
        assert len(set(v)) == 3
