-- ──────────────────────────────────────────────────────────────
--  V3__question_bank.sql
--  Milestone: V0.3 – Initial Curated Question Bank (60 MCQs)
--
--  NOTE: This is an initial curated dataset for V1/V0.3 MVP,
--  not an industry-validated psychometric assessment.
-- ──────────────────────────────────────────────────────────────

-- ── 1. Skills (10 skills) ─────────────────────────────────────
INSERT INTO skills (id, name, category) VALUES
('22222222-2222-2222-2222-222222222201', 'Java', 'Backend'),
('22222222-2222-2222-2222-222222222202', 'JavaScript', 'Frontend'),
('22222222-2222-2222-2222-222222222203', 'HTML/CSS', 'Frontend'),
('22222222-2222-2222-2222-222222222204', 'REST', 'Architecture & APIs'),
('22222222-2222-2222-2222-222222222205', 'SQL', 'Databases'),
('22222222-2222-2222-2222-222222222206', 'Python', 'Programming'),
('22222222-2222-2222-2222-222222222207', 'Statistics', 'Mathematics'),
('22222222-2222-2222-2222-222222222208', 'Machine Learning', 'AI/ML'),
('22222222-2222-2222-2222-222222222209', 'Data Visualization', 'Analytics'),
('22222222-2222-2222-2222-222222222210', 'Git', 'Engineering Foundations');

-- ── 2. Career Roles (3 domains) ───────────────────────────────
INSERT INTO career_roles (id, name, description) VALUES
('11111111-1111-1111-1111-111111111101', 'Full Stack Developer',
 'Builds end-to-end web applications spanning backend APIs, relational databases, and modern browser interfaces.'),
('11111111-1111-1111-1111-111111111102', 'AI/ML Engineer',
 'Designs, trains, and evaluates machine learning pipelines using Python, statistical modeling, and structured data.'),
('11111111-1111-1111-1111-111111111103', 'Data Analyst',
 'Transforms relational datasets into actionable insights using SQL, statistical analysis, Python, and clear visualizations.');

-- ── 3. Role-Skill Matrix (weights sum to 100 per role) ────────
INSERT INTO role_skills (role_id, skill_id, required_level, weight) VALUES
-- Full Stack Developer (100)
('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222201', 75.00, 25.00),
('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222202', 75.00, 25.00),
('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222203', 70.00, 15.00),
('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222204', 70.00, 15.00),
('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222205', 70.00, 10.00),
('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222210', 65.00, 10.00),
-- AI/ML Engineer (100)
('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222206', 80.00, 30.00),
('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222208', 75.00, 30.00),
('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222207', 70.00, 20.00),
('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222205', 65.00, 10.00),
('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222210', 65.00, 10.00),
-- Data Analyst (100)
('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222205', 80.00, 30.00),
('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222207', 75.00, 25.00),
('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222206', 70.00, 20.00),
('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222209', 70.00, 20.00),
('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222210', 60.00,  5.00);

-- ── 4. Curated Question Bank (60 MCQs: 6 per skill) ───────────

-- === Skill 1: Java ===
INSERT INTO questions (id, skill_id, difficulty, prompt, options, correct_option_id, explanation, active) VALUES
('33333333-0001-0001-0001-000000000001', '22222222-2222-2222-2222-222222222201', 'EASY',
 'Which Java keyword prevents a class from being subclassed?',
 '[{"id":"a","text":"static"},{"id":"b","text":"final"},{"id":"c","text":"abstract"},{"id":"d","text":"sealed"}]'::jsonb,
 'b', 'Declaring a class as final prevents any other class from extending it.', TRUE),

('33333333-0001-0001-0001-000000000002', '22222222-2222-2222-2222-222222222201', 'EASY',
 'What is the time complexity of looking up a key in a well-distributed Java HashMap?',
 '[{"id":"a","text":"O(1) average"},{"id":"b","text":"O(log n) worst and average"},{"id":"c","text":"O(n) average"},{"id":"d","text":"O(n log n)"}]'::jsonb,
 'a', 'HashMap uses hashing with buckets, giving O(1) average-case get/put operations.', TRUE),

('33333333-0001-0001-0001-000000000003', '22222222-2222-2222-2222-222222222201', 'MEDIUM',
 'Why must two Java objects that are equal according to equals() return the same hashCode()?',
 '[{"id":"a","text":"So the JVM can garbage-collect them together"},{"id":"b","text":"So hash-based collections like HashMap and HashSet locate keys in the same bucket"},{"id":"c","text":"So Comparable.compareTo() compiles without errors"},{"id":"d","text":"Because String.intern() requires identical hash codes"}]'::jsonb,
 'b', 'HashMap and HashSet use hashCode() to pick the bucket before calling equals() to match the key.', TRUE),

