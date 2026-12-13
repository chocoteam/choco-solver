# Examples shown in the user documentation, page "Quick guides / Modeling scheduling problems"
# (docs/content/guides/Modeling/Scheduling.md).
# The regions between "tag::name[]" and "end::name[]" are included in the page.
from pychoco import Model


def test_cumulative():
    # tag::cumulative[]
    duration = [3, 2, 4, 2]
    workers = [2, 1, 2, 3]                 # resource consumption of each task
    capacity = 3                           # workers available at any time
    horizon = sum(duration)                # all tasks one after the other

    model = Model()
    start = model.intvars(4, 0, horizon, "start")
    tasks = [model.task(start[i], duration[i]) for i in range(4)]   # end = start + duration
    heights = [model.intvar(w) for w in workers]
    model.cumulative(tasks, heights, model.intvar(capacity)).post()

    # task 0 precedes task 2
    model.arithm(tasks[0].end, "<=", tasks[2].start).post()

    # minimize the end of the last task
    makespan = model.intvar(0, horizon, "makespan")
    model.max(makespan, [t.end for t in tasks]).post()
    best = model.get_solver().find_optimal_solution(makespan, False)
    # end::cumulative[]
    assert best.get_int_val(makespan) == 9
