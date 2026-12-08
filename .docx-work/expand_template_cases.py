from copy import deepcopy
from pathlib import Path
from docx import Document
from docx.table import Table
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

REFERENCE = Path(r"C:\Users\guzma\Downloads\test-cases-all-screens.docx")
OUTPUT = Path(r"C:\Users\guzma\TESTINGMOBAPP\testnumbawan\Peer_Tutor_Test_Cases_Expanded.docx")

EXTRA = [
    ("TC-125", "Google", "P1", "Google picker uses the active phone screen", "Pre: Android phone, app on Login.1. Tap Continue with Google.", "The account picker opens. The app does not show the Activity-context selector error and does not crash."),
    ("TC-126", "Google", "P1", "User can choose any device account", "Pre: phone has at least two Google accounts.1. Tap Continue with Google.2. Compare the accounts shown.", "The picker lists device accounts, including accounts that have not used this app before. The app does not automatically choose one."),
    ("TC-127", "Google", "P2", "No Google account on the phone", "Pre: test phone has no Google account.1. Tap Continue with Google.", "The app stays usable and shows a clear sign-in failure instead of crashing. Record the message shown."),
    ("TC-128", "Google", "P1", "Google sign-in configuration failure", "Pre: use a test build with missing or invalid Google configuration.1. Tap Continue with Google.", "The app reports that Google Sign-In is not configured or shows the provider error. It does not create a user session."),
    ("TC-129", "Google", "P2", "Retry after cancelled or failed sign-in", "1. Cancel or fail Google sign-in.2. Tap Continue with Google again.3. Choose a valid school account.", "The second attempt opens the picker and a valid sign-in succeeds. A previous failure does not block retry."),
    ("TC-130", "Student", "P1", "Request sent confirmation", "1. Submit a valid request.2. Read the dialog.", "My requests opens and a dialog titled Request sent confirms the tutor who received the request."),
    ("TC-131", "Student", "P1", "Student cancellation confirmation", "Pre: an open request.1. Cancel it.2. Read the dialog.", "The request status becomes Cancelled and a Cancellation confirmed dialog names the tutor."),
    ("TC-132", "Tutor", "P1", "Tutor acceptance confirmation", "Pre: a new request with no conflict.1. Accept it.2. Read the dialog.", "The request status becomes Accepted and a Request accepted dialog appears."),
    ("TC-133", "Tutor", "P1", "Tutor decline confirmation", "Pre: a new request.1. Decline it.2. Read the dialog.", "The request status becomes Declined and a Request declined dialog appears."),
    ("TC-134", "Tutor", "P1", "Tutor completion confirmation", "Pre: an accepted request.1. Mark it completed.2. Read the dialog.", "The request status becomes Completed and a Request completed dialog appears."),
    ("TC-135", "Tutor", "P1", "Tutor cancellation confirmation", "Pre: an accepted session.1. Cancel it.2. Read the dialog.", "The session status becomes Cancelled and a Cancellation confirmed dialog appears."),
    ("TC-136", "Tutor", "P1", "Tutor profile save confirmation", "1. Change a valid tutor profile value.2. Tap Save changes.3. Read the dialog.", "The profile persists and a Profile updated dialog confirms that changes were saved."),
    ("TC-137", "Student", "P2", "Live student request status update", "Pre: signed-in student with a request updated in Firebase.1. Leave the student app open.2. Update the request status through the configured tutor workflow. ", "The student list refreshes and a Request updates dialog describes the changed request status when an update is received."),
    ("TC-138", "Tutor", "P1", "Tutor Settings tab", "1. Sign in as tutor.2. Open Settings from the bottom bar.3. Change theme and sign out.", "Settings opens from the tutor navigation. Theme changes immediately; Sign out returns to Login."),
    ("TC-139", "Any", "P2", "Saved role opens the correct home", "Pre: sign in with a Google account that already chose a role.1. Sign out.2. Sign in again with the same account.", "The saved role is restored and the user reaches Find tutors for Student or Help requests for Tutor."),
    ("TC-140", "Any", "P1", "Google login after reinstall", "1. Uninstall the app.2. Install the current debug APK.3. Sign in with a school account.", "The Google account picker opens and eligible sign-in works on the physical Android phone."),
]

def set_node_text(node, text):
    texts = node.xpath('.//w:t')
    if not texts:
        return
    texts[0].text = text
    for extra in texts[1:]:
        extra.text = ''

def row_cells(row):
    return row.xpath('./w:tc')

def set_cell(cell, value):
    paragraphs = cell.xpath('.//w:p')
    if paragraphs:
        set_node_text(paragraphs[0], value)
        for p in paragraphs[1:]:
            set_node_text(p, '')

def insert_before(target, element):
    target.addprevious(element)

doc = Document(REFERENCE)

# Update plain-text slots without rebuilding the template.
for p in doc.paragraphs:
    if p.text == 'Test Cases and Results: Peer Tutor (All Screens)':
        p.clear(); p.add_run('Test Cases and Results: Peer Tutor Current Build')
    elif p.text.startswith('This file has test cases for every screen'):
        p.clear(); p.add_run('This file has test cases for every screen of the current testnumbawan build. It includes Login, Android Google sign-in, student and Honor Society tutor workflows, Firebase checks, release checks, and the current-build additions below.')
    elif p.text.startswith('Priority: P1 must pass'):
        p.clear(); p.add_run('Priority: P1 must pass, P2 important, P3 nice to have. The reference suite contains 124 cases; this expanded current-build suite adds TC-125 to TC-140.')
    elif p.text.startswith('Total test cases: 124.'):
        p.clear(); p.add_run('Total test cases: 140. Passed: ___ Failed: ___ Blocked: ___')

# Add an index row to the existing screen index table.
index = doc.tables[0]
source_row = deepcopy(index.rows[-1]._tr)
for c, text in zip(row_cells(source_row), ['Current build additions', 'TC-125 to TC-140']):
    set_cell(c, text)
index._tbl.append(source_row)

# Clone the template's existing test-case table, preserving widths, borders, and header treatment.
source_table = doc.tables[13]  # Navigation and general table: same eight-column case format
new_tbl = deepcopy(source_table._tbl)
new_table = Table(new_tbl, doc)
rows = new_table._tbl.xpath('./w:tr')
for old in rows[1:]:
    new_table._tbl.remove(old)

body_row_template = deepcopy(source_table.rows[1]._tr)
for case in EXTRA:
    row = deepcopy(body_row_template)
    values = list(case) + ['Not run', '']
    for cell, text in zip(row_cells(row), values):
        set_cell(cell, text)
    new_table._tbl.append(row)

# Clone the section-heading paragraph before the Run history heading, then place the new table after it.
run_history = next(p for p in doc.paragraphs if p.text == 'Run history')
heading_source = next(p for p in doc.paragraphs if p.text == 'Navigation and general')
heading = deepcopy(heading_source._p)
set_node_text(heading, 'Current build additions')
insert_before(run_history._p, heading)
insert_before(run_history._p, new_tbl)

doc.save(OUTPUT)
print(OUTPUT)
