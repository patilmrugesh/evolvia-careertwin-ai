-- ──────────────────────────────────────────────────────────────
--  V5__learning_resource_catalogue.sql
--  Milestone: V0.5 – Curated Learning Resource Catalogue
--
--  Seeds 34 freely accessible, reliable learning resources
--  across all 10 existing skills, spanning EASY/MEDIUM/HARD
--  difficulties and DOCUMENTATION/TUTORIAL/INTERACTIVE/EXERCISE/VIDEO.
--  Note: Curated initial dataset for V0.5; not an exhaustive ranking.
-- ──────────────────────────────────────────────────────────────

-- 1. Java (22222222-2222-2222-2222-222222222201)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0001-0001-0001-000000000001', '22222222-2222-2222-2222-222222222201',
 'Oracle Java Tutorials: Learning the Java Language',
 'Master core Java syntax, OOP principles, inheritance, interfaces, and exception handling.',
 'java.core-oop', 'EASY', 'DOCUMENTATION', 'Oracle',
 'https://docs.oracle.com/javase/tutorial/java/index.html', 120, 'Basic programming familiarity'),
('44444444-0001-0001-0001-000000000002', '22222222-2222-2222-2222-222222222201',
 'Baeldung: Java Collections & Streams Guide',
 'Apply List, Map, Set, and Stream API pipelines cleanly in backend services.',
 'java.collections-streams', 'MEDIUM', 'TUTORIAL', 'Baeldung',
 'https://www.baeldung.com/java-collections', 90, 'Core Java classes and generics'),
('44444444-0001-0001-0001-000000000003', '22222222-2222-2222-2222-222222222201',
 'Exercism Java Track: Hands-on Practice',
 'Solve progressively harder Java exercises with test-driven feedback.',
 'java.practice-exercises', 'MEDIUM', 'EXERCISE', 'Exercism',
 'https://exercism.org/tracks/java', 120, 'Java JDK installed locally'),
('44444444-0001-0001-0001-000000000004', '22222222-2222-2222-2222-222222222201',
 'Baeldung: Java Concurrency & CompletableFuture',
 'Understand thread safety, executors, and asynchronous programming in Java.',
 'java.concurrency', 'HARD', 'TUTORIAL', 'Baeldung',
 'https://www.baeldung.com/java-concurrency', 110, 'Java OOP and Collections');

-- 2. JavaScript (22222222-2222-2222-2222-222222222202)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0002-0001-0001-000000000001', '22222222-2222-2222-2222-222222222202',
 'MDN Web Docs: JavaScript Guide',
 'Build a solid foundation in variables, closures, prototypes, and DOM manipulation.',
 'js.fundamentals', 'EASY', 'DOCUMENTATION', 'MDN',
 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide', 120, 'HTML/CSS basics'),
('44444444-0002-0001-0001-000000000002', '22222222-2222-2222-2222-222222222202',
 'The Modern JavaScript Tutorial: Promises & Async/Await',
 'Understand the event loop, Promises, async/await, and fetch error handling.',
 'js.async-programming', 'MEDIUM', 'TUTORIAL', 'javascript.info',
 'https://javascript.info/async', 90, 'JavaScript functions and callbacks'),
('44444444-0002-0001-0001-000000000003', '22222222-2222-2222-2222-222222222202',
 'Exercism JavaScript Track',
 'Practice array methods, immutability, and asynchronous patterns through coding exercises.',
 'js.practice-exercises', 'MEDIUM', 'EXERCISE', 'Exercism',
 'https://exercism.org/tracks/javascript', 100, 'Core JavaScript syntax');

-- 3. HTML/CSS (22222222-2222-2222-2222-222222222203)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0003-0001-0001-000000000001', '22222222-2222-2222-2222-222222222203',
 'MDN Learn Web Development: Structuring & Styling',
 'Write semantic accessible HTML5 and cascade-aware CSS rules.',
 'htmlcss.semantic-styling', 'EASY', 'DOCUMENTATION', 'MDN',
 'https://developer.mozilla.org/en-US/docs/Learn_web_development', 90, 'None'),
('44444444-0003-0001-0001-000000000002', '22222222-2222-2222-2222-222222222203',
 'Flexbox Froggy: Interactive Flexbox Layout',
 'Master CSS Flexbox alignment, wrapping, and responsive spacing interactively.',
 'htmlcss.flexbox', 'EASY', 'INTERACTIVE', 'Codepip',
 'https://flexboxfroggy.com/', 45, 'Basic CSS selectors'),
('44444444-0003-0001-0001-000000000003', '22222222-2222-2222-2222-222222222203',
 'CSS-Tricks: A Complete Guide to CSS Grid',
 'Design two-dimensional responsive page layouts with CSS Grid.',
 'htmlcss.grid-responsive', 'MEDIUM', 'TUTORIAL', 'CSS-Tricks',
 'https://css-tricks.com/snippets/css/complete-guide-grid/', 75, 'CSS box model and Flexbox');

