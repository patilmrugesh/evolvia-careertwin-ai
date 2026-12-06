-- ──────────────────────────────────────────────────────────────
--  V11__question_bank_v12_expansion.sql
--  Milestone: V1.2 – Granular Question Bank Expansion (+100 curated MCQs -> 160 total)
--
--  NOTE: Authored as initial curated V1.2 expansion (not claiming external
--  human psychometric peer review). Each of the 40 topics reaches 4 published
--  questions with balanced EASY/MEDIUM/HARD difficulty and subtopic coverage.
-- ──────────────────────────────────────────────────────────────

INSERT INTO questions (
    id, question_group_id, version, skill_id, topic_id, subtopic_id,
    difficulty, question_type, provenance, review_status, learning_objective,
    prompt, options, correct_option_id, explanation, active
) VALUES
-- ── Java (2222...2201): +16 questions (total 22? Wait: 6 topics * 4 = 24, had 6 -> +18!) ──
-- java.fundamentals (need 4: 0001..0004)
('33333333-0012-0001-0001-000000000001', '33333333-0012-0001-0001-000000000001', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0001-0000-000000000000', '77777777-0001-0001-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish Java primitive types from reference types in memory and equality semantics.',
 'Which statement accurately describes primitive variables versus reference variables in Java?',
 '[{"id":"A","text":"Primitive variables store the actual value, whereas reference variables store a reference to an object on the heap"},{"id":"B","text":"Primitive variables are always allocated on the heap and garbage-collected individually"},{"id":"C","text":"Reference variables compare value equality with =="},{"id":"D","text":"int and Integer have identical default field values of 0"}]'::jsonb,
 'A', 'Local/field primitives hold raw values directly, while reference variables hold object references (defaulting to null for fields) and == compares references.', true),

('33333333-0012-0001-0001-000000000002', '33333333-0012-0001-0001-000000000002', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0001-0000-000000000000', '77777777-0001-0001-0002-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Apply Java switch expressions and loop control cleanly.',
 'What happens if a break statement is omitted in a classic Java switch statement (using colon case labels)?',
 '[{"id":"A","text":"The compiler automatically inserts a break after every case"},{"id":"B","text":"Execution falls through into subsequent case blocks until a break or end of switch is reached"},{"id":"C","text":"A SwitchFallThroughException is thrown at runtime"},{"id":"D","text":"Only the default branch executes"}]'::jsonb,
 'B', 'Classic colon-syntax switch cases fall through when break/return/throw is omitted; arrow-syntax switch expressions (case X ->) do not fall through.', true),

('33333333-0012-0001-0001-000000000003', '33333333-0012-0001-0001-000000000003', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0001-0000-000000000000', '77777777-0001-0001-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand Java pass-by-value parameter passing for object references.',
 'When an object reference is passed into a Java method and the parameter variable is reassigned inside the method, what happens to the caller''s variable?',
 '[{"id":"A","text":"The caller''s reference variable now points to the newly assigned object"},{"id":"B","text":"Java passes object references by value, so reassigning the parameter does not change the caller''s reference"},{"id":"C","text":"The compiler rejects reassigning any non-primitive parameter"},{"id":"D","text":"The original object is immediately garbage-collected"}]'::jsonb,
 'B', 'Java is strictly pass-by-value; the reference value is copied, so mutating the object affects the shared instance, but reassigning the parameter does not affect the caller.', true),

('33333333-0012-0001-0001-000000000004', '33333333-0012-0001-0001-000000000004', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0001-0000-000000000000', '77777777-0001-0001-0001-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Avoid autoboxing pitfalls with Integer caching in Java.',
 'Why can comparing two Integer objects with == return true for 100 but false for 1000?',
 '[{"id":"A","text":"Java caches Integer instances in the -128 to 127 range by default via Integer.valueOf"},{"id":"B","text":"Numbers above 127 overflow byte and wrap around"},{"id":"C","text":"== compares String representations for numbers over 255"},{"id":"D","text":"The JVM only interns negative numbers"}]'::jsonb,
 'A', 'Integer.valueOf caches values between -128 and 127, so == compares object identity and returns true for cached values; always use .equals() for boxed primitives.', true),

-- java.oop (need 2: 0005..0006)
('33333333-0012-0001-0001-000000000005', '33333333-0012-0001-0001-000000000005', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0002-0000-000000000000', '77777777-0001-0002-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Apply encapsulation and immutability in Java classes.',
 'Which practice best enforces encapsulation on a mutable List field inside a Java domain class?',
 '[{"id":"A","text":"Mark the field public final"},{"id":"B","text":"Keep the field private and return an unmodifiable copy from its getter"},{"id":"C","text":"Declare the getter synchronized without copying"},{"id":"D","text":"Use package-private visibility for all fields"}]'::jsonb,
 'B', 'Returning a defensive unmodifiable copy (e.g., List.copyOf) prevents callers from mutating internal collection state directly.', true),

('33333333-0012-0001-0001-000000000006', '33333333-0012-0001-0001-000000000006', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0002-0000-000000000000', '77777777-0001-0002-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Contrast interfaces and abstract classes for behavior contracts.',
 'When should you prefer a Java interface over an abstract class?',
 '[{"id":"A","text":"When you need mutable instance fields shared across subclasses"},{"id":"B","text":"When defining a capability contract that unrelated classes can implement"},{"id":"C","text":"When you need a protected constructor"},{"id":"D","text":"When you want to prevent polymorphism"}]'::jsonb,
 'B', 'Classes can implement multiple interfaces, making interfaces ideal for capability contracts across unrelated types, whereas abstract classes share state and single-inheritance hierarchy.', true),

-- java.collections-generics (need 2: 0007..0008)
('33333333-0012-0001-0001-000000000007', '33333333-0012-0001-0001-000000000007', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0003-0000-000000000000', '77777777-0001-0003-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Apply PECS (Producer Extends, Consumer Super) wildcard bounds.',
 'Which method signature safely reads Number values from any List<Integer> or List<Double> without permitting writes into it?',
 '[{"id":"A","text":"void printAll(List<Number> items)"},{"id":"B","text":"void printAll(List<? extends Number> items)"},{"id":"C","text":"void printAll(List<? super Number> items)"},{"id":"D","text":"void printAll(List<?> items)"}]'::jsonb,
 'B', 'List<? extends Number> accepts List<Integer> and List<Double> and lets you read elements as Number while preventing unsafe additions (Producer Extends).', true),

('33333333-0012-0001-0001-000000000008', '33333333-0012-0001-0001-000000000008', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0003-0000-000000000000', '77777777-0001-0003-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use Java Streams terminal and intermediate operations correctly.',
 'What happens if you define a Java Stream pipeline with filter() and map() but do not call a terminal operation?',
 '[{"id":"A","text":"Intermediate operations execute eagerly on creation"},{"id":"B","text":"No elements are processed because intermediate operations are lazy"},{"id":"C","text":"The JVM throws IllegalStateException immediately"},{"id":"D","text":"The source collection is cleared"}]'::jsonb,
 'B', 'Streams are lazy: intermediate operations like filter and map only execute when a terminal operation (e.g., toList, collect, count) is invoked.', true),

-- java.exceptions-io (need 4: 0009..0012)
('33333333-0012-0001-0001-000000000009', '33333333-0012-0001-0001-000000000009', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0004-0000-000000000000', '77777777-0001-0004-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish checked exceptions from unchecked RuntimeExceptions.',
 'Which statement correctly distinguishes checked exceptions from unchecked exceptions in Java?',
 '[{"id":"A","text":"Checked exceptions extend RuntimeException and are ignored by the compiler"},{"id":"B","text":"Checked exceptions (extending Exception, excluding RuntimeException) must be caught or declared in throws"},{"id":"C","text":"Unchecked exceptions cannot be caught in a try-catch block"},{"id":"D","text":"Error subclasses are checked exceptions"}]'::jsonb,
 'B', 'Checked exceptions are compile-time verified via catch or throws; RuntimeException and Error subclasses are unchecked.', true),

('33333333-0012-0001-0001-000000000010', '33333333-0012-0001-0001-000000000010', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0004-0000-000000000000', '77777777-0001-0004-0002-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Ensure deterministic resource cleanup with try-with-resources.',
 'What interface must a resource implement to be managed by a Java try-with-resources block?',
 '[{"id":"A","text":"Serializable"},{"id":"B","text":"AutoCloseable"},{"id":"C","text":"Cloneable"},{"id":"D","text":"Comparable"}]'::jsonb,
 'B', 'Any class implementing AutoCloseable (including Closeable) is automatically closed when exiting the try-with-resources block, even if an exception occurs.', true),

('33333333-0012-0001-0001-000000000011', '33333333-0012-0001-0001-000000000011', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0004-0000-000000000000', '77777777-0001-0004-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand suppressed exceptions in try-with-resources.',
 'If both the try block and the automatic close() call in try-with-resources throw an exception, what does the caller receive?',
 '[{"id":"A","text":"Only the close() exception; the try exception is lost"},{"id":"B","text":"The try block exception is thrown, with the close() exception attached via getSuppressed()"},{"id":"C","text":"Both exceptions are merged into a MultiException"},{"id":"D","text":"Neither exception is thrown"}]'::jsonb,
 'B', 'Try-with-resources preserves the primary exception from the try block and attaches any exception thrown during close() as a suppressed exception.', true),

('33333333-0012-0001-0001-000000000012', '33333333-0012-0001-0001-000000000012', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0004-0000-000000000000', '77777777-0001-0004-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use NIO.2 Files API safely with UTF-8 encoding.',
 'Which Java standard API cleanly reads a small UTF-8 text file into a String in one call?',
 '[{"id":"A","text":"Files.readString(Path, StandardCharsets.UTF_8)"},{"id":"B","text":"new FileInputStream(path).toString()"},{"id":"C","text":"System.in.readAllBytes()"},{"id":"D","text":"Paths.readText(path)"}]'::jsonb,
 'A', 'java.nio.file.Files.readString(Path, Charset) opens, reads with explicit UTF-8 encoding, and closes the stream safely.', true),

