from lesson import *
C=dict(
 slug='optional-linux-kernel-scheduler-futex-epoll', key='cm2027_lesson_49', tags='systems', badge='OPTIONAL',
 title='Lesson 49 — Optional: Under the JVM, the Linux Kernel', short='Lesson 49 · Linux Kernel',
 eyebrow='Optional · Beyond the JVM · Lesson 49', h1='The Linux Kernel: Who Runs, Who Sleeps, Who Wakes',
 sub='Every lock, thread and socket in this course ends in the kernel, on Android as well as on your servers. By the end you know the three mechanisms below everything: the scheduler, the futex and epoll.',
 summary='What sits under every thread, lock and socket: the scheduler, the futex, epoll and io_uring.',
 practice='on a Linux server (or with <code>adb shell</code>), run <code>cat /proc/&lt;pid&gt;/status | grep ctxt</code> for a busy process. Voluntary switches mean that it waited. Involuntary ones mean that the scheduler took the core away.',
 ask='<em>"Follow <code>mutex.lock()</code> from Kotlin down to the kernel with me."</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://man7.org/linux/man-pages/man7/epoll.7.html','epoll(7)')+', the first two sections.</p><p>More, if you like it: '+link('https://docs.kernel.org/scheduler/sched-eevdf.html','EEVDF scheduler')+', '+link('https://man7.org/linux/man-pages/man2/futex.2.html','futex(2)')+', '+link('https://man7.org/linux/man-pages/man7/io_uring.7.html','io_uring(7)')+' and '+link('https://security.googleblog.com/2023/06/learnings-from-kctf-vrps-42-linux.html','why Google limits io_uring')+'.</p>',
 model='''      <h2>Three Mechanisms Under Everything</h2>'''
 +table(['You write','The kernel does'],[
  ['<code>thread { }</code>','Creates a task. The <strong>scheduler</strong> decides when it gets a core.'],
  ['<code>lock.lock()</code>, <code>LockSupport.park()</code>','If the lock is free: nothing at all. If it is taken: a <strong>futex</strong> puts the thread to sleep.'],
  ['Netty, <code>Looper</code>, WebFlux, Redis','<strong>epoll</strong>: one thread sleeps until any of thousands of sockets has something'],
  ['<code>Thread.sleep(100)</code>','Sets a timer, and gives the core to someone else']])
 +'''<h3>1. The scheduler</h3>
      <p>Linux has used the <strong>EEVDF</strong> rules for normal threads since version 6.6. Every thread should get its fair share of the core. Those that got less than their share may run now, and among them the one with the earliest <em>virtual deadline</em> goes first. A thread that asks for short turns gets an earlier deadline, so it is served quickly. A higher priority (a lower <em>nice</em> value) means a larger share.</p>
      <h3>2. The futex: "fast userspace mutex"</h3>
      <p>Taking a free lock is one CAS, and the kernel never hears of it. Only a thread that must wait makes a system call: "put me to sleep, <strong>if</strong> this number is still 2". The kernel checks the number again before it sleeps. That closes the gap in which a wake-up could be missed. It is the same reason why you wrote <code>while</code> around <code>wait()</code>.</p>
      <h3>3. epoll, and io_uring</h3>
      <p>With <strong>epoll</strong> you ask "which sockets are ready?", and then read them yourself. With <strong>io_uring</strong> you put a whole request into a shared ring ("read this file into this buffer"), and later find the result in a second ring. That needs far fewer system calls. It has also had many security bugs: Google reported in 2023 that Android apps cannot use it.</p>
      <div class="callout tip"><strong>On Android:</strong> <code>Looper.loop()</code> sleeps in <code>epoll_wait</code>. The "idle" stack that you see in ANR traces, <code>nativePollOnce</code>, is exactly this.</div>''',
 sim_h='Lock, With and Without a Rival', sim_lead='When does the kernel get involved?',
 sim={
  'free':dict(label='Lock is free',lanes=['Thread A','Lock word','Kernel'],verdict='No system call. This is why an uncontended lock costs only nanoseconds.',steps=S(
   ('','A changes 0 to 1 with a CAS.','ta:CAS 0→1','ta:1','idle:'),
   ('good','A works, and then changes 1 back to 0.','ta:CAS 1→0','ta:0','idle:never called'))),
  'taken':dict(label='Lock is taken',lanes=['Thread B','Lock word','Kernel'],verdict='Two system calls and two thread switches. Contention costs thousands of times more than a free lock.',steps=S(
   ('','B sees 1, and writes 2: "someone is waiting".','tb:swap 2','sw:2','idle:'),
   ('warn','B calls futex_wait(address, 2).','sw:asleep','sw:2','io:still 2? sleep'),
   ('','A unlocks. It sees the 2, so it must call the kernel.','sw:asleep','ta:0','io:futex_wake(1)'),
   ('good','B wakes up and tries again.','tb:swap 2','tb:2','idle:')))},
 compare=[('Waiting for 10,000 connections','ONE THREAD EACH','''while (true) {
    val socket = server.accept()
    thread { handle(socket) } // 10,000 stacks,
}                             // nearly all asleep''','EPOLL (WHAT NETTY DOES)','''while (true) {
    val ready = epoll_wait(ep, events, max, -1)
    for (i in 0 until ready) {
        handleWithoutBlocking(events[i].socket)
    }
} // Block here once, and everyone waits.''')],
 after_compare='<p><strong>Virtual threads and coroutines combine both:</strong> you write the left side, and the runtime does the right side.</p>',
 labs=[
  lab('LAB 49.1 · FUTEX','Build a Mutex on a Futex','Implement <code>createMutex(futex)</code> with async <code>lock()</code> and <code>unlock()</code>.','<code>futex.value</code> is the lock word: 0 = free, 1 = locked, 2 = locked with waiters. <code>await futex.wait(expected)</code> sleeps only if the value is still <code>expected</code>. <code>futex.wake(1)</code> wakes one sleeper. Without a rival, do not call <code>wait</code> or <code>wake</code> at all.','lab_49_1_futex.js','createMutex',
   'function createMutex(futex) {\n  return {\n    async lock() {\n      while (futex.value !== 0) await futex.wait(futex.value);\n      futex.value = 1;   // BUG: says "nobody waits", even after waiting\n    },\n    unlock() {\n      futex.value = 0;\n      futex.wake(1);     // BUG: a system call every time\n    }\n  };\n}',
   ['Fast path: if the value is 0, set it to 1 and return.','Slow path, in a loop: remember the old value and set it to 2. If the old value was 0, you have the lock. If not, await futex.wait(2).','unlock: remember the old value, set 0, and call wake(1) only if the old value was 2.'],
   'function createMutex(futex) {\n  return {\n    async lock() {\n      if (futex.value === 0) {\n        futex.value = 1;\n        return;\n      }\n      while (true) {\n        const old = futex.value;\n        futex.value = 2;\n        if (old === 0) return;\n        await futex.wait(2);\n      }\n    },\n    unlock() {\n      const old = futex.value;\n      futex.value = 0;\n      if (old === 2) futex.wake(1);\n    }\n  };\n}',
   '/* C, the same idea with real atomics: */\nvoid lock(atomic_int *f) {\n  int zero = 0;\n  if (atomic_compare_exchange_strong(f, &zero, 1)) return;\n  while (atomic_exchange(f, 2) != 0)\n    syscall(SYS_futex, f, FUTEX_WAIT_PRIVATE, 2, NULL);\n}\nvoid unlock(atomic_int *f) {\n  if (atomic_exchange(f, 0) == 2)\n    syscall(SYS_futex, f, FUTEX_WAKE_PRIVATE, 1);\n}',
   '''async (fn) => {
          const mk = () => { const q = []; const f = { value: 0, calls: 0, async wait(x) { f.calls++; if (f.value !== x) return; await new Promise((r) => q.push(r)); }, wake(n) { f.calls++; q.splice(0, n).forEach((r) => r()); } }; return f; };
          const limit = (p) => Promise.race([p, new Promise((_, rej) => setTimeout(() => rej(new Error('Someone sleeps for ever: a missed wake-up')), 700))]);
          return runTestCases([
            { name: 'A free lock needs no kernel', run: async () => { const f = mk(); const m = fn(f); await m.lock(); m.unlock(); await m.lock(); m.unlock(); assertEq(f.calls, 0); } },
            { name: 'Only one inside, and nobody is forgotten', run: async () => { const f = mk(); const m = fn(f); let inside = 0; let peak = 0; let done = 0; await limit(Promise.all(Array.from({ length: 6 }, async () => { await m.lock(); inside++; peak = Math.max(peak, inside); await new Promise((r) => setTimeout(r, 1)); inside--; done++; m.unlock(); }))); assertEq(peak, 1); assertEq(done, 6); } }
          ]);
        }''')],
 quizzes=[
  q('1. Two threads never compete for a lock. How often does it call the kernel?','',['Never, since one CAS is enough','Once for each lock and unlock','Once, when it is first created','Always, as it is a system lock'],0,['The futex is needed only when somebody has to sleep.','That would make every lock slow.','Creating it only reserves a number in memory.','It lives in the memory of your process.']),
  q('2. What does <code>futex_wait(address, 2)</code> do if the number has already changed to 0?','',['It sleeps until the number is 2 again','It sets the number to 2 and then sleeps','It returns at once, without any sleeping','It wakes all threads that wait for it'],2,['Then a wake-up that came just before would be missed.','Only your code changes the number.','The check and the sleep are one step, so no wake-up is missed.','That is what futex_wake does.']),
  q('3. An Android main thread shows <code>nativePollOnce</code> at the top of its stack. What is it doing?','',['Waiting for a lock','Drawing a frame','Loading a library','Waiting for messages'],3,['Then you would see the lock in the trace.','That would show Choreographer and the renderer.','That would show System.loadLibrary.','It sleeps in epoll_wait. When an ANR trace shows this, the main thread was idle at that moment.']),
  q('4. What is the main difference between epoll and io_uring?','',['epoll works with files, and io_uring with sockets','epoll says "ready", and io_uring says "finished"','epoll is for servers, and io_uring for phones','epoll needs threads, and io_uring needs none'],1,['It is nearly the other way round: epoll does not work with ordinary files.','With io_uring, the kernel has already done the reading for you.','Android apps cannot use io_uring.','Both can be used from one thread.'])])