-- 4. REST (22222222-2222-2222-2222-222222222204)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0004-0001-0001-000000000001', '22222222-2222-2222-2222-222222222204',
 'MDN: An Overview of HTTP & Status Codes',
 'Understand HTTP methods, idempotency, headers, and standard status code semantics.',
 'rest.http-semantics', 'EASY', 'DOCUMENTATION', 'MDN',
 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Overview', 60, 'Basic client-server concepts'),
('44444444-0004-0001-0001-000000000002', '22222222-2222-2222-2222-222222222204',
 'RESTful API Design Best Practices',
 'Design resource-oriented endpoints, pagination, validation errors, and stateless auth.',
 'rest.api-design', 'MEDIUM', 'TUTORIAL', 'restfulapi.net',
 'https://restfulapi.net/', 90, 'HTTP methods and JSON'),
('44444444-0004-0001-0001-000000000003', '22222222-2222-2222-2222-222222222204',
 'Spring Guides: Building a RESTful Web Service',
 'Implement and test a REST controller with DTO validation and proper status codes.',
 'rest.spring-practice', 'MEDIUM', 'EXERCISE', 'Spring.io',
 'https://spring.io/guides/gs/rest-service', 90, 'Java and HTTP fundamentals');

-- 5. SQL (22222222-2222-2222-2222-222222222205)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0005-0001-0001-000000000001', '22222222-2222-2222-2222-222222222205',
 'Mode SQL Tutorial: Basic to Intermediate Joins & Aggregations',
 'Write accurate SELECT, GROUP BY, HAVING, and multi-table JOIN queries.',
 'sql.joins-aggregations', 'EASY', 'TUTORIAL', 'Mode Analytics',
 'https://mode.com/sql-tutorial/', 100, 'None'),
('44444444-0005-0001-0001-000000000002', '22222222-2222-2222-2222-222222222205',
 'PostgreSQL Exercises: Interactive SQL Practice',
 'Solve real relational query problems covering joins, subqueries, and window functions.',
 'sql.postgres-practice', 'MEDIUM', 'INTERACTIVE', 'PGExercises',
 'https://pgexercises.com/', 120, 'Basic SQL SELECT and JOIN'),
('44444444-0005-0001-0001-000000000003', '22222222-2222-2222-2222-222222222205',
 'SQLZoo: Self-Check Query Challenges',
 'Test SQL query accuracy across nested selects and aggregation edge cases.',
 'sql.query-challenges', 'MEDIUM', 'EXERCISE', 'SQLZoo',
 'https://sqlzoo.net/', 80, 'Core SQL syntax'),
('44444444-0005-0001-0001-000000000004', '22222222-2222-2222-2222-222222222205',
 'Use The Index, Luke: SQL Indexing & Query Tuning',
 'Understand B-Tree indexes, execution plans, and avoiding N+1 or full-table scans.',
 'sql.indexing-tuning', 'HARD', 'DOCUMENTATION', 'Use The Index, Luke',
 'https://use-the-index-luke.com/', 110, 'Relational schema and JOINs');

-- 6. Python (22222222-2222-2222-2222-222222222206)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0006-0001-0001-000000000001', '22222222-2222-2222-2222-222222222206',
 'Official Python 3 Tutorial',
 'Learn Python data structures, comprehensions, modules, and clean exception handling.',
 'python.core-syntax', 'EASY', 'DOCUMENTATION', 'Python.org',
 'https://docs.python.org/3/tutorial/', 110, 'None'),
('44444444-0006-0001-0001-000000000002', '22222222-2222-2222-2222-222222222206',
 'Real Python: Working with Data & Virtual Environments',
 'Write idiomatic Python scripts with clean packaging, typing, and file I/O.',
 'python.idiomatic-data', 'MEDIUM', 'TUTORIAL', 'Real Python',
 'https://realpython.com/', 90, 'Python basics'),
('44444444-0006-0001-0001-000000000003', '22222222-2222-2222-2222-222222222206',
 'Exercism Python Track',
 'Practice Pythonic problem-solving with automated unit test suites.',
 'python.practice-exercises', 'MEDIUM', 'EXERCISE', 'Exercism',
 'https://exercism.org/tracks/python', 100, 'Python core syntax');

-- 7. Statistics (22222222-2222-2222-2222-222222222207)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0007-0001-0001-000000000001', '22222222-2222-2222-2222-222222222207',
 'Khan Academy: Statistics and Probability',
 'Master distributions, variance, Bayes theorem, confidence intervals, and hypothesis testing.',
 'stats.probability-inference', 'EASY', 'VIDEO', 'Khan Academy',
 'https://www.khanacademy.org/math/statistics-probability', 150, 'High school algebra'),
