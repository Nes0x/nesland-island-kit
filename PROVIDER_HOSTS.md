# Supporting Nesland as a provider host

Nesland uses the original version-1 Island AIDL contract and service action. It is an independent Android app, not an Essentials installation. A provider with an Essentials/Island-only host allowlist will refuse a Nesland connection even when its service is discovered. The provider must explicitly support Nesland in an updated APK.

## Host identity

- Android package: `pl.nes0x.nesland`
- Production APK signing certificate SHA-256: `5631f98eed098be73c4cca5cdf2bcdd022ec07a38888ea74f050832f6cf6399f`
- Official source/releases: https://github.com/Nes0x/Nesland

These values identify the **public production APK**, not a debug or independently signed build. Supplying the fingerprint is not a substitute for checking the actual Binder caller with Android PackageManager.

To opt in with this SDK, override `protected open val supportsNeslandHost` with `true` in the provider service. The SDK permits exactly the package and production signing certificate above, preserves the provider's `onHostGrantRequested` decision, and still stores and verifies a per-host signed grant. Default behavior remains Essentials-only. This Kit uses a single attached handle; when opting in, use only one Island host at a time. A different attached host replaces the previous session, and calls from a nonattached host cannot operate that session. Providers with newer multi-host SDKs should preserve their own session isolation.

## Providers with a vendored or newer upstream SDK

Do not replace a newer SDK wholesale. Keep existing Essentials/Island hosts and their existing policy. Add narrowly scoped package visibility for Nesland in the provider manifest. In each host admission path (grant, revoke and subsequent authorization), accept Nesland only if the Binder caller's UID owns the exact package and the installed APK signing certificate matches the fingerprint above. Continue using the existing per-host grant store, user approval, attach/detach and surface/session checks. Do not remove authentication, copy another project's signature or accept all packages.

Verify that the genuine production Nesland installation can pair; a different certificate with the same package and a similarly named test APK must be refused. Confirm the provider still works with the original hosts, that revocation stops publication and that a signature change invalidates the grant. Publish an updated provider only after the provider maintainer reviews and tests the change.

A user cannot repair an older provider's hard-coded allowlist from Nesland. Update the provider when its author adds support. No root or Shizuku workaround is needed or appropriate.
