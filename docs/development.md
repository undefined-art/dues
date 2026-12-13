# Development

## Build

iOS (Xcode 26 or newer, [XcodeGen](https://github.com/yonaskolb/XcodeGen)):

    cd ios && xcodegen generate && open Dues.xcodeproj

Android (JDK 21, Android SDK 37.2):

    cd android && ./gradlew assembleRelease

## Test

    cd ios/Core && swift test
    cd android && ./gradlew testDebugUnitTest
