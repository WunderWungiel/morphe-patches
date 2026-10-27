# Releases and sources

## Release automation

Push `main` to a GitHub repository and enable Actions. The Release workflow runs `./gradlew build --no-daemon`, then uses semantic-release to publish eligible commits:

| Commit type | Release |
| --- | --- |
| `feat:` | Minor |
| `fix:`, `bump:` | Patch |
| `chore:`, `docs:`, `refactor:` | None |

A manual workflow run processes pending eligible commits. The release job uses the workflow's `GITHUB_TOKEN`. Branch protection must permit the release job to push its generated commit to `main`.

The pipeline generates `CHANGELOG.md`, `patches-bundle.json`, `patches-list.json` and the bundle version. Catalog URLs derive from the GitHub repository running the workflow. Do not edit these generated files by hand. Only the `.mpp` bundle is attached to the release; app archives and signing keys stay local.

The pipeline and catalog generator are adapted from the [official Morphe patches template](https://github.com/MorpheApp/morphe-patches-template).

## Source in Morphe Manager

Use a current Manager with Morphe Patcher **2.0.1 or newer**.

Open **Sources → + → Remote** and enter `github.com/<owner>/<repo>`, replacing the owner and repository with this GitHub repository. Alternatively, open `https://morphe.software/add-source?github=<owner>/<repo>` on the phone with those same values.

Manager fetches `patches-bundle.json` and release assets directly. You can also download the `.mpp` and import it through **Sources → + → Local**; local imports require manual updates.

See Manager's [patch source guide](https://github.com/MorpheApp/morphe-manager/blob/main/docs/patch-sources.md).
