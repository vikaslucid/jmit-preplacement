## How to use this handout
This is a quick revision sheet for GATE Computer Science, not a full course. Use it to find your weak subjects, then study those from a standard textbook and solve previous years' GATE papers. Always read the official GATE information brochure for the current exam pattern, syllabus and dates.

## About the exam
- The CS paper has General Aptitude plus Engineering Mathematics plus the core CS subjects.
- Question types: multiple choice (MCQ), multiple select (MSQ) and numerical answer type (NAT, where you type a number and there are no options).
- MCQs carry negative marking. NAT and MSQ questions do not carry negative marking for wrong answers. Confirm the details in the current brochure.
- Start with the subjects that carry the most marks and that you are strongest in. Solve at least 10 previous papers under timed conditions.

## Digital logic
- NAND and NOR are universal gates. A function of n variables has 2^n minterms.
- Half adder: sum = A XOR B, carry = A AND B. Full adder adds a carry-in.
- A 2^n-to-1 multiplexer needs n select lines.
- Two's complement of an n-bit number: invert the bits and add 1. The range is -2^(n-1) to 2^(n-1) - 1.

## Computer organization
- Memory hierarchy: registers, cache, main memory, disk (faster and smaller at the top).
- Direct-mapped cache: line = block number mod number of lines.
- Pipeline with k stages and n instructions (no stalls): k + n - 1 cycles. Speedup tends towards k.
- Effective access time = hit ratio x cache time + miss ratio x (cache time + memory time), when memory is accessed after the miss is known.
- Address bits for a memory of size 2^b bytes: b bits.

## Operating systems
- Scheduling: FCFS, SJF, SRTF, round robin, priority. Know how to draw a Gantt chart and compute waiting and turnaround time.
- Deadlock needs four conditions together: mutual exclusion, hold and wait, no pre-emption, circular wait.
- Page replacement: FIFO, LRU, optimal. FIFO can show Belady's anomaly.
- Page table size: number of entries = 2^(address bits - offset bits).
- Synchronisation: semaphores, mutex, the producer-consumer and readers-writers problems.

## DBMS
- Keys: super key, candidate key, primary key, foreign key. Find keys by computing attribute closure.
- Normal forms: 1NF (atomic values), 2NF (no partial dependency), 3NF (no transitive dependency), BCNF (every determinant is a key).
- Transactions: ACID. A schedule is conflict serializable if its precedence graph has no cycle.
- SQL: joins, group by, having, nested queries. Relational algebra: select, project, join, union, difference, Cartesian product.

## Computer networks
- OSI has 7 layers. TCP/IP has 4. TCP is reliable and connection-oriented (three-way handshake: SYN, SYN-ACK, ACK). UDP is connectionless.
- Subnetting: a /n network has 2^(32 - n) addresses, and 2^(32 - n) - 2 usable hosts.
- Know sliding window protocols, TCP congestion control, routing (distance vector, link state), and the roles of DNS, HTTP and ARP.

## Theory of computation
- Regular languages: DFA, NFA, regular expressions. Context-free: PDA, CFG. Then context-sensitive and recursively enumerable (Turing machines).
- The pumping lemma proves a language is NOT regular (or not context-free for its CFL version).
- Regular is a subset of context-free, which is a subset of decidable languages. The halting problem is undecidable.

## Compiler design
- Phases: lexical analysis, syntax analysis, semantic analysis, intermediate code, optimisation, code generation.
- Top-down parsers: LL(1). Bottom-up parsers: SLR, LALR, canonical LR. CLR(1) is the most powerful of the three LR types.
- Know how to compute FIRST and FOLLOW sets and build a parsing table.

## Algorithms and data structures
- Asymptotic notation and recurrences. Master theorem: T(n) = aT(n/b) + f(n).
- Sorting: merge sort O(n log n) always. Quicksort O(n log n) on average, O(n^2) worst case. Heap sort O(n log n).
- Graph algorithms: BFS, DFS, Dijkstra (no negative edges), Bellman-Ford, Prim and Kruskal (minimum spanning trees).
- A tree of height h (root at height 0) has at most 2^(h+1) - 1 nodes. A spanning tree of n vertices has n - 1 edges. K_n has n(n - 1)/2 edges.
- Dynamic programming and greedy methods: practise the classic problems (knapsack, LCS, matrix chain, activity selection).

## Discrete mathematics and probability
- Counting: permutations n!, combinations C(n, r) = n! / (r! (n - r)!), inclusion-exclusion.
- A set of n elements has 2^n subsets. Relations on an n-element set: 2^(n x n).
- Probability: P(A or B) = P(A) + P(B) - P(A and B). Conditional probability and Bayes' theorem.
- Graph theory: the sum of degrees = 2 x number of edges. Know trees, connectivity, planarity and colouring.

## Engineering mathematics
- Linear algebra: determinant, rank, eigenvalues. The sum of eigenvalues = trace, and the product = determinant.
- Calculus: limits, derivatives, definite integrals, maxima and minima.
- Know the basics of mean, median, variance and the normal and binomial distributions.

## Study plan
- Weeks 1 to 8: one subject per week from a standard textbook, with notes.
- Weeks 9 to 12: solve previous years' papers subject by subject.
- Last month: full-length timed mock tests, and revise your notes and the questions you got wrong.
