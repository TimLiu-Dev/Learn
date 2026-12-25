package trust

import (
	"crypto/ed25519"
	"crypto/tls"
	"crypto/x509"
	"errors"
)

var (
	ErrDigest    = errors.New("digest does not match")
	ErrSignature = errors.New("signature is not valid")
	ErrCaller    = errors.New("caller is not allowed")
)

// VerifyArtifact checks that data has the digest "sha256:<64 hex characters>", and that
// sig is a signature of the digest STRING by pub. Return ErrDigest or ErrSignature.
func VerifyArtifact(data []byte, digest string, sig []byte, pub ed25519.PublicKey) error {
	// TODO
	return nil
}

// ServerTLS returns a config that needs TLS 1.3 and a client certificate signed by clientCAs.
func ServerTLS(cert tls.Certificate, clientCAs *x509.CertPool) *tls.Config {
	// TODO: the default accepts clients without any certificate.
	return &tls.Config{Certificates: []tls.Certificate{cert}}
}

// Authorize returns nil if the verified client certificate has one of the allowed SPIFFE
// IDs as its URI, for example "spiffe://prod.example/ns/payments/sa/checkout".
// Compare the complete ID. Everything else returns ErrCaller, also a nil state.
func Authorize(state *tls.ConnectionState, allowed ...string) error {
	// TODO: use VerifiedChains, not PeerCertificates, and exactly one URI.
	return nil
}
