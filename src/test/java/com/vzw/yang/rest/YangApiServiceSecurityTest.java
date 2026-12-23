package com.vzw.yang.rest;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import com.vzw.yang.security.ApiKeyAuthFilter;
import com.vzw.yang.transformer.YangTransformer;
import com.vzw.yang.util.YangTransformerService;

@RunWith(SpringRunner.class)
@WebMvcTest(YangApiService.class)
@TestPropertySource(properties = {"yang.security.api-key=client-test-key", "yang.security.admin-key=admin-test-key"})
public class YangApiServiceSecurityTest {

	private static final String TRANSFORM_BODY = "{\"topic\":\"T\",\"jsonStr\":{\"a\":1}}";

	@Autowired
	private MockMvc mvc;

	@MockBean(name = "yangTransformer")
	private YangTransformer transformer;

	@MockBean(name = "yangTransformerService")
	private YangTransformerService transService;

	@Before
	public void setUp() throws Exception {
		when(transformer.jsonToYangJson(anyString(), anyString(), anyBoolean())).thenReturn(new JSONObject());
		when(transService.getMappingDetails()).thenReturn("[]");
	}

	@Test
	public void reloadWithoutKeyIsRejected() throws Exception {
		mvc.perform(get("/yangApiService/reloadMappings")).andExpect(status().isUnauthorized());
		mvc.perform(post("/yangApiService/reloadMappings")).andExpect(status().isUnauthorized());
		mvc.perform(post("/yangApiService/reloadMappings").header(ApiKeyAuthFilter.API_KEY_HEADER, "wrong"))
				.andExpect(status().isUnauthorized());
		verify(transformer, never()).reloadMappings();
	}

	@Test
	public void reloadRequiresAdminKey() throws Exception {
		mvc.perform(post("/yangApiService/reloadMappings").header(ApiKeyAuthFilter.API_KEY_HEADER, "client-test-key"))
				.andExpect(status().isForbidden());
		verify(transformer, never()).reloadMappings();
	}

	@Test
	public void reloadIsNotReachableViaGet() throws Exception {
		mvc.perform(get("/yangApiService/reloadMappings").header(ApiKeyAuthFilter.API_KEY_HEADER, "admin-test-key"))
				.andExpect(status().isMethodNotAllowed());
		verify(transformer, never()).reloadMappings();
	}

	@Test
	public void reloadWithAdminKeySucceeds() throws Exception {
		mvc.perform(post("/yangApiService/reloadMappings").header(ApiKeyAuthFilter.API_KEY_HEADER, "admin-test-key"))
				.andExpect(status().isOk());
		verify(transformer).reloadMappings();
	}

	@Test
	public void mappingDetailsRequireAdminKey() throws Exception {
		mvc.perform(get("/yangApiService/getMappingDetails")).andExpect(status().isUnauthorized());
		mvc.perform(get("/yangApiService/getMappingDetails").header(ApiKeyAuthFilter.API_KEY_HEADER, "client-test-key"))
				.andExpect(status().isForbidden());
		mvc.perform(get("/yangApiService/getMappingDetails").header(ApiKeyAuthFilter.API_KEY_HEADER, "admin-test-key"))
				.andExpect(status().isOk());
	}

	@Test
	public void transformRequiresKey() throws Exception {
		mvc.perform(post("/yangApiService/jsonToYangJson").contentType(MediaType.APPLICATION_JSON).content(TRANSFORM_BODY))
				.andExpect(status().isUnauthorized());
		verify(transformer, never()).jsonToYangJson(anyString(), anyString(), anyBoolean());

		mvc.perform(post("/yangApiService/jsonToYangJson").contentType(MediaType.APPLICATION_JSON).content(TRANSFORM_BODY)
				.header(ApiKeyAuthFilter.API_KEY_HEADER, "client-test-key"))
				.andExpect(status().isOk());
	}

	@Test
	public void pathVariantsDoNotDowngradeToClientKey() throws Exception {
		mvc.perform(post("/yangApiService/reloadMappings/").header(ApiKeyAuthFilter.API_KEY_HEADER, "client-test-key"))
				.andExpect(status().isForbidden());
		mvc.perform(post("/yangApiService/reloadMappings;x=1").header(ApiKeyAuthFilter.API_KEY_HEADER, "client-test-key"))
				.andExpect(status().isForbidden());
		verify(transformer, never()).reloadMappings();
	}
}
