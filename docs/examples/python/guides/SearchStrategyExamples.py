# Examples shown in the user documentation, page "Quick guides / Declaring a search strategy"
# (docs/content/guides/Solving/SearchStrategy.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_selectors():
    model = Model()
    x = model.intvars(4, 0, 3, "x")
    model.all_different(x).post()
    # tag::selectors[]
    # The two selectors are Python functions
    def first_fail(variables):   # which variable: the smallest domain
        free = [v for v in variables if v.get_lb() != v.get_ub()]
        return min(free, key=lambda v: v.get_ub() - v.get_lb()) if free else None

    def domain_min(var):         # which value: the smallest
        return var.get_lb()

    solver = model.get_solver()
    solver.set_custom_search(x, first_fail, domain_min)
    # Same strategy, predefined and faster: solver.set_min_dom_lb_search(*x)
    # end::selectors[]
    assert len(solver.find_all_solutions()) == 24
