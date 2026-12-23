package com.vzw.yang.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class ApiKeyAuthFilterTest {

	private MockFilterChain run(ApiKeyAuthFilter filter, String method, String uri, String key, MockHttpServletResponse resp) throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest(method, uri);
		if (key != null) {
			req.addHeader(ApiKeyAuthFilter.API_KEY_HEADER, key);
		}
		MockFilterChain chain = new MockFilterChain();
		filter.doFilter(req, resp, chain);
		return chain;
	}

	@Test
	public void failsClosedWhenNoKeysConfigured() throws Exception {
		ApiKeyAuthFilter filter = new ApiKeyAuthFilter("", "");
		MockHttpServletResponse resp = new MockHttpServletResponse();
		MockFilterChain chain = run(filter, "POST", "/yangApiService/reloadMappings", "anything", resp);
		assertEquals(503, resp.getStatus());
		assertNull(chain.getRequest());
	}

	@Test
	public void swaggerRequiresAdminKey() throws Exception {
		ApiKeyAuthFilter filter = new ApiKeyAuthFilter("client", "admin");
		MockHttpServletResponse resp = new MockHttpServletResponse();
		run(filter, "GET", "/v2/api-docs", "client", resp);
		assertEquals(403, resp.getStatus());

		resp = new MockHttpServletResponse();
		run(filter, "GET", "/v2/api-docs", null, resp);
		assertEquals(401, resp.getStatus());
	}
}