-- java.concurrency (need 4: 0013..0016)
('33333333-0012-0001-0001-000000000013', '33333333-0012-0001-0001-000000000013', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0005-0000-000000000000', '77777777-0001-0005-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Manage bounded thread pools with ExecutorService.',
 'Why is Executors.newFixedThreadPool(n) generally safer in backend services than spawning raw new Thread() per request?',
 '[{"id":"A","text":"It eliminates all race conditions automatically"},{"id":"B","text":"It bounds concurrent thread creation and reuses worker threads"},{"id":"C","text":"It turns all tasks into virtual threads"},{"id":"D","text":"It disables garbage collection"}]'::jsonb,
 'B', 'Thread pools bound OS thread overhead and reuse worker threads; note that production services should also bound task queues and shut down executors cleanly.', true),

('33333333-0012-0001-0001-000000000014', '33333333-0012-0001-0001-000000000014', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0005-0000-000000000000', '77777777-0001-0005-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Compose async pipelines using CompletableFuture.',
 'Which CompletableFuture method transforms the result of a previous stage asynchronously without blocking the calling thread?',
 '[{"id":"A","text":"get()"},{"id":"B","text":"thenApply()"},{"id":"C","text":"join()"},{"id":"D","text":"sleep()"}]'::jsonb,
 'B', 'thenApply() registers a non-blocking transformation callback, whereas get() and join() block the calling thread until completion.', true),

('33333333-0012-0001-0001-000000000015', '33333333-0012-0001-0001-000000000015', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0005-0000-000000000000', '77777777-0001-0005-0003-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Identify why volatile alone is insufficient for compound updates.',
 'Why is declaring a shared int counter as volatile insufficient to make counter++ thread-safe?',
 '[{"id":"A","text":"volatile only guarantees visibility and ordering, not atomicity of the read-modify-write operation"},{"id":"B","text":"volatile prevents threads from reading the variable"},{"id":"C","text":"volatile works only on String fields"},{"id":"D","text":"The JVM ignores volatile on 64-bit CPUs"}]'::jsonb,
 'A', 'counter++ is a compound read-modify-write; two threads can read the same value concurrently. Use AtomicInteger or synchronization for atomic increments.', true),

('33333333-0012-0001-0001-000000000016', '33333333-0012-0001-0001-000000000016', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0005-0000-000000000000', '77777777-0001-0005-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Choose ConcurrentHashMap for concurrent map access.',
 'What advantage does ConcurrentHashMap.computeIfAbsent provide over separate get() + put() calls on a HashMap?',
 '[{"id":"A","text":"It locks the entire JVM heap"},{"id":"B","text":"It performs the check-and-insert atomically per bucket/bin without external locking"},{"id":"C","text":"It allows null keys and null values"},{"id":"D","text":"It persists entries to disk automatically"}]'::jsonb,
 'B', 'ConcurrentHashMap.computeIfAbsent executes atomically for a key, preventing race conditions and ConcurrentModificationException.', true),

-- java.spring-persistence (need 2: 0017..0018)
('33333333-0012-0001-0001-000000000017', '33333333-0012-0001-0001-000000000017', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0006-0000-000000000000', '77777777-0001-0006-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Prefer constructor injection in Spring components.',
 'Why is constructor injection recommended over field @Autowired injection in Spring Boot services?',
 '[{"id":"A","text":"It makes dependencies explicit, supports final fields, and simplifies unit testing without a Spring container"},{"id":"B","text":"Field injection is deprecated in Java 21"},{"id":"C","text":"Constructor injection bypasses bean lifecycle validation"},{"id":"D","text":"It automatically makes all beans prototype-scoped"}]'::jsonb,
 'A', 'Constructor injection enables immutable final fields, guarantees required dependencies at instantiation, and lets unit tests pass mocks directly.', true),

('33333333-0012-0001-0001-000000000018', '33333333-0012-0001-0001-000000000018', 1,
 '22222222-2222-2222-2222-222222222201', '66666666-0001-0006-0000-000000000000', '77777777-0001-0006-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand Spring @Transactional proxy self-invocation pitfall.',
 'Why does calling a @Transactional method on this.saveHelper() from another non-transactional method in the same Spring bean NOT start a transaction?',
 '[{"id":"A","text":"Spring AOP proxies intercept external calls through the proxy, not internal this.method() self-invocations"},{"id":"B","text":"@Transactional only works on static methods"},{"id":"C","text":"Spring disables transactions for private and public methods alike"},{"id":"D","text":"Transactions require @Controller instead of @Service"}]'::jsonb,
 'A', 'Spring AOP creates a proxy around the bean; internal self-invocation bypasses the proxy unless extracted into another bean.', true),

-- ── JavaScript (2222...2202): +10 questions (0019..0028) ──
-- js.fundamentals (need 1: 0019)
('33333333-0012-0001-0001-000000000019', '33333333-0012-0001-0001-000000000019', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0001-0000-000000000000', '77777777-0002-0001-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish var, let, and const scoping and hoisting.',
 'What happens if you access a let variable before its declaration line in the same block?',
 '[{"id":"A","text":"It evaluates to undefined"},{"id":"B","text":"It throws a ReferenceError due to the Temporal Dead Zone"},{"id":"C","text":"It evaluates to null"},{"id":"D","text":"It reads the global window property automatically"}]'::jsonb,
 'B', 'let and const bindings are hoisted to the block but remain uninitialized in the Temporal Dead Zone until the declaration is evaluated.', true),

-- js.dom-browser (need 3: 0020..0022)
('33333333-0012-0001-0001-000000000020', '33333333-0012-0001-0001-000000000020', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0002-0000-000000000000', '77777777-0002-0002-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Prevent DOM XSS by choosing textContent over innerHTML.',
 'When rendering untrusted user-supplied text into a DOM element, why should you use element.textContent instead of element.innerHTML?',
 '[{"id":"A","text":"textContent automatically parses Markdown"},{"id":"B","text":"textContent inserts plain text without parsing HTML tags or executing scripts"},{"id":"C","text":"innerHTML is deprecated in modern browsers"},{"id":"D","text":"textContent is asynchronous"}]'::jsonb,
 'B', 'textContent treats the value strictly as text rather than HTML markup, preventing reflected/stored DOM XSS.', true),

('33333333-0012-0001-0001-000000000021', '33333333-0012-0001-0001-000000000021', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0002-0000-000000000000', '77777777-0002-0002-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use event delegation efficiently via event bubbling.',
 'How does event delegation work when attaching one click listener to a parent <ul> containing 500 <li> items?',
 '[{"id":"A","text":"The browser clones the listener onto all 500 child nodes"},{"id":"B","text":"Click events bubble up from the clicked child to the <ul>, where event.target identifies the origin"},{"id":"C","text":"It requires capture phase to be enabled"},{"id":"D","text":"It prevents default link navigation automatically"}]'::jsonb,
 'B', 'Event bubbling lets a single ancestor listener inspect event.target (or event.target.closest(...)) for dynamically added or numerous children.', true),

('33333333-0012-0001-0001-000000000022', '33333333-0012-0001-0001-000000000022', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0002-0000-000000000000', '77777777-0002-0002-0001-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish event.target from event.currentTarget.',
 'Inside a delegated click handler attached to a <div class="card"> containing a <button><span>Save</span></button>, what is event.currentTarget when the user clicks "Save"?',
 '[{"id":"A","text":"The <span> element"},{"id":"B","text":"The <button> element"},{"id":"C","text":"The <div class=\"card\"> element to which the handler is attached"},{"id":"D","text":"window"}]'::jsonb,
 'C', 'event.target is the deepest clicked element (<span>), whereas event.currentTarget is the element whose event listener is currently running (<div class="card">).', true),

-- js.async (need 2: 0023..0024)
('33333333-0012-0001-0001-000000000023', '33333333-0012-0001-0001-000000000023', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0003-0000-000000000000', '77777777-0002-0003-0002-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Combine independent async calls concurrently with Promise.all.',
 'When fetching two independent API endpoints (/profile and /careers) inside an async function, which pattern runs them concurrently?',
 '[{"id":"A","text":"await fetchProfile(); await fetchCareers();"},{"id":"B","text":"await Promise.all([fetchProfile(), fetchCareers()])"},{"id":"C","text":"Promise.resolve([fetchProfile, fetchCareers])"},{"id":"D","text":"setTimeout(() => fetchProfile(), 0)"}]'::jsonb,
 'B', 'Sequential awaits wait for the first request before starting the second; Promise.all starts both concurrently and awaits both results.', true),

('33333333-0012-0001-0001-000000000024', '33333333-0012-0001-0001-000000000024', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0003-0000-000000000000', '77777777-0002-0003-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Handle fetch() HTTP errors explicitly.',
 'Why does fetch() NOT reject its Promise when the server responds with HTTP 404 or 500?',
 '[{"id":"A","text":"fetch() only rejects on network failures or aborted requests; HTTP error statuses resolve with response.ok === false"},{"id":"B","text":"404 is treated as a successful JSON payload"},{"id":"C","text":"Browsers convert 500 into 200 automatically"},{"id":"D","text":"fetch() throws synchronously instead of returning a Promise"}]'::jsonb,
 'A', 'fetch() resolves whenever an HTTP response is received, so callers must check response.ok (or response.status) explicitly.', true),

-- js.modern-es (need 4: 0025..0028)
('33333333-0012-0001-0001-000000000025', '33333333-0012-0001-0001-000000000025', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0004-0000-000000000000', '77777777-0002-0004-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish named and default ES module exports.',
 'Which import syntax is valid for a module exporting `export function formatScore(n) {}`?',
 '[{"id":"A","text":"import formatScore from \"./score\""},{"id":"B","text":"import { formatScore } from \"./score\""},{"id":"C","text":"import * from \"./score\""},{"id":"D","text":"require.import(\"./score\")"}]'::jsonb,
 'B', 'Named exports must be imported with curly braces (or via `import * as ns`).', true),

