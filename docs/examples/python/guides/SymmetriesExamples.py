# Examples shown in the user documentation, page "Quick guides / Breaking symmetries"
# (docs/content/guides/Modeling/Symmetries.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def rows(model):
    m = model.intvars((3, 3), 0, 1, "m")
    for row in m:
        model.sum(row, "=", 1).post()
    return m


def test_lex():
    model = Model()
    m = rows(model)
    assert len(model.get_solver().find_all_solutions()) == 27
    model = Model()
    m = rows(model)
    # tag::lex[]
    # The rows of m are interchangeable: order them
    model.lex_chain_less_eq(*m).post()
    # end::lex[]
    assert len(model.get_solver().find_all_solutions()) == 10