('33333333-0001-0001-0001-000000000004', '22222222-2222-2222-2222-222222222201', 'MEDIUM',
 'In Spring Boot, what does @Transactional roll back by default when an exception is thrown?',
 '[{"id":"a","text":"All checked and unchecked exceptions"},{"id":"b","text":"Only unchecked (RuntimeException) and Error"},{"id":"c","text":"Only SQLException"},{"id":"d","text":"Only checked exceptions"}]'::jsonb,
 'b', 'Spring @Transactional rolls back on RuntimeException and Error by default unless rollbackFor is specified.', TRUE),

('33333333-0001-0001-0001-000000000005', '22222222-2222-2222-2222-222222222201', 'HARD',
 'What happens if a Java record has a List field passed to its canonical constructor without a defensive copy?',
 '[{"id":"a","text":"The compiler automatically deep-copies the List"},{"id":"b","text":"The record reference is final, but callers can still mutate the underlying List"},{"id":"c","text":"Java throws UnsupportedOperationException at runtime"},{"id":"d","text":"Records cannot hold generic collection types"}]'::jsonb,
 'b', 'Records are shallowly immutable; a compact constructor should copy mutable collections with List.copyOf().', TRUE),

('33333333-0001-0001-0001-000000000006', '22222222-2222-2222-2222-222222222201', 'HARD',
 'Which problem does the JPA N+1 query issue refer to?',
 '[{"id":"a","text":"Running 1 query for N parent rows followed by N separate queries for each child association"},{"id":"b","text":"Creating N+1 database connections per HTTP request"},{"id":"c","text":"Inserting N+1 rows when a transaction rolls back"},{"id":"d","text":"Returning N+1 JSON fields from a REST controller"}]'::jsonb,
 'a', 'Lazy-loading a collection across N parent entities triggers 1 parent query plus N child queries unless fetched together.', TRUE),

-- === Skill 2: JavaScript ===
('33333333-0002-0001-0001-000000000001', '22222222-2222-2222-2222-222222222202', 'EASY',
 'What is the difference between === and == in JavaScript?',
 '[{"id":"a","text":"=== performs strict comparison without type coercion; == coerces types"},{"id":"b","text":"== is faster than ==="},{"id":"c","text":"=== compares object references deeply"},{"id":"d","text":"There is no difference for strings and numbers"}]'::jsonb,
 'a', 'Strict equality (===) checks both value and type without implicit type conversion.', TRUE),

('33333333-0002-0001-0001-000000000002', '22222222-2222-2222-2222-222222222202', 'EASY',
 'Which array method creates a new array by transforming every element without mutating the original?',
 '[{"id":"a","text":"forEach()"},{"id":"b","text":"splice()"},{"id":"c","text":"map()"},{"id":"d","text":"push()"}]'::jsonb,
 'c', 'Array.prototype.map() returns a new array of the same length with each element transformed.', TRUE),

('33333333-0002-0001-0001-000000000003', '22222222-2222-2222-2222-222222222202', 'MEDIUM',
 'In the JavaScript event loop, which queue runs before the next macrotask (such as setTimeout)?',
 '[{"id":"a","text":"The animation frame queue only"},{"id":"b","text":"The microtask queue (e.g., resolved Promise callbacks)"},{"id":"c","text":"The Web Worker queue"},{"id":"d","text":"The DOM layout queue"}]'::jsonb,
 'b', 'Microtasks (Promise.then/catch/finally, queueMicrotask) are drained completely after the call stack clears before macrotasks.', TRUE),

('33333333-0002-0001-0001-000000000004', '22222222-2222-2222-2222-222222222202', 'MEDIUM',
 'What is a closure in JavaScript?',
 '[{"id":"a","text":"A syntax error when a curly brace is missing"},{"id":"b","text":"A function bundled together with references to its surrounding lexical scope"},{"id":"c","text":"A class that cannot be instantiated"},{"id":"d","text":"A way to freeze an object with Object.freeze()"}]'::jsonb,
 'b', 'A closure lets an inner function retain access to variables from its outer lexical scope even after the outer function returns.', TRUE),

('33333333-0002-0001-0001-000000000005', '22222222-2222-2222-2222-222222222202', 'HARD',
 'Why does storing a JWT in browser localStorage increase XSS risk compared to keeping it in memory?',
 '[{"id":"a","text":"localStorage is automatically sent with every cross-site image request"},{"id":"b","text":"Any injected JavaScript can read localStorage directly across sessions"},{"id":"c","text":"localStorage strips the JWT signature"},{"id":"d","text":"localStorage is readable by other domains via CORS"}]'::jsonb,
 'b', 'Any XSS script can call localStorage.getItem(), whereas in-memory tokens are not persisted on disk and are harder to harvest.', TRUE),

