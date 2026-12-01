-- ──────────────────────────────────────────────────────────────
--  V8__taxonomy_seed.sql
--  Milestone: V1.1 – Curated Taxonomy & Prerequisite DAG Seed
--
--  Exact counts:
--  - 10 existing skills (unchanged)
--  - 40 topics (Java: 6, JS/HTMLCSS/REST/SQL/Python/Stats/ML: 4 each, DataViz/Git: 3 each)
--  - 120 subtopics (3 per topic except Java OOP/Collections=4, Exceptions/Persistence=2)
--  - 39 prerequisite edges (REQUIRED + RECOMMENDED; strictly acyclic DAG)
-- ──────────────────────────────────────────────────────────────

-- ── 1. Topics (40 rows) ───────────────────────────────────────
INSERT INTO skill_topics (id, skill_id, slug, name, description, learning_objective, difficulty, display_order) VALUES
-- Java (2222...2201) - 6 topics (Concurrency separated from Spring/JPA Persistence)
('66666666-0001-0001-0000-000000000000', '22222222-2222-2222-2222-222222222201', 'java.fundamentals', 'Java Fundamentals',
 'Core Java syntax, primitive and reference types, control flow, and method decomposition.',
 'Write type-safe procedural Java methods using clean control flow and arrays.', 'EASY', 1),
('66666666-0001-0002-0000-000000000000', '22222222-2222-2222-2222-222222222201', 'java.oop', 'Object-Oriented Programming',
 'Class design, encapsulation, shallow immutability with records, inheritance, and interfaces.',
 'Model domain objects using encapsulation, inheritance, polymorphism, and final/record semantics.', 'EASY', 2),
('66666666-0001-0003-0000-000000000000', '22222222-2222-2222-2222-222222222201', 'java.collections-generics', 'Collections & Generics',
 'Java Collections Framework (List, Set, Map), hashing contracts, generics, and Stream pipelines.',
 'Select appropriate collections, uphold equals/hashCode contracts, and transform data with Streams.', 'MEDIUM', 3),
('66666666-0001-0004-0000-000000000000', '22222222-2222-2222-2222-222222222201', 'java.exceptions-io', 'Exception Handling & Resource Management',
 'Checked vs unchecked exceptions, custom domain exceptions, and deterministic resource closing.',
 'Handle failure paths cleanly with try-with-resources and clear exception hierarchies.', 'MEDIUM', 4),
('66666666-0001-0005-0000-000000000000', '22222222-2222-2222-2222-222222222201', 'java.concurrency', 'Java Concurrency & Async Execution',
 'Threads, ExecutorService pools, CompletableFuture composition, and thread-safe data sharing.',
 'Build race-free concurrent workflows using executors, concurrent collections, and CompletableFuture.', 'HARD', 5),
('66666666-0001-0006-0000-000000000000', '22222222-2222-2222-2222-222222222201', 'java.spring-persistence', 'Spring Transactions & JPA Persistence',
 'Spring @Transactional rollback rules, entity fetching strategies, and avoiding JPA N+1 queries.',
 'Define sound transaction boundaries and prevent N+1 query regressions in Spring Data JPA.', 'HARD', 6),

-- JavaScript (2222...2202) - 4 topics
('66666666-0002-0001-0000-000000000000', '22222222-2222-2222-2222-222222222202', 'js.fundamentals', 'JavaScript Fundamentals',
 'Strict vs loose equality, lexical scope, closures, and immutable array transformations.',
 'Write predictable JavaScript functions using strict equality, closures, and pure array methods.', 'EASY', 1),
('66666666-0002-0002-0000-000000000000', '22222222-2222-2222-2222-222222222202', 'js.dom-browser', 'DOM, Events & Browser Security',
 'DOM querying, event delegation, and XSS-aware client storage practices.',
 'Manipulate DOM state safely and avoid storing sensitive bearer tokens in Web Storage.', 'EASY', 2),
('66666666-0002-0003-0000-000000000000', '22222222-2222-2222-2222-222222222202', 'js.async', 'Asynchronous JavaScript & Fetch',
 'Event loop microtasks vs macrotasks, Promises, async/await, and fetch HTTP error handling.',
 'Reason about microtask ordering and handle network vs HTTP errors cleanly in async/await code.', 'MEDIUM', 3),
('66666666-0002-0004-0000-000000000000', '22222222-2222-2222-2222-222222222202', 'js.modern-es', 'Modern ES Modules & Patterns',
 'ES module exports, destructuring, spread syntax, and immutable state updates for UI frameworks.',
 'Structure modular frontend code with ES modules and immutable object/array updates.', 'MEDIUM', 4),

-- HTML/CSS (2222...2203) - 4 topics
('66666666-0003-0001-0000-000000000000', '22222222-2222-2222-2222-222222222203', 'htmlcss.semantic-html', 'Semantic HTML & Accessibility',
 'Landmark elements, accessible form labeling, and keyboard/screen-reader semantics.',
 'Build accessible document structures using semantic landmarks and explicit label associations.', 'EASY', 1),
('66666666-0003-0002-0000-000000000000', '22222222-2222-2222-2222-222222222203', 'htmlcss.box-model-selectors', 'CSS Box Model & Specificity',
 'Border-box sizing, cascade resolution, selector specificity, and CSS custom properties.',
 'Control element dimensions predictably and resolve CSS specificity conflicts cleanly.', 'EASY', 2),
('66666666-0003-0003-0000-000000000000', '22222222-2222-2222-2222-222222222203', 'htmlcss.layout', 'Modern CSS Layout (Flexbox & Grid)',
 'One-dimensional alignment with Flexbox and two-dimensional dashboard layouts with CSS Grid.',
 'Choose Flexbox for linear alignment and CSS Grid for two-dimensional page structures.', 'MEDIUM', 3),
('66666666-0003-0004-0000-000000000000', '22222222-2222-2222-2222-222222222203', 'htmlcss.responsive', 'Responsive & Adaptive Design',
 'Media queries, fluid mobile-first breakpoints, and preventing horizontal overflow.',
 'Design layouts that adapt smoothly across mobile, tablet, and desktop viewports.', 'MEDIUM', 4),

-- REST (2222...2204) - 4 topics
('66666666-0004-0001-0000-000000000000', '22222222-2222-2222-2222-222222222204', 'rest.http-foundations', 'HTTP Protocol & Status Semantics',
 'Safe/idempotent HTTP methods, accurate 2xx/4xx/5xx status codes, and content headers.',
 'Select semantically accurate HTTP methods and status codes for RESTful interactions.', 'EASY', 1),
('66666666-0004-0002-0000-000000000000', '22222222-2222-2222-2222-222222222204', 'rest.api-design', 'Resource Modeling & API Contracts',
 'Resource-oriented URI design, DTO boundaries, validation errors, and idempotency/conflict handling.',
 'Design consistent JSON API contracts using typed DTOs rather than persistence entities.', 'MEDIUM', 2),
('66666666-0004-0003-0000-000000000000', '22222222-2222-2222-2222-222222222204', 'rest.security-cors', 'API Security, CORS & Rate Limiting',
 '401 vs 403 semantics, exact-origin CORS with credentials, and bounded rate limiting.',
 'Enforce stateless authentication, exact CORS origins, and rate limits without leaking internals.', 'MEDIUM', 3),
('66666666-0004-0004-0000-000000000000', '22222222-2222-2222-2222-222222222204', 'rest.spring-implementation', 'Spring Boot REST Controllers',
 'Thin controller delegation, Bean Validation, and centralized @RestControllerAdvice error mapping.',
 'Implement thin Spring Boot REST controllers backed by transactional services.', 'HARD', 4),

-- SQL (2222...2205) - 4 topics
('66666666-0005-0001-0000-000000000000', '22222222-2222-2222-2222-222222222205', 'sql.query-basics', 'Relational Query Foundations',
 'SELECT filtering, NULL three-valued logic, sorting, and pagination basics.',
 'Write accurate SQL queries handling NULL semantics and deterministic ordering.', 'EASY', 1),
('66666666-0005-0002-0000-000000000000', '22222222-2222-2222-2222-222222222205', 'sql.joins-aggregation', 'Joins, Grouping & Window Functions',
 'INNER/LEFT joins, GROUP BY/HAVING post-aggregation filtering, and RANK vs DENSE_RANK.',
 'Combine normalized tables with joins and compute grouped or windowed analytics accurately.', 'MEDIUM', 2),
