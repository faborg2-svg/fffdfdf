const crypto = require('crypto');

/*
 * Der Owner-Code (160 Bit Zufall) ist der einzige Weg zum Owner-Schlüssel. Er steht in keiner Datei vom Launcher.
 * Daraus entsteht immer derselbe P-256-Schlüssel; network.json enthält nur den öffentlichen Teil zum Prüfen.
 */
const ALPHABET = '0123456789ABCDEFGHJKMNPQRSTVWXYZ';
const ORDER = 0xffffffff00000000ffffffffffffffffbce6faada7179e84f3b9cac2fc632551n;

function encode(bytes) {
  let bits = '';
  for (const b of bytes) bits += b.toString(2).padStart(8, '0');
  return 'KSO-' + bits.match(/.{5}/g).map((x) => ALPHABET[parseInt(x, 2)]).join('').match(/.{4}/g).join('-');
}

/** Macht aus getippten Codes eine einheitliche Form. Leicht verwechselbare Zeichen werden angeglichen. */
function normalize(code) {
  const raw = String(code).toUpperCase().replace(/^\s*KSO/, '').replace(/[^0-9A-Z]/g, '').replace(/O/g, '0').replace(/[IL]/g, '1');
  return raw.length === 32 ? raw : null;
}

/** Schlüssel zum Code oder null, wenn der Code nicht vollständig ist. */
function scalar(code) {
  const raw = normalize(code);
  if (!raw) return null;
  const hash = crypto.createHash('sha512').update('kaname-strike-owner-v1:' + raw).digest('hex');
  const d = Buffer.from(((BigInt('0x' + hash) % (ORDER - 1n)) + 1n).toString(16).padStart(64, '0'), 'hex');
  const ecdh = crypto.createECDH('prime256v1');
  ecdh.setPrivateKey(d);
  const point = ecdh.getPublicKey();
  const jwk = { kty: 'EC', crv: 'P-256', d: d.toString('base64url'), x: point.subarray(1, 33).toString('base64url'), y: point.subarray(33).toString('base64url') };
  const key = crypto.createPrivateKey({ key: jwk, format: 'jwk' });
  return {
    key,
    priv: key.export({ type: 'pkcs8', format: 'der' }).toString('base64'),
    pub: crypto.createPublicKey(key).export({ type: 'spki', format: 'der' }).toString('base64')
  };
}

module.exports = { encode, scalar };
