fn longest_name() -> &str {    // a reference to... what?
    let name = String::from("Grace");
    &name                      // name is freed when the function returns
}

fn main() {
    println!("{}", longest_name());
}
