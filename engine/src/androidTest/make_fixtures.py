"""Writes the made-up test PDFs in assets/: a red square, plain and with the open password
"open sesame" (RC4 128-bit, revision 3), so the engine is tested against a file it did not write.

Also in assets/, copied from the Flutter app's made-up test files: damaged/*.pdf (test/fixtures/damaged)
and certificate-locked.pdf (test/fixtures/pubsec/aes256.pdf, written by pyHanko)."""
import hashlib, pathlib, zipfile

PAD = bytes.fromhex("28BF4E5E4E758A4164004E56FFFA01082E2E00B6D0683E802F0CA9FE6453697A")

def rc4(key, data):
    s, j, out = list(range(256)), 0, bytearray()
    for i in range(256):
        j = (j + s[i] + key[i % len(key)]) % 256
        s[i], s[j] = s[j], s[i]
    i = j = 0
    for byte in data:
        i = (i + 1) % 256
        j = (j + s[i]) % 256
        s[i], s[j] = s[j], s[i]
        out.append(byte ^ s[(s[i] + s[j]) % 256])
    return bytes(out)

def rounds(key, data):
    for i in range(20):
        data = rc4(bytes(b ^ i for b in key), data)
    return data

def md5(data):
    return hashlib.md5(data).digest()

def pdf(password=None):
    ident, perms = md5(b"papervault fixture"), -4
    content = b"1 0 0 rg 50 50 100 100 re f BT /F1 12 Tf 0 0 0 rg 50 250 Td (Hello engine) Tj ET"
    encrypt = None
    if password:
        padded = (password.encode() + PAD)[:32]
        h = md5(padded)
        for _ in range(50):
            h = md5(h[:16])
        owner = rounds(h[:16], padded)
        h = md5(padded + owner + perms.to_bytes(4, "little", signed=True) + ident)
        for _ in range(50):
            h = md5(h[:16])
        key = h[:16]
        user = rounds(key, md5(PAD + ident)) + bytes(16)
        content = rc4(md5(key + (4).to_bytes(3, "little") + bytes(2))[:16], content)
        encrypt = b"<< /Filter /Standard /V 2 /R 3 /Length 128 /P %d /O <%s> /U <%s> >>" % (
            perms, owner.hex().encode(), user.hex().encode())
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 200 300] /Contents 4 0 R /Resources << /Font << /F1 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> >> >> >>",
        b"<< /Length %d >>\nstream\n%s\nendstream" % (len(content), content),
    ] + ([encrypt] if encrypt else [])
    out, offsets = bytearray(b"%PDF-1.6\n"), []
    for n, body in enumerate(objects, 1):
        offsets.append(len(out))
        out += b"%d 0 obj\n%s\nendobj\n" % (n, body)
    xref = len(out)
    out += b"xref\n0 %d\n0000000000 65535 f \n" % (len(objects) + 1)
    out += b"".join(b"%010d 00000 n \n" % o for o in offsets)
    extra = b" /Encrypt 5 0 R" if encrypt else b""
    out += b"trailer\n<< /Size %d /Root 1 0 R /ID [<%s> <%s>]%s >>\nstartxref\n%d\n%%%%EOF\n" % (
        len(objects) + 1, ident.hex().encode(), ident.hex().encode(), extra, xref)
    return bytes(out)

def package(path, parts):
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
        for name, text in parts.items():
            z.writestr(zipfile.ZipInfo(name), '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' + text)

def types(overrides):
    return ('<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
            '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
            '<Default Extension="xml" ContentType="application/xml"/>'
            + "".join(f'<Override PartName="/{n}" ContentType="application/vnd.openxmlformats-officedocument.{t}+xml"/>'
                      for n, t in overrides) + "</Types>")

def rels(*targets):
    base = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/"
    return ('<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
            + "".join(f'<Relationship Id="rId{i}" Type="{base}{kind}" Target="{target}"/>'
                      for i, (kind, target) in enumerate(targets, 1)) + "</Relationships>")

def docx(path):
    w = 'xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"'
    para = lambda text, style="": (f'<w:p>{style}<w:r><w:t xml:space="preserve">{text}</w:t></w:r></w:p>')
    package(path, {
        "[Content_Types].xml": types([("word/document.xml", "wordprocessingml.document.main"),
                                      ("word/styles.xml", "wordprocessingml.styles")]),
        "_rels/.rels": rels(("officeDocument", "word/document.xml")),
        "word/_rels/document.xml.rels": rels(("styles", "styles.xml"), ("customXml", "../customXml/item1.xml")),
        "word/styles.xml": f'<w:styles {w}><w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/>'
                           '<w:pPr><w:outlineLvl w:val="0"/></w:pPr></w:style></w:styles>',
        "word/document.xml": f"<w:document {w}><w:body>"
                             + para("Heading", '<w:pPr><w:pStyle w:val="Heading1"/></w:pPr>')
                             + para("The first paragraph")
                             + para("ends here") + "</w:body></w:document>",
        "customXml/item1.xml": "<keep>not to be touched</keep>",
    })

def xlsx(path):
    s = 'xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"'
    r = 'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"'
    text = lambda ref, value: f'<c r="{ref}" t="inlineStr"><is><t>{value}</t></is></c>'
    number = lambda ref, value: f'<c r="{ref}"><v>{value}</v></c>'
    package(path, {
        "[Content_Types].xml": types([("xl/workbook.xml", "spreadsheetml.sheet.main"),
                                      ("xl/worksheets/sheet1.xml", "spreadsheetml.worksheet")]),
        "_rels/.rels": rels(("officeDocument", "xl/workbook.xml")),
        "xl/_rels/workbook.xml.rels": rels(("worksheet", "worksheets/sheet1.xml")),
        "xl/workbook.xml": f'<workbook {s} {r}><sheets><sheet name="Data" sheetId="1" r:id="rId1"/></sheets></workbook>',
        "xl/worksheets/sheet1.xml": f'<worksheet {s}><sheetData>'
            f'<row r="1">{text("A1", "Item")}{text("B1", "Price")}</row>'
            f'<row r="2">{text("A2", "Tea")}{number("B2", 40)}</row>'
            f'<row r="3">{text("A3", "Rice")}{number("B3", 60)}</row></sheetData></worksheet>',
    })

assets = pathlib.Path(__file__).parent / "assets"
docx(assets / "sample.docx")
xlsx(assets / "sample.xlsx")
(assets / "square.pdf").write_bytes(pdf())
(assets / "locked.pdf").write_bytes(pdf("open sesame"))
