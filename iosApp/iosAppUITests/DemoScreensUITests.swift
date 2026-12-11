import XCTest

/// Opens the app in demo mode (no real MESH account) and saves a screenshot of every
/// reachable tab as a test attachment. Used by .github/workflows/ios-screenshots.yml.
final class DemoScreensUITests: XCTestCase {

    override func setUp() {
        super.setUp()
        continueAfterFailure = true
    }

    private func snap(_ name: String) {
        let attachment = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    private func attachAccessibility(_ name: String, _ app: XCUIApplication) {
        let attachment = XCTAttachment(string: app.debugDescription)
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    private func labelContains(_ text: String) -> NSPredicate {
        NSPredicate(format: "label CONTAINS[c] %@", text)
    }

    /// Prefer a button with the label, fall back to any element with it.
    private func find(_ app: XCUIApplication, _ text: String) -> XCUIElement {
        let button = app.buttons.matching(labelContains(text)).firstMatch
        if button.exists { return button }
        return app.descendants(matching: .any).matching(labelContains(text)).firstMatch
    }

    func testDemoModeScreens() {
        let app = XCUIApplication()
        app.launch()
        sleep(8)
        snap("00-start")

        // Skip intro / onboarding pages if the app shows any.
        for label in ["Пропустить", "Далее", "Начать"] {
            for _ in 0..<4 {
                let element = find(app, label)
                guard element.exists, element.isHittable else { break }
                element.tap()
                sleep(2)
            }
        }

        snap("00-before-demo-tap")
        attachAccessibility("00-before-demo-tap-accessibility", app)
        let demo = find(app, "Демо-режим")
        if demo.waitForExistence(timeout: 5), demo.isHittable {
            demo.tap()
        } else {
            // Compose content is visible, but XCTest exposes its elements as generic `Other`.
            // On the fixed iPhone 17 Pro simulator, OCR placed this button at x=0.50, y=0.91.
            app.coordinate(withNormalizedOffset: CGVector(dx: 0.50, dy: 0.91)).tap()
        }
        snap("01-after-demo-tap")
        sleep(10)
        // The native dock calls the schedule tab “Уроки”; older builds used “Расписание”.
        let scheduleTab = app.buttons.matching(
            NSPredicate(format: "label IN %@", argumentArray: [["Уроки", "Расписание"]])
        ).firstMatch
        guard scheduleTab.waitForExistence(timeout: 20), scheduleTab.isHittable else {
            snap("01-demo-not-opened")
            attachAccessibility("01-demo-postcondition-accessibility", app)
            XCTFail("Демо-режим не открыл вкладку «Уроки»")
            return
        }
        snap("01-demo-home")
        let scheduleTitle = scheduleTab.label
        scheduleTab.tap()

        // Check the weekly calendar's controls, not just the presence of the dock.
        let nextWeek = app.descendants(matching: .any)
            .matching(labelContains("Следующая неделя")).firstMatch
        guard nextWeek.waitForExistence(timeout: 15) else {
            snap("02-schedule-not-opened")
            attachAccessibility("02-schedule-postcondition-accessibility", app)
            XCTFail("После нажатия на вкладку «Уроки» не открылся календарь расписания")
            return
        }

        // Native dock tabs carry their titles as accessibility labels.
        var index = 2
        for title in [scheduleTitle, "Оценки", "Домашние", "ДЗ", "Дневник", "Ещё", "Профиль", "Главная"] {
            if title != scheduleTitle {
                let tab = app.buttons.matching(labelContains(title)).firstMatch
                guard tab.exists, tab.isHittable else { continue }
                tab.tap()
            }
            sleep(4)
            snap(String(format: "%02d-%@", index, title))
            index += 1
            app.swipeUp()
            sleep(2)
            snap(String(format: "%02d-%@-scrolled", index, title))
            index += 1
            app.swipeDown()
            sleep(1)
        }
        if index == 2 {
            snap("02-no-tabs-found")
        }
    }
}
