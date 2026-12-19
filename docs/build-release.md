# Build and package a Moon release

The phone and watch use `com.selfestim.howlatthemoon` and must share one signing certificate.
Keep the public update key for future releases. The public source contains no private key or
password; a source checkout can build debug APKs using the normal Android toolchain.

Use JDK 21, Android SDK/build tools matching the project, and PowerShell 7 for the producer
packaging scripts. End users only need the packaged PowerShell 5.1 installer or their phone.

1. Run the affected JVM, Android UI and lint checks. Do not infer physical/overnight reliability
   from an emulator. See testing-moon.3.md.
2. Privately supply `MOON_KEYSTORE_PATH`, `MOON_KEY_ALIAS`, `MOON_KEYSTORE_PASSWORD` and
   `MOON_KEY_PASSWORD` in the current process environment. Keep the key/password backed up
   outside the repository and release package.
3. Run `tools/Build-PublicRelease.ps1 -OutputDirectory <new-empty-folder>` with `ANDROID_HOME`
   and `JAVA_HOME` configured. Use `-Offline` when dependencies are cached. The script builds
   release APKs, aligns/signs both, checks identity/certificate/non-debuggable status and
   prepares a verified installer folder. It also inspects the final signed phone resource table
   for the dynamically loaded Wear discovery array and its control_host_v1 value; source or debug
   resource checks alone do not establish release discovery. `-SkipBuild` packages already built release APKs.
4. Archive that complete folder into `Howl-at-the-Moon-2.2.2-moon.3-install.zip`. Also offer
   the two individual APKs. Publish checksums and the signing certificate fingerprint.
5. Review the exact source commit, filenames, guide and release notes before tagging/uploading.
   The first release is a testing prerelease, with independent fork support and Howl credit.

The default expected certificate belongs to this fork. Someone building a separately signed
personal fork must pass their own `-ExpectedCertificateSha256` and keep its identity/update
path distinct. Never distribute signing secrets or modify another app's signing setup.

Repository publication is separate from building local files. Source branches, tags, repository
rename/default-branch settings and GitHub Releases assets are reviewed before publication.