('33333333-0012-0001-0001-000000000026', '33333333-0012-0001-0001-000000000026', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0004-0000-000000000000', '77777777-0002-0004-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand shallow copy semantics of object spread.',
 'What happens when you update `copy.profile.name = "A"` after `const copy = { ...original }`?',
 '[{"id":"A","text":"original.profile.name is unchanged because spread deep-clones all nested objects"},{"id":"B","text":"original.profile.name also changes because object spread performs a shallow copy"},{"id":"C","text":"A TypeError is thrown in strict mode"},{"id":"D","text":"copy.profile becomes undefined"}]'::jsonb,
 'B', 'Object spread `{ ...obj }` copies only top-level own enumerable properties; nested objects remain shared references.', true),

('33333333-0012-0001-0001-000000000027', '33333333-0012-0001-0001-000000000027', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0004-0000-000000000000', '77777777-0002-0004-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use nullish coalescing (??) vs logical OR (||) accurately.',
 'Given `const score = 0`, what do `score || 100` and `score ?? 100` evaluate to?',
 '[{"id":"A","text":"Both evaluate to 0"},{"id":"B","text":"score || 100 evaluates to 100, whereas score ?? 100 evaluates to 0"},{"id":"C","text":"Both evaluate to 100"},{"id":"D","text":"score ?? 100 throws a SyntaxError for numeric 0"}]'::jsonb,
 'B', '`||` falls back on any falsy value (including 0 and ""), whereas `??` only falls back on null or undefined, preserving valid 0 scores.', true),

('33333333-0012-0001-0001-000000000028', '33333333-0012-0001-0001-000000000028', 1,
 '22222222-2222-2222-2222-222222222202', '66666666-0002-0004-0000-000000000000', '77777777-0002-0004-0003-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Preserve immutability when sorting arrays in UI state.',
 'Why should you avoid calling `items.sort()` directly on a React state array?',
 '[{"id":"A","text":"Array.prototype.sort mutates the array in place, which can skip React re-renders and corrupt previous state"},{"id":"B","text":"Array.prototype.sort only sorts numbers"},{"id":"C","text":"Array.prototype.sort returns a Promise"},{"id":"D","text":"Array.prototype.sort removes duplicate elements"}]'::jsonb,
 'A', 'sort() mutates the array in place (unlike toSorted() or [...items].sort()), which violates React immutable state updates.', true),

-- ── HTML/CSS (2222...2203): +10 questions (0029..0038) ──
-- htmlcss.semantic-html (need 2: 0029..0030)
('33333333-0012-0001-0001-000000000029', '33333333-0012-0001-0001-000000000029', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0001-0000-000000000000', '77777777-0003-0001-0003-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Build keyboard-accessible custom disclosures with ARIA.',
 'Which attribute on an accordion toggle button communicates to screen readers whether its controlled panel is currently open?',
 '[{"id":"A","text":"aria-hidden"},{"id":"B","text":"aria-expanded"},{"id":"C","text":"aria-live"},{"id":"D","text":"tabindex=\"-1\""}]'::jsonb,
 'B', 'aria-expanded="true|false" announces the expanded/collapsed state of a disclosure button paired with aria-controls.', true),

('33333333-0012-0001-0001-000000000030', '33333333-0012-0001-0001-000000000030', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0001-0000-000000000000', '77777777-0003-0001-0001-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use native button elements for interactive actions.',
 'Why is <button type="button"> strongly preferred over <div onClick={...}> for triggering an in-page action?',
 '[{"id":"A","text":"<div> cannot receive CSS hover styles"},{"id":"B","text":"Native <button> provides built-in keyboard focus, Enter/Space activation, and button role semantics"},{"id":"C","text":"<button> automatically submits forms even with type=\"button\""},{"id":"D","text":"Screen readers ignore <button> elements"}]'::jsonb,
 'B', 'Native <button> elements are focusable via Tab, activate on Enter/Space, and expose the button role without extra ARIA/key handlers.', true),

-- htmlcss.box-model-selectors (need 2: 0031..0032)
('33333333-0012-0001-0001-000000000031', '33333333-0012-0001-0001-000000000031', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0002-0000-000000000000', '77777777-0003-0002-0003-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Choose accessible relative typography units (rem vs px).',
 'Why is rem generally preferred over px for font sizes in accessible web applications?',
 '[{"id":"A","text":"rem scales proportionally if the user changes their browser root font size"},{"id":"B","text":"px is not supported on mobile browsers"},{"id":"C","text":"rem is always equal to 10px"},{"id":"D","text":"rem prevents text wrapping"}]'::jsonb,
 'A', 'rem is relative to the root <html> font size, respecting user browser zoom and accessibility font-size preferences.', true),

('33333333-0012-0001-0001-000000000032', '33333333-0012-0001-0001-000000000032', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0002-0000-000000000000', '77777777-0003-0002-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Compare CSS selector specificity accurately.',
 'Which CSS selector has the highest specificity?',
 '[{"id":"A","text":"ul li a.active"},{"id":"B","text":".nav .item .link"},{"id":"C","text":"#sidebar a"},{"id":"D","text":"nav > ul > li > a:hover"}]'::jsonb,
 'C', 'Specificity weights (ID, class/attribute/pseudo-class, element): `#sidebar a` is (1,0,1), which outranks (0,3,0), (0,1,3), and (0,1,4).', true),

-- htmlcss.layout (need 2: 0033..0034)
('33333333-0012-0001-0001-000000000033', '33333333-0012-0001-0001-000000000033', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0003-0000-000000000000', '77777777-0003-0003-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand CSS stacking contexts and position: sticky.',
 'What CSS condition can silently prevent `position: sticky; top: 0;` from sticking inside a scrolling page?',
 '[{"id":"A","text":"An ancestor element has `overflow: hidden` or `overflow: auto` without a constrained height"},{"id":"B","text":"The element has a background color"},{"id":"C","text":"The element uses Flexbox"},{"id":"D","text":"The element has a z-index of 10"}]'::jsonb,
 'A', 'position: sticky sticks relative to its nearest scrolling ancestor; setting overflow: hidden/auto on an ancestor traps or disables sticky behavior relative to the viewport.', true),

('33333333-0012-0001-0001-000000000034', '33333333-0012-0001-0001-000000000034', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0003-0000-000000000000', '77777777-0003-0003-0001-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Prevent flex children from overflowing their container.',
 'Why can a flex item containing a long unbroken string or code block overflow its flex container, and how is it fixed?',
 '[{"id":"A","text":"Flex items default to `min-width: auto`; setting `min-width: 0` on the flex child allows it to shrink"},{"id":"B","text":"Flex items default to `position: absolute`"},{"id":"C","text":"Flexbox ignores width rules completely"},{"id":"D","text":"You must set `display: inline` on the parent"}]'::jsonb,
 'A', 'Flex items have `min-width: auto` by default, preventing shrinking below intrinsic content width; `min-width: 0` (Tailwind `min-w-0`) enables truncation/wrapping.', true),

-- htmlcss.responsive (need 4: 0035..0038)
('33333333-0012-0001-0001-000000000035', '33333333-0012-0001-0001-000000000035', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0004-0000-000000000000', '77777777-0003-0004-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use mobile-first media queries with min-width.',
 'In a mobile-first CSS architecture (such as Tailwind CSS), what does a `@media (min-width: 768px)` rule do?',
 '[{"id":"A","text":"Applies styles only to screens narrower than 768px"},{"id":"B","text":"Applies base styles to mobile first, then layers tablet/desktop overrides at 768px and wider"},{"id":"C","text":"Hides the element on desktop screens"},{"id":"D","text":"Disables viewport zooming"}]'::jsonb,
 'B', 'Mobile-first styling defines small-screen layout as the default and uses min-width breakpoints to progressively enhance wider viewports.', true),

('33333333-0012-0001-0001-000000000036', '33333333-0012-0001-0001-000000000036', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0004-0000-000000000000', '77777777-0003-0004-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Build responsive grids without hardcoded breakpoints using auto-fit/minmax.',
 'What does `grid-template-columns: repeat(auto-fit, minmax(260px, 1fr))` achieve?',
 '[{"id":"A","text":"Forces exactly 3 columns on every screen"},{"id":"B","text":"Automatically wraps cards into as many >=260px columns as fit the available width"},{"id":"C","text":"Creates a single fixed-height row"},{"id":"D","text":"Removes grid gaps on mobile"}]'::jsonb,
 'B', 'repeat(auto-fit, minmax(260px, 1fr)) creates fluid, responsive columns that adapt to container width without horizontal overflow.', true),

('33333333-0012-0001-0001-000000000037', '33333333-0012-0001-0001-000000000037', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0004-0000-000000000000', '77777777-0003-0004-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Contain wide tables and charts cleanly on narrow mobile viewports.',
 'Which pattern best prevents a wide data table from causing page-level horizontal scrolling on a 360px mobile screen?',
 '[{"id":"A","text":"Wrap the table in a container with `overflow-x: auto` (or stack rows on mobile)"},{"id":"B","text":"Set `body { overflow: hidden }`"},{"id":"C","text":"Set `table { width: 1200px }`"},{"id":"D","text":"Remove the viewport meta tag"}]'::jsonb,
 'A', 'Scoping horizontal scroll to the table wrapper (overflow-x: auto) or adapting to a stacked card layout keeps documentElement.scrollWidth <= innerWidth.', true),

('33333333-0012-0001-0001-000000000038', '33333333-0012-0001-0001-000000000038', 1,
 '22222222-2222-2222-2222-222222222203', '66666666-0003-0004-0000-000000000000', '77777777-0003-0004-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Compare container queries (@container) vs viewport media queries.',
 'When are CSS container queries (`@container`) more appropriate than viewport `@media` queries?',
 '[{"id":"A","text":"When styling a reusable card component whose layout depends on its parent sidebar/grid slot width rather than the full browser window"},{"id":"B","text":"When setting the page <title>"},{"id":"C","text":"When loading external fonts"},{"id":"D","text":"When disabling dark mode"}]'::jsonb,
 'A', 'Container queries let components adapt to their enclosing container dimensions regardless of where on the page they are placed.', true),

