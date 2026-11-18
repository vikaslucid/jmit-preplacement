## How to use this handout
Draw every structure on paper before you code it. Most mistakes are pointer mistakes.

## Complexity and arrays
- Big-O describes how work grows with input size `n`: `O(1)` constant, `O(log n)`, `O(n)`, `O(n log n)`, `O(n^2)`.
- Array: fast access by index `O(1)`. Insert or delete in the middle is `O(n)` because items shift.
- Drop constants and lower terms: `3n^2 + 5n` is `O(n^2)`.

## Linked lists
- Each node holds data and a pointer to the next node.
- Insert or delete at the head is `O(1)`. Access by position is `O(n)`.
- Always check for `NULL` before using `node->next`. Keep a pointer to the next node before you free one.

```c
struct Node { int data; struct Node *next; };
```

## Stacks
- Last in, first out. Operations: `push`, `pop`, `peek`, all `O(1)`.
- Uses: undo, function calls, checking balanced brackets, evaluating expressions.
- Stack overflow (too full) and underflow (pop when empty) must be checked.

## Queues
- First in, first out. Operations: `enqueue`, `dequeue`.
- A circular queue reuses the empty space at the front of the array using `(rear + 1) % size`.
- Uses: print jobs, scheduling, breadth-first search.

## Trees
- A binary tree node has at most two children. A binary search tree keeps smaller values on the left and larger on the right.
- Traversals: inorder (left, root, right) gives sorted order for a BST. Preorder (root, left, right). Postorder (left, right, root).
- Search in a balanced BST is `O(log n)`, but a skewed tree falls to `O(n)`.

## Searching and sorting
- Linear search `O(n)`. Binary search `O(log n)` and needs a sorted array.
- Bubble, selection and insertion sort are `O(n^2)`. Merge sort is `O(n log n)` and stable. Quick sort averages `O(n log n)`, worst case `O(n^2)`.
- Stable sort keeps equal items in their original order.

## Placement traps checklist
- Binary search: use `mid = low + (high - low) / 2` to avoid overflow.
- Reversing a linked list with three pointers: previous, current, next.
- Which structure for undo? Stack. For a ticket line? Queue.
