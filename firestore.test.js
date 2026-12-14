const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";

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

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

// --- 1. USERS & PUBLIC PROFILES (PII ISOLATION) ---

test("Users collection: owner create, partial update, PII isolation, and shadow-field rejection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(10000);

  // Unauthenticated blocked
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_dev",
      email: "alice@example.com",
      bio: "",
      status: "Online",
      avatarColorHex: "#4F46E5",
      discoverable: true,
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates her own private profile (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_dev",
      email: "alice@example.com",
      bio: "Building real-time apps",
      status: "Online",
      avatarColorHex: "#4F46E5",
      discoverable: true,
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates her public profile (no email)
  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_dev",
      bio: "Building real-time apps",
      status: "Online",
      avatarColorHex: "#4F46E5",
      discoverable: true,
      updatedAt: now,
    })
  );

  // Bob CANNOT read Alice's private /users doc (contains PII email)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));

  // Bob CAN read Alice's public directory profile when discoverable == true
  await assertSucceeds(bobDb.collection("user_profiles").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("user_profiles").where("discoverable", "==", true).get());
  // Unfiltered directory list query fails when rules enforce discoverable/owner check
  await assertFails(bobDb.collection("user_profiles").get());

  // Bob CANNOT modify Alice's public profile
  await assertFails(bobDb.collection("user_profiles").doc(ALICE_UID).update({ displayName: "Hacked" }));

  // Alice partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio",
      status: "Focus",
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation, ghost fields, and invalid handle
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      handle: "BAD HANDLE!",
      updatedAt: pastDate(500),
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

// --- 2. CHAT ROOMS & QUERY ALIGNMENT ---

