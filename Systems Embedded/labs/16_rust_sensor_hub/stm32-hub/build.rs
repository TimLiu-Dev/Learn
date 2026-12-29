fn main() {
    // In a workspace the linker does not run in this folder, so tell it where memory.x is.
    println!("cargo:rustc-link-search={}", env!("CARGO_MANIFEST_DIR"));
    println!("cargo:rerun-if-changed=memory.x");

    println!("cargo:rustc-link-arg-bins=--nmagic");
    println!("cargo:rustc-link-arg-bins=-Tlink.x"); // cortex-m-rt: vector table and startup
    println!("cargo:rustc-link-arg-bins=-Tdefmt.x"); // defmt: keeps the log strings in the ELF
}
