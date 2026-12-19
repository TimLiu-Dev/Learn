fn main() {
    let mut xs = vec![1, 2, 3];
    for x in &xs {             // a shared borrow of xs lasts for the whole loop
        if *x == 2 {
            xs.push(4);        // needs a mutable borrow: refused
        }
    }
    println!("{xs:?}");
}