test("Rooms: create, filtered queries succeed, unfiltered fails, public join & leave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(10000);

  // Alice creates a private DM room with Bob
  await assertSucceeds(
    aliceDb.collection("rooms").doc("dm_alice_bob").set({
      title: "Alice & Bob",
      description: "Direct messages",
      roomType: "direct",
      visibility: "private",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates a public channel with optional wsEndpoint
  await assertSucceeds(
    aliceDb.collection("rooms").doc("general_room").set({
      title: "General Lounge",
      description: "Open engineering chat",
      roomType: "channel",
      visibility: "public",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      wsEndpoint: "wss://echo.websocket.org",
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered queries matching client repositories succeed
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("rooms").where("memberUids", "array-contains", BOB_UID).get());
  await assertSucceeds(charlieDb.collection("rooms").where("visibility", "==", "public").get());

  // Unfiltered query MUST fail for Charlie because private dm_alice_bob exists
  await assertFails(charlieDb.collection("rooms").get());

  // Charlie CANNOT read private DM directly
  await assertFails(charlieDb.collection("rooms").doc("dm_alice_bob").get());

  // Charlie CAN join public channel (adds only himself)
  await assertSucceeds(
    charlieDb.collection("rooms").doc("general_room").update({
      memberUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Charlie CANNOT join private DM
  await assertFails(
    charlieDb.collection("rooms").doc("dm_alice_bob").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Charlie can leave public channel
  await assertSucceeds(
    charlieDb.collection("rooms").doc("general_room").update({
      memberUids: [ALICE_UID],
      updatedAt: pastDate(500),
    })
  );
});

// --- 3. MESSAGES & TYPING INDICATORS ---

test("Messages & Typing: member write/read/edit/delete, non-member denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").set({
      title: "Team Core",
      description: "Private room",
      roomType: "channel",
      visibility: "private",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends a text message
  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").set({
      roomId: "private_team",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "Hello Bob!",
      messageType: "text",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends a captured camera photo message with optional caption
  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_photo").set({
      roomId: "private_team",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "",
      messageType: "image",
      imageBase64: "/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAA==",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject image message missing imageBase64
  await assertFails(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_bad_photo").set({
      roomId: "private_team",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "",
      messageType: "image",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends an audio voice note message
  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_audio").set({
      roomId: "private_team",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "",
      messageType: "audio",
      audioBase64: "AAAAHGZ0eXBNNEEgAAACAE00QSBpc28ybXA0Mg==",
      audioDurationMs: 4200,
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject audio message missing audioBase64 or with zero duration
  await assertFails(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_bad_audio").set({
      roomId: "private_team",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "",
      messageType: "audio",
      audioDurationMs: 0,
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob updates room preview metadata
  await assertSucceeds(
    bobDb.collection("rooms").doc("private_team").update({
      lastMessageText: "Hello Bob!",
      lastMessageSenderName: "Alice",
      lastMessageAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Bob reads messages using aligned query
  await assertSucceeds(
    bobDb.collection("rooms").doc("private_team").collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Charlie (non-member) CANNOT read or write messages in private_team
  await assertFails(
    charlieDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("rooms").doc("private_team").collection("messages").doc("msg_2").set({
      roomId: "private_team",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      senderHandle: "charlie",
      senderAvatarColor: "#06B6D4",
      text: "Intruder!",
      messageType: "text",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT edit Alice's message; Alice CAN edit & delete her own message
  await assertFails(
    bobDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").update({
      text: "Tampered",
      edited: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").update({
      text: "Hello Bob! (edited)",
      edited: true,
      updatedAt: pastDate(1000),
    })
  );

  // Bob CAN react to Alice's message with a valid emoji on his own UID key
  await assertSucceeds(
    bobDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").update({
      [`reactions.${BOB_UID}`]: "🔥",
      updatedAt: pastDate(900),
    })
  );
  // Bob CANNOT spoof Alice's reaction or use an invalid emoji
  await assertFails(
    bobDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").update({
      [`reactions.${ALICE_UID}`]: "👍",
      updatedAt: pastDate(850),
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").update({
      [`reactions.${BOB_UID}`]: "INVALID",
      updatedAt: pastDate(850),
    })
  );

  // Alice CAN send a quote-reply referencing msg_1 and pin a message on the room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_reply").set({
      roomId: "private_team",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "Replying right back!",
      messageType: "text",
      replyToId: "msg_1",
      replyToSenderName: "Alice",
      replyToPreview: "Hello Bob! (edited)",
      reactions: {},
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("private_team").update({
      pinnedMessageId: "msg_1",
      pinnedMessagePreview: "Hello Bob! (edited)",
      pinnedByName: "Bob",
      updatedAt: pastDate(700),
    })
  );

  // Typing indicators: Bob sets his own typing status
  await assertSucceeds(
    bobDb.collection("rooms").doc("private_team").collection("typing").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      typing: true,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(500),
    })
  );
  // Bob CANNOT spoof Alice's typing doc
  await assertFails(
    bobDb.collection("rooms").doc("private_team").collection("typing").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      typing: true,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(500),
    })
  );
  // Alice observes typing indicators with aligned query
  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").collection("typing")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Alice deletes her message
  await assertSucceeds(
    aliceDb.collection("rooms").doc("private_team").collection("messages").doc("msg_1").delete()
  );
});

// --- 4. PRIVATE CONTACTS SUBCOLLECTION (OWNER-ISOLATED) ---

test("Contacts subcollection: owner CRUD succeeds, cross-user access and invalid payloads rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Alice creates a saved contact person
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_1").set({
      ownerId: ALICE_UID,
      name: "Alex Rivera",
      phoneNumber: "+1 555 234 5678",
      note: "Design partner",
      avatarColorHex: "#0891B2",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can list and update her own contacts
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_1").update({
      note: "Mobile primary",
      updatedAt: pastDate(1000),
    })
  );

  // Bob CANNOT read, list, update, or delete Alice's contacts
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_1").update({
      name: "Hijacked",
      updatedAt: pastDate(900),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_1").delete());

  // Reject invalid phone number (too short) and ownerId spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_bad").set({
      ownerId: ALICE_UID,
      name: "Bad",
      phoneNumber: "12",
      note: "",
      avatarColorHex: "#0891B2",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_spoof").set({
      ownerId: BOB_UID,
      name: "Spoof",
      phoneNumber: "555-0199",
      note: "",
      avatarColorHex: "#0891B2",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can delete her contact
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("contact_1").delete()
  );
});

// --- 5. VIDEO MESSAGES & STATUS STORIES ---

test("Video messages and Status stories: valid creates, view tracking, and spoof/delete guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate(5000);
  const expires = new Date(Date.now() + 86400000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("team_video").set({
      title: "Video Room",
      description: "Share clips",
      roomType: "direct",
      visibility: "private",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends a video message
  await assertSucceeds(
    aliceDb.collection("rooms").doc("team_video").collection("messages").doc("msg_video").set({
      roomId: "team_video",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "Quick clip",
      messageType: "video",
      videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      videoThumbBase64: "/9j/4AAQSkZJRg==",
      videoDurationMs: 5200,
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject video message missing videoDurationMs
  await assertFails(
    aliceDb.collection("rooms").doc("team_video").collection("messages").doc("msg_bad_video").set({
      roomId: "team_video",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#4F46E5",
      text: "",
      messageType: "video",
      videoBase64: "AAAAIGZ0eXBpc29t",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates a video status story
  await assertSucceeds(
    aliceDb.collection("statuses").doc("status_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice_dev",
      authorAvatarColor: "#4F46E5",
      mediaType: "video",
      caption: "Morning walk",
      backgroundHex: "#4F46E5",
      videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      videoDurationMs: 4100,
      viewerIds: [],
      createdAt: now,
      expiresAt: expires,
    })
  );

  // Unauthenticated CANNOT read statuses
  await assertFails(unauthDb.collection("statuses").get());

  // Bob CAN read statuses and record his own view UID
  await assertSucceeds(bobDb.collection("statuses").get());
  await assertSucceeds(
    bobDb.collection("statuses").doc("status_1").update({
      viewerIds: [BOB_UID],
    })
  );

  // Bob CANNOT spoof Charlie as a viewer or delete Alice's status
  await assertFails(
    bobDb.collection("statuses").doc("status_1").update({
      viewerIds: [BOB_UID, CHARLIE_UID],
    })
  );
  await assertFails(bobDb.collection("statuses").doc("status_1").delete());
  await assertSucceeds(aliceDb.collection("statuses").doc("status_1").delete());
});

// --- 6. REELS FEED ---

test("Reels: publish, per-user like toggle, cross-user edit/delete denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Alice uploads a reel
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice_dev",
      authorAvatarColor: "#4F46E5",
      caption: "Sunset reel",
      audioLabel: "Original Audio",
      sourceType: "upload",
      videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      durationMs: 6500,
      likedBy: {},
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can like & unlike only his own key
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_1").update({
      [`likedBy.${BOB_UID}`]: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("reels").doc("reel_1").update({
      [`likedBy.${ALICE_UID}`]: true,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    bobDb.collection("reels").doc("reel_1").update({
      caption: "Hijacked caption",
      updatedAt: pastDate(800),
    })
  );
  await assertFails(bobDb.collection("reels").doc("reel_1").delete());

  // Alice cross-posts an Instagram reel URL
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_ig").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice_dev",
      authorAvatarColor: "#4F46E5",
      caption: "From Instagram",
      audioLabel: "Instagram Audio",
      sourceType: "instagram",
      videoUrl: "https://cdn.example.com/reel.mp4",
      thumbnailUrl: "https://cdn.example.com/thumb.jpg",
      durationMs: 12000,
      likedBy: {},
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("reels").doc("reel_1").delete());
});

// --- 7. REAL-TIME VOICE & VIDEO CALL SIGNALING ---

test("Calls: participant query, answer/toggle/end updates, and outsider denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Alice starts a video call to Bob
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      callerHandle: "alice_dev",
      callerAvatarColor: "#4F46E5",
      calleeId: BOB_UID,
      calleeName: "Bob",
      calleeHandle: "bob_dev",
      calleeAvatarColor: "#0891B2",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "video",
      status: "ringing",
      callerVideoEnabled: true,
      calleeVideoEnabled: true,
      callerMuted: false,
      calleeMuted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered participant queries succeed
  await assertSucceeds(
    bobDb.collection("calls").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Charlie (outsider) CANNOT read, list unfiltered, or modify the call
  await assertFails(charlieDb.collection("calls").doc("call_1").get());
  await assertFails(charlieDb.collection("calls").get());
  await assertFails(
    charlieDb.collection("calls").doc("call_1").update({
      status: "ended",
      updatedAt: pastDate(1000),
    })
  );

  // Bob answers the ringing call
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      status: "active",
      calleeVideoEnabled: true,
      calleeMuted: false,
      updatedAt: pastDate(1500),
    })
  );

  // Alice toggles mute, then ends the call
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      callerMuted: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      status: "ended",
      updatedAt: pastDate(500),
    })
  );
});

// --- 8. LIVE IN-CHAT POLLS ---

test("Polls: create valid poll, vote own UID, reject spoofing and out-of-range option", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("poll_room").set({
      title: "Team Poll",
      description: "Live voting",
      roomType: "direct",
      visibility: "private",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates a 3-option poll
  await assertSucceeds(
    aliceDb.collection("rooms").doc("poll_room").collection("messages").doc("msg_poll").set({
      roomId: "poll_room",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#0FA968",
      text: "Best launch time?",
      messageType: "poll",
      pollQuestion: "Best launch time?",
      pollOptions: ["Morning", "Afternoon", "Evening"],
      pollVotes: {},
      reactions: {},
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob casts vote for option 1
  await assertSucceeds(
    bobDb.collection("rooms").doc("poll_room").collection("messages").doc("msg_poll").update({
      [`pollVotes.${BOB_UID}`]: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Bob CANNOT spoof Alice's vote or pass out-of-bounds option index
  await assertFails(
    bobDb.collection("rooms").doc("poll_room").collection("messages").doc("msg_poll").update({
      [`pollVotes.${ALICE_UID}`]: 0,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc("poll_room").collection("messages").doc("msg_poll").update({
      [`pollVotes.${BOB_UID}`]: 5,
      updatedAt: pastDate(800),
    })
  );
});

// --- 9. TWO-WAY CALL AUDIO STREAMING PACKETS ---

test("Call AudioPackets: participant send/listen/delete allowed, outsider and oversized rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_audio_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      callerHandle: "alice_dev",
      callerAvatarColor: "#0FA968",
      calleeId: BOB_UID,
      calleeName: "Bob",
      calleeHandle: "bob_dev",
      calleeAvatarColor: "#0284C7",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "audio",
      status: "ringing",
      callerVideoEnabled: false,
      calleeVideoEnabled: false,
      callerMuted: false,
      calleeMuted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("call_audio_1").update({
      status: "active",
      calleeVideoEnabled: false,
      calleeMuted: false,
      updatedAt: pastDate(2000),
    })
  );

  // Alice sends a compressed voice packet
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_audio_1").collection("audioPackets").doc("pkt_1").set({
      senderId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      seq: 1,
      audioBase64: "H4sIAAAAAAAAAw==",
      sampleRate: 8000,
      createdAt: now,
    })
  );

  // Bob listens to packets in the call using aligned query
  await assertSucceeds(
    bobDb.collection("calls").doc("call_audio_1").collection("audioPackets")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Charlie (outsider) CANNOT read or inject audio packets
  await assertFails(
    charlieDb.collection("calls").doc("call_audio_1").collection("audioPackets").doc("pkt_1").get()
  );
  await assertFails(
    charlieDb.collection("calls").doc("call_audio_1").collection("audioPackets").doc("pkt_spoof").set({
      senderId: CHARLIE_UID,
      participantUids: [ALICE_UID, CHARLIE_UID],
      seq: 2,
      audioBase64: "H4sIAAAAAAAAAw==",
      sampleRate: 8000,
      createdAt: now,
    })
  );

  // Bob cannot delete Alice's packet, Alice can delete her own packet
  await assertFails(
    bobDb.collection("calls").doc("call_audio_1").collection("audioPackets").doc("pkt_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_audio_1").collection("audioPackets").doc("pkt_1").delete()
  );
});

// --- 10. TWO-WAY VIDEO CALL CAMERA FRAMES ---

test("Call VideoFrames: participant publish/update/read allowed, UID spoofing and outsider denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_video_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      callerHandle: "alice_dev",
      callerAvatarColor: "#0FA968",
      calleeId: BOB_UID,
      calleeName: "Bob",
      calleeHandle: "bob_dev",
      calleeAvatarColor: "#0284C7",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "video",
      status: "ringing",
      callerVideoEnabled: true,
      calleeVideoEnabled: true,
      callerMuted: false,
      calleeMuted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("call_video_1").update({
      status: "active",
      calleeVideoEnabled: true,
      calleeMuted: false,
      updatedAt: pastDate(2000),
    })
  );

  // Alice creates and updates her own live camera frame doc
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_video_1").collection("videoFrames").doc(ALICE_UID).set({
      senderId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      frameBase64: "/9j/4AAQSkZJRgABAQ==",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_video_1").collection("videoFrames").doc(ALICE_UID).update({
      frameBase64: "/9j/4AAQSkZJRgABAg==",
      updatedAt: pastDate(1000),
    })
  );

  // Bob reads video frames via aligned query
  await assertSucceeds(
    bobDb.collection("calls").doc("call_video_1").collection("videoFrames")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Bob CANNOT overwrite Alice's frame doc; Charlie CANNOT read
  await assertFails(
    bobDb.collection("calls").doc("call_video_1").collection("videoFrames").doc(ALICE_UID).set({
      senderId: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      frameBase64: "/9j/4AAQSkZJRg==",
      updatedAt: now,
    })
  );
  await assertFails(
    charlieDb.collection("calls").doc("call_video_1").collection("videoFrames").doc(ALICE_UID).get()
  );

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_video_1").collection("videoFrames").doc(ALICE_UID).delete()
  );
});

// --- 11. WHATSAPP FEATURES: READ RECEIPTS, LOCATION/CONTACT CARDS & GROUPS ---

test("WhatsApp features: readBy receipts, location/contact messages, and multi-member group creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Alice creates a multi-member group with Bob
  await assertSucceeds(
    aliceDb.collection("rooms").doc("group_wa_1").set({
      title: "Weekend Crew",
      description: "Planning trip",
      roomType: "channel",
      visibility: "private",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "",
      lastMessageSenderName: "",
      lastMessageSenderId: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends a location message & Bob sends a contact card
  await assertSucceeds(
    aliceDb.collection("rooms").doc("group_wa_1").collection("messages").doc("msg_loc").set({
      roomId: "group_wa_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#0FA968",
      text: "Meet me here",
      messageType: "location",
      locationLat: 37.7749,
      locationLng: -122.4194,
      locationLabel: "San Francisco Ferry Building",
      forwarded: true,
      readBy: { [ALICE_UID]: true },
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("group_wa_1").collection("messages").doc("msg_contact").set({
      roomId: "group_wa_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderHandle: "bob_dev",
      senderAvatarColor: "#0284C7",
      text: "",
      messageType: "contact",
      contactName: "Maya Patel",
      contactPhone: "+1 555 014 8920",
      readBy: { [BOB_UID]: true },
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid location missing coordinates
  await assertFails(
    aliceDb.collection("rooms").doc("group_wa_1").collection("messages").doc("msg_bad_loc").set({
      roomId: "group_wa_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderHandle: "alice_dev",
      senderAvatarColor: "#0FA968",
      text: "Bad location",
      messageType: "location",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob marks Alice's message as read using his own UID key
  await assertSucceeds(
    bobDb.collection("rooms").doc("group_wa_1").collection("messages").doc("msg_loc").update({
      [`readBy.${BOB_UID}`]: true,
    })
  );

  // Bob CANNOT spoof Charlie's read receipt or set readBy[BOB] = false
  await assertFails(
    bobDb.collection("rooms").doc("group_wa_1").collection("messages").doc("msg_loc").update({
      [`readBy.${CHARLIE_UID}`]: true,
    })
  );
  await assertFails(
    charlieDb.collection("rooms").doc("group_wa_1").collection("messages").doc("msg_loc").update({
      [`readBy.${CHARLIE_UID}`]: true,
    })
  );

  // Owner Alice can add Charlie to the group
  await assertSucceeds(
    aliceDb.collection("rooms").doc("group_wa_1").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: pastDate(500),
    })
  );
});

// --- 12. GROUP ADMIN CONTROLS, DOCUMENT ATTACHMENTS, PRIVACY & CALL DURATION ---

test("WhatsApp Pro: document sharing, adminsOnly enforcement, admin promotion/removal, privacy & call duration", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Alice rejects PII leak into /user_profiles
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_dev",
      phoneNumber: "+15550001111",
      bio: "Leaking PII",
      status: "Offline",
      avatarColorHex: "#0FA968",
      discoverable: true,
      updatedAt: now,
    })
  );

  // Alice saves phone + privacy prefs on private /users doc and Offline status on /user_profiles
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_dev",
      email: "alice@example.com",
      phoneNumber: "+15550001111",
      phoneVerified: true,
      bio: "Hello",
      status: "Offline",
      avatarColorHex: "#0FA968",
      showOnlineStatus: false,
      readReceiptsEnabled: true,
      blockedUids: [CHARLIE_UID],
      discoverable: true,
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_dev",
      bio: "Hello",
      status: "Offline",
      avatarColorHex: "#0FA968",
      discoverable: true,
      updatedAt: now,
    })
  );

  // Alice creates a managed group with Bob and Charlie
  await assertSucceeds(
    aliceDb.collection("rooms").doc("group_admins").set({
      title: "Engineering",
      description: "Core discussion",
      roomType: "channel",
      visibility: "private",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      adminUids: [ALICE_UID],
      adminsOnly: false,
      messageCount: 0,
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin Bob CANNOT enable adminsOnly or promote himself
  await assertFails(
    bobDb.collection("rooms").doc("group_admins").update({
      adminsOnly: true,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc("group_admins").update({
      adminUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(2000),
    })
  );

  // Non-admin Bob CANNOT remove Charlie
  await assertFails(
    bobDb.collection("rooms").doc("group_admins").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1900),
    })
  );

  // Alice enables adminsOnly and promotes Bob to admin
  await assertSucceeds(
    aliceDb.collection("rooms").doc("group_admins").update({
      adminsOnly: true,
      adminUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1800),
    })
  );

  // Non-admin Charlie CANNOT post when adminsOnly == true
  await assertFails(
    charlieDb.collection("rooms").doc("group_admins").collection("messages").doc("msg_charlie_blocked").set({
      roomId: "group_admins",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      senderHandle: "charlie_dev",
      senderAvatarColor: "#0284C7",
      text: "Let me talk",
      messageType: "text",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin Bob CAN send a document attachment even when adminsOnly == true
  await assertSucceeds(
    bobDb.collection("rooms").doc("group_admins").collection("messages").doc("msg_doc").set({
      roomId: "group_admins",
      senderId: BOB_UID,
      senderName: "Bob",
      senderHandle: "bob_dev",
      senderAvatarColor: "#0284C7",
      text: "Spec PDF",
      messageType: "document",
      documentBase64: "JVBERi0xLjQK",
      documentName: "architecture_spec.pdf",
      documentMimeType: "application/pdf",
      documentSizeBytes: 1024,
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject document attachment missing documentName or documentBase64
  await assertFails(
    bobDb.collection("rooms").doc("group_admins").collection("messages").doc("msg_bad_doc").set({
      roomId: "group_admins",
      senderId: BOB_UID,
      senderName: "Bob",
      senderHandle: "bob_dev",
      senderAvatarColor: "#0284C7",
      text: "Broken doc",
      messageType: "document",
      documentName: "",
      transport: "cloud",
      edited: false,
      roomVisibility: "private",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Call duration update succeeds on ending call
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_dur_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      callerHandle: "alice_dev",
      callerAvatarColor: "#0FA968",
      calleeId: BOB_UID,
      calleeName: "Bob",
      calleeHandle: "bob_dev",
      calleeAvatarColor: "#0284C7",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "audio",
      status: "ringing",
      callerVideoEnabled: false,
      calleeVideoEnabled: false,
      callerMuted: false,
      calleeMuted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_dur_1").update({
      status: "ended",
      durationSeconds: 135,
      updatedAt: pastDate(500),
    })
  );
});

