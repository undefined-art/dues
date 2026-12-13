// swift-tools-version:5.10
import PackageDescription

let package = Package(
    name: "DuesCore",
    platforms: [.iOS(.v17), .macOS(.v14)],
    products: [.library(name: "DuesCore", targets: ["DuesCore"])],
    targets: [
        .target(name: "DuesCore"),
        .testTarget(name: "DuesCoreTests", dependencies: ["DuesCore"]),
    ]
)
