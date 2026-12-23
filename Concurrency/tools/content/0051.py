from lesson import *
C=dict(
 slug='optional-gpu-data-parallelism', key='cm2027_lesson_51', tags='android systems', badge='OPTIONAL',
 title='Lesson 51 — Optional: GPU Concurrency', short='Lesson 51 · GPU',
 eyebrow='Optional · Beyond the JVM · Lesson 51', h1='The GPU: One Small Function, a Million Times',
 sub='A CPU does a few different things at once. A GPU does the same thing to a million items at once. By the end you can tell which work belongs there, and you have seen the most dramatic lost update of this course.',
 summary='When a GPU is 100 times faster, when it is slower, and why branches and copies matter.',
 practice='open <a href="https://webgpufundamentals.org/webgpu/lessons/webgpu-compute-shaders.html" target="_blank" rel="noopener">WebGPU compute shaders</a> and run the first example in your browser. No installation is needed.',
 ask='<em>"Would a GPU help with this function? Why, or why not?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://webgpufundamentals.org/webgpu/lessons/webgpu-compute-shaders.html','WebGPU compute shader basics')+'.</p><p>More, if you like it: '+link('https://developer.android.com/develop/ui/views/graphics/agsl','AGSL: shaders in Android UI')+', '+link('https://developer.android.com/guide/topics/renderscript/migrate','Moving from RenderScript to Vulkan')+' and '+link('https://vulkan-tutorial.com/Compute_Shader','Vulkan compute shader')+'.</p>',
 model='''      <h2>One Kernel, Many Items</h2>
      <p>You write a small function, called a <strong>kernel</strong> or compute shader. It gets an index, and handles one item. You ask the GPU to run it for a million indexes. They run in groups, and each group executes the <strong>same instruction at the same time</strong>.</p>
<pre>kernel void heavy(device float* a [[buffer(0)]],
                  uint i [[thread_position_in_grid]]) {
  float x = a[i];
  for (int k = 0; k &lt; 200; k++) x = sin(x) + 1.0f;
  a[i] = x;          // every item writes only its own place: no race
}</pre>
      <h3>Measured on one Mac: GPU against 18 CPU cores</h3>'''
 +table(['Items','GPU','CPU, all cores','Faster'],[
  ['100','0.66ms','0.12ms','CPU, 5 times'],
  ['10,000','0.60ms','1.5ms','GPU, 3 times'],
  ['1,000,000','1.6ms','93ms','GPU, 58 times'],
  ['8,000,000','7.4ms','742ms','GPU, 100 times']])
 +'''<p>Sending work to the GPU costs about half a millisecond here, however small the work is. This example is ideal for a GPU: pure mathematics, no branches, and no copying, because this machine shares its memory between CPU and GPU. Expect less in real life.</p>
      <h3>The lost update, a million times</h3>
<pre>n[0]++                                      // result: 1
atomic_fetch_add_explicit(n, 1, …)          // result: 1000000</pre>
      <p>One million kernels each added 1. Without an atomic, the result was <strong>1</strong>. The rules from Lesson 01 hold here too, only more brutally.</p>
      <h3>Is it GPU work?</h3>'''
 +table(['Good','Bad'],[
  ['The same operation on very many items','A few items, or a different task for each'],
  ['Every item is independent','Each step needs the one before it'],
  ['Few branches','Many <code>if</code>s: a group runs <strong>both</strong> sides'],
  ['Data stays on the GPU','Data is copied back and forth']])
 +'''<h3>On Android</h3>
      <p>You use the GPU every day: a <strong>RenderThread</strong> sends your UI to it. For your own effects, use <strong>AGSL</strong> shaders (Android 13 and later). For general calculation, use <strong>Vulkan</strong> through the NDK. RenderScript is deprecated since Android 12. For machine learning, use a library such as LiteRT, which picks the hardware for you.</p>''',
 sim_h='Why Branches Hurt', sim_lead='Four items run as one group. Predict how long each group takes.',
 sim={
  'same':dict(label='All take the same side',lanes=['Item 1','Item 2','Item 3','Item 4'],verdict='1 step. All four did useful work.',steps=S(
   ('good','All of them run the short side together.','ta:A','ta:A','ta:A','ta:A'),
   ('good','Finished.','idle:done','idle:done','idle:done','idle:done'))),
  'mixed':dict(label='Sides are mixed',lanes=['Item 1','Item 2','Item 3','Item 4'],verdict='Both sides, one after another. Half of the group was idle each time.',steps=S(
   ('','Items 1 and 3 run side A. The others must wait.','ta:A','idle:off','ta:A','idle:off'),
   ('warn','Items 2 and 4 run side B. Now the first two wait.','idle:off','tb:B','idle:off','tb:B'),
   ('','Finished, in twice the time.','idle:done','idle:done','idle:done','idle:done')))},
 compare=[('Adding up a million numbers','TRAP: everyone writes to one place','''kernel void sum(device int* total, …, uint i) {
  total[0] += a[i];   // lost updates
}
// An atomic fixes the result, but now all
// kernels queue for the same address.''','PATTERN: a tree','''// Step 1: a[0]+a[1]  a[2]+a[3]  a[4]+a[5] …
// Step 2:      (0+1)+(2+3)      (4+5)+(6+7) …
// 1,000,000 numbers need only 20 steps.
// LongAdder and parallel streams use the
// same idea: add in parts, combine at the end.''')],
 after_compare='',
 labs=[
  lab('LAB 51.1 · REDUCTION','Add in a Tree','Implement <code>reduceTree(items, combine)</code>.','In each round, combine neighbours: 0 with 1, 2 with 3, and so on. A last item without a partner moves on unchanged. Keep the order. Return <code>{ value, rounds }</code>. An empty list gives <code>{ value: null, rounds: 0 }</code>.','lab_51_1_reduce.js','reduceTree',
   'function reduceTree(items, combine) {\n  // BUG: a chain, so 1,000 items need 999 rounds\n  let value = items[0];\n  for (const x of items.slice(1)) value = combine(value, x);\n  return { value, rounds: items.length - 1 };\n}',
   ['Loop while the list has more than one item. Each loop is one round.','Build the next list with i += 2.','next.push(i + 1 < list.length ? combine(list[i], list[i + 1]) : list[i])'],
   'function reduceTree(items, combine) {\n  if (items.length === 0) return { value: null, rounds: 0 };\n  let list = items;\n  let rounds = 0;\n  while (list.length > 1) {\n    const next = [];\n    for (let i = 0; i < list.length; i += 2) {\n      next.push(i + 1 < list.length ? combine(list[i], list[i + 1]) : list[i]);\n    }\n    list = next;\n    rounds++;\n  }\n  return { value: list[0], rounds };\n}',
   'val total = numbers.parallelStream().reduce(0, Int::plus)\n// Works only if combine is associative: (a+b)+c == a+(b+c).\n// Subtraction is not. Floats are almost: the last digits can differ.',
   '''async (fn) => runTestCases([
          { name: '1,024 numbers in 10 rounds', run: () => assertDeepEq(fn(Array.from({ length: 1024 }, () => 1), (a, b) => a + b), { value: 1024, rounds: 10 }) },
          { name: 'Keeps the order, also with an odd length', run: () => assertDeepEq(fn(['a', 'b', 'c', 'd', 'e'], (a, b) => a + b), { value: 'abcde', rounds: 3 }) },
          { name: 'Small lists', run: () => { assertDeepEq(fn([7], (a, b) => a + b), { value: 7, rounds: 0 }); assertDeepEq(fn([], (a, b) => a + b), { value: null, rounds: 0 }); } }
        ])''')],
 quizzes=[
  q('1. You must apply a formula to 200 numbers. CPU or GPU?','',['The GPU, since formulas are what it is for','The CPU, since the trip costs more than the work','The GPU, since 200 is more than the CPU cores','The CPU, since a GPU cannot handle numbers'],1,['It is good at them, but only in large amounts.','In the run above, the CPU was 5 times faster for 100 items.','Each core handles many numbers in a microsecond.','Numbers are all it handles.']),
  q('2. Why do <code>if</code> statements slow down a GPU?','',['A group must run both sides, one by one','A GPU has no instruction for a condition','A branch sends the data back to the CPU','A condition needs an atomic operation first'],0,['Items on the other side are switched off meanwhile.','It has. The problem is the waiting.','Nothing is copied.','No atomic is needed to read your own item.']),
  q('3. Every kernel runs <code>n[0]++</code>. Why was the result 1, and not a million?','',['The GPU ran only one of the million kernels','The counter was reset after each of the groups','The integer was too small for such a number','They read the same old value and wrote the same'],3,['All of them ran.','Nothing resets it.','A 32-bit integer holds two thousand million.','This is the lost update from Lesson 01.']),
  q('4. Which way should a new Android app use for its own GPU calculations?','',['RenderScript scripts','OpenGL ES 1.0 calls','Vulkan with the NDK','AsyncTask with threads'],2,['It is deprecated since Android 12.','It has no compute shaders.','It is what the migration guide recommends for full GPU use.','That runs on the CPU, and it is deprecated too.'])])
