# Peer Tutor – User Stories and Acceptance Criteria

## RL-01: Choose a Role on First Launch

| Field | Details |
|---|---|
| Story ID | RL-01 |
| User Story | As a user, I want to choose whether I am a student or an honor society tutor when I first open the app so that I see the screens that fit my role. |
| AC-01 | Given the app is launched for the first time, when the app opens, then it displays two choices, Continue as student and Continue as honor society tutor. |
| AC-02 | Given I choose to continue as a student, when I continue, then the app creates an anonymous student ID and a default nickname without asking for personal details, and opens the Find Tutors screen. |
| AC-03 | Given I choose to continue as a tutor, when I select one of the sample tutor profiles, then the app opens the Help Requests screen and opens directly to my chosen role on later launches. |

## US-01: Browse Honor Society Tutors

| Field | Details |
|---|---|
| Story ID | US-01 |
| User Story | As a student, I want to browse honor society tutors so that I know who I can ask for help. |
| AC-01 | Given the Find Tutors screen is loading data, when the tutors are being fetched, then the app displays a Loading state, followed by tutor cards that show each tutor's name and details. |
| AC-02 | Given tutors have been saved locally, when I open the app without an internet connection, then the saved tutor list is displayed with an offline note. |
| AC-03 | Given a tutor has turned off Accepting requests, when the tutor list refreshes, then that tutor is no longer displayed. |

## US-02: Search Tutors by Name or Subject

| Field | Details |
|---|---|
| Story ID | US-02 |
| User Story | As a student, I want to search for tutors by name or subject so that I can quickly find help for the subject I am struggling with. |
| AC-01 | Given the tutor list is displayed, when I enter a name or subject in the search bar, then the list narrows to tutors whose name or subjects match, ignoring upper and lower case. |
| AC-02 | Given I enter a search term that matches no tutors, when the search is applied, then the app displays an Empty state with a message and a Clear filters button. |
| AC-03 | Given I change or clear my search term, when the search is updated, then the displayed tutor list reflects the current search without another network call. |

## US-03: Filter Tutors by Subject, Mode, and Availability

| Field | Details |
|---|---|
| Story ID | US-03 |
| User Story | As a student, I want to filter tutors by subject, mode, and availability so that I only see tutors who can help me when I need it. |
| AC-01 | Given the tutor list is displayed, when I select a Subject, Mode (online or on campus), or Available filter, then the list shows only tutors that match the selected filter. |
| AC-02 | Given a search term and a filter are both set, when the list updates, then only tutors that match both are displayed. |
| AC-03 | Given I open a tutor's profile and navigate back, when the tutor list is displayed again, then my search term, filters, and scroll position are unchanged. |

## US-04: View a Tutor's Profile

| Field | Details |
|---|---|
| Story ID | US-04 |
| User Story | As a student, I want to view a tutor's profile so that I can check their subjects, availability, and mode before asking for help. |
| AC-01 | Given the tutor list is displayed, when I tap a tutor, then the Tutor Profile screen opens and displays the name, details, honor society badge, About, Subjects, Availability, Mode, and a Request help button. |
| AC-02 | Given a tutor has no bio, when the Tutor Profile screen is displayed, then a short placeholder is shown and the app does not crash. |
| AC-03 | Given the Tutor Profile screen is open, when I navigate back, then I return to the Find Tutors screen. |

## US-05: Send a Help Request

