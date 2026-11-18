from qlib import B, I, A, q
LANG = "sql"
S = ("CREATE TABLE students (id INT, name TEXT, marks INT, city TEXT);\n"
     "INSERT INTO students VALUES (1,'Asha',80,'Delhi'),(2,'Ravi',60,'Pune'),(3,'Meena',90,'Delhi'),(4,'Karan',60,NULL);\n")
J = ("CREATE TABLE dept (id INT, dname TEXT);\nCREATE TABLE emp (id INT, name TEXT, did INT);\n"
     "INSERT INTO dept VALUES (1,'IT'),(2,'HR'),(3,'Sales');\n"
     "INSERT INTO emp VALUES (1,'Asha',1),(2,'Ravi',1),(3,'Meena',2),(4,'Karan',NULL);\n")
def s(sql): return S + sql
def j(sql): return J + sql
SECTIONS = [
("select", "SELECT & Filtering", [
 q(B,"Which clause filters rows?","WHERE",["ORDER BY","GROUP BY","FROM"],"WHERE keeps only rows that satisfy a condition."),
 q(B,"What does SELECT * mean?","Select all columns",["Select all tables","Select the first row","Select no columns"],"* is a shortcut for every column."),
 q(B,"Which keyword removes duplicate rows from the result?","DISTINCT",["UNIQUE","ONLY","NODUP"],"SELECT DISTINCT city FROM students."),
 q(I,"Using the students table below, what is the result?","Asha; Meena",["Asha; Ravi","Meena","Asha; Meena; Karan"],"Only rows with marks above 70 qualify.",s("SELECT name FROM students WHERE marks > 70"),True),
 q(I,"What is the result?","Meena; Asha",["Asha; Meena","Ravi; Karan","Meena"],"ORDER BY ... DESC sorts from high to low.",s("SELECT name FROM students WHERE marks > 70 ORDER BY marks DESC"),True),
 q(I,"What is the result?","Asha; Meena",["Asha","Meena; Karan","Asha; Ravi; Meena"],"LIKE with % matches any text; here names ending in 'a'.",s("SELECT name FROM students WHERE name LIKE '%a'"),True),
 q(A,"What is the result?","Ravi; Karan",["Karan","Ravi","Ravi; Meena"],"Two students have 60 marks. IN matches any value in the list.",s("SELECT name FROM students WHERE marks IN (60, 70)"),True),
 q(A,"What is the result?","Karan",["Ravi","Nothing","Asha; Karan"],"NULL cannot be tested with =; use IS NULL.",s("SELECT name FROM students WHERE city IS NULL"),True),
 q(A,"What is the result?","Asha; Meena",["Asha; Meena; Ravi","Asha","Nothing"],"city <> 'Pune' is unknown (not true) for the NULL city, so Karan is left out too.",s("SELECT name FROM students WHERE city <> 'Pune'"),True),
]),
("aggregate", "Aggregates & GROUP BY", [
 q(B,"Which function counts rows?","COUNT()",["SUM()","TOTAL()","ROWS()"],"COUNT(*) counts all rows."),
 q(B,"Which clause filters groups after grouping?","HAVING",["WHERE","FILTER","ORDER BY"],"WHERE filters rows before grouping; HAVING filters groups."),
 q(B,"Which function gives the largest value?","MAX()",["TOP()","HIGH()","BIGGEST()"],"MAX(marks) returns the highest marks."),
 q(I,"What is the result?","4",["3","90","Error"],"COUNT(*) counts every row.",s("SELECT COUNT(*) FROM students"),True),
 q(I,"What is the result?","72",["75","80","290"],"AVG(marks) = (80+60+90+60) / 4 = 72.5. CAST AS INT drops the fraction, giving 72.",s("SELECT CAST(AVG(marks) AS INT) FROM students"),True),
 q(I,"What is the result?","290",["72","4","90"],"SUM adds the marks column.",s("SELECT SUM(marks) FROM students"),True),
 q(A,"What is the result?","3",["4","2","1"],"COUNT(column) ignores NULLs. Three students have a city.",s("SELECT COUNT(city) FROM students"),True),
 q(A,"What is the result?","Delhi,2",["Delhi,170","Pune,1","Delhi,1"],"Groups with more than one student: only Delhi has 2.",s("SELECT city, COUNT(*) FROM students GROUP BY city HAVING COUNT(*) > 1"),True),
 q(A,"What is the result?","Delhi,90",["Delhi,80","Delhi,170","Pune,60"],"MAX per city, filtered to the Delhi group.",s("SELECT city, MAX(marks) FROM students GROUP BY city HAVING city = 'Delhi'"),True),
]),
("joins", "JOINs", [
 q(B,"Which join returns only rows that match in both tables?","INNER JOIN",["LEFT JOIN","FULL JOIN","CROSS JOIN"],"Unmatched rows are dropped."),
 q(B,"What does a foreign key do?","Links a column to the primary key of another table",["Makes a column unique","Sorts a table","Deletes duplicate rows"],"It keeps references between tables valid."),
 q(B,"Which join keeps all rows of the left table, even without a match?","LEFT JOIN",["INNER JOIN","RIGHT JOIN","SELF JOIN"],"Missing right-side values are NULL."),
 q(I,"With the emp and dept tables below, what is the result?","Asha; Ravi; Meena",["Asha; Ravi; Meena; Karan","Asha; Ravi","Meena"],"INNER JOIN drops Karan, whose department is NULL.",j("SELECT e.name FROM emp e INNER JOIN dept d ON e.did = d.id ORDER BY e.id"),True),
 q(I,"What is the result?","Asha,IT; Ravi,IT; Meena,HR; Karan,NULL",["Asha,IT; Ravi,IT; Meena,HR","Karan,NULL","Asha,IT"],"LEFT JOIN keeps Karan with NULL for the department name.",j("SELECT e.name, d.dname FROM emp e LEFT JOIN dept d ON e.did = d.id ORDER BY e.id"),True),
 q(I,"What is the result?","IT,2; HR,1",["IT,1; HR,1","IT,2; HR,1; Sales,0","IT,3"],"The inner join groups employees by department; Sales has none, so it does not appear.",j("SELECT d.dname, COUNT(*) FROM emp e JOIN dept d ON e.did = d.id GROUP BY d.dname ORDER BY COUNT(*) DESC"),True),
 q(A,"What is the result?","Sales",["HR","IT","Nothing"],"LEFT JOIN from dept, then keep departments with no employee row.",j("SELECT d.dname FROM dept d LEFT JOIN emp e ON e.did = d.id WHERE e.id IS NULL"),True),
 q(A,"What is the result?","12",["4","3","7"],"A CROSS JOIN pairs every row of one table with every row of the other: 4 x 3.",j("SELECT COUNT(*) FROM emp CROSS JOIN dept"),True),
 q(A,"What is a self join?","Joining a table with itself using aliases",["Joining a table with a view","A join with no condition","A join that deletes rows"],"Useful for employee-manager relations."),
]),
("subquery", "Subqueries & Functions", [
 q(B,"What is a subquery?","A query inside another query",["A query with no FROM","A saved table","A faster join"],"It is written in brackets."),
 q(B,"Which function changes text to upper case?","UPPER()",["CAPS()","TOUPPER()","BIG()"],"UPPER('abc') gives 'ABC'."),
 q(B,"Which function replaces NULL with a given value?","COALESCE()",["NVL2 only","IFNULL is the only way","REPLACE()"],"COALESCE(city, 'Unknown') returns the first non-NULL value."),
 q(I,"What is the result?","Meena",["Asha","Karan","Asha; Meena"],"The subquery finds the highest marks; the outer query finds who has it.",s("SELECT name FROM students WHERE marks = (SELECT MAX(marks) FROM students)"),True),
 q(I,"What is the result?","Asha; Meena",["Ravi; Karan","Asha","Meena"],"Students scoring above the average (72.5).",s("SELECT name FROM students WHERE marks > (SELECT AVG(marks) FROM students)"),True),
 q(I,"What is the result?","Unknown",["NULL","Karan","Error"],"COALESCE returns the first value that is not NULL.",s("SELECT COALESCE(city, 'Unknown') FROM students WHERE id = 4"),True),
 q(A,"What is the result?","Ravi; Karan",["Ravi","Karan","Asha; Meena"],"The subquery finds Asha's marks (80). The outer query keeps students with fewer marks: Ravi and Karan.",s("SELECT name FROM students WHERE marks < (SELECT marks FROM students WHERE name = 'Asha')"),True),
 q(A,"What is the result?","80",["90","60","72"],"Second highest marks: the highest mark below the maximum.",s("SELECT MAX(marks) FROM students WHERE marks < (SELECT MAX(marks) FROM students)"),True),
 q(A,"What is the result?","Asha; Meena",["Ravi; Karan","Meena","Asha; Ravi"],"EXISTS is true when the subquery finds at least one row; here, a student in the same city.",s("SELECT name FROM students a WHERE EXISTS (SELECT 1 FROM students b WHERE b.city = a.city AND b.id <> a.id)"),True),
]),
("keys", "Keys, Constraints & Normalisation", [
 q(B,"What does a PRIMARY KEY guarantee?","Each row has a unique, non-NULL identifier",["The column is sorted","The column is encrypted","The column holds text only"],"It identifies a row."),
 q(B,"Which command removes a table completely?","DROP TABLE",["DELETE TABLE","REMOVE TABLE","TRUNCATE ROWS"],"DROP deletes the table and its data."),
 q(B,"Which statement adds new rows?","INSERT INTO",["ADD ROW","PUT","UPDATE"],"INSERT INTO t VALUES (...)."),
 q(I,"What is the difference between DELETE and TRUNCATE?","DELETE can use WHERE and removes chosen rows; TRUNCATE removes all rows",["They are identical","TRUNCATE removes the table itself","DELETE removes columns"],"TRUNCATE is faster for emptying a table."),
 q(I,"What does the UNIQUE constraint do?","Prevents duplicate values in a column",["Makes the column the primary key","Sorts the column","Allows only one row"],"Unlike a primary key, a table can have many UNIQUE columns."),
 q(I,"What does ACID stand for in databases?","Atomicity, Consistency, Isolation, Durability",["Access, Control, Index, Data","Atomicity, Concurrency, Integrity, Data","Accuracy, Consistency, Integrity, Durability"],"These are the properties of a reliable transaction."),
 q(A,"A table is in First Normal Form when:","Every column holds a single atomic value and rows are unique",["It has no primary key","It has only one column","It has no foreign keys"],"No repeating groups or lists in one cell."),
 q(A,"What problem does normalisation mainly reduce?","Data duplication and update anomalies",["Slow typing","The number of tables to zero","The need for keys"],"Facts are stored in one place."),
 q(A,"What does COMMIT do in a transaction?","Makes all changes since the transaction began permanent",["Undoes all changes","Starts a new table","Locks the database forever"],"ROLLBACK undoes the changes instead."),
]),
]

from bank_sql2 import SECTIONS2
SECTIONS = SECTIONS + SECTIONS2
