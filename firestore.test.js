const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_natalia";
const ADMIN_EMAIL = "nataliadejesus20001@gmail.com";
const USER_UID = "user_lucas";
const OTHER_UID = "user_maria";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAppPayload(createdBy, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    title: "Aurora Finanças",
    developer: "Aurora Lab",
    packageName: "com.aurora.financas",
    category: "FINANCAS",
    shortDescription: "Controle seus gastos mensais com clareza.",
    description: "App completo para organizar orçamento e metas.",
    version: "1.0.0",
    sizeMb: 24.5,
    minAndroid: "8.0+",
    ageRating: "L",
    downloadUrl: "https://github.com",
    iconUrl: "",
    iconColorHex: 0xff006b58,
    iconKey: "finance",
    featured: true,
    editorChoice: true,
    published: true,
    priceText: "Grátis",
    downloadsCount: 10,
    ratingAvg: 4.5,
    reviewsCount: 2,
    tags: ["finanças", "metas"],
    whatsNew: "Lançamento inicial",
    createdBy,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users can browse published apps but cannot read drafts or write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("apps").doc("pub-1").set(validAppPayload(ADMIN_UID, { published: true }));
    await db.collection("apps").doc("draft-1").set(validAppPayload(ADMIN_UID, { published: false }));
  });
  const db = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(db.collection("apps").where("published", "==", true).get());
  await assertFails(db.collection("apps").doc("draft-1").get());
  await assertFails(db.collection("apps").doc("app-1").set(validAppPayload(ADMIN_UID)));
});

