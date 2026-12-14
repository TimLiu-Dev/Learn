#!/bin/bash
# Makes a throwaway three-level PKI for E15: root CA -> intermediate CA -> leaf "localhost".
# Every key here is a test key made on your machine; the password is not a secret.
set -euo pipefail
P=e15-test-only
K="keytool -storetype PKCS12 -storepass $P"
rm -f root.p12 inter.p12 server.p12 trust.p12 impostor.p12 *.pem *.csr

# 1. A root CA (self-signed, basicConstraints CA:true) and an intermediate CA
$K -keystore root.p12  -genkeypair -alias root  -keyalg EC -groupname secp256r1 -dname "CN=E15 Test Root CA" -ext bc:c -validity 365
$K -keystore inter.p12 -genkeypair -alias inter -keyalg EC -groupname secp256r1 -dname "CN=E15 Test Intermediate CA" -validity 365
$K -keystore inter.p12 -certreq -alias inter -file inter.csr
$K -keystore root.p12  -gencert -alias root -infile inter.csr -outfile inter.pem -ext bc:c=ca:true,pathlen:0 -rfc -validity 180
$K -keystore root.p12  -exportcert -alias root -rfc -file root.pem
$K -keystore inter.p12 -importcert -noprompt -alias root -file root.pem
$K -keystore inter.p12 -importcert -alias inter -file inter.pem

# 2. The server's leaf certificate for "localhost", signed by the intermediate
$K -keystore server.p12 -genkeypair -alias server -keyalg EC -groupname secp256r1 -dname "CN=localhost" -validity 90
$K -keystore server.p12 -certreq -alias server -file server.csr
$K -keystore inter.p12 -gencert -alias inter -infile server.csr -outfile leaf.pem -ext SAN=dns:localhost -ext eku=serverAuth -rfc -validity 30
cat leaf.pem inter.pem root.pem > chain.pem
$K -keystore server.p12 -importcert -noprompt -alias server -file chain.pem

# 3. The client's trust store: the root CA, and nothing else
$K -keystore trust.p12 -importcert -noprompt -alias e15root -file root.pem

# 4. An impostor: a self-signed certificate that also says CN=localhost
$K -keystore impostor.p12 -genkeypair -alias server -keyalg EC -groupname secp256r1 -dname "CN=localhost" -ext SAN=dns:localhost -validity 30