-- ── REST (2222...2204): +10 questions (0039..0048) ──
-- rest.http-foundations (need 2: 0039..0040)
('33333333-0012-0001-0001-000000000039', '33333333-0012-0001-0001-000000000039', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0001-0000-000000000000', '77777777-0004-0001-0003-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use HTTP Content-Type and Accept headers accurately.',
 'Which HTTP request header tells a REST server which media type (e.g., application/json) the client is sending in the request body?',
 '[{"id":"A","text":"Accept"},{"id":"B","text":"Content-Type"},{"id":"C","text":"Authorization"},{"id":"D","text":"Cache-Control"}]'::jsonb,
 'B', 'Content-Type describes the media type of the request/response body, whereas Accept indicates the media types the client can process in the response.', true),

('33333333-0012-0001-0001-000000000040', '33333333-0012-0001-0001-000000000040', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0001-0000-000000000000', '77777777-0004-0001-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Select accurate 4xx HTTP status codes (401 vs 403 vs 409).',
 'Which HTTP status code is most appropriate when an authenticated STUDENT attempts to access an ADMIN-only endpoint?',
 '[{"id":"A","text":"401 Unauthorized"},{"id":"B","text":"403 Forbidden"},{"id":"C","text":"400 Bad Request"},{"id":"D","text":"502 Bad Gateway"}]'::jsonb,
 'B', '401 indicates missing/invalid authentication credentials, whereas 403 indicates the caller is authenticated but lacks permission for the action.', true),

-- rest.api-design (need 2: 0041..0042)
('33333333-0012-0001-0001-000000000041', '33333333-0012-0001-0001-000000000041', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0002-0000-000000000000', '77777777-0004-0002-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Design clean noun-based REST resource URIs.',
 'Which URI best follows RESTful resource-naming conventions for retrieving tasks inside a specific roadmap?',
 '[{"id":"A","text":"GET /api/v1/getRoadmapTasks?id=42"},{"id":"B","text":"GET /api/v1/roadmaps/42/tasks"},{"id":"C","text":"POST /api/v1/roadmap/fetchTasks"},{"id":"D","text":"GET /api/v1/deleteOrGetTasks/42"}]'::jsonb,
 'B', 'RESTful URIs model plural resource nouns and hierarchy (/roadmaps/{id}/tasks) while HTTP methods express the action (GET).', true),

('33333333-0012-0001-0001-000000000042', '33333333-0012-0001-0001-000000000042', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0002-0000-000000000000', '77777777-0004-0002-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Design consistent structured API error payloads.',
 'Why should a REST API return a consistent structured JSON error body (status, code, message, fieldErrors) instead of raw framework stack traces?',
 '[{"id":"A","text":"Raw stack traces leak internal implementation details and break deterministic client error handling"},{"id":"B","text":"JSON error bodies bypass TLS encryption"},{"id":"C","text":"HTTP 400 responses cannot carry a body"},{"id":"D","text":"Stack traces make responses smaller"}]'::jsonb,
 'A', 'Consistent error schemas allow clients to render actionable messages and field validation errors without exposing internal class/SQL details.', true),

-- rest.security-cors (need 2: 0043..0044)
('33333333-0012-0001-0001-000000000043', '33333333-0012-0001-0001-000000000043', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0003-0000-000000000000', '77777777-0004-0003-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Implement informative HTTP 429 rate-limiting responses.',
 'When an API rejects a client request due to rate limiting, which HTTP status code and header inform the client when to retry?',
 '[{"id":"A","text":"403 Forbidden and Content-Length"},{"id":"B","text":"429 Too Many Requests and Retry-After"},{"id":"C","text":"503 Service Unavailable and Set-Cookie"},{"id":"D","text":"409 Conflict and ETag"}]'::jsonb,
 'B', 'HTTP 429 Too Many Requests paired with Retry-After indicates rate-limit throttling and how many seconds to wait before retrying.', true),

('33333333-0012-0001-0001-000000000044', '33333333-0012-0001-0001-000000000044', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0003-0000-000000000000', '77777777-0004-0003-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Configure CORS with credentials safely.',
 'Why do browsers reject `Access-Control-Allow-Origin: *` when a cross-origin request is sent with `credentials: "include"`?',
 '[{"id":"A","text":"The Fetch/CORS specification forbids wildcard origin when credentials/cookies are included; an explicit allowed origin is required"},{"id":"B","text":"Cookies only work over HTTP, not HTTPS"},{"id":"C","text":"Wildcard origins disable GET requests"},{"id":"D","text":"Browsers ignore Access-Control-Allow-Origin on POST"}]'::jsonb,
 'A', 'Allowing arbitrary origins with credentialed requests would expose authenticated data to any third-party site; exact origin echoing is required.', true),

-- rest.spring-implementation (need 4: 0045..0048)
('33333333-0012-0001-0001-000000000045', '33333333-0012-0001-0001-000000000045', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0004-0000-000000000000', '77777777-0004-0004-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Keep Spring REST controllers thin.',
 'Which responsibility belongs in a Spring @RestController rather than a @Service?',
 '[{"id":"A","text":"Parsing HTTP path/query/body inputs, triggering @Valid, and returning ResponseEntity status codes"},{"id":"B","text":"Running multi-step database transactions and business scoring formulas"},{"id":"C","text":"Executing native SQL migrations"},{"id":"D","text":"Hashing passwords with BCrypt"}]'::jsonb,
 'A', 'Controllers handle HTTP transport concerns (routing, validation, status codes), delegating domain logic and transactions to services.', true),

('33333333-0012-0001-0001-000000000046', '33333333-0012-0001-0001-000000000046', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0004-0000-000000000000', '77777777-0004-0004-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Enforce DTO boundaries at API edges.',
 'Why should a Spring Boot API use dedicated request/response DTO records instead of accepting @Entity classes in @RequestBody?',
 '[{"id":"A","text":"Binding directly to @Entity classes risks mass-assignment vulnerabilities (e.g., overwriting role or userId) and couples API contracts to DB schema"},{"id":"B","text":"Jackson cannot serialize Java records"},{"id":"C","text":"@Entity classes cannot have constructors"},{"id":"D","text":"DTOs disable Bean Validation"}]'::jsonb,
 'A', 'DTOs strictly whitelist accepted fields and returned projections, preventing mass assignment and lazy-loading serialization failures.', true),

('33333333-0012-0001-0001-000000000047', '33333333-0012-0001-0001-000000000047', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0004-0000-000000000000', '77777777-0004-0004-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Centralize error mapping with @RestControllerAdvice.',
 'What is the primary benefit of `@RestControllerAdvice` in a Spring Boot application?',
 '[{"id":"A","text":"It caches all GET responses in memory"},{"id":"B","text":"It centralizes exception-to-HTTP-response mapping across all controllers in one place"},{"id":"C","text":"It replaces Spring Security filters"},{"id":"D","text":"It runs Flyway migrations on startup"}]'::jsonb,
 'B', '@RestControllerAdvice intercepts controller exceptions globally and maps them to consistent ApiErrorResponse payloads.', true),

('33333333-0012-0001-0001-000000000048', '33333333-0012-0001-0001-000000000048', 1,
 '22222222-2222-2222-2222-222222222204', '66666666-0004-0004-0000-000000000000', '77777777-0004-0004-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Prevent Open-Session-In-View lazy loading surprises.',
 'Why do production Spring Boot APIs commonly set `spring.jpa.open-in-view: false`?',
 '[{"id":"A","text":"To close database connections before controller JSON serialization, forcing services to fetch needed data deterministically without hidden N+1 queries"},{"id":"B","text":"To disable JPA repositories"},{"id":"C","text":"To allow SQL injection"},{"id":"D","text":"To run queries outside transactions"}]'::jsonb,
 'A', 'With OSIV disabled, lazy proxies cannot trigger surprise SQL during Jackson serialization, keeping query count and DB connection hold-time predictable.', true),

-- ── SQL (2222...2205): +10 questions (0049..0058) ──
-- sql.query-basics (need 4: 0049..0052)
('33333333-0012-0001-0001-000000000049', '33333333-0012-0001-0001-000000000049', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0001-0000-000000000000', '77777777-0005-0001-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand SQL logical query execution order.',
 'In what logical order does SQL evaluate SELECT, FROM, WHERE, and ORDER BY?',
 '[{"id":"A","text":"SELECT -> FROM -> WHERE -> ORDER BY"},{"id":"B","text":"FROM -> WHERE -> SELECT -> ORDER BY"},{"id":"C","text":"ORDER BY -> WHERE -> FROM -> SELECT"},{"id":"D","text":"WHERE -> SELECT -> FROM -> ORDER BY"}]'::jsonb,
 'B', 'SQL logically resolves source tables (FROM), filters rows (WHERE), projects expressions (SELECT), and then sorts the result (ORDER BY).', true),

('33333333-0012-0001-0001-000000000050', '33333333-0012-0001-0001-000000000050', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0001-0000-000000000000', '77777777-0005-0001-0002-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Handle SQL three-valued NULL logic accurately.',
 'What does the predicate `WHERE topic_id = NULL` match in standard SQL / PostgreSQL?',
 '[{"id":"A","text":"All rows where topic_id is NULL"},{"id":"B","text":"Zero rows, because `= NULL` evaluates to UNKNOWN; you must use `IS NULL`"},{"id":"C","text":"All rows in the table"},{"id":"D","text":"It raises a syntax error"}]'::jsonb,
 'B', 'In SQL three-valued logic, comparing anything with NULL using = or <> yields UNKNOWN (treated as false in WHERE); use IS NULL or IS NOT NULL.', true),

