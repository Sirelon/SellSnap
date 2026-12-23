// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "KotlinMultiplatformLinkedPackage",
  platforms: [
    .iOS("18.2")
  ],
  products: [
    .library(
      name: "KotlinMultiplatformLinkedPackage",
      type: .none,
      targets: ["KotlinMultiplatformLinkedPackage"]
    )
  ],
  dependencies: [
    .package(
      url: "https://github.com/firebase/firebase-ios-sdk.git",
      from: "13.1.1"
    ),
    .package(path: "subpackages/dev_gitlive_firebase_analytics_3_0_0"),
    .package(path: "subpackages/dev_gitlive_firebase_crashlytics_3_0_0"),
    .package(path: "subpackages/dev_gitlive_firebase_storage_3_0_0"),
    .package(path: "subpackages/dev_gitlive_firebase_installations_3_0_0"),
    .package(path: "subpackages/dev_gitlive_firebase_firestore_3_0_0"),
    .package(path: "subpackages/dev_gitlive_firebase_messaging_3_0_0"),
    .package(path: "subpackages/dev_gitlive_firebase_app_3_0_0")
  ],
  targets: [
    .target(
      name: "KotlinMultiplatformLinkedPackage",
      dependencies: [
        .product(
          name: "FirebaseAppCheck",
          package: "firebase-ios-sdk"
        ),
        .product(name: "dev_gitlive_firebase_analytics_3_0_0", package: "dev_gitlive_firebase_analytics_3_0_0"),
        .product(name: "dev_gitlive_firebase_crashlytics_3_0_0", package: "dev_gitlive_firebase_crashlytics_3_0_0"),
        .product(name: "dev_gitlive_firebase_storage_3_0_0", package: "dev_gitlive_firebase_storage_3_0_0"),
        .product(name: "dev_gitlive_firebase_installations_3_0_0", package: "dev_gitlive_firebase_installations_3_0_0"),
        .product(name: "dev_gitlive_firebase_firestore_3_0_0", package: "dev_gitlive_firebase_firestore_3_0_0"),
        .product(name: "dev_gitlive_firebase_messaging_3_0_0", package: "dev_gitlive_firebase_messaging_3_0_0"),
        .product(name: "dev_gitlive_firebase_app_3_0_0", package: "dev_gitlive_firebase_app_3_0_0")
      ]
    )
  ]
)
