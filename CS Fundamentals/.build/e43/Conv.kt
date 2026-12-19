// 2D convolution as deep learning uses it: slide a k×k kernel over the image, one dot product per position.
// (Strictly this is cross-correlation: the kernel isn't flipped. Libraries call it convolution anyway.)
fun conv2d(img: Array<IntArray>, kernel: Array<IntArray>, stride: Int = 1, pad: Int = 0): Array<IntArray> {
    val n = img.size; val k = kernel.size
    val outSize = (n - k + 2 * pad) / stride + 1
    return Array(outSize) { r ->
        IntArray(outSize) { c ->
            var s = 0
            for (i in 0 until k) for (j in 0 until k) {
                val y = r * stride + i - pad; val x = c * stride + j - pad
                if (y in 0 until n && x in 0 until n) s += img[y][x] * kernel[i][j]   // outside = zero padding
            }
            s
        }
    }
}

fun show(title: String, m: Array<IntArray>) {
    println(title)
    for (row in m) println(row.joinToString(" ") { "%3d".format(it) })
}

fun main() {
    val img = Array(6) { IntArray(6) { c -> if (c >= 3) 9 else 0 } }          // dark left, bright right
    val edge = arrayOf(intArrayOf(-1, 0, 1), intArrayOf(-1, 0, 1), intArrayOf(-1, 0, 1))
    show("image 6×6", img)
    show("vertical-edge kernel, 3×3", edge)
    show("output 4×4 (no padding, stride 1)", conv2d(img, edge))
    val shifted = Array(6) { IntArray(6) { c -> if (c >= 4) 9 else 0 } }      // the same edge, one pixel right
    println("edge moved right by 1, output row 0: ${conv2d(shifted, edge)[0].joinToString(" ")}")
    println("padding 1: ${conv2d(img, edge, pad = 1).size}×${conv2d(img, edge, pad = 1).size}, stride 2: ${conv2d(img, edge, stride = 2).size}×${conv2d(img, edge, stride = 2).size}")

    // weights needed to map a 32×32 RGB image to 16 feature maps of 32×32
    val conv = 3 * 3 * 3 * 16
    val dense = 32L * 32 * 3 * (32 * 32 * 16)
    println("3×3 conv layer: $conv weights; fully connected layer: $dense weights")
}
