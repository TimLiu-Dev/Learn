// Lesson 20: the compiler enforces two rules that C leaves to code review.
// Build: rustc -O 20_guard.rs -o /tmp/guard && /tmp/guard
use std::sync::{Arc, Mutex};
use std::thread;

struct Session {
    refs: u32,
}

fn main() {
    let session = Arc::new(Mutex::new(Session { refs: 0 }));

    let workers: Vec<_> = (0..4)
        .map(|_| {
            let session = Arc::clone(&session);
            thread::spawn(move || {
                for _ in 0..100_000 {
                    session.lock().unwrap().refs += 1; // the guard unlocks at the end of the line
                }
            })
        })
        .collect();
    for w in workers {
        w.join().unwrap();
    }
    println!("refs = {}", session.lock().unwrap().refs);

    // Break it 1: use the data without the lock. Remove the // and build again.
    // session.refs += 1;

    // Break it 2: keep a reference after the owner is gone.
    // let dangling: &Session;
    // { let s = Session { refs: 1 }; dangling = &s; }
    // println!("{}", dangling.refs);
}
