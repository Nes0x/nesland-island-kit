# Changelog

## 0.1.0-alpha.1 (unreleased)

- Resolve compact content consistently for both hosts and share icon rendering.
- Share confirmation dialogs, Tasker event filters and query fields. Localize field feedback and legacy action names while retaining stable keys for validation and import.

- Share the responsive Builder layout, preview surface, dock and navigation across both apps. Keep header actions available and the form scrollable in short windows; prevent initial keyboard focus from scrolling the form. Render distinct information and warning feedback icons.

- Support optional host event choices without changing the existing companion editor or SDK wire contract.

- Share typed command names, entry transitions, event fields and bounded Tasker event correlation across both clients.
- Scope Compose surfaces and queued touch events to the attached host.
- Initial extraction: `island-sdk`, `island-sdk-compose` and `island-cards-core`.
- island-cards-core declarations are public so that TaskerIslandIntegration and Nesland can consume the shared core.
- Added LICENSING.md.
