const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require('@firebase/rules-unit-testing');
const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');

const PROJECT_ID = process.env.GCP_PROJECT || 'demo-no-project';
const ALICE_UID = 'userA';
const BOB_UID = 'userB';

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085'
).split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync('./firestore.rules', 'utf8');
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

function nowPast(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test('unauthenticated user is denied on all user subcollections', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/personalAccounts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/personalEntries`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/personalAccounts/acc1`).set({
      name: 'Hack',
      accountType: 'CASH',
      openingBalanceToman: 0,
      isDefault: false,
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test('owner can create & update CraftsmanSettings with rateSourceMode & autoCalcGoalDays', async () => {
  const db = testEnv.authenticatedContext(ALICE_UID, { email: 'a@example.com' }).firestore();
  const ref = db.doc(`users/${ALICE_UID}/settings/profile`);
  const created = nowPast(10000);

  await assertSucceeds(
    ref.set({
      languageCode: 'fa',
      selectedThemeId: 'slate_terracotta',
      appLockEnabled: true,
      biometricEnabled: true,
      autoLiveRateEnabled: true,
      rateSourceMode: 'TGJU',
      appUsername: 'admin',
      appPasswordHash: 'sha256:abcdef123456',
      defaultDailyWageLira: 1200,
      defaultDailyWageToman: 3000000,
      liraRateToman: 2500,
      savingsGoalLira: 90000,
      targetCycleDays: 75,
      autoCalcGoalDays: true,
      cycleStartDateIso: '2026-12-01',
      goalMetricMode: 'BALANCE',
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    ref.update({
      rateSourceMode: 'ALANCHAND',
      autoCalcGoalDays: false,
      updatedAt: nowPast(1000),
    })
  );

  // Immutable createdAt and invalid enum rejected
  await assertFails(
    ref.update({
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    ref.update({
      rateSourceMode: 'UNKNOWN',
      updatedAt: nowPast(1000),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: 'b@example.com' }).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/settings/profile`).get());
});

test('owner can CRUD PersonalFinanceEntry and PersonalPurchaseGoal, non-owner denied', async () => {
  const dbA = testEnv.authenticatedContext(ALICE_UID, { email: 'a@example.com' }).firestore();
  const entryRef = dbA.doc(`users/${ALICE_UID}/personalEntries/entry1`);
  const goalRef = dbA.doc(`users/${ALICE_UID}/personalGoals/goal1`);
  const created = nowPast(10000);

  await assertSucceeds(
    entryRef.set({
      entryType: 'EXPENSE',
      title: 'خوراک هفتگی',
      category: 'FOOD',
      amountToman: 2500000,
      amountLira: 1000,
      dateIso: '2026-12-17',
      jalaliDateStr: '1405/09/26',
      settled: false,
      note: 'خرید منزل',
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    entryRef.update({
      settled: true,
      updatedAt: nowPast(1000),
    })
  );

  await assertSucceeds(
    goalRef.set({
      title: 'خرید یخچال',
      targetToman: 65000000,
      savedToman: 12000000,
      priority: 'HIGH',
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    goalRef.update({
      targetToman: 0,
      updatedAt: nowPast(1000),
    })
  );

  const dbB = testEnv.authenticatedContext(BOB_UID, { email: 'b@example.com' }).firestore();
  await assertFails(dbB.doc(`users/${ALICE_UID}/personalEntries/entry1`).get());
  await assertFails(dbB.doc(`users/${ALICE_UID}/personalGoals/goal1`).delete());

  await assertSucceeds(entryRef.delete());
  await assertSucceeds(goalRef.delete());
});

test('owner can CRUD aiMemory and aiMessages, invalid enum/non-owner denied', async () => {
  const dbA = testEnv.authenticatedContext(ALICE_UID, { email: 'a@example.com' }).firestore();
  const memRef = dbA.doc(`users/${ALICE_UID}/aiMemory/mem1`);
  const msgRef = dbA.doc(`users/${ALICE_UID}/aiMessages/msg1`);
  const created = nowPast(10000);

  await assertSucceeds(
    memRef.set({
      category: 'TAUGHT_RULE',
      title: 'سبک پاسخ',
      content: 'همیشه کوتاه و با آمار دقیق جواب بده',
      source: 'USER_TAUGHT',
      pinned: true,
      clientTimeMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    memRef.update({
      pinned: false,
      updatedAt: nowPast(1000),
    })
  );

  await assertFails(
    memRef.update({
      category: 'INVALID_CAT',
      updatedAt: nowPast(1000),
    })
  );

  await assertSucceeds(
    msgRef.set({
      role: 'USER',
      mode: 'IRANIAN_LAWYER',
      text: 'قرارداد پیمانکاری کاشی‌کاری باید چه بندهایی داشته باشد؟',
      status: 'PENDING_OFFLINE',
      clientTimeMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    msgRef.update({
      status: 'SYNCED',
      updatedAt: nowPast(1000),
    })
  );

  const dbB = testEnv.authenticatedContext(BOB_UID, { email: 'b@example.com' }).firestore();
  await assertFails(dbB.doc(`users/${ALICE_UID}/aiMemory/mem1`).get());
  await assertFails(dbB.doc(`users/${ALICE_UID}/aiMessages/msg1`).delete());

  await assertSucceeds(memRef.delete());
  await assertSucceeds(msgRef.delete());
});

test('owner can CRUD personalAccounts and commercial personalEntries with transfer/cheque fields', async () => {
  const dbA = testEnv.authenticatedContext(ALICE_UID, { email: 'a@example.com' }).firestore();
  const accRef = dbA.doc(`users/${ALICE_UID}/personalAccounts/acc1`);
  const transferRef = dbA.doc(`users/${ALICE_UID}/personalEntries/tx1`);
  const created = nowPast(10000);

  await assertSucceeds(
    accRef.set({
      name: 'کارت بانک ملت',
      accountType: 'BANK',
      openingBalanceToman: 5000000,
      bankName: 'ملت',
      cardLast4: '1234',
      isDefault: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    transferRef.set({
      entryType: 'TRANSFER',
      title: 'انتقال به صندوق نقد',
      category: 'INVENTORY',
      amountToman: 1200000,
      amountLira: 480,
      dateIso: '2026-12-17',
      jalaliDateStr: '1405/09/26',
      settled: false,
      accountId: 'acc1',
      toAccountId: 'acc2',
      paymentInstrument: 'CHEQUE',
      referenceNo: 'SAYYAD-9911',
      dueDateIso: '2026-12-25',
      jalaliDueDateStr: '1405/10/04',
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    transferRef.update({
      settled: true,
      dueDateIso: '',
      jalaliDueDateStr: '',
      updatedAt: nowPast(1000),
    })
  );

  // List queries allowed for owner
  await assertSucceeds(dbA.collection(`users/${ALICE_UID}/personalAccounts`).get());
  await assertSucceeds(dbA.collection(`users/${ALICE_UID}/personalEntries`).get());

  // Tampered future timestamp rejected
  await assertFails(
    dbA.doc(`users/${ALICE_UID}/personalAccounts/futureAcc`).set({
      name: 'Future',
      accountType: 'CASH',
      openingBalanceToman: 100,
      isDefault: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  const dbB = testEnv.authenticatedContext(BOB_UID, { email: 'b@example.com' }).firestore();
  await assertFails(dbB.doc(`users/${ALICE_UID}/personalAccounts/acc1`).get());
  await assertFails(
    dbA.doc(`users/${ALICE_UID}/personalAccounts/badAcc`).set({
      name: 'Bad',
      accountType: 'CRYPTO',
      openingBalanceToman: 0,
      isDefault: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(transferRef.delete());
  await assertSucceeds(accRef.delete());
});

test('owner can CRUD aiTrainingPairs, vpnProfiles, and kafinetOrders while non-owner & invalid payloads are denied', async () => {
  const dbA = testEnv.authenticatedContext(ALICE_UID, { email: 'a@example.com' }).firestore();
  const dbB = testEnv.authenticatedContext(BOB_UID, { email: 'b@example.com' }).firestore();
  const created = nowPast(10000);

  // 1. aiTrainingPairs
  const pairRef = dbA.doc(`users/${ALICE_UID}/aiTrainingPairs/pair1`);
  await assertSucceeds(
    pairRef.set({
      category: 'TAUGHT_RULE',
      userPrompt: 'نحوه محاسبه متراژ چیست؟',
      idealResponse: 'ابتدا طول در عرض را حساب کن و ۵٪ پرت مصالح اضافه کن.',
      ruleNote: 'فرمول استاندارد کارگاه',
      weight: 5,
      feedbackScore: 1,
      active: true,
      clientTimeMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(pairRef.update({ feedbackScore: -1, updatedAt: nowPast(1000) }));
  await assertFails(pairRef.update({ weight: 9, updatedAt: nowPast(1000) }));
  await assertFails(dbB.doc(`users/${ALICE_UID}/aiTrainingPairs/pair1`).get());

  // 2. vpnProfiles
  const vpnRef = dbA.doc(`users/${ALICE_UID}/vpnProfiles/vpn1`);
  await assertSucceeds(
    vpnRef.set({
      name: 'DE-Reality-01',
      protocol: 'VLESS',
      host: 'de.example.org',
      port: 443,
      rawUri: 'vless://1111@de.example.org:443#DE',
      engineType: 'XRAY_REALITY',
      sni: 'de.example.org',
      country: 'DE',
      latencyMs: 65,
      isHealthy: true,
      source: 'STUDIO',
      clientTimeMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(vpnRef.update({ latencyMs: 42, isHealthy: true, updatedAt: nowPast(1000) }));
  await assertFails(vpnRef.update({ protocol: 'PPTP', updatedAt: nowPast(1000) }));
  await assertFails(dbB.doc(`users/${ALICE_UID}/vpnProfiles/vpn1`).delete());

  // 3. kafinetOrders (both mobile edit & web admin status/reply update)
  const orderRef = dbA.doc(`users/${ALICE_UID}/kafinetOrders/ord1`);
  await assertSucceeds(
    orderRef.set({
      serviceId: 'sana_register',
      serviceTitle: 'ثبت‌نام سامانه ثنا',
      category: 'JUDICIAL',
      applicantName: 'علی رضایی',
      nationalCodeOrRef: '0012345678',
      phone: '09120000000',
      description: 'احراز هویت ثنا',
      attachmentName: 'card.jpg',
      attachmentMime: 'image/jpeg',
      feeToman: 95000,
      status: 'PENDING',
      adminReply: '',
      jalaliDateStr: '1405/09/27',
      clientTimeMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    orderRef.update({
      status: 'COMPLETED',
      adminReply: 'کد رهگیری ثنا صادر شد: 984512',
      updatedAt: nowPast(1000),
    })
  );
  await assertFails(orderRef.update({ status: 'HACKED', updatedAt: nowPast(1000) }));
  await assertFails(dbB.doc(`users/${ALICE_UID}/kafinetOrders/ord1`).get());

  await assertSucceeds(pairRef.delete());
  await assertSucceeds(vpnRef.delete());
  await assertSucceeds(orderRef.delete());
});