('33333333-0012-0001-0001-000000000051', '33333333-0012-0001-0001-000000000051', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0001-0000-000000000000', '77777777-0005-0001-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Write deterministic paginated queries with ORDER BY + LIMIT.',
 'Why is using `LIMIT 10` without an `ORDER BY` clause risky in PostgreSQL?',
 '[{"id":"A","text":"PostgreSQL rejects LIMIT without ORDER BY"},{"id":"B","text":"Without ORDER BY, row order is unspecified and can vary across executions or vacuum runs"},{"id":"C","text":"LIMIT without ORDER BY returns all rows"},{"id":"D","text":"It locks the table exclusively"}]'::jsonb,
 'B', 'Relational sets are unordered; always pair LIMIT/OFFSET with a deterministic ORDER BY (including a unique tie-breaker like id).', true),

('33333333-0012-0001-0001-000000000052', '33333333-0012-0001-0001-000000000052', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0001-0000-000000000000', '77777777-0005-0001-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use COALESCE and NULL-safe comparisons in PostgreSQL.',
 'Which PostgreSQL expression safely treats two NULL values as equal when indexing or comparing?',
 '[{"id":"A","text":"a = b"},{"id":"B","text":"a IS NOT DISTINCT FROM b"},{"id":"C","text":"a == b"},{"id":"D","text":"a != b"}]'::jsonb,
 'B', '`IS NOT DISTINCT FROM` compares values as equal even when both are NULL (returning TRUE for NULL vs NULL and FALSE for NULL vs non-NULL).', true),

-- sql.joins-aggregation (need 1: 0053)
('33333333-0012-0001-0001-000000000053', '33333333-0012-0001-0001-000000000053', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0002-0000-000000000000', '77777777-0005-0002-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish COUNT(*) from COUNT(column) with NULLs.',
 'In `SELECT COUNT(*), COUNT(topic_id) FROM learning_resources`, what is the difference if 14 of 32 rows have `topic_id IS NULL`?',
 '[{"id":"A","text":"Both return 32"},{"id":"B","text":"COUNT(*) returns 32 while COUNT(topic_id) returns 18"},{"id":"C","text":"COUNT(*) returns 18 while COUNT(topic_id) returns 32"},{"id":"D","text":"COUNT(topic_id) throws an error on NULLs"}]'::jsonb,
 'B', 'COUNT(*) counts all rows including NULLs, whereas COUNT(column) counts only rows where that column is NOT NULL.', true),

-- sql.schema-integrity (need 2: 0054..0055)
('33333333-0012-0001-0001-000000000054', '33333333-0012-0001-0001-000000000054', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0003-0000-000000000000', '77777777-0005-0003-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Enforce conditional invariants with CHECK constraints.',
 'Why should you add `CHECK (subtopic_id IS NULL OR topic_id IS NOT NULL)` alongside a composite `FOREIGN KEY (subtopic_id, topic_id)` in PostgreSQL?',
 '[{"id":"A","text":"Default MATCH SIMPLE composite FKs are skipped if topic_id is NULL, so the CHECK prevents an orphan subtopic_id without topic_id"},{"id":"B","text":"Composite FKs cannot reference UUIDs"},{"id":"C","text":"CHECK constraints create B-tree indexes automatically"},{"id":"D","text":"MATCH SIMPLE forbids all NULLs"}]'::jsonb,
 'A', 'In PostgreSQL default MATCH SIMPLE mode, a multi-column FK check is bypassed if any column is NULL; an explicit CHECK closes that loophole.', true),

('33333333-0012-0001-0001-000000000055', '33333333-0012-0001-0001-000000000055', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0003-0000-000000000000', '77777777-0005-0003-0003-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use partial unique indexes for conditional uniqueness.',
 'How does `CREATE UNIQUE INDEX uq_roadmaps_active ON roadmaps(user_id, role_id) WHERE status = ''ACTIVE''` help a backend?',
 '[{"id":"A","text":"It guarantees at most one ACTIVE roadmap per (user, role) while allowing multiple ARCHIVED roadmaps"},{"id":"B","text":"It deletes ARCHIVED roadmaps automatically"},{"id":"C","text":"It prevents inserting any new roadmap"},{"id":"D","text":"It indexes only ARCHIVED rows"}]'::jsonb,
 'A', 'A partial unique index enforces uniqueness only on rows matching the WHERE predicate, preserving historical archived rows.', true),

-- sql.indexing-tuning (need 3: 0056..0058)
('33333333-0012-0001-0001-000000000056', '33333333-0012-0001-0001-000000000056', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0004-0000-000000000000', '77777777-0005-0004-0001-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand leftmost prefix rule in composite B-tree indexes.',
 'Given a composite B-tree index on `(user_id, status, submitted_at)`, which query is LEAST likely to use the index efficiently?',
 '[{"id":"A","text":"WHERE user_id = ? AND status = ''SUBMITTED''"},{"id":"B","text":"WHERE user_id = ? ORDER BY submitted_at DESC"},{"id":"C","text":"WHERE submitted_at > NOW() - INTERVAL ''7 days''"},{"id":"D","text":"WHERE user_id = ?"}]'::jsonb,
 'C', 'A composite B-tree index is ordered by its leading column (user_id); filtering only on the trailing column submitted_at cannot use the leftmost prefix.', true),

('33333333-0012-0001-0001-000000000057', '33333333-0012-0001-0001-000000000057', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0004-0000-000000000000', '77777777-0005-0004-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish EXPLAIN from EXPLAIN ANALYZE.',
 'What is the key difference between `EXPLAIN` and `EXPLAIN ANALYZE` in PostgreSQL?',
 '[{"id":"A","text":"EXPLAIN shows only the planner''s estimated plan without running the query; EXPLAIN ANALYZE executes the query and reports actual row counts and timings"},{"id":"B","text":"EXPLAIN ANALYZE never executes writes"},{"id":"C","text":"EXPLAIN creates missing indexes"},{"id":"D","text":"They are identical aliases"}]'::jsonb,
 'A', 'EXPLAIN ANALYZE actually runs the statement (wrap writes in BEGIN; ... ROLLBACK; when testing) and compares estimated vs actual rows/time.', true),

('33333333-0012-0001-0001-000000000058', '33333333-0012-0001-0001-000000000058', 1,
 '22222222-2222-2222-2222-222222222205', '66666666-0005-0004-0000-000000000000', '77777777-0005-0004-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Recognize index write overhead trade-offs.',
 'Why should you avoid adding B-tree indexes to every column of a write-heavy table?',
 '[{"id":"A","text":"Each index slows down INSERT/UPDATE/DELETE operations and consumes extra storage"},{"id":"B","text":"PostgreSQL allows at most 2 indexes per table"},{"id":"C","text":"Indexes make SELECT queries slower"},{"id":"D","text":"Indexes disable foreign keys"}]'::jsonb,
 'A', 'Every index must be maintained on writes and takes disk/buffer memory, so index selectively for actual query predicates and join keys.', true);

-- ── Python (2222...2206): +10 questions (0059..0068) ──
-- python.fundamentals (need 3: 0059..0061)
INSERT INTO questions (
    id, question_group_id, version, skill_id, topic_id, subtopic_id,
    difficulty, question_type, provenance, review_status, learning_objective,
    prompt, options, correct_option_id, explanation, active
) VALUES
('33333333-0012-0001-0001-000000000059', '33333333-0012-0001-0001-000000000059', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0001-0000-000000000000', '77777777-0006-0001-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use Python sequence slicing accurately.',
 'What does `nums[1:4]` evaluate to when `nums = [10, 20, 30, 40, 50]`?',
 '[{"id":"A","text":"[10, 20, 30, 40]"},{"id":"B","text":"[20, 30, 40]"},{"id":"C","text":"[20, 30, 40, 50]"},{"id":"D","text":"[10, 20, 30]"}]'::jsonb,
 'B', 'Python slices `[start:stop]` are start-inclusive and stop-exclusive, returning indices 1, 2, and 3.', true),

('33333333-0012-0001-0001-000000000060', '33333333-0012-0001-0001-000000000060', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0001-0000-000000000000', '77777777-0006-0001-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish list comprehensions from generator expressions.',
 'When processing 10 million log lines with `sum(...)`, why is a generator expression `(len(line) for line in f)` preferred over `[len(line) for line in f]`?',
 '[{"id":"A","text":"A generator expression yields items lazily one at a time in O(1) memory instead of materializing a 10M-element list"},{"id":"B","text":"List comprehensions cannot iterate over files"},{"id":"C","text":"Generator expressions run across multiple CPU cores automatically"},{"id":"D","text":"sum() rejects lists"}]'::jsonb,
 'A', 'Generator expressions evaluate lazily without allocating an intermediate list in memory.', true),

('33333333-0012-0001-0001-000000000061', '33333333-0012-0001-0001-000000000061', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0001-0000-000000000000', '77777777-0006-0001-0001-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Avoid Python mutable default argument bugs.',
 'Why is `def add_tag(tag, tags=[]):` considered a bug-prone Python pattern?',
 '[{"id":"A","text":"Default argument objects are evaluated once at function definition time, so all calls share and mutate the same list"},{"id":"B","text":"Lists cannot be empty in Python"},{"id":"C","text":"It causes a SyntaxError in Python 3"},{"id":"D","text":"tags is reset to None on every call"}]'::jsonb,
 'A', 'Use `tags=None` and initialize `tags = [] if tags is None else tags` inside the function body.', true),

-- python.data-structures (need 1: 0062)
('33333333-0012-0001-0001-000000000062', '33333333-0012-0001-0001-000000000062', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0002-0000-000000000000', '77777777-0006-0002-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand hashability requirements for dict keys and set elements.',
 'Why can a `tuple` of ints `(1, 2)` be used as a Python `dict` key whereas a `list` `[1, 2]` cannot?',
 '[{"id":"A","text":"Tuples of immutable items are hashable, whereas lists are mutable and unhashable"},{"id":"B","text":"Dict keys must always be length 2"},{"id":"C","text":"Lists are slower to print"},{"id":"D","text":"Tuples cannot contain integers"}]'::jsonb,
 'A', 'Dictionary keys require a stable hash (__hash__) and equality (__eq__); mutable built-in lists are unhashable.', true),

