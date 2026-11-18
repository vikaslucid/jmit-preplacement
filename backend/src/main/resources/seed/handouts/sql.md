## How to use this handout
Run every example in a practice database (SQLite or MySQL). Interviews ask you to write a query on a whiteboard, so practise by hand.

## SELECT and filtering
- Order of writing: `SELECT ... FROM ... WHERE ... GROUP BY ... HAVING ... ORDER BY ... LIMIT`.
- Order the database runs them: `FROM`, `WHERE`, `GROUP BY`, `HAVING`, `SELECT`, `ORDER BY`, `LIMIT`. That is why you cannot use a `SELECT` alias inside `WHERE`.
- `NULL` is not equal to anything, even itself. Test it with `IS NULL`, not `= NULL`.
- `LIKE 'A%'` starts with A. `LIKE '%a'` ends with a. `_` matches exactly one character.
- `BETWEEN 10 AND 20` includes both ends. `IN (1, 2, 3)` matches any of the list.

## Aggregates and GROUP BY
- `COUNT(*)` counts rows. `COUNT(col)` skips NULLs. Others: `SUM`, `AVG`, `MIN`, `MAX`.
- `WHERE` filters rows before grouping. `HAVING` filters groups after.

```sql
SELECT city, COUNT(*) AS n
FROM students
GROUP BY city
HAVING COUNT(*) > 2;
```

## JOINs
- `INNER JOIN`: only matching rows. `LEFT JOIN`: every row of the left table, with NULL where nothing matches. `FULL JOIN`: everything from both sides (not in MySQL).
- Finding rows with no match: `LEFT JOIN ... WHERE right.id IS NULL`.
- A self join joins a table to itself, for example employee and manager.

## Subqueries and set operations
- A subquery in `WHERE` can return one value, a list (`IN`), or be checked with `EXISTS`.
- Second highest salary: `SELECT MAX(salary) FROM emp WHERE salary < (SELECT MAX(salary) FROM emp);`
- `UNION` removes duplicates, `UNION ALL` keeps them and is faster.

## Keys, constraints and normalisation
- Primary key: unique and not NULL, one per table. Foreign key: points to a primary key in another table. Unique allows one NULL in most databases.
- Other constraints: `NOT NULL`, `CHECK`, `DEFAULT`.
- 1NF: single values in each cell. 2NF: no part-key dependency. 3NF: no dependency between non-key columns.

## Changing data
- `INSERT INTO t (a, b) VALUES (1, 2);` `UPDATE t SET a = 1 WHERE id = 5;` `DELETE FROM t WHERE id = 5;`
- Forgetting `WHERE` on `UPDATE` or `DELETE` changes every row.
- `DELETE` removes chosen rows and can be rolled back. `TRUNCATE` empties the table. `DROP` removes the table.

## CASE, functions, views, indexes, transactions
- `CASE WHEN marks >= 40 THEN 'Pass' ELSE 'Fail' END` is SQL's if-else.
- A view is a saved query. An index speeds up reads on a column but slows writes and uses space.
- A transaction is all-or-nothing. ACID: Atomicity, Consistency, Isolation, Durability. `COMMIT` saves, `ROLLBACK` undoes.

## Placement traps checklist
- `COUNT(*)` versus `COUNT(column)` with NULLs.
- `ORDER BY` runs last, so it can use aliases.
- Every non-aggregated column in `SELECT` must appear in `GROUP BY`.
