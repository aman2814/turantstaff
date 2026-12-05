const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const EMPLOYER_UID = "employer_101";
const WORKER_UID = "worker_202";
const OTHER_UID = "other_303";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(EMPLOYER_UID).get());
  await assertFails(unauthDb.collection("jobs").where("status", "==", "open").get());
  await assertFails(unauthDb.collection("applications").where("workerId", "==", WORKER_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(EMPLOYER_UID).set({
      uid: EMPLOYER_UID,
      phone: "+919876543210",
      name: "Ramesh",
      activeRole: "employer",
      area: "Wellesley Ganj",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Users collection: owner create/update succeeds; cross-user and immutable mutations fail", async () => {
  const empDb = testEnv.authenticatedContext(EMPLOYER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    empDb.collection("users").doc(EMPLOYER_UID).set({
      uid: EMPLOYER_UID,
      phone: "",
      name: "Ramesh Gupta",
      activeRole: "employer",
      area: "Wellesley Ganj",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Post-login 1-field Mobile / WhatsApp number update succeeds
  await assertSucceeds(
    empDb.collection("users").doc(EMPLOYER_UID).update({
      phone: "+919876543210",
      updatedAt: pastDate(1500),
    })
  );

  // Update location + switch activeRole cleanly
  await assertSucceeds(
    empDb.collection("users").doc(EMPLOYER_UID).update({
      activeRole: "worker",
      area: "Wellesley Ganj",
      locality: "Wellesley Ganj",
      latitude: 25.1460,
      longitude: 82.5690,
      updatedAt: pastDate(1000),
    })
  );

  // Reject out-of-bounds coordinates
  await assertFails(
    empDb.collection("users").doc(EMPLOYER_UID).update({
      latitude: 120.0,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(otherDb.collection("users").doc(EMPLOYER_UID).get());
  await assertFails(
    otherDb.collection("users").doc(EMPLOYER_UID).update({
      name: "Hacked",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    empDb.collection("users").doc(EMPLOYER_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Employer and worker profiles enforce ownership, location fields, and availableToday discovery", async () => {
  const empDb = testEnv.authenticatedContext(EMPLOYER_UID).firestore();
  const workerDb = testEnv.authenticatedContext(WORKER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const created = pastDate(10000);

  // Blank shopPhotoBase64 fails
  await assertFails(
    empDb.collection("employer_profiles").doc(EMPLOYER_UID).set({
      uid: EMPLOYER_UID,
      businessName: "Shree Ganesh Kirana",
      businessType: "Kirana Store",
      landmark: "Near Clock Tower",
      shopPhotoBase64: "",
      photoVerified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid shopPhotoBase64 + coordinates succeed
  await assertSucceeds(
    empDb.collection("employer_profiles").doc(EMPLOYER_UID).set({
      uid: EMPLOYER_UID,
      businessName: "Shree Ganesh Kirana",
      businessType: "Kirana Store",
      landmark: "Near Clock Tower",
      shopPhotoBase64: "data_base64_sample_jpeg",
      photoVerified: true,
      latitude: 25.1460,
      longitude: 82.5690,
      locality: "Wellesley Ganj",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Worker profile valid with displayName + location
  await assertSucceeds(
    workerDb.collection("worker_profiles").doc(WORKER_UID).set({
      uid: WORKER_UID,
      displayName: "Vikram Verma",
      skills: ["Packing", "Shop Helper"],
      expectedDailyPay: 550,
      expectedMonthlyPay: 12500,
      idVerified: true,
      reliabilityScore: 4.9,
      availableToday: true,
      latitude: 25.1415,
      longitude: 82.5625,
      locality: "Teliyaganj",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Private unavailable worker profile cannot be read by another user
  await assertSucceeds(
    otherDb.collection("worker_profiles").doc(OTHER_UID).set({
      uid: OTHER_UID,
      displayName: "Offline Worker",
      skills: ["Delivery"],
      expectedDailyPay: 500,
      expectedMonthlyPay: 12000,
      idVerified: true,
      reliabilityScore: 4.8,
      availableToday: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Employer aligned query for availableToday == true succeeds; reading unavailable profile fails
  await assertSucceeds(empDb.collection("worker_profiles").where("availableToday", "==", true).get());
  await assertFails(empDb.collection("worker_profiles").doc(OTHER_UID).get());
  await assertFails(empDb.collection("worker_profiles").get());
  await assertFails(workerDb.collection("employer_profiles").doc(EMPLOYER_UID).get());
});

test("Jobs collection: shop photo required, aligned queries succeed, unfiltered list fails", async () => {
  const empDb = testEnv.authenticatedContext(EMPLOYER_UID).firestore();
  const workerDb = testEnv.authenticatedContext(WORKER_UID).firestore();
  const created = pastDate(10000);

  // Job without shop photo rejected
  await assertFails(
    empDb.collection("jobs").doc("job_no_photo").set({
      employerId: EMPLOYER_UID,
      employerPhone: "+919876543210",
      businessName: "Shree Ganesh Kirana",
      shopPhotoBase64: "",
      title: "Shop Helper",
      hireType: "one_day",
      payAmount: 550,
      payUnit: "per_day",
      date: "Today",
      shiftTiming: "9 AM - 6 PM",
      landmark: "Wellesley Ganj",
      distanceKm: "0.8 km",
      spotsLeft: 1,
      status: "open",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid 1-day job (durationMonths omitted) + location fields succeeds
  await assertSucceeds(
    empDb.collection("jobs").doc("job_1").set({
      employerId: EMPLOYER_UID,
      employerPhone: "+919876543210",
      businessName: "Shree Ganesh Kirana",
      shopPhotoBase64: "base64_img_payload",
      title: "Shop Helper",
      hireType: "one_day",
      payAmount: 550,
      payUnit: "per_day",
      date: "Today",
      shiftTiming: "9 AM - 6 PM",
      landmark: "Wellesley Ganj",
      distanceKm: "0.8 km",
      latitude: 25.1460,
      longitude: 82.5690,
      locality: "Wellesley Ganj",
      spotsLeft: 1,
      status: "open",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid fixed_month job (with durationMonths, active status, createdAtMillis) succeeds
  await assertSucceeds(
    empDb.collection("jobs").doc("job_2").set({
      employerId: EMPLOYER_UID,
      employerPhone: "+919876543210",
      businessName: "Shree Ganesh Kirana",
      shopPhotoBase64: "base64_img_payload",
      title: "Counter Staff",
      hireType: "fixed_month",
      durationMonths: 2,
      payAmount: 13000,
      payUnit: "per_month",
      date: "Immediate",
      shiftTiming: "10 AM - 8 PM",
      landmark: "Wellesley Ganj",
      distanceKm: "1.1 km",
      spotsLeft: 2,
      status: "active",
      createdAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Worker open/active-jobs queries succeed; unfiltered query fails
  await assertSucceeds(workerDb.collection("jobs").where("status", "==", "open").get());
  await assertSucceeds(workerDb.collection("jobs").where("status", "in", ["open", "active"]).get());
  await assertSucceeds(empDb.collection("jobs").where("employerId", "==", EMPLOYER_UID).get());
  await assertFails(workerDb.collection("jobs").get());

  // Non-owner cannot modify job
  await assertFails(
    workerDb.collection("jobs").doc("job_1").update({
      status: "filled",
      updatedAt: pastDate(1000),
    })
  );
});

test("Applications collection: apply, ad-unlock, morning check-in, completion & terminal lock", async () => {
  const empDb = testEnv.authenticatedContext(EMPLOYER_UID).firestore();
  const workerDb = testEnv.authenticatedContext(WORKER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    empDb.collection("jobs").doc("job_1").set({
      employerId: EMPLOYER_UID,
      employerPhone: "+919876543210",
      businessName: "Shree Ganesh Kirana",
      shopPhotoBase64: "base64_img_payload",
      title: "Shop Helper",
      hireType: "one_day",
      payAmount: 550,
      payUnit: "per_day",
      date: "Today",
      shiftTiming: "9 AM - 6 PM",
      landmark: "Wellesley Ganj",
      distanceKm: "0.8 km",
      spotsLeft: 1,
      status: "open",
      createdAt: created,
      updatedAt: created,
    })
  );

  const appId = `job_1_${WORKER_UID}`;
  const validApp = {
    jobId: "job_1",
    jobTitle: "Shop Helper",
    employerId: EMPLOYER_UID,
    employerPhone: "+919876543210",
    businessName: "Shree Ganesh Kirana",
    workerId: WORKER_UID,
    workerName: "Vikram Verma",
    workerPhone: "+919811223344",
    workerSkills: ["Packing", "Shop Helper"],
    workerVerified: true,
    workerRating: 4.9,
    workerDistanceKm: "0.9 km",
    payAmount: 550,
    payUnit: "per_day",
    hireType: "one_day",
    date: "Today",
    shiftTiming: "9 AM - 6 PM",
    landmark: "Wellesley Ganj",
    status: "applied",
    contactUnlocked: false,
    createdAt: created,
    updatedAt: created,
  };

  // Worker can safely check non-existent jobId_workerId before applying; other users cannot probe it
  await assertSucceeds(workerDb.collection("applications").doc(appId).get());
  await assertFails(otherDb.collection("applications").doc(appId).get());

  // Worker cannot self-unlock contact on create
  await assertFails(
    workerDb.collection("applications").doc(appId).set({
      ...validApp,
      contactUnlocked: true,
      status: "accepted",
    })
  );

  // Worker cannot create application with arbitrary doc ID (must be jobId_workerId)
  await assertFails(
    workerDb.collection("applications").doc("random_custom_id").set(validApp)
  );

  // Valid worker apply succeeds
  await assertSucceeds(workerDb.collection("applications").doc(appId).set(validApp));

  // Duplicate overwrite via .set() on same jobId_workerId is denied
  await assertFails(workerDb.collection("applications").doc(appId).set(validApp));

  // Aligned queries succeed; unfiltered fails
  await assertSucceeds(workerDb.collection("applications").where("workerId", "==", WORKER_UID).get());
  await assertSucceeds(empDb.collection("applications").where("employerId", "==", EMPLOYER_UID).get());
  await assertFails(otherDb.collection("applications").doc(appId).get());
  await assertFails(workerDb.collection("applications").get());

  // Worker cannot unlock contact themselves
  await assertFails(
    workerDb.collection("applications").doc(appId).update({
      contactUnlocked: true,
      status: "accepted",
      updatedAt: pastDate(1000),
    })
  );

  // Employer unlocks contact after Rewarded Ad
  await assertSucceeds(
    empDb.collection("applications").doc(appId).update({
      contactUnlocked: true,
      status: "accepted",
      updatedAt: pastDate(1000),
    })
  );

  // Worker confirms 2-hr morning check-in
  await assertSucceeds(
    workerDb.collection("applications").doc(appId).update({
      status: "confirmed_morning",
      updatedAt: pastDate(500),
    })
  );

  // Employer marks shift completed
  await assertSucceeds(
    empDb.collection("applications").doc(appId).update({
      status: "completed",
      updatedAt: pastDate(200),
    })
  );

  // Terminal state lock: no updates allowed once completed
  await assertFails(
    empDb.collection("applications").doc(appId).update({
      status: "accepted",
      updatedAt: pastDate(100),
    })
  );
});
