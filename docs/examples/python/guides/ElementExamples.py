# Examples shown in the user documentation, page "Quick guides / Indexing an array with element"
# (docs/content/guides/Modeling/Element.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_element():
    model = Model()
    # tag::element[]
    price = [10, 15, 30, 25, 10, 5]           # price of each time slot 0..5
    t = model.intvar(0, 5, "t")               # chosen time slot
    cost = model.intvar(5, 30, "cost")
    model.element(cost, price, t, 0).post()   # cost = price[t]
    # end::element[]
    sols = model.get_solver().find_all_solutions()
    assert len(sols) == 6
    for s in sols:
        assert s.get_int_val(cost) == price[s.get_int_val(t)]
