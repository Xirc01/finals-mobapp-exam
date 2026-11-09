```mermaid
flowchart LR
    Welcome -->|student| Tutors
    Welcome -->|honor society tutor| HRequests
    subgraph Student
      Tutors -->|tap a tutor| Profile
      Profile -->|Request help| Request
      Request -->|sent, pop back| MyRequests
      Tutors --> MyRequests
      Tutors --> Settings
    end
    subgraph HonorSociety
      HRequests[Help requests] -->|tap a request| HDetail[Request detail]
      HDetail -->|Accept or Decline| HRequests
      HRequests --> Sessions
      HRequests --> HProfile[My tutor profile]
    end
```

### User flows

Student:

1. Launch: Find Tutors shows Loading.
2. First run, online: the app fetches tutors, saves them, and the list appears.
3. The student types a subject in search or picks a filter, and the list narrows immediately.
4. The student opens a tutor, reads the profile, and taps Request help.
5. The student fills in the form and sends. Invalid input shows errors next to the fields and nothing is sent.
6. On success the app returns to My Requests with the new request shown as Pending.
7. After the tutor responds, pull to refresh updates the status to Accepted or Declined.
8. For an accepted request the student taps Remind me and gets a notification before the session.
9. Later launches show saved data at once, even with no internet, and refresh when the cache is old.

Honor society tutor:

1. Launch in tutor mode: Help requests shows Loading, then the New list.
2. The tutor opens a request and reads the details. The student appears only as a nickname.
3. The tutor taps Accept, or taps Decline with an optional reason.
4. The request moves out of New. Accepted requests appear in Sessions as upcoming.
5. After the session, the tutor taps Mark completed. Cancel is available before it.
6. In My tutor profile, the tutor changes subjects, availability, or mode, or turns Accepting requests off, which hides them from the student's Find Tutors list after the next refresh.