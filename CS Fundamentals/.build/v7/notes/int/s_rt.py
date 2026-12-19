from lib import *
core=[
sec('Calls, the stack &amp; interrupts (L52)',[
 ('x86-64','<code>CALL</code> pushes the return address and jumps · <code>RET</code> pops it into the PC'),
 ('Arm64','<code>BL</code> puts the return address in LR (<code>x30</code>) · <code>RET</code> jumps to <code>x30</code>; non-leaf saves it ★'),
 ('Stack pointer','SP = top of stack; a frame = saved LR/FP + locals; stack grows down'),
 ('Calling convention','AAPCS64: args <code>x0</code>–<code>x7</code>, result <code>x0</code>, <code>x19</code>–<code>x28</code> callee-saved'),
 ('User / kernel mode','privileged instructions and devices only in kernel mode'),
 ('Trap table','set up at boot; syscall, fault or interrupt → kernel handler from the table'),
 ('System call','<code>svc #0</code> / <code>syscall</code>: a deliberate trap into the kernel, then return'),
 ('Interrupt','device or timer signal: save state, run handler, resume; timer → preemption'),
],L(52)+' · <a href="https://github.com/ARM-software/abi-aa/blob/main/aapcs64/aapcs64.rst">AAPCS64</a> · <a href="https://pages.cs.wisc.edu/~remzi/OSTEP/cpu-mechanisms.pdf">OSTEP ch. 6</a>'),
sec('Scheduling, containers &amp; page cache (L22)',[
 ('Time slice','a thread runs a few ms, then the timer interrupt lets the scheduler preempt it'),
 ('Run queue','runnable threads waiting for a core; load average = its 1/5/15-min average'),
 ('Context switch','save + restore registers, cold caches; handoff measured ≈ 3–4 µs'),
 ('Linux EEVDF','6.6+: run the eligible task with the earliest virtual deadline'),
 ('Container ★','just a process: namespaces (what it sees) + cgroups (what it may use)'),
 ('cgroup v2','<code>memory.max</code> → OOM kill, exit 137 · <code>cpu.max</code> quota/period → throttled'),
 ('Page cache','<code>write</code> returns once in RAM; <code>FileChannel.force(true)</code> / fsync to reach disk ★'),
],L(22)+' · <a href="https://docs.kernel.org/admin-guide/cgroup-v2.html">cgroup v2</a> · <a href="https://docs.kernel.org/scheduler/sched-eevdf.html">EEVDF</a> · <a href="https://man7.org/linux/man-pages/man7/namespaces.7.html">namespaces(7)</a>'),
sec('JVM builds &amp; containers (L23, L24, L54, L25)',[
 ('Native Image','closed-world AOT → native binary: ms start, small RSS; reflection needs config, no JIT'),
 ('AOT cache (Leyden)','same JVM, still JITs; loads/links classes from a training run'),
 ('Compact headers','object header 12 → 8 bytes: JEP 519 opt-in (25) <code>-XX:+UseCompactObjectHeaders</code>; default in 27 (JEP 534)'),
 ('Container RSS ★','heap + metaspace + code cache + thread stacks + direct buffers: budget below the limit'),
 ('Heap default','25% of the container limit → set <code>-XX:MaxRAMPercentage=75</code>'),
 ('Exit 137','SIGKILL from the OOM killer: limit hit, no <code>OutOfMemoryError</code>, no trace'),
 ('K2 frontend','PSI → FIR → phases: name resolution, then type checking → checkers → IR backend'),
 ('Generate code','reflection: runtime, no checks · KSP: new sources at build · compiler plugin: rewrites IR'),
 ('Configuration cache','<code>org.gradle.configuration-cache=true</code>: skip configuration on repeat builds'),
 ('Convention plugin','shared build logic in <code>build-logic/</code>, applied by id'),
],L(23)+' · '+L(24)+' · '+L(54)+' · '+L(25)+' · <a href="https://openjdk.org/jeps/519">JEP 519</a> · <a href="https://docs.gradle.org/current/userguide/configuration_cache.html">Configuration cache</a>'),
]
elect=[
sec('OS internals (%s)'%E(16),[
 ('Metrics','turnaround = done − arrival · response = first run − arrival'),
 ('Policies','SJF/STCF minimise turnaround · RR minimises response · FIFO → convoy effect'),
 ('MLFQ','rule 4: used your allotment → demote · rule 5: periodic boost (no starvation)'),
 ('Linux','EEVDF: eligible + earliest virtual deadline (replaced CFS, 6.6)'),
 ('Page replacement','OPT (Bélády, needs the future) ≥ LRU ≥ clock ≥ FIFO; FIFO: more frames can mean more faults'),
 ('Thrashing','working set &gt; RAM: page faults dominate'),
 ('inode reach','12 direct + single + double indirect, 4 KiB blocks ≈ 4 GB'),
 ('Ordered journaling','data → journal metadata → commit → checkpoint'),
 ('Safe save ★','write tmp → <code>force</code> → <code>ATOMIC_MOVE</code> → force the directory'),
],'<a href="https://pages.cs.wisc.edu/~remzi/OSTEP/">OSTEP</a> ch. 7–8, 22, 40, 42 · <a href="https://docs.kernel.org/scheduler/sched-eevdf.html">EEVDF</a>'),
sec('JVM at the edge (%s)'%E(18),[
 ('FFM memory','<code>try (var arena = Arena.ofConfined())</code>: segments freed on close, bounds-checked'),
 ('Downcall','<code>linker.downcallHandle(lookup.find("strlen"), FunctionDescriptor.of(JAVA_LONG, ADDRESS))</code>'),
 ('Restricted ★','<code>--enable-native-access=ALL-UNNAMED</code> or a warning (later an error)'),
 ('Vector API','<code>--add-modules jdk.incubator.vector</code>; lanes = species length; C2 auto-vectorises simple loops'),
 ('AOT cache','<code>-XX:AOTCacheOutput=app.aot</code> (train) → <code>-XX:AOTCache=app.aot</code>'),
 ('Fail fast','<code>-XX:AOTMode=on</code> errors if the cache can’t be used'),
 ('Retrain ★','new build or classpath → new cache, every build'),
],'<a href="https://openjdk.org/jeps/454">JEP 454</a> · <a href="https://openjdk.org/jeps/483">JEP 483</a> · <a href="https://openjdk.org/jeps/514">JEP 514</a> · <a href="https://openjdk.org/jeps/515">JEP 515</a>'),
]
apply('runtime-and-os.html',core,elect,kicker_add=', plus electives '+E(16)+', '+E(18))
