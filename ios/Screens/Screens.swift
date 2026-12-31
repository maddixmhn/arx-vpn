import XCTest

final class Screens: XCTestCase {
    func testNavigation() {
        continueAfterFailure = false
        for (language, labels) in [("en", ["Home", "Servers", "Sources", "Settings"]),
                                   ("fa", ["خانه", "سرورها", "منابع", "تنظیمات"])] {
            let app = XCUIApplication()
            app.launchArguments = ["-language", language, "-page", "Home"]
            app.launch()
            for (index, name) in ["Home", "Servers", "Sources", "Settings"].enumerated() {
                let tab = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", labels[index])).firstMatch
                XCTAssertTrue(tab.waitForExistence(timeout: 60))   // the first start on a cold simulator is slow
                XCTAssertTrue(tab.isHittable)
                tab.tap()
                let expected = index == 0 ? (language == "fa" ? "افزودن سرور" : "Add a server") :
                    index == 1 ? (language == "fa" ? "هنوز سروری ندارید" : "No servers yet") :
                    index == 2 ? (language == "fa" ? "دریافت منابع امضاشده" : "Load signed sources") :
                    (language == "fa" ? "English" : "فارسی")
                let content = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", expected)).firstMatch
                XCTAssertTrue(content.waitForExistence(timeout: 5))
                XCTAssertTrue(content.isHittable)
                if index == 3 {
                    let label = language == "fa" ? "قطع اینترنت هنگام اختلال" : "Kill switch"
                    func control(_ mark: String) -> XCUIElement {
                        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label + " " + mark)).firstMatch
                    }
                    XCTAssertTrue(control("○").waitForExistence(timeout: 5))
                    control("○").tap()
                    XCTAssertTrue(control("✓").waitForExistence(timeout: 5))
                    control("✓").tap()
                    XCTAssertTrue(control("○").waitForExistence(timeout: 5))
                }
                let shot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
                shot.name = "\(language)-\(name)"
                shot.lifetime = .keepAlways
                add(shot)
            }
            app.terminate()
        }
    }
}
