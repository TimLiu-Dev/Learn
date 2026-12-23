from lesson import *
C=dict(
 slug='optional-cpp-ndk-threads-jni', key='cm2027_lesson_50', tags='android systems', badge='OPTIONAL',
 title='Lesson 50 — Optional: C++ and the NDK', short='Lesson 50 · C++ &amp; NDK',
 eyebrow='Optional · Beyond the JVM · Lesson 50', h1='C++ and the NDK: Threads Without a Safety Net',
 sub='Audio, video, games and machine learning on Android often use C++. By the end you can read concurrent C++, call back into Kotlin from a native thread, and find a data race with a tool. All of it was compiled and run on a Mac.',
 summary='Read concurrent C++, call Kotlin from a native thread, and find races with ThreadSanitizer.',
 practice='save the race below as <code>race.cpp</code>, then run <code>clang++ -std=c++20 -g -fsanitize=thread race.cpp &amp;&amp; ./a.out</code>. Fix it until the tool is silent.',
 ask='<em>"Explain acquire and release with a picture."</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://developer.android.com/ndk/guides/jni-tips','JNI tips (Android)')+', the sections about threads and references.</p><p>More, if you like it: '+link('https://en.cppreference.com/w/cpp/atomic/memory_order','C++ memory order')+' and '+link('https://clang.llvm.org/docs/ThreadSanitizer.html','ThreadSanitizer')+'.</p>',
 model='''      <h2>The Same Ideas, Fewer Promises</h2>'''
 +table(['Kotlin / Java','C++','What is different'],[
  ['<code>thread { }</code>','<code>std::jthread</code>','<code>std::thread</code> ends the whole program if you forget <code>join()</code>. <code>jthread</code> joins by itself.'],
  ['<code>lock.withLock { }</code>','<code>std::scoped_lock l(m);</code>','Unlocks at the end of the block. With two mutexes it avoids deadlocks for you.'],
  ['<code>AtomicInteger</code>','<code>std::atomic&lt;int&gt;</code>','You can choose weaker, faster ordering'],
  ['<code>Condition</code>','<code>std::condition_variable</code>','<code>cv.wait(lock, [&amp;]{ return ready; })</code> contains the loop'],
  ['<code>volatile</code>','<code>std::atomic</code>','<strong>C++ <code>volatile</code> is not for threads.</strong> It gives no atomicity and no ordering.']])
 +'''<div class="callout warn"><strong>In Java, a data race gives you a wrong value. In C++, it is undefined behaviour:</strong> the compiler may assume that it never happens, and the program may do anything.</div>
      <h3>A real run</h3>
      <p>Two threads each add 1 to a plain <code>int</code> and to an atomic one, a million times:</p>
<pre>plain 1000000, atomic 2000000</pre>
      <p>Exactly half of the plain updates were lost. The compiler had replaced the loop with a single "add 1,000,000", which it may do, and then one thread overwrote the other. With <code>-fsanitize=thread</code>, the tool points at the line:</p>
<pre>WARNING: ThreadSanitizer: data race
  Write of size 4 by thread T2:           race.cpp:7
  Previous write of size 4 by thread T1:  race.cpp:7</pre>
      <h3>Memory order in three lines</h3>
      <ul class="cite-list">
        <li><strong>relaxed:</strong> atomic, but it says nothing about other variables. Good for counters.</li>
        <li><strong>release</strong> (write) and <strong>acquire</strong> (read): everything written before the release is visible after the acquire. Good for "the data is ready".</li>
        <li><strong>seq_cst:</strong> the default, and what Java's <code>volatile</code> gives you. Use it until a benchmark says otherwise.</li>
      </ul>
      <h3>JNI: three rules for native threads</h3>
      <ol class="cite-list">
        <li>A <code>JNIEnv*</code> belongs to <strong>one thread</strong>. A new native thread calls <code>AttachCurrentThread</code> to get its own, and <code>DetachCurrentThread</code> before it ends.</li>
        <li>A normal object reference ends when the native method returns. To keep it, make a <strong>global reference</strong>, and delete it later.</li>
        <li>The callback arrives on <strong>your</strong> native thread. On the Kotlin side, move to the main thread before you touch the UI.</li>
      </ol>''',
 sim_h='A Callback From a Native Thread', sim_lead='Which line crashes?',
 sim={
  'bad':dict(label='Reuses env and callback',lanes=['Kotlin thread','Native thread'],verdict='Both the env and the reference belonged to a call that is over.',steps=S(
   ('','Kotlin calls start(callback). It gets an env and a local reference.','ta:start()','idle:'),
   ('','C++ starts a thread that captures both, and returns.','ta:returned','tb:has env, cb'),
   ('bad','The native thread uses the env of another thread.','ta:working','bad:crash'))),
  'good':dict(label='Attach and global ref',lanes=['Kotlin thread','Native thread'],verdict='The same code as below. It printed: "callback on Thread-0".',steps=S(
   ('','C++ makes a global reference first.','ta:NewGlobalRef','idle:'),
   ('','The native thread attaches, and gets its own env.','ta:returned','tb:Attach'),
   ('good','It calls run() safely.','ta:working','tb:run()'),
   ('good','It deletes the reference and detaches.','ta:working','tb:Detach')))},
 compare=[('Calling back into Kotlin','TRAP','''extern "C" JNIEXPORT void JNICALL
Java_Native_start(JNIEnv* env, jclass, jobject cb) {
  std::thread([env, cb] {
    // wrong thread, and cb is already invalid
    env->CallVoidMethod(cb, run);
  }).detach();
}''','PATTERN (compiled and run)','''jobject callback = env->NewGlobalRef(cb);
std::thread([callback] {
  JNIEnv* env;
  vm->AttachCurrentThread(&env, nullptr); // Android
  jmethodID run = env->GetMethodID(
      env->GetObjectClass(callback), "run", "()V");
  env->CallVoidMethod(callback, run);
  env->DeleteGlobalRef(callback);
  vm->DetachCurrentThread();
}).detach();
// On a desktop JDK, the first argument needs a
// cast: reinterpret_cast<void**>(&env)''')],
 after_compare='',
 labs=[
  lab('LAB 50.1 · RELEASE / ACQUIRE','What May the Reader See?','Implement <code>visible(writes, order)</code>.','<code>writes</code> is what the writer thread did, in order, for example <code>["data", "log", "ready"]</code>. The <strong>last</strong> write is the flag, and the reader has just seen it. Return the list of names that the reader is <strong>guaranteed</strong> to see: with <code>"release"</code> or <code>"seq_cst"</code> all of them, with <code>"relaxed"</code> only the flag. An empty list gives an empty list.','lab_50_1_order.js','visible',
   'function visible(writes, order) {\n  return writes; // BUG: believes that relaxed orders other variables too\n}',
   ['The flag itself is always visible, because the reader has just read it.','writes.slice(-1) gives a list with the last item, or an empty list.','return order === "relaxed" ? writes.slice(-1) : [...writes]'],
   'function visible(writes, order) {\n  return order === "relaxed" ? writes.slice(-1) : [...writes];\n}',
   'data = 42;                                     // plain write\nready.store(true, std::memory_order_release);  // publishes it\n\nwhile (!ready.load(std::memory_order_acquire)) { }\nuse(data);                                     // 42, guaranteed',
   '''async (fn) => runTestCases([
          { name: 'Release publishes everything before it', run: () => assertDeepEq(fn(['data', 'log', 'ready'], 'release'), ['data', 'log', 'ready']) },
          { name: 'Relaxed promises only the flag', run: () => assertDeepEq(fn(['data', 'log', 'ready'], 'relaxed'), ['ready']) },
          { name: 'The default is the strongest', run: () => { assertDeepEq(fn(['data', 'ready'], 'seq_cst'), ['data', 'ready']); assertDeepEq(fn([], 'relaxed'), []); } }
        ])''')],
 quizzes=[
  q('1. What does <code>volatile</code> do for threads in C++?','',['It makes reads and writes atomic','It works just like it does in Java','It locks the variable for a moment','It gives you no thread safety at all'],3,['Use std::atomic for that.','This is a common and dangerous mistake.','C++ never adds a lock for you.','It is meant for hardware registers.']),
  q('2. Why must a native thread call <code>AttachCurrentThread</code>?','',['To get permission to use the CPU cores','To get a JNIEnv which belongs to that thread','To run its code on the Android main thread','To stop the garbage collector while it runs'],1,['The kernel decides that.','Each JNIEnv is valid only on its own thread.','It stays a background thread.','The collector keeps working.']),
  q('3. You count downloaded bytes in C++, and read the total once at the end, after all threads have been joined. Which order is enough?','',['The relaxed order','The acquire order','The seq_cst order','No atomic at all'],0,['No other data depends on the counter, and join() makes the final value visible.','It would work, but it promises more than you need.','It would work too. It is the safe default.','That is a data race, and undefined behaviour.']),
  q('4. ThreadSanitizer reports nothing. What does this mean?','',['The program has no data races in its code','The program is protected from deadlocks as well','No race happened in the code that was just run','The compiler has removed the races it could find'],2,['It sees only what was executed.','It can report some lock-order problems, but silence is no proof.','So run it with tests that use many threads.','It reports races, and never repairs them.'])])
