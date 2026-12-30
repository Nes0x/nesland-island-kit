# Changelog

## Unreleased

- Add explicit provider opt-in for the production Nesland package and signing certificate without altering the default Essentials-only policy.

## 1.0.0 (unreleased)

- Add opt-in native image size choices for expanded views and brief cards, retained in native export, batch editing and Tasker substitution. Keep the companion editor and Essentials payloads unchanged.
- Decode native body images off the UI thread, release private scaling intermediates and reject invalid size requests. Preserve synchronous standalone snapshots and the default icon size.

- Localize shared editor controls, validation messages and icon counts across all 41 supported languages.

- Extend whole-control translation to color, symbol and vibration choices, dock navigation, plugin queries, ordering, image and confirmation dialogs. Keep runtime package names separate from editable labels.
- Focus the held control when it opens the translation editor directly. Localize the translation menu and Save action across all 41 locales.
- Route plugin state and event queries to Tasker, MacroDroid and Automate with isolated delivery.
- Keep menu focus readable with a short dim transition that respects reduced motion.
- Use the selected language and English fallback even with multiple system languages. Prefer an explicit Chinese script over a conflicting country.

- Reuse typed full-area button targets on Creator template, library, import, clear and JSON copy actions.

- Share context-menu focus and full-area Creator button translation targets.

- Share the locale catalog, language icons, option navigation and stable Creator targets. Let hosts supply contextual actions and numeric intensity input without changing the provider protocol.

- Share card kinds and capacities, host storage, Tasker XML record identities, action aliases and editor dialog states without changing serialized identifiers.
- Check ambiguous JSON, batch targets and nested rows before updating drafts. Keep expired records available for callback processing and apply rolling limits to live entries only.
- Mark dynamic Tasker targets in new bundles. Keep format 1 and existing replacement names. Gate native placement fields and page-independent Brief taps by host.

- Resolve compact content consistently for both hosts and share icon rendering.
- Share confirmation dialogs, Tasker event filters and query fields. Localize field feedback and legacy action names while retaining stable keys for validation and import.

- Share the responsive Builder layout, preview surface, dock and navigation across both apps. Keep header actions available and the form scrollable in short windows; prevent initial keyboard focus from scrolling the form. Render distinct information and warning feedback icons.

- Support optional host event choices without changing the existing companion editor or SDK wire contract.

- Share typed command names, entry transitions, event fields and bounded Tasker event correlation across both clients.
- Scope Compose surfaces and queued touch events to the attached host.
- Initial extraction: `island-sdk`, `island-sdk-compose` and `island-cards-core`.
- island-cards-core declarations are public so that TaskerIslandIntegration and Nesland can consume the shared core.
- Added LICENSING.md.
