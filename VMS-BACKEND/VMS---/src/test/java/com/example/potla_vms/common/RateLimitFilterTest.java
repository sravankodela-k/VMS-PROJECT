package com.example.potla_vms.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.example.potla_vms.common.security.RateLimitFilter;
import com.example.potla_vms.support.TestFixtures;

class RateLimitFilterTest {

    private MockHttpServletResponse call(RateLimitFilter filter, String method, String path, String ip) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void blocksAfterConfiguredNumberOfLoginAttempts() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(TestFixtures.props(false, 5, 3));
        for (int i = 0; i < 3; i++) {
            assertEquals(200, call(filter, "POST", "/api/auth/login", "10.0.0.1").getStatus());
        }
        MockHttpServletResponse blocked = call(filter, "POST", "/api/auth/login", "10.0.0.1");
        assertEquals(429, blocked.getStatus());
        assertNotNull(blocked.getHeader("Retry-After"));
        assertTrue(blocked.getContentAsString().contains("RATE_LIMIT_EXCEEDED"));
    }

    @Test
    void limitIsPerIpAndPerEndpointAndOnlyForPost() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(TestFixtures.props(false, 5, 2));
        call(filter, "POST", "/api/auth/login", "10.0.0.1");
        call(filter, "POST", "/api/auth/login", "10.0.0.1");
        assertEquals(429, call(filter, "POST", "/api/auth/login", "10.0.0.1").getStatus());
        assertEquals(200, call(filter, "POST", "/api/auth/login", "10.0.0.2").getStatus());
        assertEquals(200, call(filter, "POST", "/api/auth/forgot-password", "10.0.0.1").getStatus());
        for (int i = 0; i < 10; i++) {
            MockHttpServletResponse r = call(filter, "GET", "/api/auth/me", "10.0.0.1");
            assertEquals(200, r.getStatus());
            assertNull(r.getHeader("Retry-After"));
        }
    }
}
