# Examples shown in the user documentation, page "Quick guides / Restarts"
# (docs/content/guides/Solving/Restarts.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
import pytest
from pychoco import Model


def queens(model, n):
    q = model.intvars(n, 1, n, "q")
    model.all_different(q).post()
    model.all_different([model.int_offset_view(q[i], i) for i in range(n)]).post()
    model.all_different([model.int_offset_view(q[i], -i) for i in range(n)]).post()
    return q


# restart_limit, and restarts that work at all, come after pychoco 0.4.0
@pytest.mark.pychoco("0.4.1")
def test_restarts():
    model = Model()
    x = queens(model, 30)
    # tag::restarts[]
    solver = model.get_solver()
    solver.set_dom_over_w_deg_search(*x)
    # Luby, scale factor 100, counted in fails, at most 1,000 restarts
    solver.set_luby_restart(100, 1000)
    # or geometric: initial cutoff 10, multiplied by 1.5 at each restart
    # solver.set_geometrical_restart(10, 1.5, 1000)

    # Do not explore again the subtrees already explored
    solver.set_nogood_recording_from_restarts()
    solver.solve()
    # end::restarts[]
    assert solver.get_solution_count() == 1


@pytest.mark.pychoco("0.4.1")
def test_geometrical():
    model = Model()
    x = queens(model, 30)
    solver = model.get_solver()
    solver.set_dom_over_w_deg_search(*x)
    solver.set_geometrical_restart(10, 1.5, 1000)
    solver.set_nogood_recording_from_restarts()
    assert solver.solve()
