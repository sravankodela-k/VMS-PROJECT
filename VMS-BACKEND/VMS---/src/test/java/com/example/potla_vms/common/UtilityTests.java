package com.example.potla_vms.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.example.potla_vms.auth.dto.PasswordRules;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.util.DeviceInfo;
import com.example.potla_vms.common.util.PageRequestFactory;
import com.example.potla_vms.common.util.TokenUtil;

class UtilityTests {

    @Test
    void sha256MatchesKnownVector() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", TokenUtil.sha256("abc"));
    }

    @Test
    void otpIsSixDigitsAndTokensAreUnique() {
        for (int i = 0; i < 200; i++) {
            assertTrue(TokenUtil.randomOtp().matches("^\\d{6}$"));
        }
        assertNotEquals(TokenUtil.randomToken(), TokenUtil.randomToken());
        assertTrue(TokenUtil.randomToken().length() >= 43);
    }

    @Test
    void secureEqualsComparesValues() {
        assertTrue(TokenUtil.secureEquals("abc", "abc"));
        assertFalse(TokenUtil.secureEquals("abc", "abd"));
    }

    @Test
    void passwordPolicyAcceptsStrongAndRejectsWeak() {
        assertTrue("Str0ng!Pass".matches(PasswordRules.REGEX));
        assertFalse("alllowercase1!".matches(PasswordRules.REGEX));
        assertFalse("ALLUPPERCASE1!".matches(PasswordRules.REGEX));
        assertFalse("NoDigits!!Here".matches(PasswordRules.REGEX));
        assertFalse("NoSpecial123Abc".matches(PasswordRules.REGEX));
        assertFalse("Sh0rt!".matches(PasswordRules.REGEX));
    }

    @Test
    void deviceInfoDescribesCommonBrowsers() {
        assertEquals("Chrome on Windows", DeviceInfo.describe(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"));
        assertEquals("Edge on Windows", DeviceInfo.describe(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36 Edg/120.0"));
        assertEquals("Safari on iOS", DeviceInfo.describe(
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Version/17.0 Mobile Safari/604.1"));
        assertEquals("Unknown device", DeviceInfo.describe(null));
    }

    @Test
    void pageRequestFactoryClampsSizeAndWhitelistsSort() {
        Set<String> allowed = Set.of("email", "createdAt");
        Pageable p = PageRequestFactory.of(-5, 10_000, "email,desc", allowed, Sort.by("createdAt"));
        assertEquals(0, p.getPageNumber());
        assertEquals(PageRequestFactory.MAX_PAGE_SIZE, p.getPageSize());
        assertEquals(Sort.Direction.DESC, p.getSort().getOrderFor("email").getDirection());
        assertThrows(BusinessRuleException.class,
                () -> PageRequestFactory.of(0, 10, "passwordHash", allowed, Sort.by("createdAt")));
    }
}