('33333333-0002-0001-0001-000000000006', '22222222-2222-2222-2222-222222222202', 'HARD',
 'When using fetch() in JavaScript, when does the returned Promise reject?',
 '[{"id":"a","text":"On any HTTP 4xx or 5xx status code"},{"id":"b","text":"Only on network failures or aborted requests, not HTTP error statuses"},{"id":"c","text":"Whenever the response body is empty"},{"id":"d","text":"Whenever Content-Type is not application/json"}]'::jsonb,
 'b', 'fetch() resolves on HTTP 404 or 500 with response.ok === false; it only rejects on network errors or aborts.', TRUE),

-- === Skill 3: HTML/CSS ===
('33333333-0003-0001-0001-000000000001', '22222222-2222-2222-2222-222222222203', 'EASY',
 'Which HTML element is most appropriate for the primary navigation links of a page?',
 '[{"id":"a","text":"<div class=\"nav\">"},{"id":"b","text":"<nav>"},{"id":"c","text":"<section>"},{"id":"d","text":"<aside>"}]'::jsonb,
 'b', 'The semantic <nav> element communicates navigation landmarks to browsers and screen readers.', TRUE),

('33333333-0003-0001-0001-000000000002', '22222222-2222-2222-2222-222222222203', 'EASY',
 'In CSS Flexbox, which property aligns flex items along the cross axis?',
 '[{"id":"a","text":"justify-content"},{"id":"b","text":"align-items"},{"id":"c","text":"flex-direction"},{"id":"d","text":"order"}]'::jsonb,
 'b', 'justify-content aligns along the main axis, while align-items aligns along the cross axis.', TRUE),

('33333333-0003-0001-0001-000000000003', '22222222-2222-2222-2222-222222222203', 'MEDIUM',
 'How does box-sizing: border-box change element sizing in CSS?',
 '[{"id":"a","text":"Padding and border are included inside the declared width and height"},{"id":"b","text":"Margins are included inside the declared width and height"},{"id":"c","text":"The element ignores min-width and max-width"},{"id":"d","text":"Borders become invisible"}]'::jsonb,
 'a', 'With border-box, width and height include content, padding, and border, making responsive layouts predictable.', TRUE),

('33333333-0003-0001-0001-000000000004', '22222222-2222-2222-2222-222222222203', 'MEDIUM',
 'Why should a form input have an associated <label for="..."> element?',
 '[{"id":"a","text":"It encrypts the input value before submission"},{"id":"b","text":"Screen readers announce the label and clicking the label focuses the input"},{"id":"c","text":"It prevents browser autofill"},{"id":"d","text":"It automatically trims whitespace"}]'::jsonb,
 'b', 'Explicit label-to-input association improves both accessibility (assistive tech) and usability (larger click target).', TRUE),

('33333333-0003-0001-0001-000000000005', '22222222-2222-2222-2222-222222222203', 'HARD',
 'Which CSS selector has the highest specificity?',
 '[{"id":"a","text":"div.card > p.title"},{"id":"b","text":"#main-header .nav-link"},{"id":"c","text":"header nav ul li a:hover"},{"id":"d","text":"[data-state=\"active\"].btn"}]'::jsonb,
 'b', 'An ID selector (#main-header) contributes (1,0,0), which outranks any number of class, attribute, or element selectors.', TRUE),

('33333333-0003-0001-0001-000000000006', '22222222-2222-2222-2222-222222222203', 'HARD',
 'What is the advantage of CSS Grid over Flexbox when designing a two-dimensional dashboard layout?',
 '[{"id":"a","text":"Grid can align items across both rows and columns simultaneously"},{"id":"b","text":"Grid does not require media queries for anything"},{"id":"c","text":"Flexbox cannot wrap items onto new lines"},{"id":"d","text":"Grid works without a parent container"}]'::jsonb,
 'a', 'CSS Grid is two-dimensional (rows and columns together), whereas Flexbox is primarily one-dimensional per axis.', TRUE),

-- === Skill 4: REST ===
('33333333-0004-0001-0001-000000000001', '22222222-2222-2222-2222-222222222204', 'EASY',
 'Which HTTP status code is most appropriate when a POST request creates a new resource?',
 '[{"id":"a","text":"200 OK"},{"id":"b","text":"201 Created"},{"id":"c","text":"204 No Content"},{"id":"d","text":"302 Found"}]'::jsonb,
 'b', '201 Created indicates that the request succeeded and a new resource was created.', TRUE),

('33333333-0004-0001-0001-000000000002', '22222222-2222-2222-2222-222222222204', 'EASY',
 'Which HTTP method is defined as safe and idempotent for retrieving a resource without modifying state?',
 '[{"id":"a","text":"POST"},{"id":"b","text":"GET"},{"id":"c","text":"PATCH"},{"id":"d","text":"DELETE"}]'::jsonb,
 'b', 'GET is both safe (no state mutation) and idempotent.', TRUE),

