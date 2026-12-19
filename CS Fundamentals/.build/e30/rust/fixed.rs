fn total(xs: &[i32]) -> i32 {  // borrows: reads, but doesn't own
    xs.iter().sum()
}

fn main() {
    let mut xs = vec![1, 2, 3];
    let mut extra = Vec::new();
    for x in &xs {
        if *x == 2 { extra.push(4); }   // collect first...
    }
    xs.extend(extra);                   // ...mutate after the shared borrow ends
    println!("{xs:?} total {}", total(&xs));
    let ys = xs.clone();                // an explicit deep copy: two owners, two frees
    drop(xs);                           // freed here, at a line you can point to
    println!("{ys:?}");
}