('44444444-0007-0001-0001-000000000002', '22222222-2222-2222-2222-222222222207',
 'Seeing Theory: Visual Introduction to Probability & Statistics',
 'Build intuition for sampling distributions, regression, and p-values interactively.',
 'stats.visual-intuition', 'MEDIUM', 'INTERACTIVE', 'Brown University',
 'https://seeing-theory.brown.edu/', 75, 'Basic probability'),
('44444444-0007-0001-0001-000000000003', '22222222-2222-2222-2222-222222222207',
 'An Introduction to Statistical Learning (ISLR Free PDF)',
 'Connect statistical inference to regression, resampling, and model selection.',
 'stats.statistical-learning', 'HARD', 'DOCUMENTATION', 'statlearning.com',
 'https://www.statlearning.com/', 150, 'Probability and linear algebra');

-- 8. Machine Learning (22222222-2222-2222-2222-222222222208)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0008-0001-0001-000000000001', '22222222-2222-2222-2222-222222222208',
 'Google Machine Learning Crash Course',
 'Understand supervised learning, loss functions, regularization, and train/validation splits.',
 'ml.crash-course', 'EASY', 'TUTORIAL', 'Google Developers',
 'https://developers.google.com/machine-learning/crash-course', 150, 'Python and basic Statistics'),
('44444444-0008-0001-0001-000000000002', '22222222-2222-2222-2222-222222222208',
 'Kaggle Learn: Intro to Machine Learning & Intermediate ML',
 'Train, validate, and diagnose decision trees, ensembles, and data leakage hands-on.',
 'ml.kaggle-practice', 'MEDIUM', 'EXERCISE', 'Kaggle',
 'https://www.kaggle.com/learn', 120, 'Python and pandas basics'),
('44444444-0008-0001-0001-000000000003', '22222222-2222-2222-2222-222222222208',
 'scikit-learn User Guide: Model Evaluation & Cross-Validation',
 'Choose appropriate metrics (ROC-AUC, F1, RMSE) and prevent overfitting with pipelines.',
 'ml.evaluation-pipelines', 'HARD', 'DOCUMENTATION', 'scikit-learn',
 'https://scikit-learn.org/stable/user_guide.html', 120, 'Supervised ML fundamentals');

-- 9. Data Visualization (22222222-2222-2222-2222-222222222209)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0009-0001-0001-000000000001', '22222222-2222-2222-2222-222222222209',
 'Data to Viz: Choosing the Right Chart',
 'Select accurate chart encodings without distorting comparisons or distributions.',
 'dataviz.chart-selection', 'EASY', 'INTERACTIVE', 'data-to-viz',
 'https://www.data-to-viz.com/', 60, 'Basic descriptive statistics'),
('44444444-0009-0001-0001-000000000002', '22222222-2222-2222-2222-222222222209',
 'Matplotlib Official Tutorials',
 'Build publication-quality bar, line, scatter, and multi-panel figures in Python.',
 'dataviz.matplotlib', 'MEDIUM', 'DOCUMENTATION', 'Matplotlib',
 'https://matplotlib.org/stable/tutorials/index.html', 90, 'Python basics'),
('44444444-0009-0001-0001-000000000003', '22222222-2222-2222-2222-222222222209',
 'Kaggle Learn: Data Visualization with Seaborn',
 'Practice exploratory visual analysis on real tabular datasets.',
 'dataviz.seaborn-practice', 'MEDIUM', 'EXERCISE', 'Kaggle',
 'https://www.kaggle.com/learn/data-visualization', 90, 'Python and pandas');

-- 10. Git (22222222-2222-2222-2222-222222222210)
INSERT INTO learning_resources (id, skill_id, title, learning_objective, topic_identifier, difficulty, resource_type, provider, url, estimated_minutes, prerequisite_note) VALUES
('44444444-0010-0001-0001-000000000001', '22222222-2222-2222-2222-222222222210',
 'Learn Git Branching (Interactive Sandbox)',
 'Visualize commits, branches, merges, rebases, and cherry-picking interactively.',
 'git.branching-interactive', 'EASY', 'INTERACTIVE', 'LearnGitBranching',
 'https://learngitbranching.js.org/', 60, 'None'),
('44444444-0010-0001-0001-000000000002', '22222222-2222-2222-2222-222222222210',
 'Pro Git Book: Branching & Collaboration Workflows',
 'Master staging, rebasing, resolving merge conflicts, and pull request hygiene.',
 'git.pro-git-book', 'MEDIUM', 'DOCUMENTATION', 'git-scm.com',
 'https://git-scm.com/book/en/v2', 100, 'Basic terminal usage'),
('44444444-0010-0001-0001-000000000003', '22222222-2222-2222-2222-222222222210',
 'GitHub Skills: Pull Requests & Merge Conflicts',
 'Practice collaborative feature branches and conflict resolution in a real repository.',
 'git.collaboration-exercise', 'MEDIUM', 'EXERCISE', 'GitHub Skills',
 'https://skills.github.com/', 60, 'Git commit and branch basics');

