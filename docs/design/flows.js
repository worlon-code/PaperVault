// Where a tap goes. One screen per line: "ID label>ID; label>ID".
// A label is the start of the tapped text, "@icon" is a round button, "*" is anywhere else.
const FLOWS = `
A01 *>A02
A02 Continue>A03
A03 Restore from Google Drive>D12; Restore from a file>D04; Start fresh>A04
A04 Grant permission>B01; Not now>B01
A05 Awesome>B01
A06 Use PIN>A07; *>B01
A07 1>B01; 2>A12; Use fingerprint>A06
A08 1>A13
A09 Save>J07
A10 Leave>A01; Cancel>B01
A11 Verify>A08
B01 Scan>G01; Import>N26; Merge>N28; Unlock>F34; Rent agreement>E01; Bank statement>C11; Salary>E16; Expenses>H07; Home>B01; Library>B04; Passwords>C01; Settings>J01
B02 Add existing>N26; Scan a document>G02; Images to PDF>G01; New folder>B21; New password>C03
B03 Home>B01; Library>B04; Passwords>C01; Settings>J01
B04 On Phone>B11; Tax>B07; Rent>E01; Bank>C11; Cover>H01; Add>B02; Type>B19; @check>B10; @sort>B18; @more>B52; @grid>B05; Search>B17; Home>B01; Passwords>C01; Settings>J01
B05 On Phone>B11; Tax>B07; Rent>E01; ~Rent>B09; Bank>C11; ~Bank>B08; Add>B02; Type>B19; @check>B10; @sort>B18; @more>B06; @grid>B04; Search>B17; Home>B01; Passwords>C01; Settings>J01
B06 Create your first folder>B21
B07 Statement March>E01; Statement April>B09; Old years>B37; @more>B08; Add>B02; Export>B38; Sort>B18
B08 Sync now>B29; Rename>B27; Export as ZIP>B38; File info>B35; Favorite>B05; Select>B10; Delete>B30
B09 Open with>B46; Share>B51; Print>F39; Rename>B22; Edit PDF>F03; Read aloud>E08; Export as>F32; Compress>F31; Set password>F33; Move to folder>B20; File info>B35; Copies>B36; Select>B10; Delete>B31
B10 Open>B42; Share>B51; Move 3>B20; Delete>B31; More>B45; @x>B05
B11 My Library>B04; Insurance>E01; ~Insurance>B14; Salary>E16; Expenses>H07; All files>N01; @check>B53; @sort>B18; @undo>M04; Folders>B12; Home>B01; Passwords>C01; Settings>J01
B12 Add a folder>B28; PDFs>B11; Word>H01; Spreadsheets>H07; Sort by name>B18
B14 Open with>B46; Share>B51; Print>F39; Add to library>B20; Rename>B22; Edit PDF>F03; Compress>F31; Set password>F33; File info>B35; Select>B10; Delete>B31
B15 Statement>E01; Budget>H07; Letter>H01; @trash>B16
B16 Clear>B15; Cancel>B15
B17 Rent receipts>B07; Rent agreement>E01
B18 Name>B05
B19 PDF>B04
B20 New folder>B21; Move here>B24
B21 Create>B04
B22 Rename>B05
B23 Import anyway>B29; Deed>B07
B24 Rename>B54; Apply>B07; @x>B25
B25 Stay>B24; Cancel operations>B04
B26 Keep both>B39; Overwrite>B07
B27 Rename existing>B22; Rename and import>B29
B28 Import folder>B29; Pick a specific>N27
B29 *>B07
B30 Delete>B33
B31 Delete>B32; Also delete>B32
B32 Delete permanently>B34
B33 Old lease>B56; Draft>B56
B34 Empty now>B32
B35 Open file>E01; Download>B36; Only in>B55
B36 This file>B07; Statement.pdf>B11
B37 Bank>B07; Downloads>B11
B38 Export>B39
B39 Bank.zip>B26; Home.zip>B39
B40 Compress>B39
B41 Open>B42; Add to library>B24
B42 Statement>E01; Letter>H01; Budget>H07; Close all>B01; @plus>B11
B43 Open>E01; @more>B47; @x>B41
B44 Scan>G02; Add document>N26; Passwords>C01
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
C11 Bank>E01; Enter a new>C12; No password>E01; Cancel>B05
C12 Open>C13; Back to saved>C11
C13 Use>E01; Change>C12
D01 Back up now>D14; Restore>D16; Back up to a file>D02; Restore from a file>D04; Passwords>C01; Connected>D13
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
E01 @search>E03; @more>E02; Mark up>F40; Share>B51; Save>F35; Sign>F10; Fill>F23; Tools>F01; *>E09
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
F01 Sign>F10; Certificate>F17; Fill on page>F23; Form fields>F22; Text, date>F07; Highlight>F04; Mark up>F40; Redact>F26; Pages>E05; Go to page>E04; Split>F27; Merge>N28; Watermark>F09; Searchable>F42; Shrink>F31; Organise>F28; Password>F33; Signatures>F19; Files inside>E06; Repair>E10; Save>F35; Export>F32; Dark reading>E15; File info>B35; Print>F39; Share>B51; Compress>F31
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
F29 Add files>N28; Combine>F37
F30 @check>F38
F31 Compress>F37
F32 Export>F37
F33 Save protected>F38
F34 Save copy>F38
F35 Save to app library>B20; Save to device>N27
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
J01 Appearance>J03; Start screen>J06; Save files>J25; Lock and privacy>J07; Saved passwords>C01; Signatures>J26; Backup>D01; About>J10; Search>J02; Home>B01; Library>B04; Passwords>C01
J02 Auto-lock>J08; Hide>J07
J03 More colours>J04; System>J05; Smaller>I15; Sample>I15
J04 Apply>J03
J05 Default>J03
J06 Home>B01; My Library>B04; On Phone>J24
J07 Fingerprint>A06; Change>A08; Security question>A09; Hide>J09; 5 min>J08
J08 Done>J07
J09 Remove>J07
J10 PDFVault>J27; Check for>J12; Check on>J23; Open-source>J11
J11 Artefact>I01
J12 Download>J13; Later>B01
J13 *>J22; Cancel>J14
J14 Try again>J13; Close>J10
J15 Unlock>J16
J16 Database>J19; Encryption key>J17; Export queue>B39; Log settings>J18; Export logs>J18; Clear logs>J18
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
A12 1>B01; Use fingerprint>A06; I forgot>A11
A13 1>J07
B52 Scan>G01; Import>N26; Home>B01; Library>B04; Passwords>C01; Settings>J01
B53 Add to library>B20; Delete permanently>B32
B54 Rename and move>B07
B55 Found in>B36; Open file>E16
B56 Only in>B33
E14 All tools>F01; Compress>F31; Redact>F26; Share>B51; Print>F39
E15 Light pages>E01; Tools>F01
E16 Open>E01; Choose a saved>C11
F42 Start>F37
J25 Choose another>N27
J26 My certificate>F16; Signature 1>F14; Add signature>F11
J27 PDFVault>J15
N01 Internal storage>N02; SD card>N32; Downloads>N02; Documents>N05; Images>N03; Recent>N04; Recycle>N35; @search>N06
N02 Recent>N04; Documents>N05; Invoices>N27; Tax>N30; Rent>E01; Bank>C11; Photos>N23; Type>N07; Modified>N08; Size>N08; Name>N09; @sort>N03; Back>N01; New>N16; More>N10; Search>N06; Internal storage>N01
N03 Recent>N04; Rent agreement>E01; ~Rent agreement>N14; ~Invoices>N15; Invoices>N30; Photos>N23; @grid>N02; Internal storage>N01; Search>N06
N04 Folder>N02; Documents>N05; Invoice>E01; ~Invoice>N14; Notes>H01
N05 Folder>N02; Recent>N04; Bank>C11; Expenses>H07; Form>E01
N06 Rent>E01
N07 Any type>N02; Images>N03
N08 Apply>N02
N09 Name>N02
N10 New folder>N16; Select all>N12; Show hidden>N11; Refresh>N33; Storage>N01
N11 Hide>N02
N12 Copy>N18; Move>N18; Share>B51; Delete>N21; More>N13; @x>N02
N13 Add to library>B20; Open in tabs>B42; Compress to ZIP>N19; Combine>F29; Rename all>N17; Details>N22
N14 Open with>B46; Share>B51; Print>F39; Add to library>B20; Rename>N17; Copy>N18; Move>N18; Compress>N19; Set password>F33; Details>N22; Delete>N21
N15 Open>N27; Add to library>B28; Rename>N17; Copy>N18; Move>N18; Compress>N19; Details>N22; Delete>N21
N16 Create>N30
N17 Rename>N03
N18 Paste here>N20; @plus>N16
N19 Run in background>N34; Stop>N02
N20 Continue>N19
N21 Delete>N35
N22 Location>N03
N23 Extract here>N25; Open with>B46; Share>B51
N24 Beach>E01; Extract all>N25
N25 Extract here>N19
N26 Import 2>B23; Recent>N04
N27 Use this folder>B29; Invoices>N30
N28 Merge>F37
N29 Open Android>N02
N30 New folder>N16
N31 Back>N02
N32 Movies>N31; Manual>E01
N33 *>N02
N34 Undo>N02
N35 Empty bin>N01
`;
// Screens reached from outside the app or from the "More" list, not by a tap in it.
const ENTRIES = { A05: 'after an update', A06: 'opening a locked app', A10: 'pressing Back on Home', B41: 'a file shared to the app', B43: 'opening a file from another app', B44: 'long-pressing the app icon', C11: 'opening a locked PDF', E13: 'opening an XFA form', F02: 'the Tools entry', H14: 'opening a presentation', I01: 'Home, Notes', I14: 'the phone home screen', J22: 'installing', N24: 'opening a ZIP file', N29: 'first visit without permission', N31: 'opening Android/data', B53: 'holding the selection button on On Phone', B56: 'a file that was moved', B52: 'a new install', E14: 'after using tools a few times', A13: 'setting a PIN', B03: 'the bottom bar on every main screen', B48: 'Quick Preview of a locked file', B49: 'Quick Preview of a damaged file', B50: 'Quick Preview opening', M02: 'after removing a file', M03: 'while a list loads', M04: 'pulling down in the library', M05: 'filters that match nothing', M06: 'copying a password', M07: 'a save that failed' };
// Not in the first release.
const MORE = { K: 'PDFChef ideas', L: 'Local AI (parked)' };
