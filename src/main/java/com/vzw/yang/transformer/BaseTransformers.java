/*
Copyright Verizon Inc. 
Licensed under the terms of the Apache License 2.0 license.  See LICENSE file in project root for terms.
*/
package com.vzw.yang.transformer;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import org.json.JSONObject;

/**
 * Allowlist of base transformers a mapping's "basetransformer" field may select.
 * Mapping data is untrusted, so names are looked up here instead of being resolved by reflection.
 */
final class BaseTransformers {

	private static final Map<String, UnaryOperator<JSONObject>> TRANSFORMERS;
	static {
		Map<String, UnaryOperator<JSONObject>> m = new HashMap<>();
		m.put("TransformJuniperAlarm.transform", TransformJuniperAlarm::transform);
		m.put("TransformJuniperPerf.transform", TransformJuniperPerf::transform);
		m.put("TransformCiscoControlPlane.transform", TransformCiscoControlPlane::transform);
		TRANSFORMERS = Collections.unmodifiableMap(m);
	}

	private BaseTransformers() {
	}

	static UnaryOperator<JSONObject> resolve(String baseTransformer) {
		UnaryOperator<JSONObject> transformer = TRANSFORMERS.get(com.vzw.yang.transformer.ucs.BaseTransformers.toKey(baseTransformer));
		if (transformer == null) {
			throw new IllegalArgumentException("Base transformer not allowed: "
					+ com.vzw.yang.transformer.ucs.BaseTransformers.sanitize(baseTransformer));
		}
		return transformer;
	}
}
