from qlib import B, I, A, q
S = ("CREATE TABLE students (id INT, name TEXT, marks INT, city TEXT);\n"
     "INSERT INTO students VALUES (1,'Asha',80,'Delhi'),(2,'Ravi',60,'Pune'),(3,'Meena',90,'Delhi'),(4,'Karan',60,NULL);\n")
J = ("CREATE TABLE dept (id INT, dname TEXT);\nCREATE TABLE emp (id INT, name TEXT, did INT);\n"
     "INSERT INTO dept VALUES (1,'IT'),(2,'HR'),(3,'Sales');\n"
     "INSERT INTO emp VALUES (1,'Asha',1),(2,'Ravi',1),(3,'Meena',2),(4,'Karan',NULL);\n")
def s(x): return S + x
def j(x): return J + x
SECTIONS2 = [
("sorting", "Sorting, LIMIT & Pattern Matching", [
 q(B,"Which clause sorts results?","ORDER BY",["SORT BY","GROUP BY","ARRANGE"],"ORDER BY marks DESC sorts from high to low."),
 q(B,"What does LIMIT 3 do?","Returns at most 3 rows",["Adds 3 rows","Deletes 3 rows","Sorts by 3 columns"],"Useful for top-N queries."),
 q(B,"Which wildcard in LIKE matches any number of characters?","%",["_","*","?"],"_ matches exactly one character."),
 q(I,"What is the result?","Meena",["Asha","Ravi","Karan"],"Highest marks first, one row.",s("SELECT name FROM students ORDER BY marks DESC LIMIT 1"),True),
 q(I,"What is the result?","Asha; Meena",["Meena; Asha","Asha","Ravi; Karan"],"The query keeps the Delhi students and sorts them by name.",s("SELECT name FROM students WHERE city = 'Delhi' ORDER BY name"),True),
 q(I,"What is the result?","Ravi",["Karan","Asha","Meena"],"'R___' means R followed by exactly three more characters, so it matches the four-letter name Ravi.",s("SELECT name FROM students WHERE name LIKE 'R___'"),True),
 q(A,"What is the result?","Karan; Ravi; Asha; Meena",["Ravi; Karan; Asha; Meena","Asha; Meena; Ravi; Karan","Meena; Asha; Ravi; Karan"],"Sorted by marks ascending, ties by name ascending.",s("SELECT name FROM students ORDER BY marks, name"),True),
 q(A,"What is the result?","Asha",["Meena","Ravi","Karan"],"LIMIT 1 OFFSET 1 skips the first row. Marks descending: Meena, Asha, ...",s("SELECT name FROM students ORDER BY marks DESC LIMIT 1 OFFSET 1"),True),
 q(A,"What is the result?","3",["4","2","1"],"BETWEEN is inclusive on both ends.",s("SELECT COUNT(*) FROM students WHERE marks BETWEEN 60 AND 80"),True),
]),
("sets", "Set Operations & More Joins", [
 q(B,"Which operator combines results of two queries and removes duplicates?","UNION",["JOIN","MERGE","APPEND"],"UNION ALL keeps duplicates."),
 q(B,"Which join returns every combination of rows?","CROSS JOIN",["INNER JOIN","LEFT JOIN","SELF JOIN"],"No condition is used."),
 q(B,"What is an alias used for?","Giving a table or column a temporary name",["Deleting a column","Sorting rows","Creating a key"],"SELECT name AS student_name"),
 q(I,"What is the result?","1; 2; 3",["1; 2; 2; 3","1; 2","2"],"UNION removes the duplicate 2.",s("SELECT 1 UNION SELECT 2 UNION SELECT 2 UNION SELECT 3"),True),
 q(I,"What is the result?","4",["3","2","1"],"UNION ALL keeps duplicates.",s("SELECT COUNT(*) FROM (SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 2 UNION ALL SELECT 3)"),True),
 q(I,"What is the result?","Asha,IT; Ravi,IT; Meena,HR",["Asha,IT","Meena,HR","Asha,IT; Ravi,IT; Meena,HR; Karan,NULL"],"The JOIN keeps matching rows only.",j("SELECT e.name, d.dname FROM emp e JOIN dept d ON e.did = d.id ORDER BY e.id"),True),
 q(A,"What is the result?","Karan",["Asha","Sales","Nothing"],"Employees with no department: left join and check for NULL.",j("SELECT e.name FROM emp e LEFT JOIN dept d ON e.did = d.id WHERE d.id IS NULL"),True),
 q(A,"What is the result?","Meena",["Asha","Ravi","Karan"],"INTERSECT keeps rows in both queries.",s("SELECT name FROM students WHERE marks > 70 INTERSECT SELECT name FROM students WHERE marks > 85"),True),
 q(A,"What is the result?","Asha",["Meena","Ravi","Asha; Meena"],"EXCEPT removes rows that appear in the second query.",s("SELECT name FROM students WHERE marks > 70 EXCEPT SELECT name FROM students WHERE marks > 85"),True),
]),
("case", "CASE & Built-in Functions", [
 q(B,"Which expression writes if-then-else logic in SQL?","CASE",["IFELSE","SWITCH","WHEN only"],"CASE WHEN ... THEN ... ELSE ... END"),
 q(B,"Which function returns the length of a string?","LENGTH() (LEN() in some databases)",["SIZE()","COUNT()","CHARS()"],"Names vary slightly between databases."),
 q(B,"Which function rounds a number?","ROUND()",["FLOOR only","CEIL only","TRIM()"],"ROUND(3.14159, 2) gives 3.14."),
 q(I,"What is the result?","Asha,Pass; Ravi,Pass; Meena,Pass; Karan,Pass",["Asha,Fail","Ravi,Fail","Karan,Fail"],"All marks are 60 or above.",s("SELECT name, CASE WHEN marks >= 40 THEN 'Pass' ELSE 'Fail' END FROM students ORDER BY id"),True),
 q(I,"What is the result?","ASHA",["asha","Asha","Error"],"UPPER changes the text to capital letters.",s("SELECT UPPER(name) FROM students WHERE id = 1"),True),
 q(I,"What is the result?","4",["5","6","Error"],"LENGTH counts the characters in Asha: 4.",s("SELECT LENGTH(name) FROM students WHERE id = 1"),True),
 q(A,"What is the result?","A; B; A+; B",["A+; A; B; B","A; A; B; B","B; B; A; A+"],"Rows come in id order: Asha 80 is A, Ravi 60 is B, Meena 90 is A+, Karan 60 is B. CASE checks conditions from top to bottom.",s("SELECT CASE WHEN marks >= 90 THEN 'A+' WHEN marks >= 75 THEN 'A' ELSE 'B' END FROM students ORDER BY id"),True),
 q(A,"What is the result?","3",["4","2","Error"],"COUNT(CASE ...) counts rows where the condition is true (others are NULL).",s("SELECT COUNT(CASE WHEN marks >= 60 AND city IS NOT NULL THEN 1 END) FROM students"),True),
 q(A,"What is the result?","Asha",["As","sha","Error"],"SUBSTR(text, start, length) starts at position 1.",s("SELECT SUBSTR(name, 1, 4) FROM students WHERE id = 1"),True),
]),
("dml", "INSERT, UPDATE & DELETE", [
 q(B,"Which statement changes existing rows?","UPDATE",["MODIFY","CHANGE","ALTER ROW"],"UPDATE t SET col = value WHERE ..."),
 q(B,"Which statement removes rows?","DELETE",["DROP ROW","REMOVE","ERASE"],"DELETE FROM t WHERE ..."),
 q(B,"What happens if you run UPDATE without a WHERE clause?","Every row is updated",["Nothing","Only the first row","An error always"],"Always check the WHERE clause."),
 q(I,"What is the result?","100",["80","0","NULL"],"After the update, Asha has 100 marks.",s("UPDATE students SET marks = 100 WHERE id = 1;\nSELECT marks FROM students WHERE id = 1"),True),
 q(I,"What is the result?","3",["4","5","1"],"One row is deleted.",s("DELETE FROM students WHERE id = 2;\nSELECT COUNT(*) FROM students"),True),
 q(I,"What is the result?","5",["4","6","1"],"One row is inserted.",s("INSERT INTO students VALUES (5, 'Neha', 70, 'Delhi');\nSELECT COUNT(*) FROM students"),True),
 q(A,"What is the result?","Meena,95; Asha,85",["Asha,80; Meena,90","Meena,90; Asha,80","Asha,85"],"UPDATE can use an expression and a WHERE condition.",s("UPDATE students SET marks = marks + 5 WHERE city = 'Delhi';\nSELECT name, marks FROM students WHERE city = 'Delhi' ORDER BY marks DESC"),True),
 q(A,"What is the difference between DELETE and DROP?","DELETE removes rows; DROP removes the whole table",["They are the same","DROP removes rows only","DELETE removes the table"],"TRUNCATE empties a table."),
 q(A,"What does ALTER TABLE do?","Changes a table's structure, like adding a column",["Changes one row","Deletes data only","Renames a database user"],"ALTER TABLE t ADD COLUMN x INT"),
]),
("views", "Views, Indexes & Transactions", [
 q(B,"What is a view?","A saved query that works like a virtual table",["A copy of a table","An index","A backup"],"CREATE VIEW v AS SELECT ..."),
 q(B,"What is an index used for?","Speeding up searches on a column",["Storing backups","Encrypting data","Sorting the screen"],"The cost is extra space and slower writes."),
 q(B,"What does ROLLBACK do?","Undoes changes since the transaction began",["Saves changes","Deletes the table","Locks the table"],"COMMIT saves them."),
 q(I,"Why use a view?","To simplify complex queries and limit what users can see",["To make tables bigger","To delete data","To speed up the hardware"],"Views hide columns and complexity."),
 q(I,"Which key uniquely identifies a row?","Primary key",["Foreign key only","Alias","Index only"],"It must be unique and not NULL."),
 q(I,"What is a foreign key?","A column that refers to the primary key of another table",["A key that is always unique","A secret password","An index on text"],"It links related tables."),
 q(A,"Which ACID property means a transaction is all-or-nothing?","Atomicity",["Consistency","Isolation","Durability"],"If any step fails, everything is undone."),
 q(A,"What is a deadlock?","Two transactions wait for each other's locks forever",["A table that cannot be dropped","A slow query","A forgotten password"],"The database detects it and cancels one transaction."),
 q(A,"Why can too many indexes hurt performance?","Every insert and update must also update the indexes",["Indexes delete data","They block SELECT","They change results"],"Add indexes only where searches need them."),
]),
("puzzles", "SQL Interview Puzzles", [
 q(B,"Which function counts rows in a group?","COUNT",["TOTAL","ROWS","LEN"],"COUNT(*) with GROUP BY."),
 q(B,"Which clause removes duplicate rows from output?","DISTINCT",["UNIQUE","UNION ALL","ONLY"],"SELECT DISTINCT city."),
 q(B,"How do you test for NULL?","IS NULL",["= NULL","== NULL","EQUALS NULL"],"NULL is not equal to anything, even NULL."),
 q(I,"What is the result?","2",["3","4","1"],"COUNT(DISTINCT city) ignores NULL and duplicates: Delhi and Pune.",s("SELECT COUNT(DISTINCT city) FROM students"),True),
 q(I,"What is the result?","60,2",["60,1","90,1","80,2"],"Group by marks, keep groups with more than one row.",s("SELECT marks, COUNT(*) FROM students GROUP BY marks HAVING COUNT(*) > 1"),True),
 q(I,"What is the result?","0",["1","NULL","4"],"= NULL is never true, so no rows match.",s("SELECT COUNT(*) FROM students WHERE city = NULL"),True),
 q(A,"What is the result?","80",["90","60","Nothing"],"Second highest marks using a subquery.",s("SELECT MAX(marks) FROM students WHERE marks < (SELECT MAX(marks) FROM students)"),True),
 q(A,"What is the result?","Asha",["Meena","Ravi","Nothing"],"The second highest using ORDER BY with OFFSET.",s("SELECT name FROM students ORDER BY marks DESC LIMIT 1 OFFSET 1"),True),
 q(A,"What is the result?","60",["80","90","NULL"],"Find duplicates: marks that appear more than once.",s("SELECT marks FROM students GROUP BY marks HAVING COUNT(*) > 1"),True),
]),
]
