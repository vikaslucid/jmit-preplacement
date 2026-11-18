## How to use this handout
Read one section, then practise that chapter. Trace every code snippet on paper before you run it. Placement tests ask "what is the output?" far more often than "write a program".

## Basics and data types
- A C program starts at `main`. Every statement ends with `;`.
- Common types: `int` (usually 4 bytes), `char` (1 byte), `float` (4), `double` (8). Use `sizeof(type)` to check on your machine.
- Integer division drops the fraction: `7 / 2` is `3`. Make one side a float to get `3.5`.
- A variable name uses letters, digits and `_`, and cannot start with a digit or be a keyword.

```c
int a = 7, b = 2;
printf("%d %f", a / b, (float)a / b);   /* 3 3.500000 */
```

## Operators and control
- `=` assigns, `==` compares. `if (x = 5)` assigns and is always true. This is a classic trap.
- `i++` uses the value, then adds one. `++i` adds one, then uses the value.
- `&&` and `||` short-circuit: the right side may never run.
- A `switch` case falls through to the next case unless you write `break`.
- Loops: `for` when you know the count, `while` when you test first, `do-while` when it must run once.

## Functions and recursion
- C passes arguments **by value**. A function gets a copy, so changing it does not change the caller's variable.
- To change the caller's variable, pass its address (a pointer).
- Recursion needs a base case. Each call gets its own stack frame.

```c
int fact(int n) { return n <= 1 ? 1 : n * fact(n - 1); }
```

## Pointers and arrays
- `&x` is the address of `x`. `*p` is the value at address `p`.
- An array name is (almost always) the address of its first element: `a[i]` means `*(a + i)`.
- Pointer arithmetic moves in units of the pointed type: `p + 1` on an `int *` moves 4 bytes.
- No bounds checking: `a[10]` on a 5-element array compiles and gives undefined behaviour.

## Strings
- A string is a `char` array ending in the null character `'\0'`. `"hi"` needs 3 bytes.
- `strlen` does not count the `'\0'`. `sizeof` does count the array size.
- Use `strcpy`, `strcmp`, `strcat` from `<string.h>`. You cannot compare strings with `==`.

## Structures, storage and the preprocessor
- A `struct` groups different types. A `union` shares one memory block between its members, so it is as big as its largest member.
- `static` inside a function keeps its value between calls. `extern` refers to a variable defined elsewhere.
- A macro replaces text: `#define SQ(x) x*x` makes `SQ(2+1)` become `2+1*2+1`, which is `5`, not `9`. Use parentheses.

## Files, memory and bits
- `fopen` returns `NULL` on failure. Always check it, and `fclose` when done.
- `malloc` gives uninitialised memory, `calloc` gives zeroed memory, `free` must follow every `malloc`. Using memory after `free` is a bug.
- Bitwise: `&` and, `|` or, `^` xor, `~` not, `<<` shift left (multiply by 2), `>>` shift right.
- `n & (n - 1)` clears the lowest set bit. A power of two has exactly one bit set.

## Placement traps checklist
- Uninitialised local variables hold garbage.
- `printf` with the wrong format specifier is undefined.
- `sizeof` of an array passed to a function gives the pointer size, not the array size.
- Know the difference between `char *s = "hi"` (do not modify) and `char s[] = "hi"` (you may modify).
