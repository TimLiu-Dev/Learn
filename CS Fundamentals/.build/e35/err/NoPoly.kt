fun <T> id(x: T): T = x                       // a generic function: polymorphic, like let id = \x. x

fun main() {
    println(id(41) + id("ok").length)         // instantiated twice: T = Int, then T = String
    val f = { x -> x }                        // a lambda: Kotlin cannot invent a type for x
}
