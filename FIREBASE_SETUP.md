# Firebase setup

The Android app stores user profiles, approved tutors, requests, and tutor applications in Cloud Firestore. Tutor application documents are stored in Cloud Storage and are readable only by the applicant or an authenticated admin. Admin review currently opens Firebase download URLs in the system browser; treat these URLs as sensitive bearer links.

## Configure the Firebase project

1. Enable Firebase Authentication with Google, Cloud Firestore, and Cloud Storage.
2. In Firebase project settings, add the Android app package `compose.project.tutorapp` and register the SHA-1 signing fingerprints for every build key used by the team. Run `.\gradlew.bat :androidApp:signingReport` to get the local debug fingerprint. Each teammate's debug key has its own fingerprint; the production signing key needs to be registered too.
3. Download the updated `google-services.json` after registering the fingerprints and replace `app/androidApp/google-services.json`. It must contain a web OAuth client and the Android app's OAuth client.
4. Deploy the rules from the repository root with the Firebase CLI:

   ```text
   firebase deploy --only firestore:rules,storage
   ```

5. Create an admin user's custom claim using a trusted server or the Admin SDK. Never add an admin-claim control to the client. For example, in a trusted Node.js environment initialized with the Firebase Admin SDK:

   ```js
   const user = await getAuth().getUserByEmail("admin@example.com");
   await getAuth().setCustomUserClaims(user.uid, { admin: true });
   ```

   The admin must sign in again after the claim is set. Admins can then review tutor applications and approve or reject them.

Tutor applications currently require proof of current enrollment and an academic record/transcript, each PDF, PNG, or JPEG and at most 10 MB. Update the profile form and Storage rules together if the institution requires different documents.

## Platform status

The Firebase-backed sign-in and shared-data flow is currently wired for Android. Desktop Google login still does not create a Firebase Auth session, and iOS needs Firebase project configuration and a working Google sign-in launcher before it can use the cloud flow. Guest mode remains local-only. Configure and validate those platforms separately before treating their data as shared.