-- python.tooling-env (need 4: 0063..0066)
('33333333-0012-0001-0001-000000000063', '33333333-0012-0001-0001-000000000063', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0003-0000-000000000000', '77777777-0006-0003-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Isolate project dependencies with virtual environments.',
 'What problem does `python -m venv .venv` solve?',
 '[{"id":"A","text":"It compiles Python scripts into native C binaries"},{"id":"B","text":"It isolates project-specific package versions from global Python and other projects"},{"id":"C","text":"It replaces Git version control"},{"id":"D","text":"It encrypts source files"}]'::jsonb,
 'B', 'Virtual environments prevent dependency version conflicts across projects and keep system Python clean.', true),

('33333333-0012-0001-0001-000000000064', '33333333-0012-0001-0001-000000000064', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0003-0000-000000000000', '77777777-0006-0003-0002-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Guard script entrypoints with __name__ == "__main__".',
 'Why do reusable Python modules wrap CLI execution inside `if __name__ == "__main__":`?',
 '[{"id":"A","text":"So the script block runs only when executed directly, not when another module imports functions from it"},{"id":"B","text":"Because Python ignores functions outside that block"},{"id":"C","text":"To enable multithreading"},{"id":"D","text":"To speed up pip install"}]'::jsonb,
 'A', 'When imported, `__name__` equals the module name rather than `"__main__"`, preventing unintended side effects on import.', true),

('33333333-0012-0001-0001-000000000065', '33333333-0012-0001-0001-000000000065', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0003-0000-000000000000', '77777777-0006-0003-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Write clean pytest unit tests and fixtures.',
 'In `pytest`, what does `@pytest.mark.parametrize` allow you to do?',
 '[{"id":"A","text":"Run a single test function across multiple input/expected-output cases, reporting each case separately"},{"id":"B","text":"Skip all tests in CI"},{"id":"C","text":"Mock the operating system kernel"},{"id":"D","text":"Measure production render memory"}]'::jsonb,
 'A', '@pytest.mark.parametrize eliminates duplicated test functions while giving clear per-case failure diagnostics.', true),

('33333333-0012-0001-0001-000000000066', '33333333-0012-0001-0001-000000000066', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0003-0000-000000000000', '77777777-0006-0003-0001-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Pin dependencies deterministically for reproducible builds.',
 'Why should a team commit a pinned lock/requirements file (e.g., `pip freeze` or lockfile) rather than unpinned package names?',
 '[{"id":"A","text":"To ensure CI and teammates install identical tested library versions rather than breaking on unexpected upstream releases"},{"id":"B","text":"Unpinned requirements cannot be installed over HTTPS"},{"id":"C","text":"Pinned files remove the need for a virtual environment"},{"id":"D","text":"pip refuses to install without == constraints"}]'::jsonb,
 'A', 'Pinned dependencies guarantee reproducible builds and prevent surprise breaking changes from transitive upgrades.', true),

-- python.data-ecosystem (need 2: 0067..0068)
('33333333-0012-0001-0001-000000000067', '33333333-0012-0001-0001-000000000067', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0004-0000-000000000000', '77777777-0006-0004-0003-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Handle missing values cleanly in pandas DataFrames.',
 'In `pandas`, what does `df.dropna(subset=["score"])` do?',
 '[{"id":"A","text":"Deletes the entire score column"},{"id":"B","text":"Returns a DataFrame removing only rows where `score` is NaN/None"},{"id":"C","text":"Replaces NaN values with 0 in place"},{"id":"D","text":"Sorts rows by score descending"}]'::jsonb,
 'B', 'dropna(subset=["score"]) filters out rows missing a value in the specified column(s) without dropping rows missing values elsewhere.', true),

('33333333-0012-0001-0001-000000000068', '33333333-0012-0001-0001-000000000068', 1,
 '22222222-2222-2222-2222-222222222206', '66666666-0006-0004-0000-000000000000', '77777777-0006-0004-0003-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Avoid pandas SettingWithCopyWarning via .loc indexing.',
 'Why should you write `df.loc[df["score"] > 80, "tier"] = "HIGH"` instead of chained indexing `df[df["score"] > 80]["tier"] = "HIGH"`?',
 '[{"id":"A","text":"Chained indexing may mutate a temporary copy instead of the original DataFrame, triggering SettingWithCopyWarning"},{"id":"B","text":".loc skips boolean filtering"},{"id":"C","text":"Chained indexing is faster"},{"id":"D","text":".loc only works on Series"}]'::jsonb,
 'A', 'Using single-step `.loc[row_mask, col]` guarantees assignment directly on the target DataFrame.', true),

-- ── Statistics (2222...2207): +10 questions (0069..0078) ──
-- stats.descriptive (need 2: 0069..0070)
('33333333-0012-0001-0001-000000000069', '33333333-0012-0001-0001-000000000069', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0001-0000-000000000000', '77777777-0007-0001-0003-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Interpret skewness using mean vs median.',
 'In a strongly right-skewed salary distribution (with a few very high outliers), how does the mean typically compare to the median?',
 '[{"id":"A","text":"Mean is greater than median"},{"id":"B","text":"Mean is less than median"},{"id":"C","text":"Mean equals median"},{"id":"D","text":"Median becomes negative"}]'::jsonb,
 'A', 'Extreme high outliers pull the arithmetic mean upward while the median remains resistant.', true),

('33333333-0012-0001-0001-000000000070', '33333333-0012-0001-0001-000000000070', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0001-0000-000000000000', '77777777-0007-0001-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Measure robust spread with Interquartile Range (IQR).',
 'Which spread metric is most resistant to extreme outliers in a dataset?',
 '[{"id":"A","text":"Range (max - min)"},{"id":"B","text":"Interquartile Range (Q3 - Q1)"},{"id":"C","text":"Variance"},{"id":"D","text":"Standard deviation"}]'::jsonb,
 'B', 'IQR measures the middle 50% of ordered values (Q3 - Q1), so extreme tails do not distort it.', true),

-- stats.probability (need 3: 0071..0073)
('33333333-0012-0001-0001-000000000071', '33333333-0012-0001-0001-000000000071', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0002-0000-000000000000', '77777777-0007-0002-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Compute conditional probability from definition.',
 'If P(A and B) = 0.15 and P(B) = 0.50, what is the conditional probability P(A | B)?',
 '[{"id":"A","text":"0.075"},{"id":"B","text":"0.30"},{"id":"C","text":"0.65"},{"id":"D","text":"0.35"}]'::jsonb,
 'B', 'By definition, P(A | B) = P(A and B) / P(B) = 0.15 / 0.50 = 0.30.', true),

('33333333-0012-0001-0001-000000000072', '33333333-0012-0001-0001-000000000072', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0002-0000-000000000000', '77777777-0007-0002-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Compute expected value of a discrete random variable.',
 'A fair 4-question multiple-choice quiz awards +4 for a correct guess and 0 otherwise. If a student guesses randomly on all 4 independent questions (1/4 chance each), what is the expected score?',
 '[{"id":"A","text":"1"},{"id":"B","text":"4"},{"id":"C","text":"8"},{"id":"D","text":"2"}]'::jsonb,
 'B', 'Each question has expected value 4 * (1/4) = 1; by linearity of expectation, 4 questions yield 4 * 1 = 4.', true),

('33333333-0012-0001-0001-000000000073', '33333333-0012-0001-0001-000000000073', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0002-0000-000000000000', '77777777-0007-0002-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Apply Bayes theorem to base-rate problems.',
 'A rare bug affects 1% of builds. A detector flags 90% of buggy builds (true positive) and 10% of clean builds (false positive). Roughly what is P(buggy | flagged)?',
 '[{"id":"A","text":"90%"},{"id":"B","text":"~8.3% (0.009 / (0.009 + 0.099))"},{"id":"C","text":"50%"},{"id":"D","text":"1%"}]'::jsonb,
 'B', 'Out of 1000 builds, ~10 are buggy (9 flagged) and ~990 are clean (99 flagged), so 9 / 108 ≈ 8.3% are truly buggy (base-rate effect).', true),

-- stats.inference (need 3: 0074..0076)
('33333333-0012-0001-0001-000000000074', '33333333-0012-0001-0001-000000000074', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0003-0000-000000000000', '77777777-0007-0003-0001-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Apply the Central Limit Theorem to sample means.',
 'According to the Central Limit Theorem, as independent sample size n grows large, what happens to the sampling distribution of the sample mean?',
 '[{"id":"A","text":"It approaches a normal distribution centered at the population mean with standard error sigma / sqrt(n)"},{"id":"B","text":"Its variance increases proportionally to n"},{"id":"C","text":"It becomes uniform regardless of population shape"},{"id":"D","text":"It requires the original population to be strictly normal"}]'::jsonb,
 'A', 'For sufficiently large n with finite variance, the sample mean distribution is approximately normal with spread shrinking as 1/sqrt(n).', true),

('33333333-0012-0001-0001-000000000075', '33333333-0012-0001-0001-000000000075', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0003-0000-000000000000', '77777777-0007-0003-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Interpret 95% confidence intervals accurately.',
 'What is the frequentist meaning of a 95% confidence interval [68, 76] for a population mean?',
 '[{"id":"A","text":"95% of individual students scored between 68 and 76"},{"id":"B","text":"If we repeated the sampling procedure many times, ~95% of constructed intervals would contain the true population mean"},{"id":"C","text":"There is a 95% chance the sample mean changes next week"},{"id":"D","text":"The true mean is guaranteed to be 72"}]'::jsonb,
 'B', 'Confidence refers to the long-run coverage rate of the interval construction procedure across repeated samples.', true),