('66666666-0005-0003-0000-000000000000', '22222222-2222-2222-2222-222222222205', 'sql.schema-integrity', 'Schema Constraints & Locking',
 'Primary/foreign keys, ON DELETE RESTRICT, CHECK constraints, and SELECT ... FOR UPDATE.',
 'Enforce relational invariants in PostgreSQL and prevent concurrent write races with row locks.', 'MEDIUM', 3),
('66666666-0005-0004-0000-000000000000', '22222222-2222-2222-2222-222222222205', 'sql.indexing-tuning', 'Indexing & Query Performance',
 'B-tree index ordering, composite indexes (e.g. user_id, submitted_at DESC), and EXPLAIN plans.',
 'Design composite and partial indexes to eliminate full table scans on hot queries.', 'HARD', 4),

-- Python (2222...2206) - 4 topics
('66666666-0006-0001-0000-000000000000', '22222222-2222-2222-2222-222222222206', 'python.fundamentals', 'Core Python Syntax & Functions',
 'Dynamic typing, slicing, function parameter binding, and avoiding mutable default arguments.',
 'Write clean, bug-free Python functions free of shared mutable default state.', 'EASY', 1),
('66666666-0006-0002-0000-000000000000', '22222222-2222-2222-2222-222222222206', 'python.data-structures', 'Built-in Structures & Iterators',
 'Lists, immutable tuples, O(1) hash-based sets/dicts, and lazy generator expressions.',
 'Select optimal Python data structures and use lazy generators for memory-efficient pipelines.', 'EASY', 2),
('66666666-0006-0003-0000-000000000000', '22222222-2222-2222-2222-222222222206', 'python.tooling-env', 'Environments, Packaging & Testing',
 'Virtual environments (venv), dependency pinning, module imports, and pytest unit assertions.',
 'Isolate project dependencies cleanly and verify Python modules with automated tests.', 'MEDIUM', 3),
('66666666-0006-0004-0000-000000000000', '22222222-2222-2222-2222-222222222206', 'python.data-ecosystem', 'NumPy & pandas Data Processing',
 'Vectorized NumPy C-level operations, pandas groupby aggregations, and missing-value cleaning.',
 'Transform tabular datasets efficiently with vectorized NumPy and pandas operations.', 'MEDIUM', 4),

-- Statistics (2222...2207) - 4 topics
('66666666-0007-0001-0000-000000000000', '22222222-2222-2222-2222-222222222207', 'stats.descriptive', 'Descriptive Statistics',
 'Mean vs median robustness to outliers, variance/standard deviation, and distribution shape.',
 'Summarize distributions accurately and choose outlier-resistant metrics when data is skewed.', 'EASY', 1),
('66666666-0007-0002-0000-000000000000', '22222222-2222-2222-2222-222222222207', 'stats.probability', 'Probability & Bayes Theorem',
 'Conditional probability, Bayes rule belief updating, and discrete/continuous random variables.',
 'Compute posterior probabilities using Bayes theorem and conditional independence rules.', 'MEDIUM', 2),
('66666666-0007-0003-0000-000000000000', '22222222-2222-2222-2222-222222222207', 'stats.inference', 'Statistical Inference & Testing',
 'Sampling distributions, confidence intervals, p-values, and Type I / Type II error tradeoffs.',
 'Interpret p-values correctly without confusing statistical significance with effect size.', 'MEDIUM', 3),
('66666666-0007-0004-0000-000000000000', '22222222-2222-2222-2222-222222222207', 'stats.correlation-regression', 'Correlation & Linear Modeling',
 'Pearson linear correlation vs non-linear association, OLS regression, and residual diagnostics.',
 'Distinguish linear correlation from causation and evaluate practical effect size.', 'HARD', 4),

-- Machine Learning (2222...2208) - 4 topics
('66666666-0008-0001-0000-000000000000', '22222222-2222-2222-2222-222222222208', 'ml.foundations', 'ML Problem Framing & Splitting',
 'Supervised vs unsupervised paradigms, train/validation/test splits, and preventing data leakage.',
 'Frame ML tasks cleanly and isolate test data before any scaling or feature transformations.', 'EASY', 1),
('66666666-0008-0002-0000-000000000000', '22222222-2222-2222-2222-222222222208', 'ml.supervised-models', 'Supervised Learning & Regularization',
 'Linear/logistic models, decision trees/ensembles, overfitting, and L1/L2 regularization.',
 'Diagnose overfitting and tune model complexity using L1/L2 regularization.', 'MEDIUM', 2),
('66666666-0008-0003-0000-000000000000', '22222222-2222-2222-2222-222222222208', 'ml.evaluation', 'Model Evaluation & Cross-Validation',
 'Precision, recall, F1, ROC-AUC on imbalanced datasets, k-fold CV, and bias-variance analysis.',
 'Select class-imbalance-aware metrics and validate generalization via cross-validation.', 'MEDIUM', 3),
('66666666-0008-0004-0000-000000000000', '22222222-2222-2222-2222-222222222208', 'ml.pipelines', 'Feature Engineering & Pipelines',
 'Leak-free scikit-learn Pipelines, encoding/scaling transformers, and reproducible preprocessing.',
 'Encapsulate preprocessing and estimation inside reproducible scikit-learn Pipelines.', 'HARD', 4),

-- Data Visualization (2222...2209) - 3 topics
('66666666-0009-0001-0000-000000000000', '22222222-2222-2222-2222-222222222209', 'dataviz.visual-encoding', 'Chart Selection & Visual Accessibility',
 'Matching chart types to data relationships, scatter/line/box plots, and colorblind-safe palettes.',
 'Choose effective chart types and pair color with redundant labels/shapes for accessibility.', 'EASY', 1),
('66666666-0009-0002-0000-000000000000', '22222222-2222-2222-2222-222222222209', 'dataviz.python-plotting', 'Programmatic Plotting (Matplotlib & Seaborn)',
 'Figure/Axes APIs, statistical distribution plots in Seaborn, and multi-panel figure layout.',
 'Produce publication-ready statistical charts programmatically using Matplotlib and Seaborn.', 'MEDIUM', 2),
('66666666-0009-0003-0000-000000000000', '22222222-2222-2222-2222-222222222209', 'dataviz.storytelling', 'Analytical Integrity & Dashboards',
 'Zero-baseline bar chart rules, avoiding cluttered pie charts, and clear executive takeaways.',
 'Present quantitative comparisons honestly without visual distortion or clutter.', 'MEDIUM', 3),

-- Git (2222...2210) - 3 topics
('66666666-0010-0001-0000-000000000000', '22222222-2222-2222-2222-222222222210', 'git.basics', 'Local Version Control & Secret Hygiene',
 'Staging, atomic commits, history inspection, and .gitignore vs git rm --cached.',
 'Maintain clean commit history and prevent credentials or build artifacts from entering Git.', 'EASY', 1),
('66666666-0010-0002-0000-000000000000', '22222222-2222-2222-2222-222222222210', 'git.branching', 'Branching, Merging & Conflict Resolution',
 'Feature branching, fast-forward vs three-way merges, and resolving merge conflicts.',
 'Isolate feature work on branches and resolve merge conflicts cleanly.', 'MEDIUM', 2),
('66666666-0010-0003-0000-000000000000', '22222222-2222-2222-2222-222222222210', 'git.collaboration', 'Remote Workflows, Revert & Releases',
 'fetch vs pull, safe history reversal with git revert, and annotated release tags.',
 'Collaborate safely on shared branches and publish verifiable annotated release tags.', 'MEDIUM', 3);

