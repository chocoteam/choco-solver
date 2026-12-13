# Examples shown in the user documentation, page "Quick guides / Linking two viewpoints: channeling"
# (docs/content/guides/Modeling/Channeling.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_inverse():
    model = Model()
    n = 4
    # tag::inverse[]
    # n people, n tasks: task[p] is the task of person p, person[t] is the person doing task t
    task = model.intvars(n, 0, n - 1, "task")
    person = model.intvars(n, 0, n - 1, "person")
    # task[p] = t <=> person[t] = p
    model.inverse_channeling(task, person).post()

    # each viewpoint makes some rules easy to state:
    model.arithm(task[0], "!=", 2).post()     # person 0 cannot do task 2
    model.arithm(person[3], "<", 2).post()    # task 3 is done by person 0 or 1
    # end::inverse[]
    sols = model.get_solver().find_all_solutions()
    assert len(sols) > 0
    for s in sols:
        for p in range(n):
            assert s.get_int_val(person[s.get_int_val(task[p])]) == p


def test_bools():
    model = Model()
    # tag::bools[]
    day = model.intvar(0, 6, "day")
    is_day = model.boolvars(7, name="isDay")
    # day = d <=> is_day[d] = 1
    model.bools_int_channeling(is_day, day, 0).post()
    # end::bools[]
    assert len(model.get_solver().find_all_solutions()) == 7
