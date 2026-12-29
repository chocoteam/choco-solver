% 'offset' is the index of the first element of 'x': FlatZinc arrays are always 1-based.
predicate fzn_minimum_arg_int(array[int] of var int: x, var int: z, int: offset);

predicate fzn_minimum_arg_int(array[int] of var int: x, var int: z) =
  fzn_minimum_arg_int(x, z, min(index_set(x)));
