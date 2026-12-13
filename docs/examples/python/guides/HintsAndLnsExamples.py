# Examples shown in the user documentation, page "Quick guides / Starting from a solution: hints and LNS"
# (docs/content/guides/Solving/HintsAndLns.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def golomb(model):
    m = 6
    x = model.intvars(m, 0, 20, "x")
    model.arithm(x[0], "=", 0).post()
    for i in range(m - 1):
        model.arithm(x[i + 1], ">", x[i]).post()
    diffs = []
    for i in range(m - 1):
        for j in range(i + 1, m):
            d = model.intvar(1, 20, f"d{i}_{j}")
            model.arithm(d, "=", x[j], "-", x[i]).post()
            diffs.append(d)
    model.all_different(diffs).post()
    return x


def test_hints():
    model = Model()
    x = golomb(model)
    obj = x[-1]
    # tag::hints[]
    solver = model.get_solver()
    solver.set_dom_over_w_deg_search(*x)
    # A known solution (by hand, greedy algorithm, close instance...)
    known = [0, 1, 4, 10, 12, 17]
    for v, h in zip(x, known):
        solver.add_hint(v, h)
    best = solver.find_optimal_solution(obj, False)
    # end::hints[]
    assert best.get_int_val(obj) == 17
