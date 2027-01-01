// Where a tap goes. One screen per line: "ID label>ID; label>ID".
// A label is the start of the tapped text, "@icon" is a round button, "*" is anywhere else.
const FLOWS = `
A01 *>A02
A02 Continue>A03
A03 Restore from Google Drive>D12; Restore from a file>D04; Start fresh>A04
A04 Grant permission>B01; Not now>B01
A05 Awesome>B01
A06 Use PIN>A07; *>B01
A07 1>B01; I forgot>A11
A08 1>A09
A09 Save>J07
A10 Leave>A01; Cancel>B01
A11 Verify>A08
B01 Recent>B15; Bank statement>E01; Passwords>C01; My Library>B04; Scan>G01; Backup>D01; PDFs>B11; Word>H01; Sheets>H07; @grid>B03; @gear>J01; @plus>B02; @search>B17
B02 Add existing>B13; Scan a document>G02; Images to PDF>G01; New folder>B21; New password>C03
B03 Home>B01; Library>B04; Passwords>C01; Recent>B15; Settings>J01
B04 Bank>B07; Statement>E01; Letter>H01; Budget>H07; Export>A10; Search>B17; PDF>B19; Name>B18; @grid>B05; @more>B08; Library>B11; Add>B02; Sort>B18
B05 Bank>B07; Statement>E01; ~Statement>B09; Letter>H01; Budget>H07; @grid>B04; @more>B08; Search>B17; Library>B06; Add>B02; Sort>B18
B06 Create your first folder>B21
B07 Statement March>E01; Statement April>B09; Old years>B37; @more>B08; Add>B02; Export>B38; Sort>B18
B08 Sync now>B29; Rename>B27; Export as ZIP>B38; File info>B35; Favorite>B05; Select>B10; Delete>B30
B09 Open with>B46; Share>B51; Print>F39; Rename>B22; Edit PDF>F03; Read aloud>E08; Export as>F32; Compress>F31; Set password>F33; Move to folder>B20; File info>B35; Copies>B36; Select>B10; Delete>B31
B10 Open>B42; Share>B51; Move>B20; Delete>B31; More>B45
B11 Invoice>E01; ~Invoice>B14; Ticket>E01; Notes>H01; @more>B12; Search>B17
B12 Add a folder>B28; PDFs>B11; Word>H01; Spreadsheets>H07; Sort by name>B18
B13 Add 2 items>B24; Receipts>B28; Deed>B23
B14 Open with>B46; Share>B51; Print>F39; Add to library>B20; Rename>B22; Edit PDF>F03; Compress>F31; Set password>F33; File info>B35; Select>B10; Delete>B31
B15 Statement>E01; Budget>H07; Letter>H01; @trash>B16
B16 Clear>B15; Cancel>B15
B17 Statement March>E01; Statements old>B07
B18 Name>B05
B19 PDF>B04
B20 New folder>B21; Move here>B24
B21 Create>B04
B22 Rename>B05
B23 Import anyway>B29; Deed>B07
B24 Apply>B07; Cancel operations>B25
B25 Stay>B24; Cancel operations>B04
B26 Continue>B39
B27 Rename existing>B22; Rename and import>B29
B28 Import folder>B29; Pick a specific>B13
B29 *>B07
B30 Delete>B33
B31 Delete>B32; Also delete>B32
B32 Delete permanently>B34
B33 Old lease>B35; Draft>B34
B34 Empty now>B32
B35 Open file>E01; Where>B36
B36 This file>B07; Statement.pdf>B11
B37 Bank>B07; Downloads>B11
B38 Export>B39
B39 Bank.zip>B26; Home.zip>B39
B40 Compress>B39
B41 Open>B42; Add to library>B24
B42 Statement>E01; Letter>H01; Budget>H07; Close all>B01; @plus>B11
B43 Open>E01; @more>B47; @x>B41
B44 Scan>G02; Add document>B13; Passwords>C01
C01 Bank statement>C05; Tax portal>C06; Payslip>C05; @cloud>D01; Add>C03; Backup>D01; All>C02
C02 Add password>C03
C03 Save>C04
C04 OK>C01
C05 @star>C06; Copy password>C01; Banking>C07; ••••••••>C09
C06 Copy password>C01; Toggle favorite>C05; Rename>C07; Delete>C08; Bank statement>C10
C07 Rename>C01
C08 Delete>C01
C09 Restore>C05
C10 Generate>C10; Set key>C01
C11 Open>E01; Enter a new>C12
C12 Open>C13; Back to saved>C11
C13 Use>E01; Change>C12
D01 Google Drive>D12; Back up passwords>D02; Restore passwords>D04; Back up documents>D02; Restore documents>D09
D02 OK>D03
D03 Save to device>D01; Share>B43
D04 passwords>D05; library>D09
D05 OK>D07; Cancel>D06
D06 Try again>D05
D07 Restore>D17; Bank statement>D08
D08 OK>D07
D09 Restore>D11; Replace the library>D10
D10 Replace>D11
D11 Done>B04; Undo>D09
D12 Connect>D13
D13 Back up now>D14; Restore>D16; 2 Jan>D18; 28 Dec>D19; Disconnect>D12
D14 Next>D15
D15 *>D13
D16 Restore>D17
D17 Done>B01
D18 Delete>D13
D19 Try again>D13
E01 @search>E03; @more>E02; Mark>F40; Pages>E05; Share>F38; All tools>F01; *>E09
E02 Save>F35; Print>F39; Read aloud>E08; Reading mode>E07; File info>B35; Remove password>F34; Share>F38
E03 Next>E04; Previous>E01
E04 Go>E01
E05 Bookmarks>E06; 1>E01; 3>E01
E06 Save all>F35
E07 @gear>J03
E08 @x>E01
E09 First page>E01; Continued>E10
E10 Try to repair>E12
E11 Back>B15
E12 *>E01; Loading>E11
E13 Save form>F38
F01 Edit PDF>F03; Fill and sign>F10; Organise>F28; Comment>F04; Compress>F31; Redact>F26; Protect>F33; Export>F32
F02 Edit PDF>F03; Fill and sign>F10; New scan>G02; Combine>F29; Comment>F04; Read aloud>E08
F03 Text>F07; Picture>F30; Add>F07; @check>F38; Delete>F25
F04 Add highlight>F05
F05 Pen>F06; Marker>F04; Ruler>F09; @check>F38
F06 Place>F08
F07 Place>F08
F08 @check>F38
F09 Apply>F38
F10 My signature>F11; My certificate>F17; A certificate file>F18
F11 Apply>F08; Official>F12
F12 My certificate>F16; Official>F14; Initials>F13; @plus>F11
F13 Unlock>F12
F14 Rename>F12; Delete>F12
F15 Create my>F16; Import>D04
F16 Back up>D02; I forgot>F15; Delete>F15
F17 OK>F18
F18 Sign>F19
F19 Close>E01; Signed by B>F20
F20 Choose certificate>F21; Save locked>F38
F21 Choose certificate>F17
F22 Apply>F23
F23 Tap a box>F24; Save copy>F38
F24 OK>F23
F25 Continue>F22
F26 Redact>F37
F27 Split>F37
F28 Turn>F27; Delete>F41; Insert>F29; Extract>F27; Crop>F30; @check>F38
F29 Add files>B13; Combine>F37
F30 @check>F38
F31 Compress>F37
F32 Export>F37
F33 Save protected>F38
F34 Save copy>F38
F35 Save to app library>B20; Save to device>B13
F36 Remove>F38
F37 *>F38; Cancel>E01
F38 Open>E01; Share>B43
F39 Print>E01
F40 Draw with>F05; Underline>F04; Strike>F04; Sticky note>F06; Remove annotations>F36
F41 Continue>F37
G01 Scan document>G02; Camera>G03; Gallery>G03; ID card>G06
G02 Scan document>G03; Take photo>G03; Pick from>G03; ID card>G06
G03 @gear>G09; @check>G10; Add>G02; Crop>G04; Rotate>G11; OCR>G07; Adjust>G05
G04 @check>G03
G05 @check>G03
G06 Scan>G03
G07 Start OCR>G08
G08 Save text>G10; Copy>G03
G09 Create PDF>G10
G10 Open PDF>E01; Done>B04
G11 Discard>B01; Keep>G03
H01 @search>H04; @more>H03; Edit>H02; Outline>H05
H02 Table>H06; @check>H12
H03 Save copy>H12; Export to PDF>H16; File info>B35; Share>B43; Open externally>H13
H04 Replace>H02
H05 1. Intro>H01
H06 Insert>H02
H07 @search>H09; @more>H08; Sheet1>H11; Sheet2>H10
H08 @check>H12
H09 @x>H07; Sort A>H07
H10 SUM>H07
H11 Rename>H07; Export sheet>H16
H12 Save>H07; Discard>B04
H13 Open with>B43
H14 Present>H15; @play>H15; @more>H16
H15 @x>H14
H16 *>E01
I01 Thought>I02; Shopping>I03; Meeting>I02; Voice memo>I06; @plus>I05
I02 Voice>I05; Picture>I08; List>I03; @share>I13
I03 Add item>I04
I04 Add>I03
I05 Stop>I06
I06 Play>I07
I07 Node>I02; @share>I08
I08 @check>I09
I09 Pick from>I10; Point at>I10
I10 Open>I13; Copy>I11
I11 Save>I12
I12 Office>I11; Print>I14; @plus>I11
I13 example>I10
I14 Recent>B15; Shopping>I03; Voice>I05; Scan>I09
I15 English>J01
J01 Appearance>J03; Start screen>J06; Security>J07; Backup>D01; About>J10; Search>J02
J02 Auto-lock>J08; Hide>J07
J03 More colours>J04; System>J05; Smaller>I15; Sample>I15
J04 Apply>J03
J05 Default>J03
J06 Home>B01; My Library>B04; On Phone>J24
J07 PIN>A08; Fingerprint>A06; Security question>A09; Auto-lock>J08; Hide>J09
J08 Done>J07
J09 Remove>J07
J10 Check on>J23; Check for>J12; Open-source>J11; Developer>J15; PDFVault>A05
J11 Artefact>I01
J12 Download>J13; Later>B01
J13 *>J22; Cancel>J14
J14 Try again>J13; Close>J10
J15 Unlock>J16
J16 Encryption key>J17; Export queue>B39; Logs>J18; Database>J19; Log settings>J18
J17 Close>J16
J18 Save logs>J16
J19 Record 1>J20; @share>J21
J20 Update>J19; Delete>J19
J21 Export>B39
J22 *>A01
J23 OK>J10
B45 Open in tabs>B42; Share>B51; Export as ZIP>B38; Compress>B40; Combine>F29; Favorite>B05
B46 PDFVault>E01; Just once>E01; Always>J24
B47 Share>B51; Save to Downloads>M01; Open with>B46; Open>E01; @x>B43
B48 Unlock>B43
B49 Close>B41
B50 *>B43
J24 Quick Preview>B43; Preferred apps>B46
M01 Open>E01
M02 Undo>B05
M03 *>B05
M04 Downloads>B07
M05 Clear filters>B04
M06 Bank statement>C05
M07 Try again>M01
B51 WhatsApp>B42
`;
// Screens reached from outside the app or from the "More" list, not by a tap in it.
const ENTRIES = { A05: 'after an update', A06: 'opening a locked app', A10: 'pressing Back on Home', B41: 'a file shared to the app', B43: 'opening a file from another app', B44: 'long-pressing the app icon', C11: 'opening a locked PDF', E13: 'opening an XFA form', F02: 'the Tools entry', H14: 'opening a presentation', I01: 'Home, Notes', I14: 'the phone home screen', J22: 'installing', B48: 'Quick Preview of a locked file', B49: 'Quick Preview of a damaged file', B50: 'Quick Preview opening', M02: 'after removing a file', M03: 'while a list loads', M04: 'pulling down in the library', M05: 'filters that match nothing', M06: 'copying a password', M07: 'a save that failed' };
// Not in the first release.
const MORE = { K: 'PDFChef ideas', L: 'Local AI (parked)' };