test("Verified store owner admin can create, update, and delete apps", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(adminDb.collection("apps").doc("aurora-1").set(validAppPayload(ADMIN_UID)));
  await assertSucceeds(adminDb.collection("apps").get());
  await assertSucceeds(
    adminDb.collection("apps").doc("aurora-1").update({
      title: "Aurora Finanças Pro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(adminDb.collection("apps").doc("aurora-1").delete());
});

test("Unverified email spoofing as admin is denied", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertFails(spoofDb.collection("apps").doc("spoof-app").set(validAppPayload("spoof_uid")));
});

test("Regular user can only query published apps and increment downloadsCount by 1", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("apps").doc("pub-app").set(validAppPayload(ADMIN_UID, { published: true, downloadsCount: 5 }));
    await db.collection("apps").doc("draft-app").set(validAppPayload(ADMIN_UID, { published: false }));
  });

  const userDb = testEnv.authenticatedContext(USER_UID, { email: "lucas@example.com", email_verified: true }).firestore();

  // Query aligned with rules
  await assertSucceeds(userDb.collection("apps").where("published", "==", true).get());
  // Unfiltered list denied for non-admin
  await assertFails(userDb.collection("apps").get());
  // Cannot read draft app
  await assertFails(userDb.collection("apps").doc("draft-app").get());
  // Cannot edit title
  await assertFails(userDb.collection("apps").doc("pub-app").update({ title: "Hacked", updatedAt: new Date(Date.now() - 500) }));
  // Can increment downloadsCount by exactly 1
  await assertSucceeds(
    userDb.collection("apps").doc("pub-app").update({
      downloadsCount: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cannot jump downloadsCount by 100
  await assertFails(
    userDb.collection("apps").doc("pub-app").update({
      downloadsCount: 106,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Reviews allow one per user and isolate updates/deletes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("apps").doc("pub-app").set(validAppPayload(ADMIN_UID));
  });

  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    userDb.collection("apps").doc("pub-app").collection("reviews").doc(USER_UID).set({
      appId: "pub-app",
      authorId: USER_UID,
      authorName: "Lucas",
      authorPhotoUrl: "",
      rating: 5,
      comment: "Excelente app!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Another user cannot overwrite Lucas's review
  await assertFails(
    otherDb.collection("apps").doc("pub-app").collection("reviews").doc(USER_UID).update({
      rating: 1,
      comment: "Fake edit",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User library is strictly private per user", async () => {
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    userDb.collection("users").doc(USER_UID).collection("library").doc("pub-app").set({
      appId: "pub-app",
      appTitle: "Aurora Finanças",
      developer: "Aurora Lab",
      version: "1.0.0",
      sizeMb: 24.5,
      iconKey: "finance",
      iconColorHex: 0xff006b58,
      iconUrl: "",
      downloadUrl: "https://github.com",
      status: "BAIXADO",
      downloadedAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(userDb.collection("users").doc(USER_UID).collection("library").get());
  await assertFails(otherDb.collection("users").doc(USER_UID).collection("library").get());
});

test("Public store settings are readable by anyone and writable only by admin", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  const settingsPayload = {
    developerFeeText: "R$ 99,90",
    feeTitle: "Conta de Desenvolvedor Vitalícia",
    feeDescription: "Taxa única para publicar apps na Nexo Store.",
    paymentInstructions: "Pix: loja@exemplo.com",
    updatedAt: now,
  };

  await assertSucceeds(adminDb.collection("settings").doc("store").set(settingsPayload));
  await assertSucceeds(anonDb.collection("settings").doc("store").get());
  await assertFails(userDb.collection("settings").doc("store").set(settingsPayload));
});

test("Developer cannot self-activate lifetime license; only admin can approve", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const devDb = testEnv.authenticatedContext(USER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const devRequest = {
    userId: USER_UID,
    studioName: "Lucas Dev Studio",
    contactEmail: "lucas@dev.com",
    paymentRef: "PIX-E2E-123456",
    feeText: "R$ 99,90",
    status: "AGUARDANDO_APROVACAO",
    createdAt: now,
    updatedAt: now,
  };

  // Self-activation denied
  await assertFails(devDb.collection("developer_accounts").doc(USER_UID).set({ ...devRequest, status: "ATIVO" }));
  // Request in AGUARDANDO_APROVACAO allowed
  await assertSucceeds(devDb.collection("developer_accounts").doc(USER_UID).set(devRequest));
  // Dev cannot flip own status to ATIVO
  await assertFails(
    devDb.collection("developer_accounts").doc(USER_UID).update({
      status: "ATIVO",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Admin can activate lifetime license
  await assertSucceeds(
    adminDb.collection("developer_accounts").doc(USER_UID).update({
      status: "ATIVO",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Active developer can submit pending unpublished apps only", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("developer_accounts").doc(USER_UID).set({
      userId: USER_UID,
      studioName: "Lucas Dev Studio",
      contactEmail: "lucas@dev.com",
      paymentRef: "PIX-E2E-123456",
      feeText: "R$ 99,90",
      status: "ATIVO",
      createdAt: now,
      updatedAt: now,
    });
  });

  const devDb = testEnv.authenticatedContext(USER_UID).firestore();
  const pendingPayload = validAppPayload(USER_UID, {
    published: false,
    featured: false,
    editorChoice: false,
    downloadsCount: 0,
    approvalStatus: "PENDENTE",
  });

  // Cannot bypass moderation by publishing directly
  await assertFails(devDb.collection("apps").doc("dev-app-bad").set({ ...pendingPayload, published: true }));
  // Allowed as unpublished pending review
  await assertSucceeds(devDb.collection("apps").doc("dev-app-ok").set(pendingPayload));
});

test("Wishlist is strictly private per user", async () => {
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    userDb.collection("users").doc(USER_UID).collection("wishlist").doc("pub-app").set({
      appId: "pub-app",
      appTitle: "Aurora Finanças",
      developer: "Aurora Lab",
      category: "FINANCAS",
      iconKey: "finance",
      iconColorHex: 0xff01875f,
      iconUrl: "",
      priceText: "Grátis",
      addedAt: now,
    })
  );
  await assertFails(otherDb.collection("users").doc(USER_UID).collection("wishlist").get());
});

test("Signed-in user can create app report but only admin can read or delete reports", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    userDb.collection("reports").doc("rep-1").set({
      appId: "pub-app",
      appTitle: "App Suspeito",
      reporterId: USER_UID,
      reporterEmail: "lucas@example.com",
      reason: "Conteúdo impróprio",
      details: "Descrição enganosa.",
      status: "ABERTA",
      createdAt: now,
    })
  );
  await assertFails(userDb.collection("reports").get());
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(adminDb.collection("reports").doc("rep-1").update({ status: "RESOLVIDA" }));
  await assertSucceeds(adminDb.collection("reports").doc("rep-1").delete());
});


