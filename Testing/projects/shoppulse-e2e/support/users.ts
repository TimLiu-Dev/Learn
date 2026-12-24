/** The demo users of ./gradlew dev in pulseorder-spring-boot. They exist on your own machine only. */
export const USERS = {
  ana: { username: "ana", password: "ana-pass" },
  bo: { username: "bo", password: "bo-pass" },
  admin: { username: "admin", password: "admin-pass" },
};

/** The saved browser storage of the signed-in admin, written by tests/admin/login.setup.ts. Never commit it. */
export const ADMIN_STATE = ".auth/admin.json";
