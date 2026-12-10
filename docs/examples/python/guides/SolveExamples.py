# Examples shown in the user documentation, page "Quick guides / Solving: satisfaction or optimization"
# (docs/content/guides/Solving/Solve.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_csp():
    model = Model()
    x = model.intvar(0, 3, "x")
    y = model.intvar(0, 3, "y")
    model.arithm(x, "<", y).post()
    # tag::csp[]
    solver = model.get_solver()
    for sol in solver.find_all_solutions():
        print(f"x = {sol.get_int_val(x)}, y = {sol.get_int_val(y)}")
    # end::csp[]
    assert solver.get_solution_count() == 6


def test_cop_direct():
    model = Model()
    x = model.intvar(0, 5, "x")
    y = model.intvar(0, 5, "y")
    model.arithm(x, "+", y, "<=", 7).post()
    obj = model.intvar(0, 20, "obj")
    model.scalar([x, y], [2, 3], "=", obj).post()
    # tag::copDirect[]
    solver = model.get_solver()
    best = solver.find_optimal_solution(obj, True)  # True: maximize
    print(f"obj = {best.get_int_val(obj)}")
    # end::copDirect[]
    assert best.get_int_val(obj) == 19