('33333333-0004-0001-0001-000000000003', '22222222-2222-2222-2222-222222222204', 'MEDIUM',
 'What is the semantic difference between HTTP 401 Unauthorized and HTTP 403 Forbidden?',
 '[{"id":"a","text":"401 means missing or invalid authentication; 403 means authenticated but not permitted"},{"id":"b","text":"403 means invalid JSON; 401 means server timeout"},{"id":"c","text":"401 is for POST; 403 is for GET"},{"id":"d","text":"They are interchangeable in REST APIs"}]'::jsonb,
 'a', '401 indicates missing/invalid credentials; 403 indicates the caller is known but lacks authorization for the action.', TRUE),

('33333333-0004-0001-0001-000000000004', '22222222-2222-2222-2222-222222222204', 'MEDIUM',
 'Why should a REST API return DTOs rather than JPA persistence entities directly?',
 '[{"id":"a","text":"JPA entities cannot be serialized to JSON"},{"id":"b","text":"DTOs decouple the API contract from DB schema and prevent leaking sensitive fields like passwordHash"},{"id":"c","text":"DTOs bypass Spring Security filters"},{"id":"d","text":"DTOs eliminate the need for database indexes"}]'::jsonb,
 'b', 'DTOs protect internal schema evolution, avoid lazy-loading serialization issues, and prevent accidental field exposure.', TRUE),

('33333333-0004-0001-0001-000000000005', '22222222-2222-2222-2222-222222222204', 'HARD',
 'During a browser CORS preflight (OPTIONS), why must a server never combine Access-Control-Allow-Origin: * with Access-Control-Allow-Credentials: true?',
 '[{"id":"a","text":"It slows down DNS resolution"},{"id":"b","text":"Browsers reject wildcard origins when credentials are allowed to prevent arbitrary sites reading authenticated responses"},{"id":"c","text":"HTTP/2 forbids OPTIONS requests"},{"id":"d","text":"Spring Boot disables JSON parsing when both are set"}]'::jsonb,
 'b', 'The Fetch/CORS specification forbids wildcard * with credentials=true; exact trusted origins must be listed.', TRUE),

('33333333-0004-0001-0001-000000000006', '22222222-2222-2222-2222-222222222204', 'HARD',
 'What HTTP status code best represents trying to submit an already-submitted assessment attempt?',
 '[{"id":"a","text":"400 Bad Request"},{"id":"b","text":"409 Conflict"},{"id":"c","text":"404 Not Found"},{"id":"d","text":"500 Internal Server Error"}]'::jsonb,
 'b', '409 Conflict signals that the request cannot be completed due to a conflict with the current state of the resource.', TRUE),

-- === Skill 5: SQL ===
('33333333-0005-0001-0001-000000000001', '22222222-2222-2222-2222-222222222205', 'EASY',
 'Which SQL clause filters rows after GROUP BY aggregation has been computed?',
 '[{"id":"a","text":"WHERE"},{"id":"b","text":"HAVING"},{"id":"c","text":"ORDER BY"},{"id":"d","text":"DISTINCT"}]'::jsonb,
 'b', 'WHERE filters individual rows before grouping; HAVING filters groups after aggregation.', TRUE),

('33333333-0005-0001-0001-000000000002', '22222222-2222-2222-2222-222222222205', 'EASY',
 'What does a LEFT JOIN return when there is no matching row in the right table?',
 '[{"id":"a","text":"The left row is omitted from the result"},{"id":"b","text":"The left row is kept with NULL values for the right table columns"},{"id":"c","text":"PostgreSQL raises a foreign key error"},{"id":"d","text":"It duplicates the previous matching row"}]'::jsonb,
 'b', 'LEFT JOIN preserves all rows from the left table and fills unmatched right-side columns with NULL.', TRUE),

('33333333-0005-0001-0001-000000000003', '22222222-2222-2222-2222-222222222205', 'MEDIUM',
 'Why is a composite index on (user_id, submitted_at DESC) useful for fetching a student''s latest assessment?',
 '[{"id":"a","text":"It encrypts the submitted_at column"},{"id":"b","text":"It lets PostgreSQL locate a user''s rows and read them already sorted by newest first"},{"id":"c","text":"It automatically deletes old attempts"},{"id":"d","text":"It replaces the primary key constraint"}]'::jsonb,
 'b', 'Filtering by user_id and ordering by submitted_at DESC matches the B-tree index prefix and sort order directly.', TRUE),

('33333333-0005-0001-0001-000000000004', '22222222-2222-2222-2222-222222222205', 'MEDIUM',
 'What does a FOREIGN KEY constraint with ON DELETE RESTRICT enforce?',
 '[{"id":"a","text":"Deleting the parent row automatically deletes all child rows"},{"id":"b","text":"Deleting a referenced parent row is blocked while child rows still reference it"},{"id":"c","text":"Child foreign keys are set to NULL on delete"},{"id":"d","text":"Duplicate parent IDs are allowed"}]'::jsonb,
 'b', 'ON DELETE RESTRICT prevents accidental deletion of catalogue/reference rows that are still used by historical records.', TRUE),