('33333333-0012-0001-0001-000000000076', '33333333-0012-0001-0001-000000000076', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0003-0000-000000000000', '77777777-0007-0003-0003-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish statistical significance from practical significance.',
 'With 100,000 samples, an A/B test finds a 0.1% conversion lift with p = 0.0001. What should a product engineer conclude?',
 '[{"id":"A","text":"The difference is statistically significant, but engineering cost vs 0.1% practical impact must still be evaluated"},{"id":"B","text":"The effect size must be huge because p is tiny"},{"id":"C","text":"p = 0.0001 proves 99.99% lift"},{"id":"D","text":"The null hypothesis is proven false with zero chance of error"}]'::jsonb,
 'A', 'Very large sample sizes make tiny, practically negligible differences statistically significant; always inspect effect size and confidence intervals.', true),

-- stats.correlation-regression (need 2: 0077..0078)
('33333333-0012-0001-0001-000000000077', '33333333-0012-0001-0001-000000000077', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0004-0000-000000000000', '77777777-0007-0004-0002-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand OLS linear regression objective.',
 'What quantity does Ordinary Least Squares (OLS) linear regression minimize?',
 '[{"id":"A","text":"The sum of absolute residuals"},{"id":"B","text":"The sum of squared vertical residuals between observed and predicted y values"},{"id":"C","text":"The product of x and y"},{"id":"D","text":"The number of features"}]'::jsonb,
 'B', 'OLS fits coefficients that minimize sum((y_i - y_hat_i)^2).', true),

('33333333-0012-0001-0001-000000000078', '33333333-0012-0001-0001-000000000078', 1,
 '22222222-2222-2222-2222-222222222207', '66666666-0007-0004-0000-000000000000', '77777777-0007-0004-0001-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Recognize nonlinear relationships missed by Pearson r.',
 'If `y = x^2` symmetrically over `x` in `[-5, 5]`, what is the approximate Pearson correlation `r` between `x` and `y`?',
 '[{"id":"A","text":"1.0"},{"id":"B","text":"0.0, because Pearson r only measures linear association"},{"id":"C","text":"-1.0"},{"id":"D","text":"0.5"}]'::jsonb,
 'B', 'Pearson r measures linear correlation only; a strong symmetric quadratic relationship has r ≈ 0.', true),

-- ── Machine Learning (2222...2208): +10 questions (0079..0088) ──
-- ml.foundations (need 1: 0079)
('33333333-0012-0001-0001-000000000079', '33333333-0012-0001-0001-000000000079', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0001-0000-000000000000', '77777777-0008-0001-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Distinguish supervised, unsupervised, and reinforcement learning.',
 'Grouping students into study-habit clusters without any predefined labels is an example of:',
 '[{"id":"A","text":"Supervised classification"},{"id":"B","text":"Unsupervised learning (clustering)"},{"id":"C","text":"Supervised regression"},{"id":"D","text":"Rule-based SQL aggregation"}]'::jsonb,
 'B', 'Clustering discovers structure in unlabeled data, which is unsupervised learning.', true),

-- ml.supervised-models (need 2: 0080..0081)
('33333333-0012-0001-0001-000000000080', '33333333-0012-0001-0001-000000000080', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0002-0000-000000000000', '77777777-0008-0002-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Understand logistic regression output.',
 'What does the sigmoid function in binary logistic regression map its linear score `z` into?',
 '[{"id":"A","text":"An unbounded integer"},{"id":"B","text":"A predicted probability in the range (0, 1)"},{"id":"C","text":"A negative log loss directly"},{"id":"D","text":"A cluster centroid"}]'::jsonb,
 'B', 'The sigmoid function 1 / (1 + e^-z) squashes any real-valued logit into (0, 1).', true),

('33333333-0012-0001-0001-000000000081', '33333333-0012-0001-0001-000000000081', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0002-0000-000000000000', '77777777-0008-0002-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Contrast bagging (Random Forest) vs boosting (XGBoost/GBM).',
 'How does Gradient Boosting differ fundamentally from Random Forest?',
 '[{"id":"A","text":"Random Forest trains independent trees in parallel via bootstrap bagging; Gradient Boosting trains trees sequentially to correct prior residual errors"},{"id":"B","text":"Random Forest only works for regression"},{"id":"C","text":"Gradient Boosting cannot use decision trees"},{"id":"D","text":"Random Forest requires feature scaling to [0, 1]"}]'::jsonb,
 'A', 'Bagging reduces variance via parallel independent trees; boosting reduces bias/error sequentially by fitting each tree to residual gradients.', true),

-- ml.evaluation (need 3: 0082..0084)
('33333333-0012-0001-0001-000000000082', '33333333-0012-0001-0001-000000000082', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0003-0000-000000000000', '77777777-0008-0003-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use k-fold cross-validation without test-set leakage.',
 'Why should you use StratifiedKFold instead of plain KFold when cross-validating an imbalanced binary classifier?',
 '[{"id":"A","text":"StratifiedKFold preserves the class label ratio in every fold"},{"id":"B","text":"StratifiedKFold oversamples minority rows before splitting"},{"id":"C","text":"Plain KFold only supports 2 folds"},{"id":"D","text":"StratifiedKFold trains 10x faster"}]'::jsonb,
 'A', 'StratifiedKFold ensures every validation fold reflects the overall class distribution, avoiding folds with zero minority positives.', true),

('33333333-0012-0001-0001-000000000083', '33333333-0012-0001-0001-000000000083', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0003-0000-000000000000', '77777777-0008-0003-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Diagnose high variance (overfitting) vs high bias.',
 'A model achieves 99.4% training accuracy but only 64.0% validation accuracy. Which issue is occurring and which action helps?',
 '[{"id":"A","text":"High variance (overfitting); apply regularization, reduce model complexity, or gather more training data"},{"id":"B","text":"High bias (underfitting); increase polynomial degree"},{"id":"C","text":"Data leakage in the test set"},{"id":"D","text":"Perfect generalization"}]'::jsonb,
 'A', 'A large gap between high training performance and low validation performance signals overfitting (high variance).', true),

('33333333-0012-0001-0001-000000000084', '33333333-0012-0001-0001-000000000084', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0003-0000-000000000000', '77777777-0008-0003-0001-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Select precision vs recall for asymmetric error costs.',
 'In a medical screening model where missing a true positive disease case is far costlier than a follow-up check, which metric should be prioritized?',
 '[{"id":"A","text":"Recall (sensitivity)"},{"id":"B","text":"Specificity only"},{"id":"C","text":"Raw accuracy"},{"id":"D","text":"R-squared"}]'::jsonb,
 'A', 'Recall = TP / (TP + FN); maximizing recall minimizes false negatives.', true),

-- ml.pipelines (need 4: 0085..0088)
('33333333-0012-0001-0001-000000000085', '33333333-0012-0001-0001-000000000085', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0004-0000-000000000000', '77777777-0008-0004-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Encode nominal categorical features without false ordering.',
 'Why is One-Hot Encoding preferred over integer Label Encoding for nominal categories like ["Delhi", "Pune", "Bengaluru"] in linear models?',
 '[{"id":"A","text":"Integer encoding implies an artificial ordinal distance (Bengaluru > Pune > Delhi) that linear weights will misinterpret"},{"id":"B","text":"One-Hot Encoding reduces the number of columns"},{"id":"C","text":"Linear models cannot read integers"},{"id":"D","text":"Label Encoding removes missing values"}]'::jsonb,
 'A', 'One-Hot Encoding creates independent binary indicator columns without imposing false numeric ordering.', true),

('33333333-0012-0001-0001-000000000086', '33333333-0012-0001-0001-000000000086', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0004-0000-000000000000', '77777777-0008-0004-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Prevent preprocessing data leakage with scikit-learn Pipelines.',
 'Why must `StandardScaler().fit(...)` be placed inside a `Pipeline` (fitted only on training folds) rather than fitted on the entire dataset before `train_test_split`?',
 '[{"id":"A","text":"Fitting the scaler on the full dataset leaks test-set mean and variance into training, inflating validation scores"},{"id":"B","text":"StandardScaler crashes if test rows are excluded"},{"id":"C","text":"Pipelines automatically tune learning rates"},{"id":"D","text":"train_test_split reverses scaling"}]'::jsonb,
 'A', 'Any transformer that learns statistics from data must fit strictly on training data to prevent data leakage.', true),

('33333333-0012-0001-0001-000000000087', '33333333-0012-0001-0001-000000000087', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0004-0000-000000000000', '77777777-0008-0004-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Handle imbalanced datasets without synthetic test leakage.',
 'When applying SMOTE oversampling to an imbalanced dataset, where must SMOTE be applied?',
 '[{"id":"A","text":"Inside each training fold only, leaving validation/test folds untouched with real-world distribution"},{"id":"B","text":"Across the entire dataset before splitting"},{"id":"C","text":"Only on the test set"},{"id":"D","text":"Only after computing ROC-AUC"}]'::jsonb,
 'A', 'Applying SMOTE before splitting leaks synthetic nearest-neighbor samples across train and validation sets; resample training folds only.', true),

('33333333-0012-0001-0001-000000000088', '33333333-0012-0001-0001-000000000088', 1,
 '22222222-2222-2222-2222-222222222208', '66666666-0008-0004-0000-000000000000', '77777777-0008-0004-0001-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Know which models require feature scaling.',
 'Which algorithm is MOST sensitive to unscaled features (e.g., age 20–25 vs salary 300,000–1,200,000)?',
 '[{"id":"A","text":"k-Nearest Neighbors (Euclidean distance) and regularized Linear/Logistic Regression"},{"id":"B","text":"Decision Tree"},{"id":"C","text":"Random Forest"},{"id":"D","text":"XGBoost"}]'::jsonb,
 'A', 'Distance-based and gradient/regularized linear models depend heavily on feature scales, whereas tree splits are invariant to monotonic scaling.', true),

