# Build the Consistency APK with GitHub Actions

This project includes a GitHub Actions workflow at `.github/workflows/android-build.yml`.
It builds a **debug APK** in GitHub's cloud runner; Android Studio is not required on your PC.

## Steps

1. Sign in to GitHub and create a new **private** repository named `Consistency`.
2. Extract this ZIP on your PC.
3. In the new GitHub repository, choose **Add file → Upload files**.
4. Upload the *contents* of the extracted `Consistency` project folder (including the hidden `.github` folder and its `workflows` subfolder). Do not upload only the ZIP file.
5. Commit the uploaded files to the `main` branch.
6. Open the repository's **Actions** tab. Select **Build Consistency APK**.
7. When the run completes successfully, open that run and find **Artifacts** at the bottom.
8. Download `Consistency-debug-apk`, extract the downloaded artifact ZIP, and locate `app-debug.apk`.
9. Transfer `app-debug.apk` to your Android phone and install it. Android may ask you to allow installation from the app you used to open the APK.

## Important

- The workflow runs automatically after a commit to `main`; it can also be started manually from Actions.
- GitHub may ask you to enable Actions for the repository.
- The APK is a debug/testing build, not a Play Store release.
- This workflow configuration has been added, but the APK has **not** yet been built or tested. The first GitHub Actions run will confirm whether the project compiles successfully.
- Keep the repository private if you do not want the source code publicly visible.
