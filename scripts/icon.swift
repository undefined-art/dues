import AppKit

// Renders the 1024 px App Store icon: swift scripts/icon.swift <output.png>
let size = 1024
let context = CGContext(
    data: nil, width: size, height: size, bitsPerComponent: 8, bytesPerRow: 0,
    space: CGColorSpace(name: CGColorSpace.sRGB)!, bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
context.setFillColor(CGColor(srgbRed: 0x1F / 255, green: 0x6F / 255, blue: 0x5C / 255, alpha: 1))
context.fill(CGRect(x: 0, y: 0, width: size, height: size))

context.setStrokeColor(.white)
context.setFillColor(.white)
context.setLineWidth(96)
context.setLineCap(.round)
context.addArc(center: CGPoint(x: 512, y: 512), radius: 260, startAngle: .pi / 2, endAngle: .pi * 2, clockwise: false)
context.strokePath()
context.fillEllipse(in: CGRect(x: 512 + 184 - 76, y: 512 + 184 - 76, width: 152, height: 152))

let image = NSBitmapImageRep(cgImage: context.makeImage()!)
try image.representation(using: .png, properties: [:])!
    .write(to: URL(fileURLWithPath: CommandLine.arguments[1]))
