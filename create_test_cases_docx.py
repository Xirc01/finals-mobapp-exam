from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor

OUT = r"C:\Users\guzma\TESTINGMOBAPP\testnumbawan\Peer_Tutor_Test_Cases.docx"

cases = [
('TC-01','Login','Any','P1','Launch screen','Fresh install. Open the app.','Login screen appears without a crash.'),
('TC-02','Login','Google','P1','Account picker','Tap Continue with Google.','Picker opens from the Android activity and lists device accounts.'),
('TC-03','Login','Google','P1','Valid sign-in','Choose an @s.ubaguio.edu account.','User reaches Welcome or the saved role home screen.'),
('TC-04','Login','Google','P1','Invalid domain','Choose a non-institutional Google account.','Access is rejected and Login remains visible.'),
('TC-05','Login','Any','P2','Cancel sign-in','Dismiss the Google picker.','No crash or session is created; Login stays open.'),
('TC-06','Login','Guest','P1','Guest entry','Choose the guest option.','Guest student session opens Find tutors.'),
('TC-07','Welcome','Google','P1','Choose student role','Choose I am looking for a tutor.','Student role is saved and Find tutors opens.'),
('TC-08','Welcome','Google','P1','Choose tutor role','Choose I am a peer tutor.','Tutor role is saved and Help requests opens.'),
('TC-09','Find tutors','Student','P1','Browse tutors','Open Tutors and scroll the list.','Tutor cards load with name, subjects, rating, availability, and mode.'),
('TC-10','Find tutors','Student','P1','Search tutors','Search by tutor name, subject, and unmatched text.','Matching cards filter correctly; unmatched text shows an empty state.'),
('TC-11','Find tutors','Student','P2','Filter and sort','Apply subject, mode, and availability filters; change sort in Settings.','Results follow active filters and selected order.'),
('TC-12','Tutor profile','Student','P1','View profile','Open any tutor card.','Bio, subjects, availability, and mode match the selected tutor.'),
('TC-13','Tutor profile','Student','P1','Request access','Open a tutor accepting requests.','Request help is available; Back returns to tutor list.'),
('TC-14','Request help','Student','P1','Required validation','Leave required fields empty and submit.','Request is blocked with helpful validation errors.'),
('TC-15','Request help','Student','P1','Submit request','Enter valid subject, topic, future date, and time; submit.','Request is created, My requests opens, and confirmation appears.'),
('TC-16','Request help','Student','P2','Date validation','Enter invalid or past date.','Request is rejected with date guidance.'),
('TC-17','My requests','Student','P1','Request list','Open Requests with one or more requests.','Cards show tutor, status, subject, topic, and schedule.'),
('TC-18','My requests','Student','P1','Filters','Switch All, Pending, Accepted, and Past.','Only matching requests are displayed.'),
('TC-19','My requests','Student','P1','Cancel request','Cancel an open request.','Status changes to Cancelled and confirmation is shown.'),
('TC-20','Student settings','Student','P1','Nickname','Save a valid new nickname.','Nickname persists and is used on new requests.'),
('TC-21','Student settings','Student','P2','Theme and sorting','Change theme and tutor sort.','Changes apply immediately and persist after restart.'),
('TC-22','Student settings','Student','P1','Sign out','Tap Sign out.','Login screen opens and protected student pages are unavailable.'),
('TC-23','Help requests','Tutor','P1','New requests','Open tutor Requests.','New, Accepted, and Past filters and correct empty state are shown.'),
('TC-24','Help requests','Tutor','P1','Incoming request','Send a request to this tutor, then open tutor Requests.','Request appears under New with Review request action.'),
('TC-25','Request detail','Tutor','P1','Review request','Open a new request.','Student, subject, topic, schedule, message, Accept, and Decline are shown.'),
('TC-26','Request detail','Tutor','P1','Accept request','Accept a non-conflicting request.','Status becomes Accepted; it moves to Accepted and Sessions.'),
('TC-27','Request detail','Tutor','P1','Decline request','Decline a new request.','Status becomes Declined and appears under Past.'),
('TC-28','Request detail','Tutor','P1','Prevent conflict','Accept a request overlapping an accepted session.','Action is blocked with a schedule-conflict explanation.'),
('TC-29','Request detail','Tutor','P1','Complete or cancel','Complete one accepted request and cancel another.','Statuses update correctly and confirmation appears.'),
('TC-30','Sessions','Tutor','P1','Session list','Open Sessions with accepted and completed requests.','Upcoming and past sessions are presented correctly.'),
('TC-31','Session notes','Tutor','P1','Save notes','Open a session, save notes, leave, and reopen.','Notes persist for that session.'),
('TC-32','Session notes','Tutor','P2','Reminder preference','Enable a session reminder and reopen.','Reminder preference remains enabled.'),
('TC-33','Tutor profile','Tutor','P1','Profile fields','Open Profile.','Bio, subjects, availability, mode, and accepting-requests controls are present.'),
('TC-34','Tutor profile','Tutor','P1','Save profile','Edit profile details and save.','Changes persist and Profile updated confirmation appears.'),
('TC-35','Tutor profile','Tutor','P1','Availability switch','Turn Accepting requests off, then view as student.','Student cannot create new requests; request access returns when enabled.'),
('TC-36','Tutor settings','Tutor','P1','Tutor settings','Open Settings, change theme, then sign out.','Theme persists and Sign out returns to Login.'),
('TC-37','Navigation','Student','P1','Student tabs','Use Tutors, Requests, and Settings.','Each screen opens with the correct selected tab.'),
('TC-38','Navigation','Tutor','P1','Tutor tabs','Use Requests, Sessions, Profile, and Settings.','Each screen opens with the correct selected tab.'),
('TC-39','Navigation','Any','P2','Back and missing data','Open a detail, use Back; repeat when item is unavailable.','Back returns to source; unavailable data shows empty state, never a crash.'),
('TC-40','Persistence','Any','P1','Restart app','Save request, profile, theme, and notes; close and reopen.','Saved role, preferences, requests, profile, and notes are restored.'),
]