-- ── 2. Subtopics (120 rows) ───────────────────────────────────
INSERT INTO skill_subtopics (id, skill_id, topic_id, slug, name, description, learning_objective, difficulty, display_order) VALUES
-- Java: java.fundamentals (3)
('77777777-0001-0001-0001-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0001-0000-000000000000', 'java.fundamentals.variables-types', 'Variables & Primitive/Reference Types', 'Stack primitives vs heap references, autoboxing, and final local variables.', 'Distinguish primitive value semantics from object reference semantics.', 'EASY', 1),
('77777777-0001-0001-0002-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0001-0000-000000000000', 'java.fundamentals.control-flow', 'Control Flow & Loops', 'Conditionals, switch expressions, and enhanced for-loops.', 'Write readable branching and loop constructs without off-by-one bugs.', 'EASY', 2),
('77777777-0001-0001-0003-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0001-0000-000000000000', 'java.fundamentals.methods-scope', 'Methods & Parameter Passing', 'Method signatures, overloading, and pass-by-value semantics.', 'Decompose logic into small single-purpose Java methods.', 'EASY', 3),
-- Java: java.oop (4)
('77777777-0001-0002-0001-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0002-0000-000000000000', 'java.oop.classes-objects', 'Classes, Constructors & Static Members', 'Instance fields, constructor invariants, and static vs instance scope.', 'Construct valid domain objects enforcing invariants at instantiation.', 'EASY', 1),
('77777777-0001-0002-0002-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0002-0000-000000000000', 'java.oop.encapsulation-immutability', 'Encapsulation, Records & Defensive Copying', 'Shallow immutability of Java records and List.copyOf() in compact constructors.', 'Protect internal mutable collections from caller mutation.', 'HARD', 2),
('77777777-0001-0002-0003-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0002-0000-000000000000', 'java.oop.inheritance-polymorphism', 'Inheritance, Final Classes & Polymorphism', 'Subclassing, method overriding, and preventing inheritance with final.', 'Use final classes intentionally and apply runtime polymorphism safely.', 'EASY', 3),
('77777777-0001-0002-0004-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0002-0000-000000000000', 'java.oop.interfaces-abstraction', 'Interfaces & Abstract Contracts', 'Contract-first design with interfaces and composition over inheritance.', 'Decouple service implementations behind focused interfaces.', 'MEDIUM', 4),
-- Java: java.collections-generics (4)
('77777777-0001-0003-0001-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0003-0000-000000000000', 'java.collections-generics.list-set-queue', 'List, Set & Queue Implementations', 'ArrayList vs LinkedList, HashSet vs TreeSet, and Queue/Deque trade-offs.', 'Pick the right collection based on lookup, ordering, and uniqueness needs.', 'MEDIUM', 1),
('77777777-0001-0003-0002-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0003-0000-000000000000', 'java.collections-generics.map-hashing', 'HashMap, Bucket Hashing & equals/hashCode', 'O(1) average lookup in HashMap and why equal objects must share hashCode().', 'Implement consistent equals/hashCode pairs for hash-based collections.', 'MEDIUM', 2),
('77777777-0001-0003-0003-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0003-0000-000000000000', 'java.collections-generics.generics-bounds', 'Generics & Wildcard Bounds', 'Type parameters, PECS (? extends / ? super), and type erasure.', 'Write type-safe generic APIs without raw-type warnings.', 'MEDIUM', 3),
('77777777-0001-0003-0004-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0003-0000-000000000000', 'java.collections-generics.streams-lambdas', 'Streams, Lambdas & Collectors', 'Functional interfaces, map/filter/collect pipelines, and Optional.', 'Transform collections declaratively with side-effect-free Stream pipelines.', 'MEDIUM', 4),
-- Java: java.exceptions-io (2)
('77777777-0001-0004-0001-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0004-0000-000000000000', 'java.exceptions-io.checked-unchecked', 'Checked vs Unchecked Exceptions', 'RuntimeException vs checked exceptions and domain error hierarchies.', 'Choose unchecked exceptions for domain invariants and map them cleanly.', 'MEDIUM', 1),
('77777777-0001-0004-0002-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0004-0000-000000000000', 'java.exceptions-io.try-with-resources', 'try-with-resources & AutoCloseable', 'Deterministic resource cleanup and suppressed exception handling.', 'Prevent stream/connection leaks using try-with-resources.', 'MEDIUM', 2),
-- Java: java.concurrency (3)
('77777777-0001-0005-0001-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0005-0000-000000000000', 'java.concurrency.threads-executors', 'Threads & ExecutorService Pools', 'Runnable/Callable tasks, fixed thread pools, and graceful shutdown.', 'Manage bounded worker threads via ExecutorService rather than raw Threads.', 'HARD', 1),
('77777777-0001-0005-0002-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0005-0000-000000000000', 'java.concurrency.completable-future', 'CompletableFuture & Async Composition', 'Non-blocking pipelines with supplyAsync, thenCompose, and exceptionally.', 'Compose asynchronous computations and handle async failures cleanly.', 'HARD', 2),
('77777777-0001-0005-0003-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0005-0000-000000000000', 'java.concurrency.thread-safety', 'Thread Safety, Atomics & ConcurrentHashMap', 'Race conditions, volatile visibility, AtomicInteger, and ConcurrentHashMap.', 'Protect shared in-memory state (such as rate-limiter buckets) safely.', 'HARD', 3),
-- Java: java.spring-persistence (2)
('77777777-0001-0006-0001-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0006-0000-000000000000', 'java.spring-persistence.spring-transactional', 'Spring @Transactional & Rollback Rules', 'Default rollback on RuntimeException/Error, noRollbackFor, and readOnly=true.', 'Configure explicit Spring transaction boundaries and rollback rules.', 'MEDIUM', 1),
('77777777-0001-0006-0002-000000000000', '22222222-2222-2222-2222-222222222201', '66666666-0001-0006-0000-000000000000', 'java.spring-persistence.jpa-n-plus-one', 'JPA Lazy Loading & N+1 Query Prevention', 'Detecting 1+N lazy-fetch queries and resolving via JOIN FETCH or batch queries.', 'Eliminate N+1 query bottlenecks in Spring Data JPA repositories.', 'HARD', 2),

-- JavaScript (12)
('77777777-0002-0001-0001-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0001-0000-000000000000', 'js.fundamentals.variables-coercion', 'Strict Equality & Type Coercion', '=== vs ==, truthiness, and const/let block scoping.', 'Avoid implicit coercion bugs by defaulting to === and const.', 'EASY', 1),
('77777777-0002-0001-0002-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0001-0000-000000000000', 'js.fundamentals.functions-closures', 'Functions & Lexical Closures', 'Arrow functions, lexical scope retention, and higher-order callbacks.', 'Use closures intentionally to encapsulate private module state.', 'MEDIUM', 2),
('77777777-0002-0001-0003-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0001-0000-000000000000', 'js.fundamentals.arrays-objects', 'Immutable Array & Object Methods', 'Array.prototype.map, filter, reduce without mutating source arrays.', 'Transform collections cleanly without mutating React/UI state.', 'EASY', 3),
('77777777-0002-0002-0001-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0002-0000-000000000000', 'js.dom-browser.dom-manipulation', 'DOM Querying & Updates', 'querySelector, textContent vs innerHTML XSS safety.', 'Update DOM nodes without introducing HTML injection risks.', 'EASY', 1),
('77777777-0002-0002-0002-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0002-0000-000000000000', 'js.dom-browser.event-delegation', 'Event Bubbling & Delegation', 'Capturing/bubbling phases and attaching shared listeners efficiently.', 'Handle dynamic list interactions using event delegation.', 'MEDIUM', 2),
('77777777-0002-0002-0003-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0002-0000-000000000000', 'js.dom-browser.web-storage-security', 'Web Storage vs In-Memory Auth & XSS', 'Why localStorage increases JWT XSS exposure compared to HttpOnly cookies/memory.', 'Apply XSS-resistant token storage patterns in SPAs.', 'HARD', 3),
('77777777-0002-0003-0001-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0003-0000-000000000000', 'js.async.event-loop', 'Event Loop, Microtasks & Macrotasks', 'Call stack, microtask queue (Promises) priority over macrotasks (setTimeout).', 'Predict execution order across synchronous, Promise, and timer callbacks.', 'MEDIUM', 1),
('77777777-0002-0003-0002-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0003-0000-000000000000', 'js.async.promises-chaining', 'Promises & Concurrency Helpers', 'Promise states, Promise.all vs Promise.allSettled, and error propagation.', 'Coordinate parallel async requests safely.', 'MEDIUM', 2),
('77777777-0002-0003-0003-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0003-0000-000000000000', 'js.async.async-await-fetch', 'async/await & fetch() Error Handling', 'Why fetch() only rejects on network/abort errors and requires checking response.ok.', 'Handle HTTP 4xx/5xx and network timeouts deterministically in API clients.', 'HARD', 3),
('77777777-0002-0004-0001-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0004-0000-000000000000', 'js.modern-es.es-modules', 'ES Modules (import/export)', 'Named vs default exports, tree-shaking, and circular import avoidance.', 'Organize frontend features into clean ES module boundaries.', 'EASY', 1),
('77777777-0002-0004-0002-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0004-0000-000000000000', 'js.modern-es.destructuring-spread', 'Destructuring & Spread Syntax', 'Object/array destructuring, rest parameters, and shallow cloning.', 'Write concise, readable component props and state updates.', 'EASY', 2),
('77777777-0002-0004-0003-000000000000', '22222222-2222-2222-2222-222222222202', '66666666-0002-0004-0000-000000000000', 'js.modern-es.immutability-patterns', 'Immutability & Async State Cleanup', 'Cancellation flags and functional state updaters in UI effects.', 'Prevent race conditions and stale state updates in async UI views.', 'MEDIUM', 3),

