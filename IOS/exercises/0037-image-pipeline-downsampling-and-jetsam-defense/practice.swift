import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

enum ImagePipeline {
    // TODO: 1. Create CGImageSource with [kCGImageSourceShouldCache: false]
    // TODO: 2. Downsample at index 0 using:
    //   - kCGImageSourceCreateThumbnailFromImageAlways: true
    //   - kCGImageSourceShouldCacheImmediately: true
    //   - kCGImageSourceCreateThumbnailWithTransform: true
    //   - kCGImageSourceThumbnailMaxPixelSize: Int(ceil(maxPointSize * scale))
    static func downsample(data: Data, maxPointSize: CGFloat, scale: CGFloat) -> CGImage? {
        fatalError("TODO: Implement ImageIO downsample")
    }

    // TODO: Return exact dirty raster byte footprint of a CGImage (bytesPerRow * height)
    static func decodedByteFootprint(of image: CGImage) -> Int {
        fatalError("TODO: Implement decodedByteFootprint")
    }
}

func makeSyntheticPNG(width: Int, height: Int) -> (data: Data, fullImage: CGImage) {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    let ctx = CGContext(
        data: nil,
        width: width,
        height: height,
        bitsPerComponent: 8,
        bytesPerRow: width * 4,
        space: colorSpace,
        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
    )!
    let full = ctx.makeImage()!
    let mutableData = NSMutableData()
    let dest = CGImageDestinationCreateWithData(mutableData, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, full, nil)
    CGImageDestinationFinalize(dest)
    return (mutableData as Data, full)
}

func runTests() {
    print("🧪 Running Lesson 3.14 Verification Tests...")
    let (pngData, fullImage) = makeSyntheticPNG(width: 1600, height: 1200)
    let fullBytes = ImagePipeline.decodedByteFootprint(of: fullImage)
    assert(fullBytes == 1600 * 1200 * 4, "Test 1 Failed: Full byte footprint mismatch")

    guard let thumb = ImagePipeline.downsample(data: pngData, maxPointSize: 100, scale: 3.0) else {
        assertionFailure("Test 2 Failed: Downsample returned nil")
        return
    }
    assert(thumb.width == 300 && thumb.height == 225, "Test 2 Failed: Expected 300x225, got \(thumb.width)x\(thumb.height)")

    let thumbBytes = ImagePipeline.decodedByteFootprint(of: thumb)
    assert(thumbBytes < fullBytes / 20, "Test 3 Failed: Expected >95% dirty memory reduction")
    print("  ✅ Challenge Passed: Real ImageIO downsampling reduced dirty bitmap from \(fullBytes)B to \(thumbBytes)B!")
}
runTests()
