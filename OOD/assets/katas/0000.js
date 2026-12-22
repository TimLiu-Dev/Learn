window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0000'] = {
  starter: String.raw`
enum class Mark { X, O }
enum class GameState { IN_PROGRESS, WON, DRAW }

// Owns cell rules: bounds, occupancy, three in a row.
class Board {
    // place: IllegalArgumentException if off the 3x3 board or the cell is taken
    fun place(row: Int, col: Int, mark: Mark) { TODO() }
    fun hasLine(mark: Mark): Boolean = TODO()
    fun isFull(): Boolean = TODO()
}

// Owns workflow rules: whose turn it is, and when the game ends. X starts.
class Game {
    val state: GameState get() = TODO()
    val winner: Mark? get() = TODO()
    val currentPlayer: Mark get() = TODO()
    // play: IllegalStateException once the game is over. A rejected move does not use up the turn.
    fun play(row: Int, col: Int): GameState = TODO()
}
`,
  solution: String.raw`
enum class Mark { X, O }
enum class GameState { IN_PROGRESS, WON, DRAW }

class Board {
    private val cells = Array(3) { arrayOfNulls<Mark>(3) }

    fun place(row: Int, col: Int, mark: Mark) {
        require(row in 0..2 && col in 0..2) { "Off the board: $row,$col" }
        require(cells[row][col] == null) { "Cell $row,$col is taken" }
        cells[row][col] = mark
    }

    fun hasLine(mark: Mark): Boolean {
        val i = 0..2
        return i.any { r -> i.all { c -> cells[r][c] == mark } } ||
            i.any { c -> i.all { r -> cells[r][c] == mark } } ||
            i.all { cells[it][it] == mark } ||
            i.all { cells[it][2 - it] == mark }
    }

    fun isFull(): Boolean = cells.all { row -> row.all { it != null } }
}

class Game {
    private val board = Board()
    var state = GameState.IN_PROGRESS
        private set
    var winner: Mark? = null
        private set
    var currentPlayer = Mark.X
        private set

    fun play(row: Int, col: Int): GameState {
        check(state == GameState.IN_PROGRESS) { "Game is over: $state" }
        board.place(row, col, currentPlayer)
        when {
            board.hasLine(currentPlayer) -> { state = GameState.WON; winner = currentPlayer }
            board.isFull() -> state = GameState.DRAW
            else -> currentPlayer = if (currentPlayer == Mark.X) Mark.O else Mark.X
        }
        return state
    }
}
`,
  tests: String.raw`
fun Game.playAll(vararg moves: Pair<Int, Int>) = moves.forEach { play(it.first, it.second) }

fun main() {
    test("X starts and turns alternate") {
        val g = Game()
        expectEquals(Mark.X, g.currentPlayer)
        g.play(0, 0)
        expectEquals(Mark.O, g.currentPlayer)
    }
    test("Row, column and both diagonals win") {
        val row = Game(); row.playAll(0 to 0, 1 to 0, 0 to 1, 1 to 1, 0 to 2)
        expectEquals(Mark.X, row.winner, "row")
        val col = Game(); col.playAll(0 to 1, 0 to 0, 1 to 1, 1 to 0, 2 to 2, 2 to 0)
        expectEquals(Mark.O, col.winner, "column")
        val diag = Game(); diag.playAll(0 to 0, 0 to 1, 1 to 1, 0 to 2, 2 to 2)
        expectEquals(GameState.WON, diag.state, "diagonal")
        val anti = Game(); anti.playAll(0 to 2, 0 to 1, 1 to 1, 0 to 0, 2 to 0)
        expectEquals(GameState.WON, anti.state, "anti-diagonal")
    }
    test("A rejected move keeps the turn") {
        val g = Game()
        g.play(1, 1)
        expectThrows<IllegalArgumentException>("taken cell") { g.play(1, 1) }
        expectThrows<IllegalArgumentException>("off board") { g.play(3, 0) }
        expectEquals(Mark.O, g.currentPlayer)
    }
    test("Full board without a line is a draw") {
        val g = Game()
        g.playAll(0 to 0, 0 to 1, 0 to 2, 1 to 1, 1 to 0, 1 to 2, 2 to 1, 2 to 0, 2 to 2)
        expectEquals(GameState.DRAW, g.state)
        expectEquals(null, g.winner)
    }
    test("No moves after the game ends") {
        val g = Game(); g.playAll(0 to 0, 1 to 0, 0 to 1, 1 to 1, 0 to 2)
        expectThrows<IllegalStateException>("game over") { g.play(2, 2) }
    }
}
`
};