-- HTML/CSS (12)
('77777777-0003-0001-0001-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0001-0000-000000000000', 'htmlcss.semantic-html.semantic-landmarks', 'Semantic Landmarks (<nav>, <main>, <header>)', 'Using native landmark tags for screen-reader navigation and SEO.', 'Structure pages with <header>, <nav>, <main>, and <footer> landmarks.', 'EASY', 1),
('77777777-0003-0001-0002-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0001-0000-000000000000', 'htmlcss.semantic-html.forms-labels', 'Accessible Forms & <label for>', 'Explicit label-to-input association for screen readers and click targets.', 'Bind every form control to a descriptive <label> element.', 'MEDIUM', 2),
('77777777-0003-0001-0003-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0001-0000-000000000000', 'htmlcss.semantic-html.aria-keyboard-nav', 'ARIA Attributes & Keyboard Focus', 'aria-expanded, role="alert", focus-visible, and tab order.', 'Ensure interactive widgets work seamlessly via keyboard only.', 'MEDIUM', 3),
('77777777-0003-0002-0001-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0002-0000-000000000000', 'htmlcss.box-model-selectors.box-sizing', 'Box Model & box-sizing: border-box', 'Content, padding, border, margin, and border-box width calculation.', 'Predict exact element dimensions using border-box sizing.', 'MEDIUM', 1),
('77777777-0003-0002-0002-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0002-0000-000000000000', 'htmlcss.box-model-selectors.specificity-cascade', 'Selector Specificity & Cascade', 'ID vs class/attribute vs element specificity weights and cascade order.', 'Compute selector specificity to avoid !important hacks.', 'HARD', 2),
('77777777-0003-0002-0003-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0002-0000-000000000000', 'htmlcss.box-model-selectors.units-variables', 'Relative Units & CSS Custom Properties', 'rem/em scaling, viewport units, and theme tokens with CSS variables.', 'Build maintainable light/dark themes with CSS variables and rem units.', 'EASY', 3),
('77777777-0003-0003-0001-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0003-0000-000000000000', 'htmlcss.layout.flexbox', 'Flexbox Alignment & Wrapping', 'justify-content, align-items cross-axis alignment, and flex-wrap.', 'Align navigation bars and card rows cleanly with Flexbox.', 'EASY', 1),
('77777777-0003-0003-0002-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0003-0000-000000000000', 'htmlcss.layout.css-grid', 'CSS Grid Two-Dimensional Layouts', 'Grid tracks, fr units, gap, and explicit row+column placement.', 'Construct multi-column dashboards cleanly using CSS Grid.', 'HARD', 2),
('77777777-0003-0003-0003-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0003-0000-000000000000', 'htmlcss.layout.positioning-stacking', 'Positioning & Stacking Contexts', 'sticky headers, fixed modals, and z-index stacking contexts.', 'Layer sticky headers and accessible modal dialogs without z-index clashes.', 'MEDIUM', 3),
('77777777-0003-0004-0001-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0004-0000-000000000000', 'htmlcss.responsive.media-queries', 'Breakpoints & Media Queries', 'min-width progressive breakpoints across 360px, 768px, and 1280px.', 'Adapt layout grids and navigation cleanly across device widths.', 'EASY', 1),
('77777777-0003-0004-0002-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0004-0000-000000000000', 'htmlcss.responsive.mobile-first-fluid', 'Mobile-First Fluid Sizing', 'Flexible widths, min-w-0 flex children, and fluid typography.', 'Prevent fixed-width elements from breaking narrow mobile screens.', 'MEDIUM', 2),
('77777777-0003-0004-0003-000000000000', '22222222-2222-2222-2222-222222222203', '66666666-0003-0004-0000-000000000000', 'htmlcss.responsive.overflow-containment', 'Overflow Containment & Truncation', 'Preventing horizontal scrollbars on tables, code blocks, and headers.', 'Ensure scrollWidth <= innerWidth across all responsive breakpoints.', 'MEDIUM', 3),

-- REST (12)
('77777777-0004-0001-0001-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0001-0000-000000000000', 'rest.http-foundations.methods-idempotency', 'HTTP Methods: Safety & Idempotency', 'GET safety/idempotency vs POST non-idempotency vs PUT/DELETE idempotency.', 'Determine which HTTP requests are safe to retry during cold starts.', 'EASY', 1),
('77777777-0004-0001-0002-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0001-0000-000000000000', 'rest.http-foundations.status-codes', 'HTTP Status Code Semantics', '200/201/204, 400/401/403/404/409/429, and 502/503/504 gateway errors.', 'Return precise HTTP status codes matching client vs server error semantics.', 'EASY', 2),
('77777777-0004-0001-0003-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0001-0000-000000000000', 'rest.http-foundations.headers-negotiation', 'Headers, Caching & Content Negotiation', 'Content-Type, Accept, Cache-Control: no-store, and Retry-After.', 'Configure cache and content-type headers safely for dynamic APIs.', 'MEDIUM', 3),
('77777777-0004-0002-0001-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0002-0000-000000000000', 'rest.api-design.resource-uris', 'Resource Naming & Versioning', 'Noun-based plural routes (/api/v1/...) and clear sub-resource paths.', 'Model domain concepts as clean versioned REST resources.', 'EASY', 1),
('77777777-0004-0002-0002-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0002-0000-000000000000', 'rest.api-design.pagination-filtering', 'Pagination, Sorting & Conflict States', 'Handling 409 Conflict on duplicate state transitions and bounded queries.', 'Prevent unbounded payloads and surface 409 Conflict cleanly.', 'HARD', 2),
('77777777-0004-0002-0003-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0002-0000-000000000000', 'rest.api-design.validation-error-dto', 'DTO Boundaries & Standard Error Bodies', 'Why APIs return DTOs instead of JPA entities and standardized error JSON.', 'Decouple wire contracts from database schemas and prevent field leaks.', 'MEDIUM', 3),
('77777777-0004-0003-0001-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0003-0000-000000000000', 'rest.security-cors.stateless-bearer-auth', 'Authentication (401) vs Authorization (403)', 'Distinguishing missing/invalid credentials (401) from insufficient permissions (403).', 'Enforce deny-by-default bearer auth and role checks.', 'MEDIUM', 1),
('77777777-0004-0003-0002-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0003-0000-000000000000', 'rest.security-cors.cors-preflight', 'CORS Preflight & AllowCredentials Rules', 'Why wildcard * origins must never be combined with Allow-Credentials: true.', 'Configure exact allowed origins for browser cookie and bearer requests.', 'HARD', 2),
('77777777-0004-0003-0003-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0003-0000-000000000000', 'rest.security-cors.rate-limiting', 'Rate Limiting & Trusted Proxy Boundaries', '429 Too Many Requests, Retry-After, and not trusting spoofed X-Forwarded-For.', 'Protect auth endpoints with layered IP + account rate limits.', 'HARD', 3),
('77777777-0004-0004-0001-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0004-0000-000000000000', 'rest.spring-implementation.thin-controllers', 'Thin Controllers & Principal Derivation', 'Deriving userId strictly from SecurityContext principal, not request bodies.', 'Keep Spring controllers thin and ownership-safe.', 'MEDIUM', 1),
('77777777-0004-0004-0002-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0004-0000-000000000000', 'rest.spring-implementation.dto-boundaries', 'Bean Validation (@Valid) on Request DTOs', 'Declarative Jakarta validation annotations on immutable Java records.', 'Reject malformed inputs with 400 VALIDATION_ERROR field maps.', 'MEDIUM', 2),
('77777777-0004-0004-0003-000000000000', '22222222-2222-2222-2222-222222222204', '66666666-0004-0004-0000-000000000000', 'rest.spring-implementation.exception-advice', 'Centralized @RestControllerAdvice Handling', 'Translating domain exceptions to consistent JSON without stack traces.', 'Prevent internal exception details from leaking to API clients.', 'MEDIUM', 3),

