package com.findit.findit;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class FinditIntegrationTests {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void healthEndpointRespondsUpWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("findit-backend"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void corsPreflightAndPublicEndpointsAllowConfiguredOriginsAndRejectUntrusted() throws Exception {
        String allowedOrigin = "http://localhost:5173";

        mockMvc.perform(options("/api/auth/register")
                .header("Origin", allowedOrigin)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type,authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", allowedOrigin))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")));

        mockMvc.perform(get("/api/items/recent")
                .header("Origin", allowedOrigin))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", allowedOrigin));

        mockMvc.perform(get("/api/vibes")
                .header("Origin", allowedOrigin))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", allowedOrigin));

        mockMvc.perform(get("/api/canteen/spots")
                .header("Origin", allowedOrigin))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", allowedOrigin));

        mockMvc.perform(options("/api/auth/register")
                .header("Origin", "https://untrusted.example.com")
                .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void fullEndToEndWorkflowAndSecurityChecks() throws Exception {
        String finderEmail = "finder-" + System.nanoTime() + "@example.com";
        String ownerEmail = "owner-" + System.nanoTime() + "@example.com";
        String outsiderEmail = "outsider-" + System.nanoTime() + "@example.com";

        // 1. Register Finder & prevent duplicate email / password mismatch
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Alice Finder",
                      "email": "%s",
                      "password": "Password123!",
                      "confirmPassword": "MismatchPassword!"
                    }
                    """.formatted(finderEmail)))
                .andExpect(status().isBadRequest());

        MvcResult finderReg = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Alice Finder",
                      "email": "%s",
                      "password": "Password123!",
                      "confirmPassword": "Password123!"
                    }
                    """.formatted(finderEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andReturn();

        String finderToken = JsonPath.read(finderReg.getResponse().getContentAsString(), "$.accessToken");

        // Duplicate email check
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Alice Clone",
                      "email": "%s",
                      "password": "Password123!",
                      "confirmPassword": "Password123!"
                    }
                    """.formatted(finderEmail)))
                .andExpect(status().isConflict());

        // 2. Profile update, avatar upload validation (reject non-image, accept valid PNG), password change
        mockMvc.perform(put("/api/users/me")
                .header("Authorization", "Bearer " + finderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fullName": "Alice Finder Updated", "phoneNumber": "+1 555 0100"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alice Finder Updated"));

        MockMultipartFile fakeImage = new MockMultipartFile(
                "file", "evil.png", "image/png", "not-actually-a-png".getBytes());
        mockMvc.perform(multipart("/api/users/me/avatar")
                .file(fakeImage)
                .header("Authorization", "Bearer " + finderToken))
                .andExpect(status().isBadRequest());

        byte[] minimalPngHeader = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        MockMultipartFile validPng = new MockMultipartFile(
                "file", "avatar.png", "image/png", minimalPngHeader);
        mockMvc.perform(multipart("/api/users/me/avatar")
                .file(validPng)
                .header("Authorization", "Bearer " + finderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl").value(startsWith("/uploads/avatars/")));

        // 3. Report a FOUND item (unauthenticated must fail with 401)
        mockMvc.perform(post("/api/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "FOUND",
                      "title": "Silver MacBook Pro",
                      "category": "ELECTRONICS",
                      "description": "Found near central library study tables.",
                      "privateVerificationNote": "Serial ends with 99XZ",
                      "location": "Central Library",
                      "incidentDate": "%s"
                    }
                    """.formatted(LocalDate.now())))
                .andExpect(status().isUnauthorized());

        MvcResult foundRes = mockMvc.perform(post("/api/items")
                .header("Authorization", "Bearer " + finderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "FOUND",
                      "title": "Silver MacBook Pro",
                      "category": "ELECTRONICS",
                      "description": "Found near central library study tables.",
                      "privateVerificationNote": "Serial ends with 99XZ",
                      "location": "Central Library",
                      "incidentDate": "%s"
                    }
                    """.formatted(LocalDate.now())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicCode").value(startsWith("FI-")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        Number foundItemIdNum = JsonPath.read(foundRes.getResponse().getContentAsString(), "$.id");
        long foundItemId = foundItemIdNum.longValue();

        // 4. Register Owner and Outsider
        String ownerToken = registerUser("Bob Owner", ownerEmail);
        String outsiderToken = registerUser("Eve Outsider", outsiderEmail);

        // 5. Public browse/search & privacy check (must NOT expose privateVerificationNote or email)
        mockMvc.perform(get("/api/items")
                .param("q", "MacBook")
                .param("type", "FOUND")
                .param("category", "ELECTRONICS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Silver MacBook Pro"))
                .andExpect(jsonPath("$.content[0].privateVerificationNote").doesNotExist());

        mockMvc.perform(get("/api/items/" + foundItemId)
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.privateVerificationNote").doesNotExist())
                .andExpect(jsonPath("$.reporterName").value("Alice Finder Updated"));

        // 6. Private messaging: self-message blocked, owner contacts finder, outsider blocked (403)
        mockMvc.perform(post("/api/conversations")
                .header("Authorization", "Bearer " + finderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemId": %d, "initialMessage": "Hello myself"}
                    """.formatted(foundItemId)))
                .andExpect(status().isBadRequest());

        MvcResult convRes = mockMvc.perform(post("/api/conversations")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemId": %d, "initialMessage": "Hi! I think that is my MacBook."}
                    """.formatted(foundItemId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages", hasSize(1)))
                .andReturn();

        Number convIdNum = JsonPath.read(convRes.getResponse().getContentAsString(), "$.conversation.id");
        long convId = convIdNum.longValue();

        // Outsider must be blocked from reading or sending messages in this conversation
        mockMvc.perform(get("/api/conversations/" + convId + "/messages")
                .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/conversations/" + convId + "/messages")
                .header("Authorization", "Bearer " + outsiderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"content": "Sneaking in"}
                    """))
                .andExpect(status().isForbidden());

        // Finder reads unread & replies
        mockMvc.perform(get("/api/conversations/unread-count")
                .header("Authorization", "Bearer " + finderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        mockMvc.perform(get("/api/conversations/" + convId + "/messages")
                .header("Authorization", "Bearer " + finderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages", hasSize(1)));

        mockMvc.perform(post("/api/conversations/" + convId + "/messages")
                .header("Authorization", "Bearer " + finderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"content": "Please submit an ownership claim with the last 4 characters of the serial."}
                    """))
                .andExpect(status().isOk());

        // 7. Ownership Claims: prevent self-claim, submit claim, request more info, respond, approve, handover
        mockMvc.perform(post("/api/claims")
                .header("Authorization", "Bearer " + finderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemId": %d, "ownershipDetails": "Trying to claim my own found item."}
                    """.formatted(foundItemId)))
                .andExpect(status().isBadRequest());

        MvcResult claimRes = mockMvc.perform(post("/api/claims")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemId": %d, "ownershipDetails": "Space-gray sleeve and blue sticker near hinge."}
                    """.formatted(foundItemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long claimId = ((Number) JsonPath.read(claimRes.getResponse().getContentAsString(), "$.id")).longValue();

        // Duplicate active claim blocked (409)
        mockMvc.perform(post("/api/claims")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemId": %d, "ownershipDetails": "Duplicate claim attempt with enough characters."}
                    """.formatted(foundItemId)))
                .andExpect(status().isConflict());

        // Cannot complete handover before approval (400)
        mockMvc.perform(patch("/api/claims/" + claimId + "/complete")
                .header("Authorization", "Bearer " + finderToken))
                .andExpect(status().isBadRequest());

        // Non-owner cannot review claim (403)
        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                .header("Authorization", "Bearer " + outsiderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "APPROVED", "reasonOrNote": "Trying to hijack"}
                    """))
                .andExpect(status().isForbidden());

        // Finder requests more info -> Owner responds -> Finder approves -> Finder completes handover
        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                .header("Authorization", "Bearer " + finderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "MORE_INFORMATION_REQUIRED", "reasonOrNote": "What are the last 4 characters of the serial?"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MORE_INFORMATION_REQUIRED"));

        mockMvc.perform(patch("/api/claims/" + claimId + "/respond")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"additionalInfoResponse": "The serial ends with 99XZ."}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                .header("Authorization", "Bearer " + finderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "APPROVED", "reasonOrNote": "Serial verified!"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(patch("/api/claims/" + claimId + "/complete")
                .header("Authorization", "Bearer " + finderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Verify item is now RETURNED and cannot accept new claims
        mockMvc.perform(get("/api/items/" + foundItemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"));

        mockMvc.perform(post("/api/claims")
                .header("Authorization", "Bearer " + outsiderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemId": %d, "ownershipDetails": "Trying to claim an already returned item."}
                    """.formatted(foundItemId)))
                .andExpect(status().isBadRequest());

        // 8. Admin authorization & moderation
        mockMvc.perform(get("/api/admin/stats")
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "admin@findit.test", "password": "AdminPass123!"}
                    """))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = JsonPath.read(adminLogin.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(get("/api/admin/stats")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedReturns").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.completedClaims").value(greaterThanOrEqualTo(1)));

        // Admin rejects a spam listing and verifies it disappears from public search
        MvcResult spamRes = mockMvc.perform(post("/api/items")
                .header("Authorization", "Bearer " + outsiderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "LOST",
                      "title": "Spam Test Listing",
                      "category": "OTHER",
                      "description": "This is a test spam listing to be rejected.",
                      "location": "Nowhere",
                      "incidentDate": "%s"
                    }
                    """.formatted(LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        long spamId = ((Number) JsonPath.read(spamRes.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(patch("/api/admin/items/" + spamId + "/moderate")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "REJECTED", "moderationNote": "Spam listing"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/items").param("q", "Spam Test Listing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void passwordChangeContentReportsAndUserSuspensionWork() throws Exception {
        String userEmail = "reporter-" + System.nanoTime() + "@example.com";
        String badUserEmail = "baduser-" + System.nanoTime() + "@example.com";

        String userToken = registerUser("Carol User", userEmail);
        String badToken = registerUser("Dave Bad", badUserEmail);

        // Password change & login verification
        mockMvc.perform(put("/api/users/me/password")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "currentPassword": "Password123!",
                      "newPassword": "NewPassword456!",
                      "confirmNewPassword": "NewPassword456!"
                    }
                    """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "%s", "password": "Password123!"}
                    """.formatted(userEmail)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "%s", "password": "NewPassword456!"}
                    """.formatted(userEmail)))
                .andExpect(status().isOk());

        // Bad user creates listing; Carol reports it; Admin resolves report & suspends Dave
        MvcResult itemRes = mockMvc.perform(post("/api/items")
                .header("Authorization", "Bearer " + badToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "FOUND",
                      "title": "Suspicious Item Listing",
                      "category": "OTHER",
                      "description": "Suspicious listing created for content report test.",
                      "location": "Downtown",
                      "incidentDate": "%s"
                    }
                    """.formatted(LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();

        long itemId = ((Number) JsonPath.read(itemRes.getResponse().getContentAsString(), "$.id")).longValue();
        long badUserId = ((Number) JsonPath.read(itemRes.getResponse().getContentAsString(), "$.reporterId")).longValue();

        MvcResult reportRes = mockMvc.perform(post("/api/reports")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "itemId": %d,
                      "reason": "Fraudulent listing",
                      "details": "Asks for upfront payment before verification."
                    }
                    """.formatted(itemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();

        long reportId = ((Number) JsonPath.read(reportRes.getResponse().getContentAsString(), "$.id")).longValue();

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "admin@findit.test", "password": "AdminPass123!"}
                    """))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = JsonPath.read(adminLogin.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(patch("/api/admin/reports/" + reportId)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "ACTION_TAKEN", "adminNotes": "Confirmed scam", "rejectItem": true}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTION_TAKEN"));

        // Rejected item must not appear in public search
        mockMvc.perform(get("/api/items").param("q", "Suspicious Item Listing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Suspend Dave and verify his token is rejected
        mockMvc.perform(patch("/api/admin/users/" + badUserId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "SUSPENDED"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));

        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + badToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void campusVibesAndCanteenBookingWorkflow() throws Exception {
        String aliceEmail = "vibe-alice-" + System.nanoTime() + "@campus.edu";
        String bobEmail = "vibe-bob-" + System.nanoTime() + "@campus.edu";

        String aliceToken = registerUser("Alice Campus", aliceEmail);
        String bobToken = registerUser("Bob Campus", bobEmail);

        // Create Vibe profiles
        MvcResult aliceProfileRes = mockMvc.perform(put("/api/vibes/me")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "displayAlias": "Alice C.",
                      "department": "Computer Science",
                      "campusYear": "Junior",
                      "intent": "CAMPUS_DATING",
                      "bio": "Love late night hackathons, indie playlists, and iced lattes at Central Brew.",
                      "interests": "Indie Music, Coffee, Hackathons",
                      "favoriteFood": "Iced Caramel Latte & Croissant",
                      "vibePrompt": "Let us grab coffee after algorithms class",
                      "active": true
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Alice C."))
                .andReturn();

        long aliceUserId = ((Number) JsonPath.read(aliceProfileRes.getResponse().getContentAsString(), "$.userId")).longValue();

        MvcResult bobProfileRes = mockMvc.perform(put("/api/vibes/me")
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "displayAlias": "Bob M.",
                      "department": "Design",
                      "campusYear": "Senior",
                      "intent": "CAMPUS_DATING",
                      "bio": "Campus photographer who loves cozy cafes, acoustic music, and good pasta.",
                      "interests": "Photography, Indie Music, Foodie",
                      "favoriteFood": "Artisan Pesto Pasta Bowl",
                      "active": true
                    }
                    """))
                .andExpect(status().isOk())
                .andReturn();

        long bobUserId = ((Number) JsonPath.read(bobProfileRes.getResponse().getContentAsString(), "$.userId")).longValue();

        // Public search by shared interest
        mockMvc.perform(get("/api/vibes")
                .param("intent", "CAMPUS_DATING")
                .param("q", "Indie Music"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.content[0].email").doesNotExist());

        // Prevent self-match
        mockMvc.perform(post("/api/vibes/matches")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"receiverUserId": %d, "introNote": "Hi me"}
                    """.formatted(aliceUserId)))
                .andExpect(status().isBadRequest());

        // Alice sends match -> Bob accepts
        MvcResult matchRes = mockMvc.perform(post("/api/vibes/matches")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"receiverUserId": %d, "introNote": "Love your photography vibe!"}
                    """.formatted(bobUserId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long matchId = ((Number) JsonPath.read(matchRes.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(patch("/api/vibes/matches/" + matchId + "/respond")
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"accept": true}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MATCHED"));

        // Seeded canteen spots are available publicly
        MvcResult spotsRes = mockMvc.perform(get("/api/canteen/spots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))))
                .andReturn();

        long spotId = ((Number) JsonPath.read(spotsRes.getResponse().getContentAsString(), "$[0].id")).longValue();

        // Alice books canteen date with Bob -> only Bob can confirm -> mark completed
        MvcResult bookingRes = mockMvc.perform(post("/api/canteen/bookings")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "canteenSpotId": %d,
                      "partnerUserId": %d,
                      "foodChoice": "Iced Caramel Latte & Croissant",
                      "bookingDate": "%s",
                      "timeSlot": "12:30 PM - 1:30 PM",
                      "tablePreference": "Window Booth",
                      "note": "Excited to meet!"
                    }
                    """.formatted(spotId, bobUserId, LocalDate.now().plusDays(1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingCode").value(startsWith("CB-")))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long bookingId = ((Number) JsonPath.read(bookingRes.getResponse().getContentAsString(), "$.id")).longValue();

        // Requester cannot confirm own invite
        mockMvc.perform(patch("/api/canteen/bookings/" + bookingId + "/status")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "CONFIRMED"}
                    """))
                .andExpect(status().isBadRequest());

        // Partner confirms & completes
        mockMvc.perform(patch("/api/canteen/bookings/" + bookingId + "/status")
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "CONFIRMED"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(patch("/api/canteen/bookings/" + bookingId + "/status")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status": "COMPLETED"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    private String registerUser(String name, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "%s",
                      "email": "%s",
                      "password": "Password123!",
                      "confirmPassword": "Password123!"
                    }
                    """.formatted(name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(res.getResponse().getContentAsString(), "$.accessToken");
    }
}
