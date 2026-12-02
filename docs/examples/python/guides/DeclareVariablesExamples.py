# Examples shown in the user documentation, page "Quick guides / Declaring variables"
# (docs/content/guides/Modeling/DeclareVariables.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_bounded():
    model = Model()
    # tag::bounded[]
    cost = model.intvar(0, 1_000_000, "cost", bounded_domain=True)
    # end::bounded[]
    assert not cost.has_enumerated_domain()


def test_views():
    model = Model()
    x = model.intvar(0, 5, "x")
    assert model.int_offset_view(x, 2).get_ub() == 7
    assert model.int_scale_view(x, 3).get_ub() == 15
    assert model.int_minus_view(x).get_lb() == -5
    assert model.int_abs_view(x).get_ub() == 5