-- SQL (12)
('77777777-0005-0001-0001-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0001-0000-000000000000', 'sql.query-basics.select-where-order', 'SELECT, WHERE & ORDER BY', 'Logical query evaluation order and deterministic tie-breaking.', 'Filter and sort rows deterministically.', 'EASY', 1),
('77777777-0005-0001-0002-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0001-0000-000000000000', 'sql.query-basics.null-logic', 'NULL Semantics & COALESCE', 'IS NULL vs = NULL and COALESCE fallback expressions.', 'Handle nullable columns accurately without silent filter drops.', 'EASY', 2),
('77777777-0005-0001-0003-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0001-0000-000000000000', 'sql.query-basics.distinct-limit', 'DISTINCT & Pagination', 'Deduplicating rows and bounding result sets.', 'Keep query result sets bounded and predictable.', 'EASY', 3),
('77777777-0005-0002-0001-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0002-0000-000000000000', 'sql.joins-aggregation.inner-left-joins', 'INNER vs LEFT OUTER JOIN', 'Preserving unmatched left rows with NULL right columns.', 'Join related tables without accidentally dropping unassessed records.', 'EASY', 1),
('77777777-0005-0002-0002-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0002-0000-000000000000', 'sql.joins-aggregation.group-by-having', 'GROUP BY & HAVING Filtering', 'WHERE (pre-aggregation) vs HAVING (post-aggregation) filtering.', 'Aggregate metrics and filter groups accurately.', 'EASY', 2),
('77777777-0005-0002-0003-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0002-0000-000000000000', 'sql.joins-aggregation.window-ctes', 'Window Functions (RANK vs DENSE_RANK) & CTEs', 'Partitioned ranking, gap-free dense ranking, and readable CTEs.', 'Compute rankings and per-group latest rows in single SQL passes.', 'HARD', 3),
('77777777-0005-0003-0001-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0003-0000-000000000000', 'sql.schema-integrity.pk-fk-constraints', 'Primary Keys, Foreign Keys & ON DELETE RESTRICT', 'Preventing orphan rows and blocking parent deletion when referenced.', 'Enforce referential integrity at the database layer.', 'MEDIUM', 1),
('77777777-0005-0003-0002-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0003-0000-000000000000', 'sql.schema-integrity.unique-check-constraints', 'UNIQUE, Partial Unique & CHECK Constraints', 'Domain invariants, XOR checks, and partial unique indexes in PostgreSQL.', 'Encode business invariants directly in Flyway DDL.', 'MEDIUM', 2),
('77777777-0005-0003-0003-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0003-0000-000000000000', 'sql.schema-integrity.transactions-locking', 'ACID Transactions & SELECT ... FOR UPDATE', 'Pessimistic row-level locking to serialize concurrent writes.', 'Prevent duplicate submissions and race conditions safely.', 'HARD', 3),
('77777777-0005-0004-0001-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0004-0000-000000000000', 'sql.indexing-tuning.btree-indexes', 'B-Tree Index Fundamentals', 'Selectivity, equality vs range predicates, and write overhead.', 'Index high-selectivity lookup columns judiciously.', 'MEDIUM', 1),
('77777777-0005-0004-0002-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0004-0000-000000000000', 'sql.indexing-tuning.explain-analyze', 'EXPLAIN ANALYZE Execution Plans', 'Reading Seq Scan vs Index Scan and buffer/row estimates.', 'Diagnose slow queries with PostgreSQL EXPLAIN ANALYZE.', 'HARD', 2),
('77777777-0005-0004-0003-000000000000', '22222222-2222-2222-2222-222222222205', '66666666-0005-0004-0000-000000000000', 'sql.indexing-tuning.composite-indexes', 'Composite & Ordered Indexes (user_id, ts DESC)', 'Leftmost prefix rule and avoiding in-memory filesorts on latest-row queries.', 'Optimize user-history queries with ordered composite indexes.', 'MEDIUM', 3),

-- Python (12)
('77777777-0006-0001-0001-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0001-0000-000000000000', 'python.fundamentals.data-types-slicing', 'Types, Strings & Sequence Slicing', 'Python objects, immutability of strings, and slice notation.', 'Manipulate Python sequences cleanly and predictably.', 'EASY', 1),
('77777777-0006-0001-0002-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0001-0000-000000000000', 'python.fundamentals.functions-default-args', 'Functions & Mutable Default Pitfalls', 'Why def f(x, items=[]) shares state across calls; use None sentinel.', 'Avoid shared mutable default argument bugs in Python.', 'MEDIUM', 2),
('77777777-0006-0001-0003-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0001-0000-000000000000', 'python.fundamentals.comprehensions', 'List & Dict Comprehensions', 'Expressive collection building with conditional filtering.', 'Write Pythonic comprehensions without sacrificing readability.', 'EASY', 3),
('77777777-0006-0002-0001-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0002-0000-000000000000', 'python.data-structures.lists-tuples-sets', 'Lists, Tuples & O(1) Sets', 'Mutability of list vs tuple and O(1) average membership testing in set.', 'Choose sets for membership checks and tuples for fixed records.', 'EASY', 1),
('77777777-0006-0002-0002-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0002-0000-000000000000', 'python.data-structures.dicts-hashing', 'Dictionaries & Hashable Keys', 'O(1) dict lookup, .get() defaults, and hashability requirements.', 'Index and aggregate keyed records efficiently in Python.', 'EASY', 2),
('77777777-0006-0002-0003-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0002-0000-000000000000', 'python.data-structures.generators-iterators', 'Generators & Lazy Evaluation', 'Streaming values lazily with yield and generator expressions.', 'Reduce peak memory usage on large data streams.', 'HARD', 3),
('77777777-0006-0003-0001-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0003-0000-000000000000', 'python.tooling-env.venv-pip', 'Virtual Environments & Dependency Pinning', 'Isolating project dependencies with venv and requirements/lockfiles.', 'Maintain reproducible Python environments across machines.', 'EASY', 1),
('77777777-0006-0003-0002-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0003-0000-000000000000', 'python.tooling-env.modules-packages', 'Modules, Packages & __main__', 'Relative/absolute imports and __name__ == "__main__" guards.', 'Structure multi-file Python packages cleanly.', 'MEDIUM', 2),
('77777777-0006-0003-0003-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0003-0000-000000000000', 'python.tooling-env.pytest-basics', 'Unit Testing with pytest', 'Writing deterministic assertions and fixtures for data functions.', 'Verify data transformations with automated unit tests.', 'MEDIUM', 3),
('77777777-0006-0004-0001-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0004-0000-000000000000', 'python.data-ecosystem.numpy-vectorization', 'NumPy Vectorization & Broadcasting', 'Contiguous typed arrays and C-level loops outperforming Python for-loops.', 'Speed up numerical workloads via vectorized NumPy operations.', 'HARD', 1),
('77777777-0006-0004-0002-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0004-0000-000000000000', 'python.data-ecosystem.pandas-groupby', 'pandas DataFrames & groupby Aggregations', 'Column selection, boolean indexing, and split-apply-combine groupby.', 'Compute grouped summaries cleanly in pandas.', 'MEDIUM', 2),
('77777777-0006-0004-0003-000000000000', '22222222-2222-2222-2222-222222222206', '66666666-0006-0004-0000-000000000000', 'python.data-ecosystem.data-cleaning', 'Missing Data & Type Normalization', 'Handling NaN/None, deduplication, and explicit dtype casting.', 'Prepare raw CSV/JSON datasets for reliable analysis.', 'MEDIUM', 3),

