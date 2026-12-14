"""Builds the legacy *starter* sources from check/reference by re-introducing the 3 clock leaks.
Usage: python3 make_starter.py <dest_src_main_java_dir>
check/reference is the deterministic reference (seam finished); the starter is what the learner gets."""
import sys, os, shutil
W = "/Users/tl/Documents/Learns/CS Fundamentals/projects/m7"
ref = os.path.join(W, "check/reference/libsys")
dest = os.path.join(sys.argv[1], "libsys")
os.makedirs(dest, exist_ok=True)
LEAKS = [
    ('System.out.println("Run date: " + today);', 'System.out.println("Run date: " + DateUtil.SDF.format(new Date()));'),
    ('LocalDate now = today;', 'LocalDate now = LocalDate.now();'),
    ('System.err.println("elapsed " + (end - start) + " ms");', 'System.out.println("elapsed " + (end - start) + " ms");'),
]
for f in sorted(os.listdir(ref)):
    s = open(os.path.join(ref, f)).read()
    if f == "LibrarySystem.java":
        for a, b in LEAKS:
            assert s.count(a) == 1, a
            s = s.replace(a, b)
    open(os.path.join(dest, f), "w").write(s)
print("starter sources written to", dest)