def shade(cell, fill):
    tcPr = cell._tc.get_or_add_tcPr(); shd = OxmlElement('w:shd'); shd.set(qn('w:fill'), fill); tcPr.append(shd)
def margins(cell, top=100, start=100, bottom=100, end=100):
    tc = cell._tc.get_or_add_tcPr(); mar = OxmlElement('w:tcMar')
    for side, value in [('top',top),('start',start),('bottom',bottom),('end',end)]:
        node=OxmlElement(f'w:{side}'); node.set(qn('w:w'),str(value)); node.set(qn('w:type'),'dxa'); mar.append(node)
    tc.append(mar)
def repeat_header(row):
    trPr = row._tr.get_or_add_trPr(); el=OxmlElement('w:tblHeader'); el.set(qn('w:val'),'true'); trPr.append(el)
def set_cell(cell, text, bold=False, size=8.3, color=None):
    cell.text=''; p=cell.paragraphs[0]; p.paragraph_format.space_after=Pt(0); p.paragraph_format.space_before=Pt(0)
    r=p.add_run(text); r.bold=bold; r.font.name='Aptos'; r.font.size=Pt(size)
    if color: r.font.color.rgb=RGBColor(*color)
    cell.vertical_alignment=WD_CELL_VERTICAL_ALIGNMENT.CENTER; margins(cell)

doc=Document(); sec=doc.sections[0]; sec.top_margin=Inches(.6); sec.bottom_margin=Inches(.6); sec.left_margin=Inches(.55); sec.right_margin=Inches(.55)
styles=doc.styles; styles['Normal'].font.name='Aptos'; styles['Normal'].font.size=Pt(10)
title=doc.add_paragraph(style='Title'); title.alignment=WD_ALIGN_PARAGRAPH.CENTER; title.add_run('Peer Tutor Test Cases').font.color.rgb=RGBColor(0,0,0)
p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER; r=p.add_run('Current Project: testnumbawan'); r.bold=True; r.font.size=Pt(11)
doc.add_paragraph('Purpose: Verify every current student and Honor Society tutor screen on an Android device. Record Pass, Fail, Blocked, or Not run after each case.', style='Normal')
doc.add_heading('Test Setup', level=1)
for t in ['Install a fresh debug APK on a phone with Google Play services and internet access.', 'Use an @s.ubaguio.edu Google account, a non-institutional account, and a tutor/student workflow where needed.', 'Run tutor and student workflows as separate sessions; sign out before switching roles.']:
    doc.add_paragraph(t, style='List Bullet')
doc.add_heading('Test Cases', level=1)

headers=['ID','Screen','Role','Pri','Test case','Preconditions and steps','Expected result','Result','Bug ID']
widths=[.45,.78,.55,.35,1.05,2.0,2.0,.55,.5]
for section in ['Login and Welcome','Student Screens','Honor Society Tutor Screens','Navigation and Persistence']:
    subset=[c for c in cases if (section=='Login and Welcome' and c[1] in ['Login','Welcome']) or (section=='Student Screens' and c[2]=='Student') or (section=='Honor Society Tutor Screens' and c[2]=='Tutor') or (section=='Navigation and Persistence' and c[1] in ['Navigation','Persistence'])]
    if not subset: continue
    doc.add_heading(section, level=2)
    table=doc.add_table(rows=1, cols=len(headers)); table.autofit=False
    table.style='Table Grid'; row=table.rows[0]; repeat_header(row)
    for i,h in enumerate(headers):
        row.cells[i].width=Inches(widths[i]); set_cell(row.cells[i],h,True,8,(255,255,255)); shade(row.cells[i],'1F4E78')
    for idx,c in enumerate(subset):
        row=table.add_row(); vals=[c[0],c[1],c[2],c[3],c[4],c[5],c[6],'Not run','']
        for i,v in enumerate(vals):
            row.cells[i].width=Inches(widths[i]); set_cell(row.cells[i],v,False,8)
            if idx%2: shade(row.cells[i],'EAF2F8')
    doc.add_paragraph()

doc.add_heading('Run History', level=1)
history=doc.add_table(rows=2, cols=8); history.style='Table Grid';
for i,h in enumerate(['Run','Date','Build or commit','Device and Android','Tester','Pass','Fail','Blocked']): set_cell(history.rows[0].cells[i],h,True,8,(255,255,255)); shade(history.rows[0].cells[i],'1F4E78')
repeat_header(history.rows[0])
for cell in history.rows[1].cells: set_cell(cell,'',False,8)
doc.add_paragraph('Exit criteria: all P1 cases pass; no crash occurs during login, navigation, request status changes, or session/profile saving.', style='Normal')
doc.save(OUT)
print(OUT)
