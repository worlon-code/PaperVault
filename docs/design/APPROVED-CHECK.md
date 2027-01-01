# Against the approved Flutter drawings

The Flutter app's approved drawings (`docs/design/approved/` in the `passwordpdf` repo) are the
reference for **what each screen holds and where**. Artefact is the reference for **how it looks
and moves**. Check a screen against both.

| Approved drawing | Screens here |
|---|---|
| file-manager, file-grid-options | N02 to N12, N26 to N28 |
| library-and-pdf | B04, B05, B10, B11, B53, B17, E01, E03, E05, E16, E15, F01 |
| password-conflicts-tools | C11 to C13, B18, B20, B24, B26, B31, B54, B23, D07, B35, B39, E14, F01 |
| home-and-lock | A01, A06 to A08, A12, A13, B01, B52, B03 |
| settings | J01, J03, J07, J26, F16, D01, D09, J10, J16 |
| file-information | B35, B55, B56, B36 |
| developer-unlock | J10, J27, J15, J01 |

## Where we differ on purpose

- Choosing files also offers **Open** and **More** (asked for on 2027-01-01). ZIP and Compress
  moved under More.
- The file manager does more than the Flutter one. **New, not in the old app:** storage overview,
  copy, move, new folder and rename in phone storage, ZIP and extract, recycle bin, details,
  images and other file types (N01, N13 to N25, N34, N35).
