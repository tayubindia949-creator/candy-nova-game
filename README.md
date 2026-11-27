<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/90dbbc67-45bb-4d06-a69b-5a66e685a5e2

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.


## Unity Ads Rewarded (test mode)

- Android Game ID: `800456439`
- Rewarded placement: `BP_Rewarded_Android`
- Reward: 5 extra moves after a completed rewarded video
- SDK: `com.unity3d.ads:unity-ads:4.22.0`
- Test mode is enabled in `UnityRewardedAdProvider`; switch to live mode only after validating the integration and completing Unity Ads account setup.
- No banner or interstitial ads are integrated.
