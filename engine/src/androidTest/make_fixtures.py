"""Writes the made-up test PDFs in assets/: a red square, plain and with the open password
"open sesame" (RC4 128-bit, revision 3), so the engine is tested against a file it did not write.

Also in assets/, copied from the Flutter app's made-up test files: damaged/*.pdf (test/fixtures/damaged)
and certificate-locked.pdf (test/fixtures/pubsec/aes256.pdf, written by pyHanko)."""
import hashlib, pathlib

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

assets = pathlib.Path(__file__).parent / "assets"
(assets / "square.pdf").write_bytes(pdf())
(assets / "locked.pdf").write_bytes(pdf("open sesame"))
