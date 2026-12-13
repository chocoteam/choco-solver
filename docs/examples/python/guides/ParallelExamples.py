# Examples shown in the user documentation, page "Quick guides / Solving in parallel"
# (docs/content/guides/Solving/Parallel.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model
from pychoco.parallel_portfolio import ParallelPortfolio


# tag::build[]
def golomb(m):
    """Builds a new model at each call: a Golomb ruler with m marks, minimizing its length."""
    model = Model("Golomb " + str(m))
    x = model.intvars(m, 0, m * m, "x")
    model.arithm(x[0], "=", 0).post()
    diffs = []
    for i in range(m - 1):
        model.arithm(x[i + 1], ">", x[i]).post()
        for j in range(i + 1, m):
            d = model.intvar(1, m * m, f"d{i}_{j}")
            model.arithm(d, "=", x[j], "-", x[i]).post()
            diffs.append(d)
    model.all_different(diffs).post()
    model.set_objective(x[m - 1], maximize=False)
    return model, x
# end::build[]


def test_portfolio():
    # tag::portfolio[]
    portfolio = ParallelPortfolio()
    for i in range(4):
        model, x = golomb(7)
        portfolio.add_model(model)    # one model per thread, never shared
    best = portfolio.find_best_solution()
    # end::portfolio[]
    assert best is not None