('33333333-0005-0001-0001-000000000005', '22222222-2222-2222-2222-222222222205', 'HARD',
 'What is the purpose of SELECT ... FOR UPDATE inside a database transaction?',
 '[{"id":"a","text":"It caches the query result in browser memory"},{"id":"b","text":"It acquires row-level locks on selected rows until commit/rollback to prevent concurrent race conditions"},{"id":"c","text":"It skips all CHECK constraints"},{"id":"d","text":"It forces a full table scan"}]'::jsonb,
 'b', 'SELECT FOR UPDATE (pessimistic write lock) serializes concurrent updates on the same attempt row.', TRUE),

('33333333-0005-0001-0001-000000000006', '22222222-2222-2222-2222-222222222205', 'HARD',
 'In SQL window functions, how does RANK() differ from DENSE_RANK() on ties?',
 '[{"id":"a","text":"RANK() leaves gaps after ties (1, 1, 3); DENSE_RANK() does not (1, 1, 2)"},{"id":"b","text":"DENSE_RANK() leaves gaps after ties; RANK() does not"},{"id":"c","text":"RANK() requires GROUP BY"},{"id":"d","text":"They are identical in PostgreSQL"}]'::jsonb,
 'a', 'RANK() skips numbers equal to the tie count, whereas DENSE_RANK() assigns consecutive integers.', TRUE),

-- === Skill 6: Python ===
('33333333-0006-0001-0001-000000000001', '22222222-2222-2222-2222-222222222206', 'EASY',
 'Which Python data structure stores unique elements with O(1) average membership testing?',
 '[{"id":"a","text":"list"},{"id":"b","text":"tuple"},{"id":"c","text":"set"},{"id":"d","text":"deque"}]'::jsonb,
 'c', 'Python sets are hash-table backed, storing unique hashable items with O(1) average-case "in" checks.', TRUE),

('33333333-0006-0001-0001-000000000002', '22222222-2222-2222-2222-222222222206', 'EASY',
 'What is the primary difference between a Python list and a tuple?',
 '[{"id":"a","text":"Tuples are immutable; lists are mutable"},{"id":"b","text":"Lists cannot store strings"},{"id":"c","text":"Tuples are always sorted"},{"id":"d","text":"Lists cannot be nested"}]'::jsonb,
 'a', 'Lists can be modified in place (append/pop/assign), whereas tuples cannot be altered after creation.', TRUE),

('33333333-0006-0001-0001-000000000003', '22222222-2222-2222-2222-222222222206', 'MEDIUM',
 'Why is using a mutable default argument like def add_item(x, items=[]): a common Python bug?',
 '[{"id":"a","text":"Python forbids lists as function arguments"},{"id":"b","text":"Default argument values are evaluated once at function definition, so the same list is shared across calls"},{"id":"c","text":"It causes a SyntaxError in Python 3"},{"id":"d","text":"It converts the list into a set"}]'::jsonb,
 'b', 'Mutable defaults persist across invocations; the standard fix is defaulting to None and initializing inside the function.', TRUE),

('33333333-0006-0001-0001-000000000004', '22222222-2222-2222-2222-222222222206', 'MEDIUM',
 'In pandas, what does df.groupby("branch")["score"].mean() compute?',
 '[{"id":"a","text":"The median score across the entire DataFrame"},{"id":"b","text":"The mean score for each distinct branch"},{"id":"c","text":"A boolean mask of missing values"},{"id":"d","text":"The correlation matrix of all numeric columns"}]'::jsonb,
 'b', 'groupby("branch") partitions rows by branch, and .mean() computes the arithmetic average of score per group.', TRUE),

('33333333-0006-0001-0001-000000000005', '22222222-2222-2222-2222-222222222206', 'HARD',
 'What is the main memory advantage of a Python generator expression (x * 2 for x in data) over a list comprehension [x * 2 for x in data]?',
 '[{"id":"a","text":"Generators yield items lazily one at a time instead of materializing the full list in memory"},{"id":"b","text":"Generators automatically run across multiple CPU cores"},{"id":"c","text":"Generators allow O(1) random indexing by position"},{"id":"d","text":"Generators persist values to disk"}]'::jsonb,
 'a', 'Generators produce elements on demand, keeping memory usage O(1) for large streams.', TRUE),

('33333333-0006-0001-0001-000000000006', '22222222-2222-2222-2222-222222222206', 'HARD',
 'Why does vectorized NumPy computation typically outperform a pure Python for-loop over large numeric arrays?',
 '[{"id":"a","text":"NumPy stores typed contiguous arrays and executes loops in compiled C without per-element Python boxing overhead"},{"id":"b","text":"NumPy skips floating-point arithmetic"},{"id":"c","text":"Python for-loops cannot iterate over floats"},{"id":"d","text":"NumPy compiles Python into Java bytecode"}]'::jsonb,
 'a', 'Contiguous memory layout and C-level SIMD/vectorized loops avoid dynamic type checks on every iteration.', TRUE),

