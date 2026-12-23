from lesson import *
C=dict(
 slug='optional-go-rust-swift-javascript', key='cm2027_lesson_53', tags='systems core', badge='OPTIONAL',
 title='Lesson 53 — Optional: Go, Rust, Swift and JavaScript', short='Lesson 53 · Other Languages',
 eyebrow='Optional · Beyond the JVM · Lesson 53', h1='The Same Bug in Four Other Languages',
 sub='You will meet other languages at work: Go in services, Rust in libraries, Swift on the iOS team, JavaScript everywhere. By the end you can map each one to what you know, and you have seen how each reacts to one and the same race.',
 summary='Map Go, Rust, Swift and JavaScript to what you know, by giving each of them the same race.',
 practice='pick <strong>one</strong> language. Write the lost update from this page, watch it fail in that language\'s way, and fix it. One evening is enough.',
 ask='<em>"Show me my <code>mapLimit</code> function in Go. What is different?"</em>',
 sources='<p style="margin-top:0;"><strong>Read the one for your language:</strong> '+link('https://go.dev/blog/pipelines','Go: Pipelines and cancellation')+', '+link('https://doc.rust-lang.org/book/ch16-00-concurrency.html','Rust: Fearless Concurrency')+', '+link('https://docs.swift.org/swift-book/documentation/the-swift-programming-language/concurrency/','Swift: Concurrency')+' or '+link('https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Atomics','JavaScript: Atomics')+'.</p>',
 model='''      <h2>Two Workers, One Counter</h2>
      <p class="section-lead">Two workers add to one unprotected variable. Each language was run on the same Mac.</p>'''
 +table(['Language','What happened','Who protects you'],[
  ['<strong>Go</strong> 1.27','Printed <code>1018916</code> instead of 2,000,000. With <code>-race</code>: <code>WARNING: DATA RACE</code> and the line.','A tool, if you run it'],
  ['<strong>Rust</strong>','Did not compile: <code>cannot borrow `n` as mutable more than once at a time</code>','The compiler, always'],
  ['<strong>Swift</strong> 6','Did not compile: <code>risks causing data races</code>','The compiler, in Swift 6 mode'],
  ['<strong>JavaScript</strong>','With workers and shared memory: <code>965760</code>. With <code>Atomics.add</code>: 2000000.','Normally nothing is shared, so it cannot happen'],
  ['<strong>Kotlin</strong>','Prints a wrong number (Lesson 01)','You']])
 +'''<h3>Your dictionary</h3>'''
 +table(['Kotlin','Go','Rust (Tokio)','Swift','JavaScript'],[
  ['<code>launch { }</code>','<code>go f()</code>','<code>tokio::spawn</code>','<code>Task { }</code>','call an async function'],
  ['<code>coroutineScope</code>','<code>errgroup</code>, <code>WaitGroup</code>','<code>JoinSet</code>','<code>withTaskGroup</code>','<code>Promise.all</code> (does not cancel)'],
  ['<code>Channel</code>','<code>chan</code>','<code>mpsc</code>','<code>AsyncStream</code>','streams'],
  ['<code>Mutex</code>','<code>sync.Mutex</code>','<code>Mutex&lt;T&gt;</code>','<code>actor</code>','rarely needed'],
  ['Cancelling a <code>Job</code>','<code>context.Context</code>','drop the future','<code>task.cancel()</code>','<code>AbortController</code>'],
  ['<code>Dispatchers.Main</code>','–','–','<code>@MainActor</code>','the event loop']])
 +'''<h3>One idea to take from each</h3>
      <ul class="cite-list">
        <li><strong>Go:</strong> a goroutine is cheap and can block, like a virtual thread. But it has no parent: if nobody receives from its channel, it <strong>leaks</strong>. Pass a <code>context</code> everywhere.</li>
        <li><strong>Rust:</strong> either many readers or one writer, checked at compile time. A <code>Mutex&lt;T&gt;</code> <em>contains</em> its data, so you cannot forget to lock.</li>
        <li><strong>Swift:</strong> an <code>actor</code> lets one task in at a time, <strong>but at every <code>await</code>, others may enter</strong>. See the simulator.</li>
        <li><strong>JavaScript:</strong> one thread, so no data races. Check-then-act across an <code>await</code> still breaks, as every lab in this course has shown you.</li>
      </ul>''',
 sim_h='A Swift Actor Pays Twice', sim_lead='The balance is 100. Two withdrawals of 80 arrive. This was run for real.',
 sim={
  'bad':dict(label='await in the middle',lanes=['Task 1','Task 2','Balance'],verdict='Printed: true true -60. The actor was never entered twice at once, and the rule broke anyway.',steps=S(
   ('','Task 1 checks: 100 is at least 80.','ta:check ok','idle:waits','io:100'),
   ('warn','Task 1 reaches an await. The actor is free for others.','sw:await','tb:check ok','io:100'),
   ('bad','Both subtract.','bad:−80','bad:−80','bad:−60'))),
  'good':dict(label='Change first, then await',lanes=['Task 1','Task 2','Balance'],verdict='Reserve the money before the await, and give it back if the next step fails.',steps=S(
   ('','Task 1 checks and subtracts, with no await in between.','ta:check, −80','idle:waits','io:20'),
   ('good','During its await, task 2 checks: 20 is too little.','sw:await','tb:refused','io:20')))},
 compare=[('Rust: the lock contains the data','DOES NOT COMPILE','''let mut n = 0;
thread::scope(|s| {
    s.spawn(|| n += 1);
    s.spawn(|| n += 1); // error[E0499]
});''','COMPILES, PRINTS 2000000','''let n = Mutex::new(0);
thread::scope(|s| {
    for _ in 0..2 {
        s.spawn(|| for _ in 0..1_000_000 {
            *n.lock().unwrap() += 1
        });
    }
});'''),
  ('Go: a goroutine that never ends','TRAP: a leak','''func first(urls []string) string {
    ch := make(chan string)
    for _, u := range urls {
        go func() { ch <- get(u) }()
    }
    return <-ch // the others block for ever
}''','PATTERN: context and a buffer','''func first(ctx context.Context, urls []string) string {
    ctx, cancel := context.WithCancel(ctx)
    defer cancel() // stops the slower requests
    ch := make(chan string, len(urls))
    for _, u := range urls {
        go func() { ch <- get(ctx, u) }()
    }
    return <-ch
}''')],
 after_compare='',
 labs=[
  lab('LAB 53.1 · REENTRANCY','Fix the Actor That Pays Twice','Fix <code>createBank(balance, audit)</code> with async <code>withdraw(amount)</code>.','<code>await audit(amount)</code> must finish before you return <code>true</code>. The balance must never go below 0. If <code>audit</code> throws, give the money back and throw the error again. <code>balance()</code> returns the current balance.','lab_53_1_bank.js','createBank',
   'function createBank(balance, audit) {\n  return {\n    async withdraw(amount) {\n      if (balance < amount) return false;\n      await audit(amount);  // others can enter here\n      balance -= amount;    // BUG: the check is out of date\n      return true;\n    },\n    balance: () => balance\n  };\n}',
   ['Subtract before the await, directly after the check.','Put the await into a try block.','In catch: add the amount again, then throw the error.'],
   'function createBank(balance, audit) {\n  return {\n    async withdraw(amount) {\n      if (balance < amount) return false;\n      balance -= amount;\n      try {\n        await audit(amount);\n      } catch (err) {\n        balance += amount;\n        throw err;\n      }\n      return true;\n    },\n    balance: () => balance\n  };\n}',
   'actor Bank {\n  var balance = 100\n  func withdraw(_ x: Int) async throws -> Bool {\n    guard balance >= x else { return false }\n    balance -= x                    // no await since the check\n    do { try await audit(x) } catch { balance += x; throw error }\n    return true\n  }\n}',
   '''async (fn) => { const tick = () => new Promise((r) => setTimeout(r, 1)); return runTestCases([
          { name: 'Two at once: only one is paid', run: async () => { const b = fn(100, tick); const r = await Promise.all([b.withdraw(80), b.withdraw(80)]); assertDeepEq(r, [true, false]); assertEq(b.balance(), 20); } },
          { name: 'Waits for the audit', run: async () => { let ok = false; const b = fn(100, async () => { await tick(); ok = true; }); await b.withdraw(10); assertEq(ok, true); } },
          { name: 'A failed audit gives the money back', run: async () => { const b = fn(100, async () => { await tick(); throw new Error('audit down'); }); let msg = ''; try { await b.withdraw(80); } catch (err) { msg = err.message; } assertEq(msg, 'audit down'); assertEq(b.balance(), 100); } }
        ]); }''')],
 quizzes=[
  q('1. When does Rust find a data race in safe code?','',['When the tests use many threads','When the program is compiled','When the race happens for real','When a separate tool is started'],1,['Go\'s -race needs that.','Ownership rules make it a compile error.','By then it would be too late.','No extra tool is needed.']),
  q('2. Which Kotlin or Java feature is most like a goroutine?','',['A StateFlow with one collector','A Handler on the main thread','A pool with a single thread','A virtual thread without scope'],3,['A flow is a stream of values.','A Handler only posts messages.','A goroutine does not share one thread by rule.','Both are cheap and can block. Neither has a parent that waits for it.']),
  q('3. A Swift actor method checks a value, awaits, and then writes. What can happen at the <code>await</code>?','',['The actor stays locked until the method ends','The method starts again from the beginning','Another task can enter and change the value','The value is copied to the main actor first'],2,['A Kotlin Mutex works like that. An actor does not.','It continues where it stopped.','Check again after an await, or change the state before it.','Nothing is copied.']),
  q('4. JavaScript runs on one thread. Which bug from this course can it still have?','',['An update lost between a read and an await','A value that stays in the cache of one core','A half-written number that is read too early','A lock that two threads take in turn'],0,['Other code runs during the await.','That needs two cores and shared memory.','One thread always sees complete values.','That needs two threads.'])])