-- Statistics (12)
('77777777-0007-0001-0001-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0001-0000-000000000000', 'stats.descriptive.central-tendency', 'Mean, Median & Outlier Robustness', 'Why median resists extreme skew/outliers better than arithmetic mean.', 'Choose appropriate location summaries for skewed data.', 'EASY', 1),
('77777777-0007-0001-0002-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0001-0000-000000000000', 'stats.descriptive.dispersion-std-dev', 'Variance, Standard Deviation & IQR', 'Spread measurement and what std = 0 implies (all values identical).', 'Quantify variability alongside central tendency.', 'EASY', 2),
('77777777-0007-0001-0003-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0001-0000-000000000000', 'stats.descriptive.distributions-skew', 'Distributions, Percentiles & Skewness', 'Normal vs heavy-tailed distributions and percentile ranks.', 'Interpret quantiles and distribution shapes accurately.', 'EASY', 3),
('77777777-0007-0002-0001-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0002-0000-000000000000', 'stats.probability.conditional-probability', 'Conditional Probability & Independence', 'P(A|B), joint probability, and independent vs disjoint events.', 'Compute conditional probabilities without base-rate fallacies.', 'MEDIUM', 1),
('77777777-0007-0002-0002-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0002-0000-000000000000', 'stats.probability.bayes-theorem', 'Bayes Theorem & Posterior Updating', 'Updating prior beliefs with likelihood and evidence.', 'Apply Bayes theorem to diagnostic and classification problems.', 'HARD', 2),
('77777777-0007-0002-0003-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0002-0000-000000000000', 'stats.probability.random-variables', 'Expectation & Random Variables', 'Expected value, variance linearity, and common distributions.', 'Model uncertainty using random variables.', 'MEDIUM', 3),
('77777777-0007-0003-0001-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0003-0000-000000000000', 'stats.inference.sampling-clt', 'Sampling & Central Limit Theorem', 'Standard error of the mean and sample-size effects.', 'Reason about sampling variability in empirical experiments.', 'MEDIUM', 1),
('77777777-0007-0003-0002-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0003-0000-000000000000', 'stats.inference.confidence-intervals', 'Confidence Intervals', 'Interval estimation and precision vs confidence level.', 'Report uncertainty intervals rather than bare point estimates.', 'MEDIUM', 2),
('77777777-0007-0003-0003-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0003-0000-000000000000', 'stats.inference.hypothesis-p-values', 'Hypothesis Testing & p-Values', 'Null hypothesis, alpha threshold, and avoiding p-value misinterpretations.', 'Evaluate statistical evidence cleanly in A/B tests and studies.', 'MEDIUM', 3),
('77777777-0007-0004-0001-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0004-0000-000000000000', 'stats.correlation-regression.pearson-correlation', 'Pearson Correlation & Non-Linearity', 'Why r = 0 rules out linear trend but not non-linear relationships.', 'Interpret correlation coefficients carefully and plot data.', 'MEDIUM', 1),
('77777777-0007-0004-0002-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0004-0000-000000000000', 'stats.correlation-regression.ols-regression', 'Ordinary Least Squares Regression', 'Slope interpretation, R-squared, and model assumptions.', 'Fit and interpret linear relationships between predictors and outcomes.', 'MEDIUM', 2),
('77777777-0007-0004-0003-000000000000', '22222222-2222-2222-2222-222222222207', '66666666-0007-0004-0000-000000000000', 'stats.correlation-regression.residuals-practical-significance', 'Effect Size vs Statistical Significance', 'Why huge n yields tiny p-values for negligible practical differences.', 'Always pair p-values with effect sizes and domain impact.', 'HARD', 3),

-- Machine Learning (12)
('77777777-0008-0001-0001-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0001-0000-000000000000', 'ml.foundations.supervised-unsupervised', 'Supervised vs Unsupervised Learning', 'Labeled prediction (regression/classification) vs clustering/dimensionality.', 'Match problem requirements to supervised or unsupervised ML.', 'EASY', 1),
('77777777-0008-0001-0002-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0001-0000-000000000000', 'ml.foundations.train-test-split', 'Train / Validation / Test Splitting', 'Measuring generalization on unseen data rather than memorization.', 'Prevent optimistic evaluation bias with clean holdout splits.', 'EASY', 2),
('77777777-0008-0001-0003-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0001-0000-000000000000', 'ml.foundations.data-leakage', 'Data Leakage Prevention', 'Why scaling/imputing before splitting leaks test distribution statistics.', 'Fit preprocessors strictly on training folds only.', 'HARD', 3),
('77777777-0008-0002-0001-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0002-0000-000000000000', 'ml.supervised-models.linear-logistic-regression', 'Linear & Logistic Regression', 'Gradient descent, loss functions, and probabilistic classification.', 'Build interpretable linear baseline models.', 'EASY', 1),
('77777777-0008-0002-0002-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0002-0000-000000000000', 'ml.supervised-models.trees-ensembles', 'Decision Trees & Ensemble Methods', 'Tree splits, Random Forests, and gradient boosting intuition.', 'Apply non-linear tree ensembles on tabular datasets.', 'MEDIUM', 2),
('77777777-0008-0002-0003-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0002-0000-000000000000', 'ml.supervised-models.regularization-l1-l2', 'Overfitting & L1/L2 Regularization', 'Constraining coefficient magnitude (Ridge/Lasso) to reduce variance.', 'Control overfitting using L1/L2 penalties.', 'HARD', 3),
('77777777-0008-0003-0001-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0003-0000-000000000000', 'ml.evaluation.classification-metrics', 'Precision, Recall, F1 & Imbalanced Data', 'Why accuracy fails on 99:1 imbalanced data and using PR/F1 instead.', 'Choose evaluation metrics aligned with class imbalance and error costs.', 'MEDIUM', 1),
('77777777-0008-0003-0002-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0003-0000-000000000000', 'ml.evaluation.cross-validation', 'K-Fold & Stratified Cross-Validation', 'Reliable hyperparameter selection without touching the test set.', 'Estimate model variance across stratified folds.', 'MEDIUM', 2),
('77777777-0008-0003-0003-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0003-0000-000000000000', 'ml.evaluation.bias-variance', 'Bias-Variance Tradeoff & Learning Curves', 'Diagnosing underfitting (high bias) vs overfitting (high variance).', 'Read train vs validation error gaps to guide next modeling steps.', 'MEDIUM', 3),
('77777777-0008-0004-0001-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0004-0000-000000000000', 'ml.pipelines.encoding-scaling', 'Feature Scaling & Categorical Encoding', 'StandardScaler, OneHotEncoder, and handling unseen categories.', 'Transform mixed numeric/categorical features safely.', 'MEDIUM', 1),
('77777777-0008-0004-0002-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0004-0000-000000000000', 'ml.pipelines.imbalanced-data', 'Threshold Tuning & Class Weights', 'Adjusting decision thresholds and class_weight for minority recall.', 'Handle skewed class distributions without naive oversampling leaks.', 'HARD', 2),
('77777777-0008-0004-0003-000000000000', '22222222-2222-2222-2222-222222222208', '66666666-0008-0004-0000-000000000000', 'ml.pipelines.sklearn-pipelines', 'scikit-learn ColumnTransformer & Pipeline', 'Chaining preprocessing and model fit/predict cleanly.', 'Eliminate train-serving skew with unified Pipeline objects.', 'HARD', 3),