-- === Skill 7: Statistics ===
('33333333-0007-0001-0001-000000000001', '22222222-2222-2222-2222-222222222207', 'EASY',
 'Which measure of central tendency is least affected by extreme outliers?',
 '[{"id":"a","text":"Arithmetic mean"},{"id":"b","text":"Median"},{"id":"c","text":"Range"},{"id":"d","text":"Variance"}]'::jsonb,
 'b', 'The median depends only on the middle rank(s), making it robust against extreme outliers.', TRUE),

('33333333-0007-0001-0001-000000000002', '22222222-2222-2222-2222-222222222207', 'EASY',
 'What does a standard deviation of 0 for a dataset indicate?',
 '[{"id":"a","text":"The mean is 0"},{"id":"b","text":"Every value in the dataset is identical"},{"id":"c","text":"The dataset is normally distributed"},{"id":"d","text":"Half the values are negative"}]'::jsonb,
 'b', 'Zero standard deviation means zero spread around the mean—all observations are equal.', TRUE),

('33333333-0007-0001-0001-000000000003', '22222222-2222-2222-2222-222222222207', 'MEDIUM',
 'What does a p-value of 0.02 mean in classical hypothesis testing (assuming alpha = 0.05)?',
 '[{"id":"a","text":"There is a 2% probability that the null hypothesis is true"},{"id":"b","text":"Assuming the null hypothesis is true, observing data at least this extreme has probability 0.02"},{"id":"c","text":"The effect size is 2%"},{"id":"d","text":"98% of the sample matches the alternative hypothesis"}]'::jsonb,
 'b', 'A p-value is P(data as extreme or more | H0 is true), not the probability that H0 itself is true.', TRUE),

('33333333-0007-0001-0001-000000000004', '22222222-2222-2222-2222-222222222207', 'MEDIUM',
 'If two variables have a Pearson correlation coefficient r = 0, what can you conclude?',
 '[{"id":"a","text":"They are completely independent"},{"id":"b","text":"There is no linear relationship between them, though a non-linear relationship may still exist"},{"id":"c","text":"One variable causes the other"},{"id":"d","text":"Both variables have zero variance"}]'::jsonb,
 'b', 'Pearson r measures linear correlation only; strong non-linear patterns (e.g., y = x^2) can yield r = 0.', TRUE),

('33333333-0007-0001-0001-000000000005', '22222222-2222-2222-2222-222222222207', 'HARD',
 'What is Bayes'' Theorem used to compute?',
 '[{"id":"a","text":"The sample variance of a normal distribution"},{"id":"b","text":"The posterior probability of a hypothesis updated after observing new evidence"},{"id":"c","text":"The slope of an ordinary least squares line"},{"id":"d","text":"The interquartile range"}]'::jsonb,
 'b', 'Bayes'' theorem updates prior belief P(H) using likelihood P(E|H) and evidence P(E) to yield posterior P(H|E).', TRUE),

('33333333-0007-0001-0001-000000000006', '22222222-2222-2222-2222-222222222207', 'HARD',
 'Why can a statistically significant result (p < 0.01) still be practically unimportant?',
 '[{"id":"a","text":"Because p-values are always inaccurate"},{"id":"b","text":"With a very large sample size, even a tiny, negligible effect size can produce a very small p-value"},{"id":"c","text":"Because alpha should always be 0.50"},{"id":"d","text":"Because statistical significance implies causation"}]'::jsonb,
 'b', 'Statistical significance depends on sample size as well as effect size; always inspect effect size and confidence intervals.', TRUE),

-- === Skill 8: Machine Learning ===
('33333333-0008-0001-0001-000000000001', '22222222-2222-2222-2222-222222222208', 'EASY',
 'Why do we split data into separate training and test sets?',
 '[{"id":"a","text":"To reduce the number of features"},{"id":"b","text":"To evaluate how well the model generalizes to unseen data"},{"id":"c","text":"To make gradient descent converge in 1 step"},{"id":"d","text":"To eliminate missing values automatically"}]'::jsonb,
 'b', 'Testing on held-out data measures generalization rather than memorization of training examples.', TRUE),

('33333333-0008-0001-0001-000000000002', '22222222-2222-2222-2222-222222222208', 'EASY',
 'Which task is an example of supervised learning?',
 '[{"id":"a","text":"Grouping customers into clusters without labels"},{"id":"b","text":"Predicting house prices from labeled historical sales"},{"id":"c","text":"Reducing 100 features to 2 principal components"},{"id":"d","text":"Detecting anomalies with no labeled examples"}]'::jsonb,
 'b', 'Supervised learning trains on input-output pairs where ground-truth target labels are provided.', TRUE),

