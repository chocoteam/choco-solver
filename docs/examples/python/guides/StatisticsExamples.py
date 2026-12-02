# Examples shown in the user documentation, page "Quick guides / Reading the solver statistics"
# (docs/content/guides/Solving/Statistics.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_statistics():
    model = Model()
    x = model.intvars(4, 1, 4, "x")
    model.all_different(x).post()
    # tag::statistics[]
    solver = model.get_solver()
    while solver.solve():
        pass
    print(solver.get_solution_count(), "solutions")
    print(solver.get_fail_count(), "fails")
    print(solver.get_backtrack_count(), "backtracks")
    print(solver.get_time_count(), "s")
    # end::statistics[]
    assert solver.get_solution_count() == 24
