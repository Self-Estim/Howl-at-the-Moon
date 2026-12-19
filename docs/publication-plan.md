# Initial public release: review before publication

Intended public repository: **Self-Estim/Howl-at-the-Moon**. Intended testing tag: **moon.1**.
These URLs become live only after repository preparation and publication are approved.

## What changes

- Public phone: Howl at the Moon, 2.2.2-moon.1, new identity `com.selfestim.howlatthemoon`.
- Public watch: Control, 0.1.0, matching Moon identity and signing certificate.
- Private Waveform and its Controller watch app retain their existing identity, key and data.
  They are separate test installations and do not change which phone app Control targets.
- Public source starts from upstream Howl 2.2.2/licensing, with reviewed fork source and public
  documentation. Private development/handoff history is not merged into this release branch.
- The Windows download is one ZIP with both APKs, manifest, launcher/helper, illustrated HTML
  guide, licence, release notes and testing checklist. Individual APKs are also offered.

## Repository and release preparation

The existing fork currently has another repository name. The proposed publication action is
to rename that same fork to Howl-at-the-Moon, retain its existing branches, push the reviewed
`codex/howl-at-the-moon-public` branch and `moon.1` tag, and make the public branch the repository
default so visitors see the fork README. Do not rewrite/delete existing contribution branches.
GitHub redirects most old repository URLs/Git operations after a rename; project-site URLs are
an exception. Verify the live repository/settings and deploy-key access during publication.
See [GitHub's repository-renaming documentation](https://docs.github.com/en/repositories/creating-and-managing-repositories/renaming-a-repository).

Only the configured project SSH identity may upload source. Any GitHub browser write must use
Self-Estim. Review all new commits and files before upload. Publishing is separate from preparing
local source/builds; a Reddit draft is provided for the owner to post after testing/approval.

## Release assets

- Howl-at-the-Moon-phone-2.2.2-moon.1.apk
- Howl-at-the-Moon-watch-0.1.0.apk
- Howl-at-the-Moon-2.2.2-moon.1-install.zip
- A source archive from the exact reviewed source commit/tag.
- Checksums and public signing certificate; never private signing keys/passwords or test APKs.

Use an explicitly marked testing prerelease. Review the local candidate and hands-on checklist,
including buffered-device limitations, before offering it as a broadly verified hardware release.
Keep the signing key and its recovery material backed up privately before public updates depend on it.
