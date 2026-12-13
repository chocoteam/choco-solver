# Examples shown in the user documentation, page "Quick guides / Limiting the search"
# (docs/content/guides/Solving/Limits.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_interpret():
    model = Model()
    x = model.intvars(4, 0, 5, "x")
    model.all_different(x).post()
    obj = model.intvar(0, 20, "obj")
    model.sum(x, "=", obj).post()
    # tag::interpret[]
    solver = model.get_solver()
    best = solver.find_optimal_solution(obj, False, time_limit="10s")

    if best is None:
        print("No solution found within the time limit")
    else:
        status = "optimal" if solver.is_objective_optimal() else "not proven optimal"
        print(f"obj = {best.get_int_val(obj)} ({status})")
    # end::interpret[]
    assert best.get_int_val(obj) == 6
    assert solver.is_objective_optimal()