('33333333-0008-0001-0001-000000000003', '22222222-2222-2222-2222-222222222208', 'MEDIUM',
 'What is overfitting in a machine learning model?',
 '[{"id":"a","text":"The model performs poorly on both training and test sets"},{"id":"b","text":"The model fits noise in the training data, achieving high training accuracy but poor test generalization"},{"id":"c","text":"The dataset has too few columns"},{"id":"d","text":"The learning rate is set to 0"}]'::jsonb,
 'b', 'Overfitting occurs when model capacity captures training noise rather than the underlying signal.', TRUE),

('33333333-0008-0001-0001-000000000004', '22222222-2222-2222-2222-222222222208', 'MEDIUM',
 'Why is accuracy misleading on a dataset where 99% of transactions are legitimate and 1% are fraud?',
 '[{"id":"a","text":"A trivial model predicting all transactions as legitimate achieves 99% accuracy while catching 0% of fraud"},{"id":"b","text":"Accuracy cannot be computed for binary classification"},{"id":"c","text":"Precision is always equal to recall on imbalanced data"},{"id":"d","text":"Accuracy requires continuous target values"}]'::jsonb,
 'a', 'On imbalanced classes, precision, recall, F1-score, and PR-AUC better reflect minority-class performance.', TRUE),

('33333333-0008-0001-0001-000000000005', '22222222-2222-2222-2222-222222222208', 'HARD',
 'How does data leakage occur when applying feature scaling (StandardScaler) before train-test splitting?',
 '[{"id":"a","text":"The scaler computes mean and variance using test-set samples, leaking test distribution into training"},{"id":"b","text":"The test set becomes larger than the training set"},{"id":"c","text":"StandardScaler removes categorical columns"},{"id":"d","text":"It prevents cross-validation from running"}]'::jsonb,
 'a', 'Scalers and encoders must be fit on training folds only, then applied via transform() to validation/test folds.', TRUE),

('33333333-0008-0001-0001-000000000006', '22222222-2222-2222-2222-222222222208', 'HARD',
 'In the bias-variance tradeoff, how does L2 (Ridge) regularization typically affect a linear model?',
 '[{"id":"a","text":"Increases variance and decreases bias"},{"id":"b","text":"Shrinks large coefficients toward zero, reducing variance at the cost of a small increase in bias"},{"id":"c","text":"Sets all coefficients to exact integers"},{"id":"d","text":"Doubles the number of training epochs"}]'::jsonb,
 'b', 'Penalizing squared weights constrains model complexity, curbing variance and overfitting.', TRUE),

-- === Skill 9: Data Visualization ===
('33333333-0009-0001-0001-000000000001', '22222222-2222-2222-2222-222222222209', 'EASY',
 'Which chart type is best suited for showing a continuous metric''s trend over time?',
 '[{"id":"a","text":"Pie chart"},{"id":"b","text":"Line chart"},{"id":"c","text":"Treemap"},{"id":"d","text":"Radar chart"}]'::jsonb,
 'b', 'Line charts emphasize sequential progression and rate of change across ordered time intervals.', TRUE),

('33333333-0009-0001-0001-000000000002', '22222222-2222-2222-2222-222222222209', 'EASY',
 'Which chart is best for inspecting the relationship between two continuous numeric variables?',
 '[{"id":"a","text":"Scatter plot"},{"id":"b","text":"Donut chart"},{"id":"c","text":"Stacked bar chart"},{"id":"d","text":"Funnel chart"}]'::jsonb,
 'a', 'Scatter plots map one numeric variable to X and another to Y, revealing correlation, clusters, and outliers.', TRUE),

('33333333-0009-0001-0001-000000000003', '22222222-2222-2222-2222-222222222209', 'MEDIUM',
 'Why should bar charts comparing absolute quantities normally start their value axis at zero?',
 '[{"id":"a","text":"Bar lengths encode values visually; truncating the baseline exaggerates small differences"},{"id":"b","text":"Browsers cannot render negative axis ticks"},{"id":"c","text":"Zero baselines reduce SVG file size"},{"id":"d","text":"Bar charts cannot display decimals otherwise"}]'::jsonb,
 'a', 'Readers judge bar charts by relative bar length/area; a non-zero baseline distorts visual proportions.', TRUE),

('33333333-0009-0001-0001-000000000004', '22222222-2222-2222-2222-222222222209', 'MEDIUM',
 'When is a box plot more informative than a bar chart of means?',
 '[{"id":"a","text":"When you want to show median, quartiles, spread, and outliers across groups"},{"id":"b","text":"When you only have 1 category"},{"id":"c","text":"When comparing part-to-whole percentages"},{"id":"d","text":"When plotting geographic coordinates"}]'::jsonb,
 'a', 'Box plots summarize distribution shape (median, IQR, whiskers, outliers) rather than hiding spread behind a single mean.', TRUE),

