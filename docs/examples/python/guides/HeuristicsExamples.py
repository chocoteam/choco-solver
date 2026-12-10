# Examples shown in the user documentation, page "Quick guides / Choosing a search heuristic"
# (docs/content/guides/Solving/Heuristics.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def queens(model, n):
    q = model.intvars(n, 1, n, "q")
    model.all_different(q).post()
    model.all_different([model.int_offset_view(q[i], i) for i in range(n)]).post()
    model.all_different([model.int_offset_view(q[i], -i) for i in range(n)]).post()
    return q


def test_custom():
    model = Model()
    x = queens(model, 8)
    # tag::custom[]
    # Smallest domain, largest value
    def smallest_domain(variables):
        free = [v for v in variables if v.get_lb() != v.get_ub()]
        return min(free, key=lambda v: v.get_ub() - v.get_lb()) if free else None

    def upper_bound(var):
        return var.get_ub()

    solver = model.get_solver()
    solver.set_custom_search(x, smallest_domain, upper_bound)
    # end::custom[]
    assert len(solver.find_all_solutions()) == 92
