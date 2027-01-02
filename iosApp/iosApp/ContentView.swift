import SwiftUI
import Shared

/// The shared Compose UI of the Kotlin module, filling the screen.
struct ContentView: View {
    var body: some View {
        ComposeView().ignoresSafeArea().followsHinge()
    }
}

private extension View {
    /// Tells the shared UI when an iPhone Duo is held half open.
    @ViewBuilder func followsHinge() -> some View {
        if #available(iOS 27.1, *) {
            onHingeChange { _, now in IosHinge.shared.changed(halfOpen: now.hinge?.status == .partiallyOpen) }
        } else {
            self
        }
    }
}

private struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        IosAppKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
