% 'offset' is the index of the first element of 'x': FlatZinc arrays are always 1-based.
predicate fzn_minimum_arg_bool(array[int] of var bool: x, var int: z, int: offset);

predicate fzn_minimum_arg_bool(array[int] of var bool: x, var int: z) =
  fzn_minimum_arg_bool(x, z, min(index_set(x)));
