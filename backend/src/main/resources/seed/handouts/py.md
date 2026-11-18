## How to use this handout
Read the idea, run the example in a Python shell, then take the chapter practice. Placement tests love output puzzles.

## Variables, types and operators
- Dynamic typing: `x = 5` then `x = "hi"` is allowed. Use `type(x)` to check.
- `/` always gives a float (`7 / 2` is `3.5`). `//` is floor division (`-7 // 2` is `-4`). `%` is the remainder. `**` is power.
- `and`, `or`, `not` are the logical operators. `is` compares identity, `==` compares value.
- Falsy values: `0`, `""`, `[]`, `{}`, `None`, `False`.

## Control flow and loops
- Indentation is the syntax. Use four spaces consistently.
- `range(start, stop, step)` stops before `stop`. `range(5)` gives 0 to 4.
- `for ... else`: the `else` runs only if the loop was not ended by `break`.

## Strings
- Strings are immutable. Slicing: `s[1:4]`, `s[::-1]` reverses.
- Useful methods: `upper`, `lower`, `strip`, `split`, `join`, `replace`, `find`.
- f-strings: `f"{name} scored {marks}"`.

## Lists, tuples, sets, dictionaries
- List `[]`: ordered, mutable. Tuple `()`: ordered, immutable. Set `{}`: unordered, unique items. Dict `{k: v}`: key-value pairs, keys unique and hashable.
- `a = b` for a list does not copy it: both names point to the same list. Use `b = a.copy()` or `a[:]`.
- Unpacking: `a, b = b, a` swaps. `first, *rest = items`.

```python
d = {"a": 1}
d.get("z", 0)      # 0, no error
```

## Comprehensions, lambda, map, filter
- `[x * x for x in range(5) if x % 2 == 0]` builds a list in one line. Keep them short and readable.
- `sorted(items, key=lambda p: p[1])` sorts by the second item. `map` and `filter` return lazy iterators.

## Functions and scope
- A default argument is created once: `def f(x, items=[])` shares the list between calls. Use `None` and create the list inside.
- Scope order: Local, Enclosing, Global, Built-in. Assigning to a global inside a function needs the `global` keyword.
- `*args` collects extra positional arguments, `**kwargs` collects keyword arguments.

## Classes and exceptions
- `__init__` is the constructor and `self` is the object. `__str__` controls `print(obj)`.
- `try / except / else / finally`. Catch specific exceptions, not a bare `except:`.

## Iterators, generators and files
- A generator (`yield`) produces values one at a time and uses little memory.
- `with open("f.txt") as f:` closes the file automatically.

## Placement traps checklist
- Mutable default arguments.
- `[[0] * 3] * 3` makes three references to the same inner list.
- `is` versus `==` for numbers and strings.
- Floating point: `0.1 + 0.2 == 0.3` is `False`.
