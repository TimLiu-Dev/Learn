public class Conv {
    // 2D convolution as deep learning uses it: slide a k×k kernel over the image, one dot product per position.
    // (Strictly this is cross-correlation: the kernel isn't flipped. Libraries call it convolution anyway.)
    static int[][] conv2d(int[][] img, int[][] kernel, int stride, int pad) {
        int n = img.length, k = kernel.length;
        int outSize = (n - k + 2 * pad) / stride + 1;
        int[][] out = new int[outSize][outSize];
        for (int r = 0; r < outSize; r++)
            for (int c = 0; c < outSize; c++) {
                int s = 0;
                for (int i = 0; i < k; i++)
                    for (int j = 0; j < k; j++) {
                        int y = r * stride + i - pad, x = c * stride + j - pad;
                        if (y >= 0 && y < n && x >= 0 && x < n) s += img[y][x] * kernel[i][j];   // outside = zero padding
                    }
                out[r][c] = s;
            }
        return out;
    }

    static void show(String title, int[][] m) {
        System.out.println(title);
        for (int[] row : m) {
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < row.length; c++) sb.append(c == 0 ? "" : " ").append(String.format("%3d", row[c]));
            System.out.println(sb);
        }
    }

    static int[][] stepImage(int edgeAt) {
        int[][] img = new int[6][6];
        for (int r = 0; r < 6; r++) for (int c = 0; c < 6; c++) img[r][c] = c >= edgeAt ? 9 : 0;
        return img;
    }

    public static void main(String[] args) {
        int[][] img = stepImage(3);                                                    // dark left, bright right
        int[][] edge = {{-1, 0, 1}, {-1, 0, 1}, {-1, 0, 1}};
        show("image 6×6", img);
        show("vertical-edge kernel, 3×3", edge);
        show("output 4×4 (no padding, stride 1)", conv2d(img, edge, 1, 0));
        int[] row0 = conv2d(stepImage(4), edge, 1, 0)[0];                             // the same edge, one pixel right
        StringBuilder sb = new StringBuilder();
        for (int c = 0; c < row0.length; c++) sb.append(c == 0 ? "" : " ").append(row0[c]);
        System.out.println("edge moved right by 1, output row 0: " + sb);
        System.out.println("padding 1: " + conv2d(img, edge, 1, 1).length + "×" + conv2d(img, edge, 1, 1).length
            + ", stride 2: " + conv2d(img, edge, 2, 0).length + "×" + conv2d(img, edge, 2, 0).length);

        // weights needed to map a 32×32 RGB image to 16 feature maps of 32×32
        int conv = 3 * 3 * 3 * 16;
        long dense = 32L * 32 * 3 * (32 * 32 * 16);
        System.out.println("3×3 conv layer: " + conv + " weights; fully connected layer: " + dense + " weights");
    }
}
