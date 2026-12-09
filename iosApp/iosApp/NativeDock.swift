import ComposeApp
import SwiftUI
import UIKit

final class NativeDockFactory: NSObject, @preconcurrency IOSDockFactory {
    var supportsLiquidGlass: Bool {
#if compiler(>=6.2)
        if #available(iOS 26, *) { return true }
#endif
        return false
    }

    @MainActor
    func makeDock() -> UIViewController {
        let controller = UIHostingController(rootView: NativeDockView())
        controller.view.backgroundColor = .clear
        return controller
    }

    @MainActor
    func updateDock(controller: UIViewController, state: IOSDockState, actions: IOSDockActions) {
        guard let controller = controller as? UIHostingController<NativeDockView> else { return }
        controller.rootView = NativeDockView(state: state, actions: actions)
    }
}

private struct NativeDockView: View {
    var state: IOSDockState? = nil
    var actions: IOSDockActions? = nil

    var body: some View {
        if let state, let actions {
            let tabs = (0..<state.tabCount).map { index in
                DockTab(
                    id: state.tabId(index: Int32(index)),
                    title: state.tabTitle(index: Int32(index)),
                    symbol: state.tabSymbol(index: Int32(index))
                )
            }
            HStack(spacing: 2) {
                ForEach(tabs) { tab in
                    let selected = state.selectedId == tab.id
                    Button {
                        actions.selectTab(id: tab.id)
                    } label: {
                        VStack(spacing: 3) {
                            Image(systemName: tab.symbol)
                                .font(.system(size: 20, weight: selected ? .semibold : .regular))
                                .accessibilityHidden(true)
                            Text(tab.title)
                                .font(.caption2)
                                .lineLimit(1)
                                .minimumScaleFactor(0.75)
                        }
                        .foregroundStyle(selected ? selectedTint : Color.secondary)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background {
                            if selected {
                                RoundedRectangle(cornerRadius: 16)
                                    .fill(selectedTint.opacity(0.12))
                            }
                        }
                        .contentShape(Rectangle())
                    }
                    .accessibilityLabel(Text(tab.title))
                    .accessibilityAddTraits(selected ? .isSelected : [])
                }
                if state.showsSearch {
                    Button {
                        actions.openSearch()
                    } label: {
                        Image(systemName: "magnifyingglass")
                            .font(.system(size: 20, weight: .medium))
                            .foregroundStyle(Color.secondary)
                            .frame(width: 44)
                            .frame(maxHeight: .infinity)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel("Поиск")
                }
            }
            .buttonStyle(.plain)
            .padding(5)
            .modifier(DockBackground(glass: state.liquidGlass, opacity: Double(state.opacity)))
            .environment(\.colorScheme, state.darkTheme ? .dark : .light)
        }
    }

    private var selectedTint: Color {
        state?.monochrome == true ? (state?.darkTheme == true ? .white : .black) : .accentColor
    }
}

private struct DockTab: Identifiable {
    let id: String
    let title: String
    let symbol: String
}

private struct DockBackground: ViewModifier {
    let glass: Bool
    let opacity: Double
    private let shape = RoundedRectangle(cornerRadius: 22)

    @ViewBuilder
    func body(content: Content) -> some View {
#if compiler(>=6.2)
        if #available(iOS 26, *), glass {
            content.glassEffect(.regular, in: shape)
        } else {
            classicBackground(content)
        }
#else
        classicBackground(content)
#endif
    }

    private func classicBackground(_ content: Content) -> some View {
        content
            .background {
                shape.fill(Color(uiColor: .secondarySystemGroupedBackground).opacity(opacity))
            }
            .overlay {
                shape.strokeBorder(Color.primary.opacity(0.09))
                    .allowsHitTesting(false)
            }
    }
}