('33333333-0009-0001-0001-000000000005', '22222222-2222-2222-2222-222222222209', 'HARD',
 'What is the primary accessibility rule when encoding categories with color in a dashboard chart?',
 '[{"id":"a","text":"Use at least 12 distinct rainbow hues"},{"id":"b","text":"Never rely on color alone—pair it with labels, patterns, or direct tooltips and check contrast"},{"id":"c","text":"Always use red and green together for status"},{"id":"d","text":"Avoid axis labels to keep the chart clean"}]'::jsonb,
 'b', 'Color-vision deficiency affects many users; pairing color with text labels/shapes ensures universal readability.', TRUE),

('33333333-0009-0001-0001-000000000006', '22222222-2222-2222-2222-222222222209', 'HARD',
 'Why are pie charts discouraged when comparing more than 4–5 categories with similar values?',
 '[{"id":"a","text":"Humans judge angles and slice areas much less accurately than aligned bar lengths"},{"id":"b","text":"Pie charts cannot display percentages"},{"id":"c","text":"Pie charts require time-series data"},{"id":"d","text":"SVG does not support arcs"}]'::jsonb,
 'a', 'Sorted horizontal bar charts let readers compare similar quantities accurately along a common baseline.', TRUE),

-- === Skill 10: Git ===
('33333333-0010-0001-0001-000000000001', '22222222-2222-2222-2222-222222222210', 'EASY',
 'Which Git command stages modified files for the next commit?',
 '[{"id":"a","text":"git commit"},{"id":"b","text":"git add"},{"id":"c","text":"git push"},{"id":"d","text":"git status"}]'::jsonb,
 'b', 'git add moves changes from the working directory into the staging area (index).', TRUE),

('33333333-0010-0001-0001-000000000002', '22222222-2222-2222-2222-222222222210', 'EASY',
 'What is the purpose of a .gitignore file in a repository?',
 '[{"id":"a","text":"It deletes untracked files automatically"},{"id":"b","text":"It tells Git which untracked files/directories (like .env, node_modules, target) should not be tracked"},{"id":"c","text":"It encrypts commit messages"},{"id":"d","text":"It prevents anyone from cloning the repository"}]'::jsonb,
 'b', '.gitignore keeps local secrets, dependencies, and build artifacts out of version control.', TRUE),

('33333333-0010-0001-0001-000000000003', '22222222-2222-2222-2222-222222222210', 'MEDIUM',
 'How does git revert <commit> differ from git reset --hard <commit> on a shared branch?',
 '[{"id":"a","text":"git revert creates a new inverse commit preserving history; git reset --hard rewrites commit history"},{"id":"b","text":"git revert deletes the repository"},{"id":"c","text":"git reset --hard pushes changes automatically"},{"id":"d","text":"They perform the exact same operation"}]'::jsonb,
 'a', 'git revert is safe for shared branches because it appends a new commit instead of rewriting published history.', TRUE),

('33333333-0010-0001-0001-000000000004', '22222222-2222-2222-2222-222222222210', 'MEDIUM',
 'What is the difference between git fetch and git pull?',
 '[{"id":"a","text":"git fetch downloads remote updates without merging into your current branch; git pull fetches and integrates"},{"id":"b","text":"git pull only updates tags"},{"id":"c","text":"git fetch pushes local commits"},{"id":"d","text":"There is no difference"}]'::jsonb,
 'a', 'git fetch updates remote-tracking branches safely so you can inspect changes before merging or rebasing.', TRUE),

('33333333-0010-0001-0001-000000000005', '22222222-2222-2222-2222-222222222210', 'HARD',
 'Why does adding .env to .gitignore NOT remove .env if it was already committed earlier?',
 '[{"id":"a","text":".gitignore only ignores untracked files; tracked files must be removed from the index with git rm --cached .env"},{"id":"b","text":"Git ignores .gitignore on macOS"},{"id":"c","text":"Files starting with a dot cannot be ignored"},{"id":"d","text":"You must delete the .git folder first"}]'::jsonb,
 'a', 'Once a file is tracked in the Git index, .gitignore no longer applies until it is untracked via git rm --cached.', TRUE),

('33333333-0010-0001-0001-000000000006', '22222222-2222-2222-2222-222222222210', 'HARD',
 'What does an annotated Git tag (git tag -a v0.3.0 -m "...") store that a lightweight tag does not?',
 '[{"id":"a","text":"A full tag object in Git containing tagger, date, message, and optional signature"},{"id":"b","text":"A separate copy of all source files"},{"id":"c","text":"Database schema migrations"},{"id":"d","text":"The remote origin URL"}]'::jsonb,
 'a', 'Annotated tags are full Git objects ideal for releases, whereas lightweight tags are just pointers to a commit.', TRUE);

