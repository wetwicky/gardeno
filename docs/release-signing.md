# Release signing

Every gardeno APK that leaves a machine is signed with one key (ADR 0011), the same as the pilot build already installed.
A different certificate forces an uninstall, which erases the garden, so `tools/release/sign-apk.sh` refuses to sign
when the certificate is not this one.

- Certificate SHA-256: `1b3b063cafa46d668c6487d5375fc6fde48b9e892693f4e44f0f6f957c8a165f`
- Certificate DN: `CN=Gardeno, O=wetwicky, C=CA`
- Key alias: `gardeno-release` (PKCS12, RSA 4096). The keystore and its password live in Michael's 1Password and in
  the `release` environment secrets (`KS_BASE64`, `KS_PASS`, `KEY_PASS`), never in this repository.
- Schemes: v2 and v3 on, v1 off; `zipalign` before signing.

Check a downloaded APK:

```sh
sha256sum -c gardeno-X.Y.Z.apk.sha256
apksigner verify --print-certs -v gardeno-X.Y.Z.apk   # "Signer #1 certificate SHA-256 digest" must be the value above
```
