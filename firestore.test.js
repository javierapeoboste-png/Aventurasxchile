const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_chile_01";
const BOB_UID = "bob_chile_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("community_posts").where("visibility", "==", "public").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Intruso",
      points: 0,
      level: "Explorador Inicial",
      remindersEnabled: true,
      offersEnabled: true,
      communityAlertsEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update TravelerProfile; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Javiera Viajera",
      city: "Santiago",
      preferredTourismTypes: ["Naturaleza", "Cultura"],
      points: 100,
      level: "Explorador Inicial",
      remindersEnabled: true,
      offersEnabled: true,
      communityAlertsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Valdivia",
      points: 200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hackeado",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create, update, list, and delete TripPlan, Stamp, Memory, and Notification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_atacama_1").set({
      userId: ALICE_UID,
      destination: "San Pedro de Atacama",
      region: "Norte Grande",
      startDate: "2027-01-10",
      endDate: "2027-01-13",
      daysCount: 3,
      travelersCount: 2,
      budgetClp: 450000,
      tourismType: "Aventura y Astronomía",
      preferences: "Geysers del Tatio y Valle de la Luna",
      summary: "Ruta de 3 días por el desierto más árido del mundo.",
      recommendedHotels: ["Hotel Cumbres Atacama"],
      recommendedRestaurants: ["Adobe Restaurante"],
      days: [
        {
          dayNumber: 1,
          title: "Valle de la Luna",
          estimatedDuration: "5 horas",
          activities: ["Mirador Piedra del Coyote", "Atardecer en Duna Mayor"],
          tips: "Llevar hidratación y cortaviento",
        },
      ],
      estimatedTotalTime: "16 horas de recorridos",
      favorite: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_atacama_1").update({
      favorite: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stamps").doc("stamp_1").set({
      userId: ALICE_UID,
      destinationId: "atacama",
      destinationName: "San Pedro de Atacama",
      region: "Norte Grande",
      badgeTitle: "Guardián del Desierto",
      pointsAwarded: 150,
      unlockedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stamps").doc("stamp_1").set({
      userId: ALICE_UID,
      destinationId: "atacama",
      destinationName: "San Pedro de Atacama",
      region: "Norte Grande",
      badgeTitle: "Guardián del Desierto",
      pointsAwarded: 150,
      unlockedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      destinationName: "Torres del Paine",
      title: "Amanecer en Cuernos",
      caption: "Lago Pehoé color turquesa intenso.",
      travelDate: "2026-11-20",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "Recordatorio de viaje",
      message: "Tu aventura a San Pedro de Atacama inicia pronto.",
      category: "REMINDER",
      readFlag: false,
      scheduledLabel: "En 3 días",
      createdAt: now,
    })
  );

  // Cross-user subcollection denial
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("trips").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").get()
  );
});

test("Community posts allow public filtered query, owner edit/delete, and peer helpful toggle", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_chiloe_1").set({
      authorId: ALICE_UID,
      authorName: "Javiera",
      destinationName: "Castro, Chiloé",
      region: "Sur y Lagos",
      title: "Palafitos y curanto inolvidable",
      experienceText: "Recorrimos la costanera de Castro y probamos curanto al hoyo.",
      recommendationTip: "Visitar la feria artesanal antes de las 13:00.",
      rating: 5,
      helpfulCount: 0,
      likedByUids: [],
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds
  await assertSucceeds(
    bobDb.collection("community_posts").where("visibility", "==", "public").get()
  );

  // Unfiltered query rejected
  await assertFails(bobDb.collection("community_posts").get());

  // Peer helpful toggle succeeds
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_chiloe_1").update({
      helpfulCount: 1,
      likedByUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Peer cannot hijack title or delete
  await assertFails(
    bobDb.collection("community_posts").doc("post_chiloe_1").update({
      title: "Editado por otro",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("post_chiloe_1").delete()
  );

  // Owner can delete
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_chiloe_1").delete()
  );
});