-- Data Visualization (9)
('77777777-0009-0001-0001-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0001-0000-000000000000', 'dataviz.visual-encoding.chart-selection', 'Time-Series & Relationship Charts', 'Line charts for continuous time trends; scatter plots for 2 numeric variables.', 'Match visual encodings to variable types and analytical questions.', 'EASY', 1),
('77777777-0009-0001-0002-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0001-0000-000000000000', 'dataviz.visual-encoding.comparisons-distributions', 'Box Plots vs Bar Charts of Means', 'Revealing quartiles, spread, and outliers hidden by simple averages.', 'Use box/violin plots when distribution spread matters.', 'MEDIUM', 2),
('77777777-0009-0001-0003-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0001-0000-000000000000', 'dataviz.visual-encoding.color-accessibility', 'Colorblind-Safe Palettes & Redundant Encoding', 'Avoiding color-only encoding by pairing direct labels, patterns, or shapes.', 'Design charts readable by color-vision-deficient viewers.', 'HARD', 3),
('77777777-0009-0002-0001-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0002-0000-000000000000', 'dataviz.python-plotting.matplotlib-axes', 'Matplotlib Figure & Axes Customization', 'Object-oriented fig, ax APIs, ticks, and legends.', 'Control chart layout and formatting cleanly in Matplotlib.', 'MEDIUM', 1),
('77777777-0009-0002-0002-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0002-0000-000000000000', 'dataviz.python-plotting.seaborn-distributions', 'Seaborn Statistical Plots', 'sns.boxplot, sns.histplot, sns.scatterplot with hue/style.', 'Explore multi-dimensional datasets rapidly with Seaborn.', 'MEDIUM', 2),
('77777777-0009-0002-0003-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0002-0000-000000000000', 'dataviz.python-plotting.annotations-subplots', 'Small Multiples & Callout Annotations', 'FacetGrid subplots and direct data-point annotations.', 'Highlight key insights directly on the chart canvas.', 'MEDIUM', 3),
('77777777-0009-0003-0001-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0003-0000-000000000000', 'dataviz.storytelling.zero-baseline-integrity', 'Zero-Baseline Rules & Honest Scales', 'Why bar charts encoding length must start at 0 to avoid exaggeration.', 'Prevent misleading visual distortion in bar comparisons.', 'MEDIUM', 1),
('77777777-0009-0003-0002-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0003-0000-000000000000', 'dataviz.storytelling.aggregation-granularity', 'Sorted Bars vs Cluttered Pie Charts', 'Why sorted horizontal bar charts beat multi-slice pie charts for angle comparisons.', 'Replace cluttered pie charts with clear ranked bar charts.', 'HARD', 2),
('77777777-0009-0003-0003-000000000000', '22222222-2222-2222-2222-222222222209', '66666666-0009-0003-0000-000000000000', 'dataviz.storytelling.executive-clarity', 'Actionable Titles & Data-Ink Ratio', 'Removing chartjunk and leading with clear takeaways.', 'Communicate analytical findings clearly to stakeholders.', 'EASY', 3),

-- Git (9)
('77777777-0010-0001-0001-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0001-0000-000000000000', 'git.basics.staging-commits', 'Staging (git add) & Atomic Commits', 'Working tree vs staging index vs repository history.', 'Stage focused changes and write clear commit messages.', 'EASY', 1),
('77777777-0010-0001-0002-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0001-0000-000000000000', 'git.basics.diff-log-history', 'Inspecting Diffs & Commit History', 'git status, git diff, and git log --oneline.', 'Audit repository changes before committing or pushing.', 'EASY', 2),
('77777777-0010-0001-0003-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0001-0000-000000000000', 'git.basics.gitignore-tracking', '.gitignore & Untracking Tracked Files', 'Why .gitignore ignores untracked files only; using git rm --cached for tracked secrets.', 'Keep .env and credentials out of Git history.', 'HARD', 3),
('77777777-0010-0002-0001-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0002-0000-000000000000', 'git.branching.branch-switch', 'Creating & Switching Branches', 'Isolating feature/fix work without polluting main/master.', 'Work safely on feature branches.', 'EASY', 1),
('77777777-0010-0002-0002-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0002-0000-000000000000', 'git.branching.merge-strategies', 'Fast-Forward vs Three-Way Merges', 'Understanding merge commits and linear vs preserved branch history.', 'Integrate branch work cleanly.', 'MEDIUM', 2),
('77777777-0010-0002-0003-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0002-0000-000000000000', 'git.branching.conflict-resolution', 'Resolving Merge Conflicts', 'Reading conflict markers and verifying tests after manual merge resolution.', 'Resolve overlapping edits without dropping teammate changes.', 'MEDIUM', 3),
('77777777-0010-0003-0001-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0003-0000-000000000000', 'git.collaboration.fetch-pull-remotes', 'git fetch vs git pull', 'Inspecting remote updates safely with fetch before merging.', 'Synchronize local and remote branches without surprises.', 'MEDIUM', 1),
('77777777-0010-0003-0002-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0003-0000-000000000000', 'git.collaboration.revert-vs-reset', 'git revert vs git reset --hard', 'Why shared branches require non-destructive revert commits rather than reset.', 'Undo regressions safely on shared repositories.', 'MEDIUM', 2),
('77777777-0010-0003-0003-000000000000', '22222222-2222-2222-2222-222222222210', '66666666-0010-0003-0000-000000000000', 'git.collaboration.annotated-tags-releases', 'Annotated Tags & Releases (git tag -a)', 'Tagger metadata, timestamps, and release notes on annotated tags vs lightweight pointers.', 'Publish verifiable milestone tags such as v1.0.0.', 'HARD', 3);

-- ── 3. Prerequisite DAG Edges (39 edges: REQUIRED + RECOMMENDED) ───
-- Intra-skill Topic -> Topic edges (REQUIRED)
INSERT INTO concept_prerequisites (id, target_type, target_topic_id, prerequisite_type, prerequisite_topic_id, strength, rationale) VALUES
-- Java progression
('88888888-0000-0000-0000-000000000001', 'TOPIC', '66666666-0001-0002-0000-000000000000', 'TOPIC', '66666666-0001-0001-0000-000000000000', 'REQUIRED', 'OOP classes and references build on Java variables, control flow, and methods.'),
('88888888-0000-0000-0000-000000000002', 'TOPIC', '66666666-0001-0003-0000-000000000000', 'TOPIC', '66666666-0001-0002-0000-000000000000', 'REQUIRED', 'Collections, equals/hashCode, and generics require OOP fundamentals.'),
('88888888-0000-0000-0000-000000000003', 'TOPIC', '66666666-0001-0004-0000-000000000000', 'TOPIC', '66666666-0001-0002-0000-000000000000', 'REQUIRED', 'Exception hierarchies and AutoCloseable interfaces rely on Java OOP.'),
('88888888-0000-0000-0000-000000000004', 'TOPIC', '66666666-0001-0005-0000-000000000000', 'TOPIC', '66666666-0001-0003-0000-000000000000', 'REQUIRED', 'Concurrent programming requires mastery of collections, lambdas, and generics.'),
('88888888-0000-0000-0000-000000000005', 'TOPIC', '66666666-0001-0006-0000-000000000000', 'TOPIC', '66666666-0001-0004-0000-000000000000', 'REQUIRED', 'Spring @Transactional rollback semantics build on checked vs unchecked exceptions.'),
('88888888-0000-0000-0000-000000000006', 'TOPIC', '66666666-0001-0006-0000-000000000000', 'TOPIC', '66666666-0001-0003-0000-000000000000', 'REQUIRED', 'JPA entity collections and fetch joins require Java Collections familiarity.'),

-- JavaScript progression
('88888888-0000-0000-0000-000000000007', 'TOPIC', '66666666-0002-0002-0000-000000000000', 'TOPIC', '66666666-0002-0001-0000-000000000000', 'REQUIRED', 'DOM manipulation and event handlers depend on JS functions and closures.'),
('88888888-0000-0000-0000-000000000008', 'TOPIC', '66666666-0002-0003-0000-000000000000', 'TOPIC', '66666666-0002-0001-0000-000000000000', 'REQUIRED', 'Promises and async/await build on JS callbacks and closures.'),
('88888888-0000-0000-0000-000000000009', 'TOPIC', '66666666-0002-0004-0000-000000000000', 'TOPIC', '66666666-0002-0001-0000-000000000000', 'REQUIRED', 'ES modules and immutable patterns build on core JS syntax.'),

-- HTML/CSS progression
('88888888-0000-0000-0000-000000000010', 'TOPIC', '66666666-0003-0002-0000-000000000000', 'TOPIC', '66666666-0003-0001-0000-000000000000', 'REQUIRED', 'CSS selectors target semantic HTML document elements.'),
('88888888-0000-0000-0000-000000000011', 'TOPIC', '66666666-0003-0003-0000-000000000000', 'TOPIC', '66666666-0003-0002-0000-000000000000', 'REQUIRED', 'Flexbox and Grid depend on box-sizing and CSS unit fundamentals.'),
('88888888-0000-0000-0000-000000000012', 'TOPIC', '66666666-0003-0004-0000-000000000000', 'TOPIC', '66666666-0003-0003-0000-000000000000', 'REQUIRED', 'Responsive breakpoints adapt Flexbox and Grid layouts across viewports.'),

