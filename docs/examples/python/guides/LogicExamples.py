# Examples shown in the user documentation, page "Quick guides / Combining constraints with logic"
# (docs/content/guides/Modeling/Logic.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_constraints():
    model = Model()
    x = model.intvar(0, 10, "x")
    y = model.intvar(0, 10, "y")
    # tag::constraints[]
    # x <= 2 or x >= 8
    model.or_([model.arithm(x, "<=", 2), model.arithm(x, ">=", 8)]).post()
    # not (x = y)
    model.not_(model.arithm(x, "=", y)).post()
    # end::constraints[]
    for s in model.get_solver().find_all_solutions():
        vx = s.get_int_val(x)
        assert vx <= 2 or vx >= 8
        assert vx != s.get_int_val(y)


def test_clauses():
    model = Model()
    # tag::clauses[]
    a = model.boolvar(name="a")
    b = model.boolvar(name="b")
    c = model.boolvar(name="c")
    # a or not b
    model.add_clauses([a], [b])
    # (a and b) => c, that is: not a or not b or c
    model.add_clauses([c], [a, b])
    # end::clauses[]
    for s in model.get_solver().find_all_solutions():
        va, vb, vc = s.get_int_val(a), s.get_int_val(b), s.get_int_val(c)
        assert va == 1 or vb == 0
        assert not (va == 1 and vb == 1) or vc == 1
