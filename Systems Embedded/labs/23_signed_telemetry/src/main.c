/* Creates a device key once, keeps it in protected storage, and signs telemetry with it.
 * The application only ever holds a key NUMBER. It never sees the private key bytes. */
#include <psa/crypto.h>
#include <stdio.h>
#include <string.h>
#include <zephyr/kernel.h>
#include <zephyr/psa/key_ids.h>
#include <zephyr/sys/printk.h>

#define DEVICE_KEY_ID (ZEPHYR_PSA_APPLICATION_KEY_ID_RANGE_BEGIN + 1)
#define ALG PSA_ALG_ECDSA(PSA_ALG_SHA_256)

static psa_status_t ensure_device_key(void)
{
	psa_key_attributes_t attr = PSA_KEY_ATTRIBUTES_INIT;
	psa_status_t st = psa_get_key_attributes(DEVICE_KEY_ID, &attr);
	psa_key_id_t id;

	if (st != PSA_ERROR_INVALID_HANDLE && st != PSA_ERROR_DOES_NOT_EXIST) {
		psa_reset_key_attributes(&attr);
		return st;	/* found it, or a real error: never silently make a new identity */
	}
	attr = psa_key_attributes_init();
	psa_set_key_id(&attr, DEVICE_KEY_ID);	/* an id makes the key persistent */
	psa_set_key_type(&attr, PSA_KEY_TYPE_ECC_KEY_PAIR(PSA_ECC_FAMILY_SECP_R1));
	psa_set_key_bits(&attr, 256);
	psa_set_key_algorithm(&attr, ALG);
	psa_set_key_usage_flags(&attr, PSA_KEY_USAGE_SIGN_MESSAGE | PSA_KEY_USAGE_VERIFY_MESSAGE);
	/* PSA_KEY_USAGE_EXPORT is missing on purpose */
	return psa_generate_key(&attr, &id);
}

static void print_hex(const char *name, const uint8_t *data, size_t len)
{
	printk("%s ", name);
	for (size_t i = 0; i < len; i++) {
		printk("%02x", data[i]);
	}
	printk("\n");
}

int main(void)
{
	uint8_t public_key[PSA_EXPORT_PUBLIC_KEY_MAX_SIZE], sig[PSA_SIGNATURE_MAX_SIZE], stolen[32];
	uint8_t message[] = "seq=42;temp_c=25.0";
	size_t public_len, sig_len, n;
	psa_status_t st = psa_crypto_init();

	if (st == PSA_SUCCESS) {
		st = ensure_device_key();
	}
	if (st == PSA_SUCCESS) {
		st = psa_export_public_key(DEVICE_KEY_ID, public_key, sizeof(public_key), &public_len);
	}
	if (st == PSA_SUCCESS) {
		st = psa_sign_message(DEVICE_KEY_ID, ALG, message, sizeof(message) - 1, sig, sizeof(sig), &sig_len);
	}
	if (st != PSA_SUCCESS) {
		printk("PSA error %d\n", (int)st);
		return 1;
	}
	print_hex("public", public_key, public_len);
	print_hex("signature", sig, sig_len);

	printk("genuine:  %d\n",
	       (int)psa_verify_message(DEVICE_KEY_ID, ALG, message, sizeof(message) - 1, sig, sig_len));
	message[4] = '9';
	printk("tampered: %d\n",
	       (int)psa_verify_message(DEVICE_KEY_ID, ALG, message, sizeof(message) - 1, sig, sig_len));
	printk("export:   %d\n", (int)psa_export_key(DEVICE_KEY_ID, stolen, sizeof(stolen), &n));
	return 0;
}
