package org.example.controller;

import org.example.model.UserInfo;
import org.example.service.*;
import org.example.util.RoleAccess;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AuthController.class, WebController.class, CloudSyncController.class})
class CustomerSessionTest {
    @Autowired MockMvc mvc;
    @MockBean AuthService auth;
    @MockBean LicenseService license;
    @MockBean CloudRoutingService routing;
    @MockBean CloudSyncService sync;
    @MockBean AttachmentStorageService attachments;

    @Test void customerAdminKeepsSessionAcrossNavigationAndSync() throws Exception {
        var session = login("ADMIN", RoleAccess.CONFIG_PAGES);
        when(sync.status()).thenReturn(Map.of("status", "IDLE", "configured", true));
        for (int visit = 0; visit < 3; visit++) {
            for (String path : List.of("/settings?config=master-abnormality", "/gemba-walk-config", "/issue-board")) {
                mvc.perform(get(path).session(session)).andExpect(status().isOk())
                        .andExpect(request().sessionAttribute("username", "customer"));
                mvc.perform(get("/api/cloud-sync/status").session(session)).andExpect(status().isOk());
            }
        }
        mvc.perform(post("/api/cloud-sync/run").session(session)).andExpect(status().isOk());
        verify(sync).startNow(null);
        assertFalse(session.isInvalid());
    }

    @Test void ordinaryUserKeepsSessionWhenAnUnassignedPageOrSyncIsDenied() throws Exception {
        var session = login("USER", Set.of(RoleAccess.PAGE_ISSUE_BOARD_CONFIGURATION));
        mvc.perform(get("/issue-board").session(session)).andExpect(status().isOk());
        mvc.perform(get("/pms-configuration").session(session)).andExpect(redirectedUrl("/issue-board"));
        mvc.perform(post("/api/cloud-sync/run").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/issue-board").session(session)).andExpect(status().isOk());
        assertFalse(session.isInvalid());
        verifyNoInteractions(sync);
    }

    @Test void userWithNoPagesCanSignInAndReadAccessExplanation() throws Exception {
        var session = login("USER", Set.of());
        mvc.perform(get("/access-unavailable").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("no pages are assigned")));
    }

    @Test void normalPageViewerCanSyncThatPageButCannotExportCredentialsOrChangeSyncSettings() throws Exception {
        var session = login("USER", Set.of(RoleAccess.PAGE_GEMBA_WALK_CONFIGURATION));
        when(sync.status()).thenReturn(Map.of("status", "IDLE", "configured", true));
        mvc.perform(get("/gemba-walk-config").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/data-sync.js")));
        mvc.perform(post("/api/cloud-sync/run").param("dataset", "gemba-walk").session(session)).andExpect(status().isOk());
        verify(sync).startNow("gemba-walk");
        mvc.perform(get("/api/cloud-sync/status").session(session)).andExpect(status().isOk());
        for (String selection : List.of("users", "abnormality", "gemba-walk\nusers", "bogus")) {
            mvc.perform(post("/api/cloud-sync/run").param("dataset", selection).session(session)).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/cloud-sync/run").session(session)).andExpect(status().isForbidden());
        for (String path : List.of("/api/cloud-sync/config", "/api/cloud-sync/data/users", "/api/cloud-sync/identity")) {
            mvc.perform(get(path).session(session)).andExpect(status().isForbidden());
        }
        mvc.perform(put("/api/cloud-sync/config").contentType("application/json").content("{}").session(session))
                .andExpect(status().isForbidden());
        assertFalse(session.isInvalid());
    }

    private MockHttpSession login(String role, Set<String> pages) throws Exception {
        var user = new UserInfo("customer", "customer@example.test", "", role, pages, Set.of());
        when(auth.authenticate("customer", "test-password")).thenReturn(Optional.of(user));
        when(auth.findActiveUser("customer")).thenReturn(Optional.of(user));
        when(license.evaluateForLogin(false)).thenReturn(LicenseService.LicenseGateResult.allow("OK"));
        var result = mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("{\"username\":\"customer\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success")).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
