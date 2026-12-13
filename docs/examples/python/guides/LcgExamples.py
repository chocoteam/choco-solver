# Examples shown in the user documentation, page "Quick guides / Lazy Clause Generation"
# (docs/content/guides/Solving/Lcg.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_enable():
    # tag::enable[]
    model = Model("pigeons", lcg=True)
    # end::enable[]
    x = model.intvars(8, 1, 7, "x")
    for i in range(8):
        for j in range(i + 1, 8):
            model.arithm(x[i], "!=", x[j]).post()
    assert not model.get_solver().solve()
