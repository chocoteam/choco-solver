% 'offset' is the index of the first element of 'x': FlatZinc arrays are always 1-based.
predicate fzn_maximum_arg_int(array[int] of var int: x, var int: z, int: offset);

predicate fzn_maximum_arg_int(array[int] of var int: x, var int: z) =
  fzn_maximum_arg_int(x, z, min(index_set(x)));
