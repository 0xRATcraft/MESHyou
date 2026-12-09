import AuthenticationServices
import ComposeApp
import UIKit

final class OAuthPresenter: NSObject, IOSOAuthPresenter {
    static let shared = OAuthPresenter()

    private var session: ASWebAuthenticationSession?
    private var presentationContext: PresentationContext?
    private var attempt: UUID?

    func start(url: String, completion: IOSOAuthCompletion) {
        DispatchQueue.main.async {
            self.startSession(url: url, completion: completion)
        }
    }

    func cancel() {
        DispatchQueue.main.async {
            self.session?.cancel()
            self.clearSession()
        }
    }

    @MainActor
    private func startSession(url: String, completion: IOSOAuthCompletion) {
        guard session == nil else {
            completion.complete(redirectUrl: nil, errorMessage: "Окно входа уже открыто")
            return
        }

        guard let components = URLComponents(string: url),
              components.scheme == "https",
              let host = components.host, !host.isEmpty,
              let loginURL = components.url,
              let redirect = components.queryItems?.first(where: {
                  $0.name == "redirect_uri" || $0.name == "redirect_url"
              })?.value,
              let callbackScheme = URLComponents(string: redirect)?.scheme?.lowercased(),
              ["dnevnik-mes", "diary-po", "dnevnik-myschool", "gosuslugi-school"].contains(callbackScheme) else {
            completion.complete(redirectUrl: nil, errorMessage: "Некорректная ссылка для входа")
            return
        }

        let activeWindows = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .filter { $0.activationState == .foregroundActive }
            .flatMap { $0.windows }
        let window = activeWindows.first {
            $0.isKeyWindow && !$0.isHidden && $0.alpha > 0 && $0.windowLevel == .normal && $0.rootViewController != nil
        } ?? activeWindows.first {
            !$0.isHidden && $0.alpha > 0 && $0.windowLevel == .normal && $0.rootViewController != nil
        }
        guard let window else {
            completion.complete(redirectUrl: nil, errorMessage: "Не удалось найти активное окно приложения")
            return
        }

        let attempt = UUID()
        let context = PresentationContext(window: window)
        let session = ASWebAuthenticationSession(url: loginURL, callbackURLScheme: callbackScheme) { [weak self] callback, error in
            let errorCode = (error as? ASWebAuthenticationSessionError)?.code
            DispatchQueue.main.async {
                guard let self, self.attempt == attempt else { return }
                self.clearSession()
                if let callback, callback.scheme?.lowercased() == callbackScheme {
                    completion.complete(redirectUrl: callback.absoluteString, errorMessage: nil)
                } else if errorCode == .canceledLogin {
                    completion.complete(redirectUrl: nil, errorMessage: "Вход отменён")
                } else {
                    completion.complete(redirectUrl: nil, errorMessage: "Не удалось завершить вход")
                }
            }
        }

        session.presentationContextProvider = context
        self.presentationContext = context
        self.session = session
        self.attempt = attempt
        guard session.start() else {
            clearSession()
            completion.complete(redirectUrl: nil, errorMessage: "Не удалось открыть системное окно входа. Попробуйте ещё раз.")
            return
        }
    }

    @MainActor
    private func clearSession() {
        attempt = nil
        session = nil
        presentationContext = nil
    }
}

private final class PresentationContext: NSObject, ASWebAuthenticationPresentationContextProviding {
    private let window: UIWindow

    init(window: UIWindow) {
        self.window = window
    }

    func presentationAnchor(for session: ASWebAuthenticationSession) -> ASPresentationAnchor {
        window
    }
}
