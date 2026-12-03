import UIKit
import SwiftUI
import Shared

final class TabChrome: ObservableObject {
    @Published var visible: [String: Bool] = ["home": true, "library": true, "settings": true]
}

struct ComposeTab: UIViewControllerRepresentable {
    let tab: String
    let chrome: TabChrome

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(startTab: tab, onTabRootChanged: { isRoot in
            DispatchQueue.main.async {
                chrome.visible[tab] = isRoot.boolValue
            }
        })
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    @StateObject private var chrome = TabChrome()
    @State private var selection = "home"

    var body: some View {
        TabView(selection: $selection) {
            Tab("Home", systemImage: "house", value: "home") {
                tabContent("home")
            }
            Tab("All", systemImage: "book", value: "library") {
                tabContent("library")
            }
            Tab("Settings", systemImage: "gearshape", value: "settings") {
                tabContent("settings")
            }
        }
        .tint(Color(red: 0.0, green: 0.216, blue: 0.424))
    }

    @ViewBuilder
    private func tabContent(_ tab: String) -> some View {
        ComposeTab(tab: tab, chrome: chrome)
            .ignoresSafeArea()
            .toolbarVisibility((chrome.visible[tab] ?? true) ? .visible : .hidden, for: .tabBar)
    }
}
