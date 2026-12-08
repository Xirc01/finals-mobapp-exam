from copy import deepcopy
from hashlib import sha256
from pathlib import Path
from docx import Document

ROOT = Path(r"C:\Users\guzma\TESTINGMOBAPP\testnumbawan")
REFERENCE = Path(r"C:\Users\guzma\Downloads\test-cases-all-screens.docx")
OUTPUT = ROOT / "test-cases-current-project.docx"
ARTIFACT = ROOT / ".docx-work" / "artifact.md"

replacements = {
    "Test Cases and Results: Peer Tutor (All Screens)": "Peer Tutor Test Cases and Results",
    "This file has test cases for every screen of the current build (testnumbawan), with Login and Google sign-in.": "This file has test cases for every screen of the current testnumbawan build, including Android Google sign-in.",
    "Test plan:docs/qa/test-plan.md": "Test plan: TEST_CASES.md",
    "The app has no server that reads data back: requests, profiles, and notes are saved on the device. So tests that need both roles run on one device: use Sign out, then sign in again with the other role.": "Requests, profiles, and notes are stored locally and may also sync through Firebase. For a same-device role workflow, use Sign out before signing in as the other role.",
    "iOS shows a \"not supported\" message for Google sign-in, so it is not tested.": "Google account selection is verified on Android phones with Google Play services.",
    "the app only writes a copy to Firestore and never reads it back, so a request reaches a tutor only on the same device; iOS Google sign-in is not built and iOS was not run (no Mac); other: ______": "verify local persistence and configured Firebase request updates; Google sign-in is verified on Android; other: ______",
    "The Google account list opens (the app does not choose by itself).": "The Google account picker opens and lists available accounts on the phone. The app does not choose an account by itself.",
    "The bottom bar shows Requests, Sessions, Profile.": "The bottom bar shows Requests, Sessions, Profile, and Settings.",
    "1. Tap Requests, Sessions, Profile, then Requests.": "1. Tap Requests, Sessions, Profile, Settings, then Requests.",
    "Each tab opens its screen, the title changes, and the selected tab is marked.": "Each tab opens its screen, the title changes, and the selected tab is marked. Tutor navigation includes Requests, Sessions, Profile, and Settings.",
}


def replace_text(paragraph):
    text = paragraph.text
    for old, new in replacements.items():
        text = text.replace(old, new)
    if text != paragraph.text:
        # The retained document uses ordinary text in these editable slots.
        paragraph.clear()
        paragraph.add_run(text)


doc = Document(REFERENCE)
for paragraph in doc.paragraphs:
    replace_text(paragraph)
for table in doc.tables:
    for row in table.rows:
        for cell in row.cells:
            for paragraph in cell.paragraphs:
                replace_text(paragraph)

# TC-13 is a guest flow in the current app: it opens Find tutors directly,
# rather than the role-selection Welcome screen.
for row in doc.tables[2].rows:
    values = [cell.text.strip() for cell in row.cells]
    if values and values[0] == "TC-13":
        row.cells[3].text = "Guest entry opens the student home"
        row.cells[4].text = "1. On Login tap a guest button.2. Check the next screen."
        row.cells[5].text = "The app starts a guest student session named Guest and opens Find tutors directly. No Google account or email is required."

doc.save(OUTPUT)

ARTIFACT.write_text(
    "# Template execution record\n\n"
    f"Reference: {REFERENCE}\n\n"
    f"Reference SHA-256: {sha256(REFERENCE.read_bytes()).hexdigest()}\n\n"
    "Template structure: portrait A4 document with a title and instructional paragraphs, "
    "a screen-index table, screen-grouped eight-column test-case tables, and a run-history table. "
    "The output preserves the reference page system and table structure. Editable text was updated "
    "for the current Android Google account picker, direct guest routing, tutor Settings tab, and Firebase sync behavior.\n"
)
print(OUTPUT)