-- REST progression
('88888888-0000-0000-0000-000000000013', 'TOPIC', '66666666-0004-0002-0000-000000000000', 'TOPIC', '66666666-0004-0001-0000-000000000000', 'REQUIRED', 'API resource contracts rely on HTTP methods and status semantics.'),
('88888888-0000-0000-0000-000000000014', 'TOPIC', '66666666-0004-0003-0000-000000000000', 'TOPIC', '66666666-0004-0001-0000-000000000000', 'REQUIRED', 'CORS preflight and 401/403/429 rules require HTTP header/status knowledge.'),
('88888888-0000-0000-0000-000000000015', 'TOPIC', '66666666-0004-0004-0000-000000000000', 'TOPIC', '66666666-0004-0002-0000-000000000000', 'REQUIRED', 'Spring REST controllers implement DTO contracts and validation rules.'),

-- SQL progression
('88888888-0000-0000-0000-000000000016', 'TOPIC', '66666666-0005-0002-0000-000000000000', 'TOPIC', '66666666-0005-0001-0000-000000000000', 'REQUIRED', 'Joins and aggregations build on SELECT, WHERE, and NULL semantics.'),
('88888888-0000-0000-0000-000000000017', 'TOPIC', '66666666-0005-0003-0000-000000000000', 'TOPIC', '66666666-0005-0001-0000-000000000000', 'REQUIRED', 'Constraints and row locking build on basic SQL queries.'),
('88888888-0000-0000-0000-000000000018', 'TOPIC', '66666666-0005-0004-0000-000000000000', 'TOPIC', '66666666-0005-0002-0000-000000000000', 'REQUIRED', 'Index tuning requires understanding joins, sorting, and query plans.'),

-- Python progression
('88888888-0000-0000-0000-000000000019', 'TOPIC', '66666666-0006-0002-0000-000000000000', 'TOPIC', '66666666-0006-0001-0000-000000000000', 'REQUIRED', 'Built-in data structures and generators build on core Python syntax.'),
('88888888-0000-0000-0000-000000000020', 'TOPIC', '66666666-0006-0003-0000-000000000000', 'TOPIC', '66666666-0006-0001-0000-000000000000', 'REQUIRED', 'Packaging and pytest require Python function and module basics.'),
('88888888-0000-0000-0000-000000000021', 'TOPIC', '66666666-0006-0004-0000-000000000000', 'TOPIC', '66666666-0006-0002-0000-000000000000', 'REQUIRED', 'NumPy and pandas rely on Python sequences, dicts, and slicing.'),

-- Statistics progression
('88888888-0000-0000-0000-000000000022', 'TOPIC', '66666666-0007-0002-0000-000000000000', 'TOPIC', '66666666-0007-0001-0000-000000000000', 'REQUIRED', 'Probability distributions build on descriptive summaries and spread.'),
('88888888-0000-0000-0000-000000000023', 'TOPIC', '66666666-0007-0003-0000-000000000000', 'TOPIC', '66666666-0007-0002-0000-000000000000', 'REQUIRED', 'Hypothesis testing and confidence intervals require probability rules.'),
('88888888-0000-0000-0000-000000000024', 'TOPIC', '66666666-0007-0004-0000-000000000000', 'TOPIC', '66666666-0007-0003-0000-000000000000', 'REQUIRED', 'Regression interpretation builds on inference and statistical vs practical significance.'),

-- ML progression
('88888888-0000-0000-0000-000000000025', 'TOPIC', '66666666-0008-0002-0000-000000000000', 'TOPIC', '66666666-0008-0001-0000-000000000000', 'REQUIRED', 'Training supervised models requires clean train/test splits and leakage awareness.'),
('88888888-0000-0000-0000-000000000026', 'TOPIC', '66666666-0008-0003-0000-000000000000', 'TOPIC', '66666666-0008-0002-0000-000000000000', 'REQUIRED', 'Model evaluation and bias-variance analysis apply to trained models.'),
('88888888-0000-0000-0000-000000000027', 'TOPIC', '66666666-0008-0004-0000-000000000000', 'TOPIC', '66666666-0008-0003-0000-000000000000', 'REQUIRED', 'Production scikit-learn pipelines integrate leak-free CV evaluation.'),

-- DataViz progression
('88888888-0000-0000-0000-000000000028', 'TOPIC', '66666666-0009-0002-0000-000000000000', 'TOPIC', '66666666-0009-0001-0000-000000000000', 'REQUIRED', 'Programmatic Matplotlib/Seaborn charts apply visual encoding principles.'),
('88888888-0000-0000-0000-000000000029', 'TOPIC', '66666666-0009-0003-0000-000000000000', 'TOPIC', '66666666-0009-0001-0000-000000000000', 'REQUIRED', 'Analytical storytelling builds on sound chart selection.'),

-- Git progression
('88888888-0000-0000-0000-000000000030', 'TOPIC', '66666666-0010-0002-0000-000000000000', 'TOPIC', '66666666-0010-0001-0000-000000000000', 'REQUIRED', 'Branching and merging require local staging and commit fundamentals.'),
('88888888-0000-0000-0000-000000000031', 'TOPIC', '66666666-0010-0003-0000-000000000000', 'TOPIC', '66666666-0010-0002-0000-000000000000', 'REQUIRED', 'Remote collaboration workflows build on branching and conflict resolution.');

-- Cross-skill Topic -> Topic & Skill -> Skill edges (REQUIRED & RECOMMENDED)
INSERT INTO concept_prerequisites (id, target_type, target_skill_id, target_topic_id, prerequisite_type, prerequisite_skill_id, prerequisite_topic_id, strength, rationale) VALUES
-- Cross-skill Topic -> Topic (REQUIRED)
('88888888-0000-0000-0000-000000000032', 'TOPIC', NULL, '66666666-0001-0006-0000-000000000000', 'TOPIC', NULL, '66666666-0005-0003-0000-000000000000', 'REQUIRED', 'JPA persistence and transactions build on relational keys and ACID locking.'),
('88888888-0000-0000-0000-000000000033', 'TOPIC', NULL, '66666666-0004-0004-0000-000000000000', 'TOPIC', NULL, '66666666-0001-0002-0000-000000000000', 'REQUIRED', 'Spring Boot REST controllers use Java OOP, interfaces, and records.'),
('88888888-0000-0000-0000-000000000034', 'TOPIC', NULL, '66666666-0008-0001-0000-000000000000', 'TOPIC', NULL, '66666666-0006-0004-0000-000000000000', 'REQUIRED', 'ML pipelines in Python rely on NumPy/pandas data preparation.'),
('88888888-0000-0000-0000-000000000035', 'TOPIC', NULL, '66666666-0008-0001-0000-000000000000', 'TOPIC', NULL, '66666666-0007-0001-0000-000000000000', 'REQUIRED', 'ML feature distributions and splits require descriptive statistics.'),
('88888888-0000-0000-0000-000000000036', 'TOPIC', NULL, '66666666-0009-0002-0000-000000000000', 'TOPIC', NULL, '66666666-0006-0004-0000-000000000000', 'REQUIRED', 'Matplotlib and Seaborn plotting in Python use pandas DataFrames.'),

-- Cross-skill RECOMMENDED (advisory; must not block learning progression)
('88888888-0000-0000-0000-000000000037', 'TOPIC', NULL, '66666666-0002-0002-0000-000000000000', 'TOPIC', NULL, '66666666-0003-0001-0000-000000000000', 'RECOMMENDED', 'Semantic HTML structure makes DOM querying and event delegation cleaner.'),
('88888888-0000-0000-0000-000000000038', 'TOPIC', NULL, '66666666-0004-0001-0000-000000000000', 'TOPIC', NULL, '66666666-0002-0003-0000-000000000000', 'RECOMMENDED', 'Async fetch() workflows pair naturally with HTTP status and method semantics.'),
('88888888-0000-0000-0000-000000000039', 'SKILL', '22222222-2222-2222-2222-222222222208', NULL, 'SKILL', '22222222-2222-2222-2222-222222222207', NULL, 'REQUIRED', 'Machine Learning depends on Statistics foundations for evaluation and inference.');
