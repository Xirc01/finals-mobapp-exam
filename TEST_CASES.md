# Peer Tutor — Manual Test Cases

## Test setup

- Install a fresh debug build on an Android phone with Google Play services.
- Use one valid `@s.ubaguio.edu` Google account and one non-institutional Google account.
- Keep at least one tutor profile available in the sample data.
- Run student and Honor Society tutor scenarios as separate users where a request must be accepted or declined.

| ID | Screen / feature | Preconditions | Steps | Expected result |
| --- | --- | --- | --- | --- |
| TC-01 | Login — Google account picker | App starts at Login; phone has two Google accounts. | Tap **Continue with Google**. | A Google account picker opens. It lists available device accounts and does not auto-select an account. |
| TC-02 | Login — institutional account | Account picker is open. | Select an `@s.ubaguio.edu` account. | Sign-in completes and the user reaches Welcome (or their saved role home screen). |
| TC-03 | Login — invalid account | Account picker is open. | Select a non-`@s.ubaguio.edu` account. | Login is rejected with a clear access-restriction error; the user remains on Login. |
| TC-04 | Login — sign-in cancellation | Account picker is open. | Close the picker without selecting an account. | Login screen remains visible and the app does not crash or create a session. |
| TC-05 | Login — guest entry | Login screen is displayed. | Choose the guest/student option. | A guest student session starts and opens Find tutors. |
| TC-06 | Welcome — choose student role | Signed in with an eligible account and no saved role. | Choose **Student**. | The role is saved and Find tutors opens. |
| TC-07 | Welcome — choose tutor role | Signed in with an eligible account and no saved role. | Choose **Honor Society tutor**. | The role is saved and Help requests opens. |
| TC-08 | Find tutors — browse and search | Signed in as student. | Open Find tutors; search using part of a tutor name and then a subject. | Matching tutor cards are shown; unmatched searches show an empty state. |
| TC-09 | Find tutors — filters and sorting | Signed in as student. | Apply subject, availability, and mode filters; change sort preference in Settings. | Results obey filters and reflect the selected sort order. |
| TC-10 | Tutor profile | A tutor card is visible. | Select a tutor; inspect bio, subjects, availability, and meeting mode; tap Back. | Correct profile details are shown and Back returns to Find tutors. |
| TC-11 | Request help — required fields | Tutor profile is open. | Tap **Request help**; submit with each required field blank in turn. | Submission is blocked and each invalid input has a helpful validation error. |
| TC-12 | Request help — valid request | Request help is open. | Enter subject, topic, details, a valid future date, and time; submit. | Request is created, My requests opens, and a Request sent confirmation appears. |
| TC-13 | Request help — date validation | Request help is open. | Enter an invalid or past date and submit. | Request is not created; the date error explains the accepted format or date requirement. |
| TC-14 | My requests — list and details | Student has at least one request. | Open Requests; select a request. | Requests show their current status; selecting one opens its details. |
| TC-15 | My requests — cancel | Student has an open request. | Cancel the request from its card or detail screen. | Status changes to Cancelled and a cancellation confirmation appears. |
| TC-16 | My requests — empty state | Student has no requests. | Open Requests. | A clear empty state is displayed without errors. |
| TC-17 | Student settings — nickname | Signed in as student. | Change nickname to a valid value and save. | The saved nickname appears in the app and is used on new requests. |
| TC-18 | Student settings — validation | Student Settings is open. | Clear the nickname and save. | Save is rejected with an error; the previous nickname remains unchanged. |
| TC-19 | Student settings — appearance | Student Settings is open. | Switch between Light and Dark. | Theme changes immediately and persists after reopening the app. |
| TC-20 | Student settings — sign out | Student Settings is open. | Tap Sign out, then reopen the app. | Login screen is shown; protected student screens are not accessible until sign-in/guest entry. |
| TC-21 | Help requests — filters | Signed in as tutor with requests in New, Accepted, and Past states. | Switch among New, Accepted, and Past. | Each filter shows only requests with the corresponding status and correct count. |
| TC-22 | Help requests — empty state | Tutor has no incoming requests. | Open Requests. | A no-requests empty state explains where future requests will appear. |
| TC-23 | Request detail — accept | Tutor has a new request with no conflicting accepted session. | Review request and accept it. | Request changes to Accepted, tutor returns to Help requests, and a confirmation appears. |
| TC-24 | Request detail — decline | Tutor has a new request. | Decline the request and enter a reason if requested. | Request changes to Declined; the student can see the updated status/reason. |
| TC-25 | Request detail — conflict prevention | Tutor already has an accepted session at a conflicting date/time. | Attempt to accept another overlapping request. | App blocks the action and explains the scheduling conflict. |
| TC-26 | Request detail — complete or cancel | Tutor has an accepted request. | Mark it completed; repeat on another accepted request and cancel it. | Status changes correctly to Completed or Cancelled, with a confirmation message. |
| TC-27 | Sessions — upcoming and past | Tutor has accepted and completed requests. | Open Sessions and select each session. | Sessions are categorized/displayed correctly; selecting a session opens its detail/notes screen. |
| TC-28 | Session notes — save notes | Tutor opens an accepted or completed session. | Enter notes, save, navigate away, and reopen the session. | Notes persist and display after reopening. |
| TC-29 | Session reminders | A session detail is open. | Enable the reminder; leave and return to the screen. | Reminder preference remains enabled for that session. |
| TC-30 | Tutor profile — save changes | Signed in as tutor. | Edit bio, comma-separated subjects, availability, and mode; save. | Changes persist, a success confirmation appears, and profile data reflects the updates. |
| TC-31 | Tutor profile — accepting requests | Tutor profile is open. | Turn **Accepting requests** off; view the profile as a student; turn it back on. | Student cannot submit new requests while off; new requests are allowed again when on. |
| TC-32 | Tutor settings — theme and sign out | Signed in as tutor. | Open Settings; change theme; sign out. | Theme persists; sign-out returns the user to Login. |
| TC-33 | Tutor navigation | Signed in as tutor. | Move through Requests, Sessions, Profile, and Settings tabs. | Each tab opens the corresponding screen; selected tab state is correct. |
| TC-34 | Student navigation | Signed in as student. | Move through Tutors, Requests, and Settings tabs. | Each tab opens the corresponding screen; selected tab state is correct. |
| TC-35 | Back navigation and missing data | Open a tutor/request/session detail, then use Back; repeat after the item is unavailable. | Back returns to the originating screen. Missing items show a helpful empty state rather than crashing. |
| TC-36 | Persistence | Complete a request, profile, theme, and note change. Close and reopen the app. | Saved local data (role, preferences, requests, profile, and notes) is restored. |

## Exit criteria

- All high-priority authentication, request, status-change, and navigation tests pass.
- No screen crashes on invalid, empty, or unavailable data.
- Google sign-in is verified on at least one physical Android device using an eligible institutional account.
