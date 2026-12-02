# Examples shown in the user documentation, page "Quick guides / Modeling an objective"
# (docs/content/guides/Modeling/Objective.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_objective():
    model = Model()
    # tag::objective[]
    cost = [12, 8, 15, 10, 6]
    chosen = model.boolvars(5, name="chosen")

    # 1. Create the variable, with a computed domain: from 0 to the sum of the costs
    total = model.intvar(0, 51, "total")

    # 2. Define it with an EQUALITY
    model.scalar(chosen, cost, "=", total).post()

    # 3. State the direction of the optimization
    model.set_objective(total, maximize=False)
    # end::objective[]
    # at least two items, so that the optimum is not trivial
    model.sum(chosen, ">=", 2).post()
    solver = model.get_solver()
    best = None
    while solver.solve():
        best = total.get_value()
    assert best == 14
