fn main() {
    let a = String::from("Ada");
    let b = a;                 // ownership moves to b; a is no longer usable
    println!("{b}");
    println!("{a}");           // use after move
}
