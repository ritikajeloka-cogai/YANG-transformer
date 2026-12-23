package com.vzw.yang.transformer;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import com.vzw.yang.transformer.ucs.CanaryTransformer;

public class YangTransformerMappingTest {

	private static final String INPUT = "{\"systemId\":\"R1\",\"kv\":[{\"key\":\"message\",\"strValue\":\"hi\"}]}";

	private final YangTransformer transformer = new YangTransformer();

	@Before
	public void loadMappings() {
		CanaryTransformer.invoked = false;
		transformer.setMappingDetails("["
				+ "{\"topic\":\"GOOD\",\"isEquipmentTopic\":\"false\",\"mappingObj\":{\"rootNode\":\"r\",\"basetransformer\":\"transformer.TransformJuniperAlarm.transform\"}},"
				+ "{\"topic\":\"TAMPERED\",\"isEquipmentTopic\":\"false\",\"mappingObj\":{\"rootNode\":\"r\",\"basetransformer\":\"transformer.CanaryTransformer.pwn\"}}"
				+ "]");
	}

	@Test
	public void tamperedMappingFromValidatorIsRejected() {
		try {
			transformer.jsonToYangJson("TAMPERED", INPUT, false);
			fail("tampered mapping was accepted");
		} catch (Exception expected) {
			// rejected
		}
		assertFalse("attacker-selected method was executed", CanaryTransformer.invoked);
	}

	@Test
	public void allowlistedMappingStillTransforms() throws Exception {
		JSONObject result = transformer.jsonToYangJson("GOOD", INPUT, false);
		assertTrue(result.getJSONObject("r").getJSONObject("data").getJSONObject("data").has("message"));
	}
}
