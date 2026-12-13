# Examples shown in the user documentation, page "Quick guides / Constraints in extension: table"
# (docs/content/guides/Modeling/Table.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_allowed():
    model = Model()
    # tag::allowed[]
    # A car: (engine, color, price); only some combinations are sold
    engine = model.intvar(0, 2, "engine")
    color = model.intvar(0, 3, "color")
    price = model.intvar(10, 40, "price")
    catalog = [[0, 0, 10], [0, 1, 12], [1, 1, 20], [2, 3, 40]]
    model.table([engine, color, price], catalog).post()   # allowed tuples by default
    # end::allowed[]
    assert len(model.get_solver().find_all_solutions()) == 4


def test_forbidden():
    model = Model()
    x = model.intvar(0, 2, "x")
    y = model.intvar(0, 2, "y")
    # tag::forbidden[]
    model.table([x, y], [[0, 0], [1, 2]], feasible=False).post()   # forbidden tuples
    # end::forbidden[]
    assert len(model.get_solver().find_all_solutions()) == 7


def test_universal():
    model = Model()
    x = model.intvars(3, 0, 3, "x")
    # tag::universal[]
    tuples = [[0, -1, 3],     # x0 = 0, any x1, x2 = 3
              [1, 1, -1]]     # x0 = 1, x1 = 1, any x2
    model.table(x, tuples, algo="CT+", uvalue=-1).post()   # -1 stands for "any value"
    # end::universal[]
    assert len(model.get_solver().find_all_solutions()) == 8
