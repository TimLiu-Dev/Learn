package trust

import (
	"crypto/ed25519"
	"crypto/sha256"
	"crypto/tls"
	"crypto/x509"
	"crypto/x509/pkix"
	"errors"
	"fmt"
	"io"
	"log"
	"math/big"
	"net/http"
	"net/http/httptest"
	"net/url"
	"testing"
	"time"
)

func TestVerifyArtifact(t *testing.T) {
	pub, priv, _ := ed25519.GenerateKey(nil)
	otherPub, _, _ := ed25519.GenerateKey(nil)
	data := []byte("image layers")
	digest := fmt.Sprintf("sha256:%x", sha256.Sum256(data))
	sig := ed25519.Sign(priv, []byte(digest))

	if err := VerifyArtifact(data, digest, sig, pub); err != nil {
		t.Errorf("valid artifact: %v", err)
	}
	if err := VerifyArtifact([]byte("changed"), digest, sig, pub); !errors.Is(err, ErrDigest) {
		t.Errorf("changed content: %v, want ErrDigest", err)
	}
	if err := VerifyArtifact(data, digest, sig, otherPub); !errors.Is(err, ErrSignature) {
		t.Errorf("signed by somebody else: %v, want ErrSignature", err)
	}
	if err := VerifyArtifact(data, digest, nil, pub); !errors.Is(err, ErrSignature) {
		t.Errorf("no signature: %v, want ErrSignature", err)
	}
}

type authority struct {
	cert *x509.Certificate
	key  ed25519.PrivateKey
}

func newAuthority(t *testing.T) authority {
	t.Helper()
	pub, key, _ := ed25519.GenerateKey(nil)
	tmpl := &x509.Certificate{SerialNumber: big.NewInt(1), Subject: pkix.Name{CommonName: "test CA"},
		NotBefore: time.Now().Add(-time.Hour), NotAfter: time.Now().Add(time.Hour),
		IsCA: true, BasicConstraintsValid: true, KeyUsage: x509.KeyUsageCertSign}
	der, err := x509.CreateCertificate(nil, tmpl, tmpl, pub, key)
	if err != nil {
		t.Fatal(err)
	}
	cert, _ := x509.ParseCertificate(der)
	return authority{cert, key}
}

func (a authority) pool() *x509.CertPool {
	p := x509.NewCertPool()
	p.AddCert(a.cert)
	return p
}

func (a authority) issue(t *testing.T, id string) tls.Certificate {
	t.Helper()
	pub, key, _ := ed25519.GenerateKey(nil)
	tmpl := &x509.Certificate{SerialNumber: big.NewInt(2), DNSNames: []string{"example.com"},
		NotBefore: time.Now().Add(-time.Hour), NotAfter: time.Now().Add(time.Hour),
		ExtKeyUsage: []x509.ExtKeyUsage{x509.ExtKeyUsageServerAuth, x509.ExtKeyUsageClientAuth}}
	if id != "" {
		u, _ := url.Parse(id)
		tmpl.URIs = []*url.URL{u}
	}
	der, err := x509.CreateCertificate(nil, tmpl, a.cert, pub, a.key)
	if err != nil {
		t.Fatal(err)
	}
	return tls.Certificate{Certificate: [][]byte{der}, PrivateKey: key}
}

const checkout = "spiffe://prod.example/ns/payments/sa/checkout"

func TestMutualTLS(t *testing.T) {
	ca, stranger := newAuthority(t), newAuthority(t)
	srv := httptest.NewUnstartedServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if err := Authorize(r.TLS, checkout); err != nil {
			http.Error(w, "forbidden", http.StatusForbidden)
		}
	}))
	srv.TLS = ServerTLS(ca.issue(t, ""), ca.pool())
	srv.Config.ErrorLog = log.New(io.Discard, "", 0)
	srv.StartTLS()
	defer srv.Close()

	call := func(cfg *tls.Config) (int, error) {
		cfg.RootCAs, cfg.ServerName = ca.pool(), "example.com"
		client := &http.Client{Transport: &http.Transport{TLSClientConfig: cfg}, Timeout: 5 * time.Second}
		defer client.CloseIdleConnections()
		resp, err := client.Get(srv.URL)
		if err != nil {
			return 0, err
		}
		defer resp.Body.Close()
		return resp.StatusCode, nil
	}
	with := func(c tls.Certificate) *tls.Config {
		return &tls.Config{GetClientCertificate: func(*tls.CertificateRequestInfo) (*tls.Certificate, error) { return &c, nil }}
	}

	if code, err := call(with(ca.issue(t, checkout))); err != nil || code != 200 {
		t.Errorf("allowed caller = %d, %v; want 200", code, err)
	}
	for _, id := range []string{"spiffe://prod.example/ns/payments/sa/checkout-test",
		"spiffe://evil.example/ns/payments/sa/checkout", "https://prod.example/ns/payments/sa/checkout", ""} {
		if code, err := call(with(ca.issue(t, id))); err != nil || code != http.StatusForbidden {
			t.Errorf("caller %q = %d, %v; want 403", id, code, err)
		}
	}
	if code, err := call(&tls.Config{}); err == nil {
		t.Errorf("caller without a certificate got status %d, want a failed handshake", code)
	}
	if code, err := call(with(stranger.issue(t, checkout))); err == nil {
		t.Errorf("certificate from an unknown authority got status %d, want a failed handshake", code)
	}
	old := with(ca.issue(t, checkout))
	old.MaxVersion = tls.VersionTLS12
	if _, err := call(old); err == nil {
		t.Error("TLS 1.2 was accepted, want at least 1.3")
	}
}

func TestAuthorize_NothingVerified(t *testing.T) {
	leaf := &x509.Certificate{}
	u, _ := url.Parse(checkout)
	leaf.URIs = []*url.URL{u}
	for name, state := range map[string]*tls.ConnectionState{
		"no TLS": nil, "no certificate": {}, "sent but not verified": {PeerCertificates: []*x509.Certificate{leaf}},
	} {
		if err := Authorize(state, checkout); !errors.Is(err, ErrCaller) {
			t.Errorf("%s: Authorize() = %v, want ErrCaller", name, err)
		}
	}
}
