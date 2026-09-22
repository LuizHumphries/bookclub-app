import Foundation
import ImageIO
import CoreGraphics

let inputPath = CommandLine.arguments.count > 1 ? CommandLine.arguments[1] : "app-web/assets-source/applelogo.png"
let outputPath = CommandLine.arguments.count > 2 ? CommandLine.arguments[2] : "app-web/assets-source/apple-icon.png"

let inputURL = URL(fileURLWithPath: inputPath) as CFURL
guard let source = CGImageSourceCreateWithURL(inputURL, nil),
      let image = CGImageSourceCreateImageAtIndex(source, 0, nil),
      let provider = image.dataProvider,
      let data = provider.data,
      let bytes = CFDataGetBytePtr(data) else {
    fatalError("Unable to read Apple logo at \(inputPath)")
}

let bytesPerPixel = image.bitsPerPixel / 8
let bytesPerRow = image.bytesPerRow
func alphaAt(x: Int, y: Int) -> UInt8 {
    let index = y * bytesPerRow + x * bytesPerPixel
    return bytes[index + min(3, bytesPerPixel - 1)]
}

var minX = image.width
var minY = image.height
var maxX = 0
var maxY = 0
for y in 0..<image.height {
    for x in 0..<image.width where alphaAt(x: x, y: y) > 8 {
        minX = min(minX, x)
        minY = min(minY, y)
        maxX = max(maxX, x)
        maxY = max(maxY, y)
    }
}

let padding = max(32, Int(Double(max(maxX - minX, maxY - minY)) * 0.06))
let crop = CGRect(
    x: max(0, minX - padding),
    y: max(0, minY - padding),
    width: min(image.width - max(0, minX - padding), maxX - minX + padding * 2),
    height: min(image.height - max(0, minY - padding), maxY - minY + padding * 2)
)

let outputSize = 128
let colorSpace = CGColorSpace(name: CGColorSpace.sRGB)!
let bitmapInfo = CGImageAlphaInfo.premultipliedLast.rawValue
guard let context = CGContext(
    data: nil,
    width: outputSize,
    height: outputSize,
    bitsPerComponent: 8,
    bytesPerRow: 0,
    space: colorSpace,
    bitmapInfo: bitmapInfo
) else { fatalError("Unable to create icon context") }

context.setFillColor(CGColor(red: 247.0 / 255.0, green: 242.0 / 255.0, blue: 233.0 / 255.0, alpha: 1))
context.fill(CGRect(x: 0, y: 0, width: outputSize, height: outputSize))
context.interpolationQuality = .high

let available = CGSize(width: 96, height: 96)
let scale = min(available.width / crop.width, available.height / crop.height)
let drawSize = CGSize(width: crop.width * scale, height: crop.height * scale)
let drawRect = CGRect(
    x: (CGFloat(outputSize) - drawSize.width) / 2,
    y: (CGFloat(outputSize) - drawSize.height) / 2,
    width: drawSize.width,
    height: drawSize.height
)
guard let cropped = image.cropping(to: crop) else { fatalError("Unable to crop source image") }
context.draw(cropped, in: drawRect)

guard let output = context.makeImage() else { fatalError("Unable to create output image") }
let outputURL = URL(fileURLWithPath: outputPath) as CFURL
guard let destination = CGImageDestinationCreateWithURL(outputURL, "public.png" as CFString, 1, nil) else {
    fatalError("Unable to create PNG destination at \(outputPath)")
}
CGImageDestinationAddImage(destination, output, nil)
guard CGImageDestinationFinalize(destination) else { fatalError("Unable to write PNG at \(outputPath)") }
print("built \(outputPath) from \(inputPath)")