| Field | Details |
|---|---|
| Story ID | US-05 |
| User Story | As a student, I want to send a help request with a subject, topic, and preferred time so that the tutor knows what I need and when. |
| AC-01 | Given I open the Request Help screen for a tutor, when I fill in the form, then Subject (chosen from that tutor's subjects), Topic (up to 80 characters), and a future Date and Time are required, and Message (up to 300 characters) is optional. |
| AC-02 | Given a required field is empty or invalid, when I tap Send request, then an error is displayed next to that field and nothing is sent. |
| AC-03 | Given the form is valid, when I tap Send request, then the request is saved with a Pending status and the My Requests screen is displayed, and if sending fails, the form keeps what I typed and a message states that nothing was sent. |

## US-06: View My Requests and Their Status

| Field | Details |
|---|---|
| Story ID | US-06 |
| User Story | As a student, I want to see my requests and their status so that I know whether a tutor has answered. |
| AC-01 | Given I open the My Requests screen, when the requests are loaded, then each card shows the tutor, subject, and status, and I can filter by All, Pending, Accepted, or Past. |
| AC-02 | Given a tutor has responded to a request, when I pull down to refresh, then the card shows the updated status of Accepted or Declined. |
| AC-03 | Given a request is Declined, Completed, or Cancelled, when I use the filters, then the request appears under Past and not under Pending or Accepted. |

## US-07: Cancel a Pending Request

| Field | Details |
|---|---|
| Story ID | US-07 |
| User Story | As a student, I want to cancel a request that has not been answered so that a tutor does not hold a slot for me when I no longer need it. |
| AC-01 | Given a request has a Pending status, when I view its card, then a Cancel button is displayed, and the button is not displayed for any other status. |
| AC-02 | Given I tap Cancel, when the server confirms the change, then the request status becomes Cancelled and the card moves to Past. |
| AC-03 | Given the tutor already accepted or declined the request, when I tap Cancel, then the app displays a one-time message that the request changed, refreshes the list, and does not cancel the request. |

## US-08: Use the App Offline

| Field | Details |
|---|---|
| Story ID | US-08 |
| User Story | As a student, I want to access previously saved tutors and requests without an internet connection so that I can continue using the app on a weak or missing connection. |
| AC-01 | Given tutors and requests have been saved locally, when I open the app without an internet connection, then the saved data is displayed with an offline note. |
| AC-02 | Given the app is launched for the first time without an internet connection and no data is saved, when the app attempts to load tutors, then it displays an Error state with a Retry button. |
| AC-03 | Given a network request fails, times out, or returns malformed data while saved data is available, when the app handles the failure, then it keeps the saved data available, displays a one-time message, and does not crash. |

## US-09: Get a Reminder for an Accepted Session

| Field | Details |
|---|---|
| Story ID | US-09 |
| User Story | As a student, I want a reminder before an accepted session so that I do not miss it. |
| AC-01 | Given a request is Accepted and its time is in the future, when I view its card, then a Remind me button is displayed, and the button is not displayed otherwise. |
| AC-02 | Given I have allowed notifications, when I tap Remind me, then the app displays a confirmation and shows a notification 30 minutes before the session. |
| AC-03 | Given I have denied notification permission, when I tap Remind me, then the app explains why permission is needed, leaves the request unchanged, and does not crash. |

## US-10: Change App Settings

| Field | Details |
|---|---|
| Story ID | US-10 |
| User Story | As a student, I want to change my nickname, theme, and tutor sort order so that I can customize the app and choose the name tutors see. |
| AC-01 | Given I open the Settings screen, when I enter a nickname of 1 to 20 characters, then new requests use that nickname, and an empty or too long nickname is rejected with a message. |
| AC-02 | Given I open the Settings screen, when I select Light or Dark, then the app applies the selected theme immediately. |
| AC-03 | Given I select a sort order of Name or Availability, when the setting is saved, then the preference is stored in DataStore, observed through Flow, and still applied after I restart the app. |

## US-11: See Only Tutors Approved by the Honor Society

| Field | Details |
|---|---|
| Story ID | US-11 |
| User Story | As a student, I want every listed tutor to be an approved honor society member so that I can trust who I ask for help. |
| AC-01 | Given the app requests tutors, when the tutor list loads, then only tutors flagged as honor society members are included. |
| AC-02 | Given I open any tutor's profile, when the profile is displayed, then the honor society badge is shown, and a tutor cannot change the badge in their own profile. |
| AC-03 | Given the README and the ethics note are read, when they describe tutor verification, then they state that the app does not verify membership itself and that the demo uses sample tutors. |

## US-12: Keep My Personal Information Private

| Field | Details |
|---|---|
| Story ID | US-12 |
| User Story | As a student, I want my personal information protected so that I am not worried about using the app. |
| AC-01 | Given a tutor opens my request, when the request details are displayed, then the only information identifying me is my nickname, and no student number, program, or year is shown or sent. |
| AC-02 | Given I use any screen in the app, when I look for personal fields, then none ask for a student number, password, or grades, and the Settings screen states that the app uses sample data only. |
| AC-03 | Given someone clones the repository, when they search the code and Git history, then no API key or password is found, credentials come from `local.properties` which is not committed, and the README explains how to add them. |

## US-13: Rate a Tutor After a Session (Optional, Outside Current Scope)

| Field | Details |
|---|---|
| Story ID | US-13 |
| User Story | As a student, I want to rate a tutor after a completed session so that other students can see how helpful the tutor was. |
| AC-01 | Given a request is Completed, when I view its card, then a Rate button lets me give 1 to 5 stars, and the button is not displayed for any other status. |
| AC-02 | Given I have already rated a request, when I view its card, then I cannot rate it again and I can see my rating. |
| AC-03 | Given a tutor has ratings, when I open the tutor's profile, then the average rating and the number of ratings are displayed, and No ratings yet is displayed when there are none. |

## HS-01: View Incoming Requests

| Field | Details |
|---|---|
| Story ID | HS-01 |
| User Story | As an honor society tutor, I want to see the requests sent to me so that I can decide which ones to answer. |
| AC-01 | Given I open the Help Requests screen, when the list loads, then I can filter by New, Accepted, and Past, and the New filter shows the number of new requests. |
| AC-02 | Given requests exist, when I view a request card, then it shows the student's nickname, subject, time, topic, and status. |
| AC-03 | Given a student has sent a new request, when I pull down to refresh, then the request appears under New, and an Empty state is displayed when I have no requests. |

## HS-02: Open a Request

| Field | Details |
|---|---|
| Story ID | HS-02 |
| User Story | As an honor society tutor, I want to read the full request so that I know what the student needs. |
| AC-01 | Given the Help Requests screen is displayed, when I tap a request, then the Request screen opens and displays the nickname, subject, topic, time, and message. |
| AC-02 | Given the Request screen is open, when I look for personal information, then no student number or other identifying detail is displayed, and the screen states this. |
| AC-03 | Given the Request screen is open, when I navigate back, then I return to the Help Requests screen in the same state as I left it. |

## HS-03: Accept a Request

| Field | Details |
|---|---|
| Story ID | HS-03 |
| User Story | As an honor society tutor, I want to accept a request so that the student knows I will help. |
| AC-01 | Given a request is New, when I tap Accept and the server confirms the change, then its status becomes Accepted. |
| AC-02 | Given I have accepted a request, when I open the Sessions screen, then the request is listed under Upcoming and is no longer listed under New. |
| AC-03 | Given the student cancelled the request before I tapped Accept, when I tap Accept, then the app displays a one-time message that the request changed, refreshes the list, and does not change the status to Accepted. |

## HS-04: Decline a Request with an Optional Reason

| Field | Details |
|---|---|
| Story ID | HS-04 |
| User Story | As an honor society tutor, I want to decline a request and optionally give a reason so that the student can look for someone else. |
| AC-01 | Given a request is New, when I tap Decline with or without a reason of up to 200 characters, then the request is declined. |
| AC-02 | Given I have declined a request, when I view my list, then the request appears under Past as Declined, and the reason is saved if I gave one. |
| AC-03 | Given I have declined a request, when the student refreshes the My Requests screen, then the student sees the status Declined. |

## HS-05: See a Warning for Overlapping Sessions

| Field | Details |
|---|---|
| Story ID | HS-05 |
| User Story | As an honor society tutor, I want a warning when a request overlaps a session I already accepted so that I do not double-book myself. |
| AC-01 | Given I have an accepted session, when I open a request whose time overlaps it (sessions are assumed to last one hour), then a warning names the conflicting time. |
| AC-02 | Given a request does not overlap any accepted session, when I open the request, then no warning is displayed. |
| AC-03 | Given a conflict warning is displayed, when I view the buttons, then Accept is still available. |

## HS-06: Manage My Sessions

| Field | Details |
|---|---|
| Story ID | HS-06 |
| User Story | As an honor society tutor, I want to see and update my sessions so that I can keep track of the students I am helping. |
| AC-01 | Given I open the Sessions screen, when the list loads, then upcoming accepted sessions are listed under Upcoming and completed or cancelled sessions are listed under Past. |
| AC-02 | Given a session is Accepted, when I tap Mark completed or Cancel and the server confirms the change, then the status is updated, and these buttons are displayed only for Accepted sessions. |
| AC-03 | Given I cancelled or completed a session, when the student refreshes the My Requests screen, then the student sees the status Cancelled or Completed, and the session is listed under Past. |

## HS-07: Edit My Tutor Profile

| Field | Details |
|---|---|
| Story ID | HS-07 |
| User Story | As an honor society tutor, I want to edit my profile so that students see my current subjects and availability. |
| AC-01 | Given I open the My Tutor Profile screen, when I edit it, then I can change my bio, add or remove subjects, add or remove availability slots, and choose Online, On campus, or Both. |
| AC-02 | Given I tap Save changes, when the server confirms the change, then my changes remain after I restart the app and students see them after their next refresh. |
| AC-03 | Given saving fails, when the error is displayed, then my edits are kept on screen and the honor society badge remains read-only. |

## HS-08: Stop Receiving Requests

| Field | Details |
|---|---|
| Story ID | HS-08 |
| User Story | As an honor society tutor, I want to turn off Accepting requests so that I am not asked for help when I am too busy. |
| AC-01 | Given I turn off Accepting requests and save, when a student refreshes the Find Tutors screen, then my profile is no longer displayed. |
| AC-02 | Given I have accepted sessions, when I turn off Accepting requests, then those sessions remain and are not cancelled. |
| AC-03 | Given I turn Accepting requests back on and save, when a student refreshes the Find Tutors screen, then my profile is displayed again. |
