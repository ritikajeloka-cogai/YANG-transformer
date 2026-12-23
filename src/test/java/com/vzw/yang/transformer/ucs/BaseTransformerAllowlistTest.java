package com.vzw.yang.transformer.ucs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Before;
import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class BaseTransformerAllowlistTest {

	private final ObjectMapper om = new ObjectMapper();

	@Before
	public void reset() {
		CanaryTransformer.invoked = false;
	}

	private String convert(String baseTransformer) throws Exception {
		JsonNode mapping = om.readTree("{\"rootNode\":\"openconfig-alarms:alarms\",\"basetransformer\":\"" + baseTransformer + "\"}");
		ObjectNode input = (ObjectNode) om.readTree("{\"systemId\":\"R1\",\"kv\":[{\"key\":\"message\",\"strValue\":\"hi\"}]}");
		return new YangTransformer().convertToYangJson(new MappingDetail("T", mapping), input, false);
	}

	@Test
	public void tamperedMappingCannotSelectArbitraryClass() throws Exception {
		try {
			convert("transformer.CanaryTransformer.pwn");
			fail("non-allowlisted base transformer was accepted");
		} catch (IllegalArgumentException expected) {
			// rejected
		}
		assertFalse("attacker-selected method was executed", CanaryTransformer.invoked);
	}

	@Test
	public void malformedNamesAreRejected() {
		assertFalse(BaseTransformers.isAllowed("transformer.TransformJuniperAlarm"));
		assertFalse(BaseTransformers.isAllowed("a.b.TransformJuniperAlarm.transform"));
		assertFalse(BaseTransformers.isAllowed("transformer.TransformJuniperAlarm.walkJSON"));
		assertFalse(BaseTransformers.isAllowed(null));
	}

	@Test
	public void allowlistedTransformerStillRuns() throws Exception {
		assertTrue(BaseTransformers.isAllowed("transformer.TransformJuniperAlarm.transform"));
		JsonNode result = om.readTree(convert("transformer.TransformJuniperAlarm.transform"));
		assertEquals("hi", result.path("openconfig-alarms:alarms").path("data").path("data").path("message").asText());
	}
}
