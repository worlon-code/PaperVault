//! Opening certificate-locked PDFs (`Adobe.PubSec`, ISO 32000-2 §7.6.5): a recipient's private
//! key opens its CMS envelope, the envelope gives the file key, and the file is decrypted into
//! plain bytes in memory. Locking a file for a certificate is not here.

use std::cell::Cell;
use std::sync::Arc;

use aes::cipher::{BlockModeDecrypt, KeyIvInit, block_padding::Pkcs7};
use cms::content_info::ContentInfo;
use cms::enveloped_data::{EnvelopedData, RecipientInfo};
use der::Decode;
use pdfcraft_cos::{Dict, Document, Object};
use pdfcraft_sign::keys::PrivateKey;
use sha2::Digest;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub(crate) enum Refusal {
    /// Not a certificate-locked file: open it the ordinary way.
    NotCertificateLocked,
    WrongPassword,
    WrongCertificate,
    Unsupported,
    Damaged,
}

/// The file at `data` without its certificate lock, using the `.p12` in `p12`.
pub(crate) fn unlock(data: Arc<Vec<u8>>, p12: &[u8], password: &str) -> Result<Vec<u8>, Refusal> {
    if !data.windows(12).any(|w| w == b"Adobe.PubSec") {
        return Err(Refusal::NotCertificateLocked);
    }
    let id = pdfcraft_sign::pkcs12::open(p12, password).map_err(|e| match e {
        pdfcraft_sign::SignError::WrongPassword => Refusal::WrongPassword,
        _ => Refusal::Unsupported,
    })?;
    let why = Cell::new(Refusal::WrongCertificate);
    let key = |doc: &Document, encrypt: &Dict| file_key(doc, encrypt, &id.key).map_err(|r| why.set(r)).ok();
    let mut doc = Document::open_with_file_key(data, &key).map_err(|e| match e {
        pdfcraft_cos::CosError::WrongPassword => why.get(),
        _ => Refusal::Damaged,
    })?;
    doc.remove_encryption();
    pdfcraft_cos::write_full(&doc, &Default::default()).map_err(|_| Refusal::Damaged)
}

fn file_key(doc: &Document, encrypt: &Dict, private: &PrivateKey) -> Result<Vec<u8>, Refusal> {
    let resolve = |o: &Object| doc.resolve(o);
    let v = encrypt.int(b"V").unwrap_or(0);
    // The crypt filter that holds the recipients (V4 and later), else the dictionary itself.
    let filter: Option<Dict> = encrypt.get(b"CF").and_then(|cf| {
        let cf = resolve(cf);
        let name = encrypt.name(b"StmF")?;
        cf.as_dict()?.get(name).and_then(|f| resolve(f).as_dict().cloned())
    });
    let entry = |name: &[u8]| filter.as_ref().and_then(|f| f.get(name)).or_else(|| encrypt.get(name));
    // AES-GCM and anything newer would be read as noise, so only the known methods pass.
    if v >= 4 {
        let method = entry(b"CFM").and_then(|m| resolve(m).as_name().map(<[u8]>::to_vec));
        if !matches!(method.as_deref(), Some(b"V2" | b"AESV2" | b"AESV3")) {
            return Err(Refusal::Unsupported);
        }
    }
    let list = resolve(entry(b"Recipients").ok_or(Refusal::Damaged)?);
    let blobs: Vec<Vec<u8>> = match list.as_array() {
        Some(a) => a.iter().filter_map(|o| resolve(o).as_string().map(|s| s.bytes.clone())).collect(),
        None => list.as_string().map(|s| vec![s.bytes.clone()]).unwrap_or_default(),
    };
    let mut refusal = Refusal::WrongCertificate;
    let mut secret = None;
    for blob in &blobs {
        match open_envelope(blob, private) {
            Ok(found) => {
                secret = Some(found);
                break;
            }
            Err(Refusal::WrongCertificate) => {}
            Err(other) => refusal = other,
        }
    }
    let secret = secret.ok_or(refusal)?;
    let clear_metadata = entry(b"EncryptMetadata").is_some_and(|o| matches!(*resolve(o), Object::Bool(false)));
    let mut input = secret.get(..20).ok_or(Refusal::Damaged)?.to_vec();
    blobs.iter().for_each(|b| input.extend_from_slice(b));
    if v >= 4 && clear_metadata {
        input.extend_from_slice(&[0xFF; 4]);
    }
    if v >= 5 {
        return Ok(sha2::Sha256::digest(&input).to_vec());
    }
    let bits = encrypt.int(b"Length").unwrap_or(if v == 4 { 128 } else { 40 });
    let digest = sha1::Sha1::digest(&input);
    digest.get(..usize::try_from(bits / 8).unwrap_or(0)).filter(|k| !k.is_empty()).map(<[u8]>::to_vec).ok_or(Refusal::Damaged)
}

/// The seed and permissions inside one recipient envelope, if `private` opens it.
fn open_envelope(blob: &[u8], private: &PrivateKey) -> Result<Vec<u8>, Refusal> {
    let info = ContentInfo::from_der(blob).map_err(|_| Refusal::Unsupported)?;
    let enveloped: EnvelopedData = info.content.decode_as().map_err(|_| Refusal::Unsupported)?;
    let sealed = &enveloped.encrypted_content;
    let mut refusal = Refusal::WrongCertificate;
    for recipient in enveloped.recip_infos.0.iter() {
        // Key agreement (elliptic-curve recipients) is not supported.
        let RecipientInfo::Ktri(ktri) = recipient else {
            refusal = Refusal::Unsupported;
            continue;
        };
        let oaep = match ktri.key_enc_alg.oid.to_string().as_str() {
            "1.2.840.113549.1.1.1" => false,
            "1.2.840.113549.1.1.7" => true,
            _ => {
                refusal = Refusal::Unsupported;
                continue;
            }
        };
        let Some(key) = private.unwrap_key(ktri.enc_key.as_bytes(), oaep) else { continue };
        let iv = sealed.content_enc_alg.parameters.as_ref().ok_or(Refusal::Damaged)?.value();
        let data = sealed.encrypted_content.as_ref().ok_or(Refusal::Damaged)?.as_bytes();
        macro_rules! cbc {
            ($cipher:ty) => {
                cbc::Decryptor::<$cipher>::new_from_slices(&key, iv).ok().and_then(|d| d.decrypt_padded_vec::<Pkcs7>(data).ok())
            };
        }
        let plain = match sealed.content_enc_alg.oid.to_string().as_str() {
            "2.16.840.1.101.3.4.1.2" => cbc!(aes::Aes128),
            "2.16.840.1.101.3.4.1.22" => cbc!(aes::Aes192),
            "2.16.840.1.101.3.4.1.42" => cbc!(aes::Aes256),
            "1.2.840.113549.3.7" => cbc!(des::TdesEde3),
            _ => return Err(Refusal::Unsupported),
        };
        // A wrong key can still unpad by chance, or not at all: either way it is not ours.
        if let Some(plain) = plain {
            return Ok(plain);
        }
    }
    Err(refusal)
}
