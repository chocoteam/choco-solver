# Examples shown in the user documentation, page "Quick guides / What to do with a constraint?"
# (docs/content/guides/Modeling/UseConstraint.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.


def test_actions():
    # tag::actions[]
    from pychoco import Model

    model = Model()
    x = model.intvar(0, 5, "x")
    y = model.intvar(0, 5, "y")

    # 1. Post: the constraint must hold
    model.arithm(x, "<", y).post()

    # 2. Reify: b is 1 if and only if x + y = 5
    b = model.arithm(x, "+", y, "=", 5).reify()

    # 3. Implication: if b is 1, then x >= 2
    model.if_then(b, model.arithm(x, ">=", 2))
    # end::actions[]
    sols = model.get_solver().find_all_solutions()
    assert len(sols) > 0
    for s in sols:
        vx, vy, vb = s.get_int_val(x), s.get_int_val(y), s.get_int_val(b)
        assert vx < vy
        assert (vb == 1) == (vx + vy == 5)
        assert vb == 0 or vx >= 2
