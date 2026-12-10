# Examples shown in the user documentation, page "Quick guides / Getting and keeping solutions"
# (docs/content/guides/Solving/Solutions.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_keep_all():
    model = Model()
    x = model.intvars(3, 0, 3, "x")
    model.all_different(x).post()
    solver = model.get_solver()
    # tag::keepAll[]
    all_solutions = solver.find_all_solutions()   # a list of Solution objects
    for sol in all_solutions[:3]:
        print([sol.get_int_val(v) for v in x])
    # end::keepAll[]
    assert len(all_solutions) == 24