-- ── Data Visualization (2222...2209): +6 questions (0089..0094) ──
-- dataviz.python-plotting (need 4: 0089..0092)
('33333333-0012-0001-0001-000000000089', '33333333-0012-0001-0001-000000000089', 1,
 '22222222-2222-2222-2222-222222222209', '66666666-0009-0002-0000-000000000000', '77777777-0009-0002-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use Matplotlib Figure/Axes object-oriented API.',
 'Why is `fig, ax = plt.subplots(); ax.plot(...)` preferred over global `plt.plot(...)` in production plotting scripts?',
 '[{"id":"A","text":"The explicit Figure/Axes API avoids hidden global-state bugs when building multi-panel figures or reusable functions"},{"id":"B","text":"plt.subplots() only supports bar charts"},{"id":"C","text":"Global plt.plot() cannot save PNG files"},{"id":"D","text":"ax.plot() skips axis rendering"}]'::jsonb,
 'A', 'Using explicit Axes references keeps multi-subplot layouts clean and deterministic.', true),

('33333333-0012-0001-0001-000000000090', '33333333-0012-0001-0001-000000000090', 1,
 '22222222-2222-2222-2222-222222222209', '66666666-0009-0002-0000-000000000000', '77777777-0009-0002-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Visualize distributions with Seaborn.',
 'Which Seaborn plot type combines a kernel density shape with summary distribution information across categories?',
 '[{"id":"A","text":"sns.violinplot"},{"id":"B","text":"sns.lineplot"},{"id":"C","text":"sns.heatmap"},{"id":"D","text":"sns.scatterplot"}]'::jsonb,
 'A', 'A violin plot displays mirrored KDE distribution density alongside quartile/median markers per category.', true),

('33333333-0012-0001-0001-000000000091', '33333333-0012-0001-0001-000000000091', 1,
 '22222222-2222-2222-2222-222222222209', '66666666-0009-0002-0000-000000000000', '77777777-0009-0002-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Compare small multiples using consistent axis scales.',
 'When plotting 4 small-multiple subplots comparing skill scores across roles, what parameter ensures fair visual comparison?',
 '[{"id":"A","text":"sharey=True (and consistent axis limits)"},{"id":"B","text":"Randomized y-axis ranges per subplot"},{"id":"C","text":"Removing all tick labels"},{"id":"D","text":"Using 3D pie charts"}]'::jsonb,
 'A', 'Shared/consistent scales prevent readers from misinterpreting different-height bars as equal values.', true),

('33333333-0012-0001-0001-000000000092', '33333333-0012-0001-0001-000000000092', 1,
 '22222222-2222-2222-2222-222222222209', '66666666-0009-0002-0000-000000000000', '77777777-0009-0002-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Mitigate overplotting in dense scatter plots.',
 'When a scatter plot of 50,000 points becomes a solid unreadable blob, which technique best reveals density?',
 '[{"id":"A","text":"Use alpha transparency, hexbin/2D density plots, or marginal contours"},{"id":"B","text":"Increase marker size to 500"},{"id":"C","text":"Connect every point with thick lines"},{"id":"D","text":"Convert to a pie chart"}]'::jsonb,
 'A', 'Lowering alpha, binning with hexbin/hist2d, or KDE contours exposes underlying point concentration.', true),

-- dataviz.storytelling (need 2: 0093..0094)
('33333333-0012-0001-0001-000000000093', '33333333-0012-0001-0001-000000000093', 1,
 '22222222-2222-2222-2222-222222222209', '66666666-0009-0003-0000-000000000000', '77777777-0009-0003-0003-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Write action-oriented chart titles and direct annotations.',
 'Which chart title best supports executive clarity for a placement readiness report?',
 '[{"id":"A","text":"Chart 1: Data"},{"id":"B","text":"Backend readiness rose from 54% to 78% after SQL and REST practice"},{"id":"C","text":"SELECT score FROM metrics"},{"id":"D","text":"Scores by ID"}]'::jsonb,
 'B', 'A takeaway-driven title states the key insight immediately so readers do not have to decode the chart from scratch.', true),

('33333333-0012-0001-0001-000000000094', '33333333-0012-0001-0001-000000000094', 1,
 '22222222-2222-2222-2222-222222222209', '66666666-0009-0003-0000-000000000000', '77777777-0009-0003-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Select colorblind-safe palettes for accessible charts.',
 'Why should charts avoid encoding critical status differences solely with red vs green hues?',
 '[{"id":"A","text":"Red-green color vision deficiency affects ~8% of males; pair colorblind-safe palettes with labels/icons or luminance contrast"},{"id":"B","text":"Browsers cannot render green SVG elements"},{"id":"C","text":"Red and green are identical in RGB"},{"id":"D","text":"Labels slow down SVG rendering"}]'::jsonb,
 'A', 'Accessible visualizations use colorblind-safe palettes (e.g., Viridis/Okabe-Ito) and redundant encoding (text/shapes).', true),

-- ── Git (2222...2210): +6 questions (0095..0100) ──
-- git.basics (need 1: 0095)
('33333333-0012-0001-0001-000000000095', '33333333-0012-0001-0001-000000000095', 1,
 '22222222-2222-2222-2222-222222222210', '66666666-0010-0001-0000-000000000000', '77777777-0010-0001-0003-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Inspect staged changes before committing.',
 'Which Git command shows line-by-line changes that have already been `git add`-ed to the staging area?',
 '[{"id":"A","text":"git diff"},{"id":"B","text":"git diff --staged"},{"id":"C","text":"git status -s"},{"id":"D","text":"git branch -a"}]'::jsonb,
 'B', '`git diff` compares working tree vs index; `git diff --staged` (or `--cached`) compares the staged index vs HEAD.', true),

-- git.branching (need 4: 0096..0099)
('33333333-0012-0001-0001-000000000096', '33333333-0012-0001-0001-000000000096', 1,
 '22222222-2222-2222-2222-222222222210', '66666666-0010-0002-0000-000000000000', '77777777-0010-0002-0001-000000000000',
 'EASY', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Create and switch feature branches cleanly.',
 'Which command creates a new branch `feat/v1.2` and switches HEAD to it in one step?',
 '[{"id":"A","text":"git switch -c feat/v1.2"},{"id":"B","text":"git branch -d feat/v1.2"},{"id":"C","text":"git merge feat/v1.2"},{"id":"D","text":"git tag feat/v1.2"}]'::jsonb,
 'A', '`git switch -c <branch>` (or `git checkout -b <branch>`) creates and checks out the new branch.', true),

('33333333-0012-0001-0001-000000000097', '33333333-0012-0001-0001-000000000097', 1,
 '22222222-2222-2222-2222-222222222210', '66666666-0010-0002-0000-000000000000', '77777777-0010-0002-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Compare fast-forward vs --no-ff release merges.',
 'Why do teams often use `git merge --no-ff release/v1.2` when merging a release branch into `master`?',
 '[{"id":"A","text":"It creates an explicit merge commit preserving the release branch context and grouping its commits"},{"id":"B","text":"It deletes all commit messages"},{"id":"C","text":"It rewrites master history"},{"id":"D","text":"It skips conflict checking"}]'::jsonb,
 'A', '`--no-ff` always creates a merge commit even if fast-forward is possible, keeping release boundaries clear in git log.', true),

('33333333-0012-0001-0001-000000000098', '33333333-0012-0001-0001-000000000098', 1,
 '22222222-2222-2222-2222-222222222210', '66666666-0010-0002-0000-000000000000', '77777777-0010-0002-0003-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Resolve merge conflicts cleanly without leaving markers.',
 'After editing a conflicted file to remove `<<<<<<<`, `=======`, and `>>>>>>>` markers, what are the next two Git steps to complete the merge?',
 '[{"id":"A","text":"`git add <file>` to mark it resolved, then `git commit`"},{"id":"B","text":"`git reset --hard` then `git push --force`"},{"id":"C","text":"`git clone` into a new folder"},{"id":"D","text":"`git rebase --abort`"}]'::jsonb,
 'A', 'Staging the resolved file (`git add`) informs Git the conflict is resolved, and `git commit` finalizes the merge.', true),

('33333333-0012-0001-0001-000000000099', '33333333-0012-0001-0001-000000000099', 1,
 '22222222-2222-2222-2222-222222222210', '66666666-0010-0002-0000-000000000000', '77777777-0010-0002-0002-000000000000',
 'HARD', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Avoid rewriting shared branch history with rebase.',
 'Why should you avoid running `git rebase` on commits that have already been pushed to a shared `master` branch?',
 '[{"id":"A","text":"Rebase rewrites commit hashes, causing divergent histories and painful conflicts for collaborators who already pulled"},{"id":"B","text":"git rebase deletes local untracked files"},{"id":"C","text":"git rebase only works on tags"},{"id":"D","text":"GitHub rejects all merge commits"}]'::jsonb,
 'A', 'Rebasing rewrites history with new commit SHAs; only rebase local/private branches before sharing.', true),

-- git.collaboration (need 1: 0100)
('33333333-0012-0001-0001-000000000100', '33333333-0012-0001-0001-000000000100', 1,
 '22222222-2222-2222-2222-222222222210', '66666666-0010-0003-0000-000000000000', '77777777-0010-0003-0002-000000000000',
 'MEDIUM', 'MCQ_SINGLE', 'CURATED', 'PUBLISHED', 'Use annotated Git tags for official software releases.',
 'Why are annotated tags (`git tag -a v1.2.0 -m "..."`) preferred over lightweight tags for official releases?',
 '[{"id":"A","text":"Annotated tags are full Git objects storing tagger identity, date, and release message, and are pushed explicitly"},{"id":"B","text":"Lightweight tags cannot point to commits"},{"id":"C","text":"Annotated tags automatically build Docker images"},{"id":"D","text":"Lightweight tags are deleted after 24 hours"}]'::jsonb,
 'A', 'Annotated tags store release metadata (author, timestamp, message) as first-class Git objects.', true);
