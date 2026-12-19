M3 · PERFORMANCE CLINIC  (after L25; the full page is projects/m3-performance-clinic.html)

The patient: logreport, a log-analytics CLI that works but is slow and leaky.
Your job: make it at least 5x faster (target 10x) on a 1,000,000-line log and make it
finish in a 64 MB heap, while printing exactly the same bytes. Single-threaded only.
Prove it with profiler evidence and a one-page write-up.

SETUP (Kotlin shown; use starter_java the same way)
  mkdir -p ~/katas && cp -R starter_kotlin ~/katas/m3 && cd ~/katas/m3
  git init -b main && git add . && git commit -m "The patient, untouched" && git switch -c clinic
  ./gradlew installDist
  cp -R build/install/logreport ../m3-baseline            # freeze the patient FIRST
  build/install/logreport/bin/logreport data/small.log    # see the report

THE LARGE LOG (82 MB; generated, never committed)
  java <m3>/tools/LogGen.java --out ../large.log          # seed 2027, 1,000,000 lines
  (the checker generates the same file into <java.io.tmpdir>/m3-clinic)

CHECKER  (run from ~/katas/m3; <m3> is this folder)
  java <m3>/check/Check.java build/install/logreport/bin/logreport \
       --baseline ../m3-baseline/bin/logreport [--stage N]
  stage 1  same report as the patient on data/small.log
  stage 2  same report on data/edge/*.log, same errors for bad arguments
  stage 3  >= 5x faster than the patient on the large log (target 10x); the patient is
           timed once (3 runs, about 35 s each on an M5 Max) and the result is cached
  stage 4  finishes the large log with JAVA_OPTS=-Xmx64m
  Rebuild (./gradlew installDist) before every checker run.

PROFILING  (see L24)
  LOGREPORT_OPTS="-XX:StartFlightRecording=filename=rec.jfr,settings=profile" \
      build/install/logreport/bin/logreport ../large.log > /dev/null
  jfr view hot-methods rec.jfr
  jfr print --stack-depth 10 --events jdk.ExecutionSample rec.jfr | head -40
  jcmd <pid> GC.class_histogram          (jps -l finds the pid while it runs)

FILES
  starter_kotlin/, starter_java/   the patient + data/ + example tests (GoldenTest fails
                                   until you record golden files: milestone 1)
  check/Check.java                 the checker (JDK only)
  tools/LogGen.java                deterministic log generator
  solution_kotlin/, solution_java/ reference fixes; open only after the checker is green
  solution_writeup.md              an example write-up with real numbers
  bugs/                            seeded mistakes the checker catches
