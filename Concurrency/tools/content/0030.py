from lesson import q
C=dict(
 slug='threads-runnable-lifecycle-interruption', key='cm2027_lesson_30', tags='core android springboot', badge='START OF THREADS',
 title='Lesson 30 — Threads, Runnable and Interruption', short='Lesson 30 · Threads &amp; Runnable',
 eyebrow='Foundations · Lesson 30', h1='<code>Thread</code>, <code>Runnable</code> and Interruption',
 sub='Every pool, Handler and coroutine ends up running on a thread. By the end you can start one, wait for it, stop it politely, and read its state in a thread dump.',
 summary='Start, join, interrupt. The six thread states, daemon threads, and why <code>ThreadLocal</code> leaks in pools.',
 practice='open <code>practice/</code> in Android Studio, fix <code>src/exercises/java/foundations/ThreadBasics.java</code>, then run <code>./gradlew test --tests \'*ThreadBasics*\'</code>.',
 ask='<em>"Why does my thread dump say RUNNABLE when the thread is waiting for the network?"</em>',
 sources='''<p style="margin-top:0;"><strong>Read this one:</strong> <a href="https://docs.oracle.com/javase/tutorial/essential/concurrency/threads.html" target="_blank" rel="noopener">Thread Objects (Oracle's Java Tutorials)</a>, especially the page on interrupts.</p>
        <p>Then keep these as references: <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Thread.html" target="_blank" rel="noopener"><code>Thread</code></a>, <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Thread.State.html" target="_blank" rel="noopener"><code>Thread.State</code></a> and <a href="https://developer.android.com/guide/components/processes-and-threads" target="_blank" rel="noopener">Processes and threads (Android)</a>.</p>''',
 model='''      <h2>A Task Is Not a Thread</h2>
      <p class="section-lead">A <code>Runnable</code> is the work. A <code>Thread</code> is the worker. Keeping them apart is what later lets one worker run many tasks.</p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Type</th><th>What it is</th><th>Gives a result?</th></tr></thead>
          <tbody>
            <tr><td><code>Runnable</code></td><td>An object with <code>run()</code>. On its own it starts nothing.</td><td>No</td></tr>
            <tr><td><code>Callable&lt;V&gt;</code></td><td>Like <code>Runnable</code>, but <code>call()</code> returns a value and may throw. Needs an executor (Lesson 32).</td><td>Yes</td></tr>
            <tr><td><code>Thread</code></td><td>A worker with its own call stack. <code>start()</code> asks the OS to run it.</td><td>No</td></tr>
          </tbody>
        </table>
      </div>
      <div class="callout warn"><strong>The classic mistake:</strong> <code>thread.run()</code> is an ordinary method call on <em>your</em> thread. Only <code>thread.start()</code> creates a second one, and each Thread can be started once.</div>
      <h3>The six states you will see in a thread dump</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>State</th><th>Meaning</th></tr></thead>
          <tbody>
            <tr><td><code>NEW</code></td><td>Created, not started</td></tr>
            <tr><td><code>RUNNABLE</code></td><td>Running, or ready to run. Also shown while blocked in a socket or file read, because the JVM leaves that wait to the OS.</td></tr>
            <tr><td><code>BLOCKED</code></td><td>Waiting to enter a <code>synchronized</code> block someone else holds</td></tr>
            <tr><td><code>WAITING</code></td><td>In <code>wait()</code>, <code>join()</code> or a <code>ReentrantLock</code>, with no time limit</td></tr>
            <tr><td><code>TIMED_WAITING</code></td><td>The same with a time limit, or in <code>sleep()</code></td></tr>
            <tr><td><code>TERMINATED</code></td><td>Finished, or ended by an exception</td></tr>
          </tbody>
        </table>
      </div>
      <h3>Stopping is a request</h3>
      <p>You cannot safely kill a thread: it might be halfway through changing shared data. So <code>interrupt()</code> only sets a flag. If the thread is in <code>sleep</code>, <code>wait</code> or <code>join</code>, that call throws <code>InterruptedException</code> and <strong>clears the flag</strong>. Busy code must check the flag itself. Coroutine cancellation (Lesson 08) copies this design.</p>
      <div class="two-col" style="margin-top:18px;">
        <div class="card">
          <h3 style="margin-top:0; color:var(--accent);">Daemon threads</h3>
          <p style="color:var(--text-muted); margin-bottom:0;">The JVM exits once only daemon threads are left, and it does not wait for them to finish. Never put must-finish work on one. On Android the system decides when your process dies, so the setting rarely matters there.</p>
        </div>
        <div class="card">
          <h3 style="margin-top:0; color:var(--purple);">ThreadLocal</h3>
          <p style="color:var(--text-muted); margin-bottom:0;">A variable with a separate copy per thread. Pool threads are reused, so a value you forget to <code>remove()</code> is still there for the <strong>next</strong> task, even if that task belongs to another user.</p>
        </div>
      </div>''',
 sim_h='Start, Join, Interrupt', sim_lead='Predict which thread does the work, and when main continues.',
 sim={
  'run':dict(label='run() by mistake',lanes=['main','worker'],verdict='No second thread ever ran. main did all the work itself.',steps=[
   dict(slots=[['ta','new Thread'],['idle','NEW']],msg='The Thread object exists, but it has not started.'),
   dict(slots=[['bad','task.run()'],['idle','NEW']],type='warn',msg='run() is a plain method call, so the task executes on main.'),
   dict(slots=[['ta','continue'],['idle','NEW']],msg='The worker is still NEW. On Android, the UI was frozen the whole time.')]),
  'join':dict(label='start() + join()',lanes=['main','worker'],verdict='join() waits for the worker and makes its writes visible to main.',steps=[
   dict(slots=[['ta','start()'],['tb','RUNNABLE']],type='good',msg='start() returns at once. Both threads can run now.'),
   dict(slots=[['ta','other work'],['tb','computing']],msg='They overlap. The order of their steps is not guaranteed.'),
   dict(slots=[['idle','WAITING'],['tb','computing']],msg='main calls join() and waits.'),
   dict(slots=[['ta','use result'],['idle','TERMINATED']],type='good',msg='The worker ends and join() returns. main can now read what it wrote.')]),
  'interrupt':dict(label='interrupt()',lanes=['main','poller'],verdict='The poller stopped itself. Interruption is a request, not a kill.',steps=[
   dict(slots=[['ta','start()'],['tb','poll']],msg='The poller loops: do a step, then sleep.'),
   dict(slots=[None,['idle','TIMED_WAITING']],msg='It is asleep between steps.'),
   dict(slots=[['sw','interrupt()'],['sw','flag = true']],type='warn',msg='main sets the flag. The sleeping thread wakes.'),
   dict(slots=[None,['sw','exception']],msg='sleep() throws InterruptedException and clears the flag.'),
   dict(slots=[None,['idle','TERMINATED']],type='good',msg='The poller leaves its loop, cleans up in finally, and ends.')])},
 compare=[
  ('Pattern 1: Do not swallow an interrupt','TRAP: catch and carry on','''while (true) {
    try {
        poll();
        Thread.sleep(1_000);
    } catch (InterruptedException e) {
        // ignored: the flag is now cleared,
        // so this thread can never be stopped
    }
}''','PATTERN: let it end the loop','''try {
    while (!Thread.currentThread().isInterrupted()) {
        poll();
        Thread.sleep(1_000);
    }
} catch (InterruptedException e) {
    // Leaving the loop is the response.
} finally {
    closeConnection();
}'''),
  ('Pattern 2: If you cannot throw it, restore it','TRAP: hide it from your caller','''String readOrNull() {
    try {
        return queue.take();
    } catch (InterruptedException e) {
        return null; // caller never learns
    }
}''','PATTERN: put the flag back','''String readOrNull() {
    try {
        return queue.take();
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return null;
    }
}'''),
  ('Pattern 3: Clean up ThreadLocals on pooled threads','TRAP: set and forget','''pool.execute(() -> {
    CURRENT_USER.set(user);
    handleRequest();
    // next task on this thread sees `user`
});''','PATTERN: remove in finally','''pool.execute(() -> {
    CURRENT_USER.set(user);
    try {
        handleRequest();
    } finally {
        CURRENT_USER.remove();
    }
});''')],
 after_compare='''      <div class="callout tip"><strong>In Kotlin:</strong> <code>thread(name = "poller") { … }</code> creates and starts a thread in one call. In app code you will rarely create threads by hand. You will read thread dumps, stop workers and debug pools, and all of those need this lesson.</div>''',
 labs=[
  dict(card=('LAB 30.1 · THREAD DUMPS','Name the State','Implement <code>stateOf({ started, finished, waitingFor, timeout })</code>.','<code>waitingFor</code> is <code>null</code>, <code>"monitor"</code>, <code>"join"</code>, <code>"wait"</code>, <code>"sleep"</code> or <code>"socket"</code>. <code>timeout</code> is <code>true</code> when the wait has a time limit; <code>sleep</code> always has one. Return the Java state name.','lab_30_1_states.js'),
   fn='stateOf',starter='function stateOf({ started, finished, waitingFor, timeout }) {\n  if (!started) return "NEW";\n  if (finished) return "TERMINATED";\n  // TODO: tell the different kinds of waiting apart\n  return waitingFor ? "WAITING" : "RUNNABLE";\n}',
   hints=['Two kinds of waiting never show as WAITING: a monitor and a socket.','Waiting to enter synchronized is BLOCKED. The JVM reports a socket read as RUNNABLE.','For what is left (join, wait, sleep), choose TIMED_WAITING when timeout is true or it is a sleep.'],
   solution='function stateOf({ started, finished, waitingFor, timeout }) {\n  if (!started) return "NEW";\n  if (finished) return "TERMINATED";\n  if (!waitingFor || waitingFor === "socket") return "RUNNABLE";\n  if (waitingFor === "monitor") return "BLOCKED";\n  return timeout || waitingFor === "sleep" ? "TIMED_WAITING" : "WAITING";\n}',
   kotlin='val t = thread { Thread.sleep(5_000) }\nThread.sleep(100)\nprintln(t.state) // TIMED_WAITING\n// Whole process: jcmd <pid> Thread.print',
   tests='''async (fn) => runTestCases([
          { name: 'NEW and TERMINATED', run: () => { assertEq(fn({ started: false }), 'NEW'); assertEq(fn({ started: true, finished: true }), 'TERMINATED'); } },
          { name: 'Waiting for synchronized is BLOCKED', run: () => assertEq(fn({ started: true, waitingFor: 'monitor' }), 'BLOCKED') },
          { name: 'join and wait depend on the time limit', run: () => { assertEq(fn({ started: true, waitingFor: 'join' }), 'WAITING'); assertEq(fn({ started: true, waitingFor: 'wait', timeout: true }), 'TIMED_WAITING'); } },
          { name: 'sleep is always timed', run: () => assertEq(fn({ started: true, waitingFor: 'sleep' }), 'TIMED_WAITING') },
          { name: 'A socket read shows as RUNNABLE', run: () => { assertEq(fn({ started: true, waitingFor: 'socket' }), 'RUNNABLE'); assertEq(fn({ started: true, waitingFor: null }), 'RUNNABLE'); } }
        ])'''),
  dict(card=('LAB 30.2 · INTERRUPTION','Build the Interrupt Flag','Implement <code>createThread()</code> with <code>interrupt()</code>, <code>isInterrupted()</code>, <code>interrupted()</code> and <code>sleep()</code>.','<code>isInterrupted()</code> only looks. <code>interrupted()</code> returns the flag <strong>and clears it</strong>. <code>sleep()</code> throws <code>new Error("InterruptedException")</code> if the flag is set, and clears it first.','lab_30_2_interrupt.js'),
   fn='createThread',starter='function createThread() {\n  let flag = false;\n  return {\n    interrupt() { flag = true; },\n    isInterrupted() { return flag; },\n    interrupted() { return flag; }, // BUG: must also clear\n    sleep() {}                      // TODO: react to the flag\n  };\n}',
   hints=['interrupted() must remember the old value before clearing it.','sleep() does nothing when the flag is false.','In sleep(): if (flag) { flag = false; throw new Error("InterruptedException"); }'],
   solution='function createThread() {\n  let flag = false;\n  return {\n    interrupt() { flag = true; },\n    isInterrupted() { return flag; },\n    interrupted() {\n      const was = flag;\n      flag = false;\n      return was;\n    },\n    sleep() {\n      if (flag) {\n        flag = false;\n        throw new Error("InterruptedException");\n      }\n    }\n  };\n}',
   kotlin='try {\n    Thread.sleep(1_000)\n} catch (e: InterruptedException) {\n    // The flag is false here. Restore it if you cannot stop yourself.\n    Thread.currentThread().interrupt()\n}',
   tests='''async (fn) => {
          const thrown = (t) => { try { t.sleep(); return null; } catch (err) { return err.message; } };
          return runTestCases([
            { name: 'isInterrupted looks without clearing', run: () => { const t = fn(); t.interrupt(); assertEq(t.isInterrupted(), true); assertEq(t.isInterrupted(), true); } },
            { name: 'interrupted clears the flag', run: () => { const t = fn(); t.interrupt(); assertEq(t.interrupted(), true); assertEq(t.interrupted(), false); } },
            { name: 'sleep throws when interrupted', run: () => { const t = fn(); assertEq(thrown(t), null); t.interrupt(); assertEq(thrown(t), 'InterruptedException'); } },
            { name: 'The flag is false after the exception', run: () => { const t = fn(); t.interrupt(); thrown(t); assertEq(t.isInterrupted(), false); assertEq(thrown(t), null); } }
          ]);
        }'''),
  dict(card=('LAB 30.3 · THREADLOCAL','Stop User A Leaking Into User B','Fix <code>withUser(local, user, task)</code>.','Set the user, run the task and return its result. Afterwards the value must be gone, <strong>even if the task throws</strong>. <code>local</code> has <code>get()</code>, <code>set(v)</code> and <code>remove()</code>.','lab_30_3_threadlocal.js'),
   fn='withUser',starter='function withUser(local, user, task) {\n  local.set(user);\n  return task(); // BUG: the value stays on this pooled thread\n}',
   hints=['Cleaning up on the line after task() is skipped when the task throws.','Which block runs on success and on failure?','try { return task(); } finally { local.remove(); }'],
   solution='function withUser(local, user, task) {\n  local.set(user);\n  try {\n    return task();\n  } finally {\n    local.remove();\n  }\n}',
   kotlin='val currentUser = ThreadLocal<User>()\n\nfun <T> withUser(user: User, task: () -> T): T {\n    currentUser.set(user)\n    try {\n        return task()\n    } finally {\n        currentUser.remove()\n    }\n}\n// In coroutines, use currentUser.asContextElement(user) instead (Lesson 09).',
   tests='''async (fn) => {
          const local = () => { let v; return { get: () => v, set: (x) => { v = x; }, remove: () => { v = undefined; } }; };
          return runTestCases([
            { name: 'The task sees its user and its result is returned', run: () => { const l = local(); assertEq(fn(l, 'Ada', () => l.get() + '!'), 'Ada!'); } },
            { name: 'The next task on the thread sees nobody', run: () => { const l = local(); fn(l, 'Ada', () => 1); assertEq(l.get(), undefined); } },
            { name: 'Cleans up after a failure and still reports it', run: () => { const l = local(); let msg = ''; try { fn(l, 'Ada', () => { throw new Error('boom'); }); } catch (err) { msg = err.message; } assertEq(msg, 'boom'); assertEq(l.get(), undefined); } }
          ]);
        }''')],
 quizzes=[
  q('1. Which thread prints its name here?','// called from the main thread\nThread t = new Thread(() ->\n    System.out.println(Thread.currentThread().getName()));\nt.run();',['The new thread, since run() starts it','The main thread, since run() is just a call','Neither one, since start() was never called','Either one, since the scheduler will decide'],1,['Only start() creates a second thread.','run() is an ordinary method, so its body executes on the caller, main.','The body does run. It just runs on the wrong thread.','There is only one thread involved, so there is nothing to schedule.']),
  q('2. A worker catches <code>InterruptedException</code> from <code>sleep()</code>. What does <code>isInterrupted()</code> return inside the catch block?','',['It returns true until the thread has ended','It returns true until someone calls interrupted()','It throws again because the thread was stopped','It returns false because throwing cleared the flag'],3,['The flag does not last that long. Throwing cleared it.','interrupted() would clear it too, but it is already clear here.','Checking the flag never throws, and the thread is still running.','That is why you must exit, rethrow, or call interrupt() again. Otherwise the request is lost.']),
  q('3. In a thread dump, 40 threads are <code>BLOCKED</code>. What are they waiting for?','',['A monitor lock that another thread is holding','A slow network response from a remote server','A timed sleep that has not finished counting','A free CPU core so they can continue running'],0,['BLOCKED means waiting to enter a synchronized block. Look for the thread that holds that lock.','A blocking socket read shows as RUNNABLE.','Sleeping threads are TIMED_WAITING.','Threads that are ready but have no core are RUNNABLE.']),
  q('4. User B sometimes sees user A\'s name in the logs. The name is kept in a <code>ThreadLocal</code> and requests run on a pool. Why?','',['Thread locals are shared by the whole pool','The pool copies values between its worker threads','The value was never removed before thread reuse','The logger reads the value before it is set'],2,['Each thread has its own copy. The problem is that threads are reused.','Pools do not copy thread locals.','The same thread later served user B with A\'s value still attached. Remove it in finally.','That would show no name, not somebody else\'s.']),
  q('5. Why does Java have no safe way to kill a thread from outside?','',['Because the OS does not let processes end threads','Because it could leave shared data half changed','Because killed threads keep all of their memory','Because only the main thread is allowed to'],1,['Operating systems can end threads. That is not the obstacle.','Its locks would be released with an update half done, and other threads would read broken data. So Java asks with interrupt() instead.','Memory is not the reason. Correctness is.','No thread has that privilege.'])])
