package com.vzw.yang.transformer.ucs;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Allowlist of base transformers a mapping's "basetransformer" field may select.
 * Mapping data is untrusted, so names are looked up here instead of being resolved by reflection.
 */
public final class BaseTransformers {

	private static final Map<String, UnaryOperator<ObjectNode>> TRANSFORMERS;
	static {
		Map<String, UnaryOperator<ObjectNode>> m = new HashMap<>();
		m.put("TransformJuniperAlarm.transform", TransformJuniperAlarm::transform);
		m.put("TransformJuniperPerf.transform", TransformJuniperPerf::transform);
		m.put("TransformCiscoControlPlane.transform", TransformCiscoControlPlane::transform);
		m.put("TransformCiscoControlPlaneActiveAlarm.transform", TransformCiscoControlPlaneActiveAlarm::transform);
		TRANSFORMERS = Collections.unmodifiableMap(m);
	}

	private BaseTransformers() {
	}

	public static boolean isAllowed(String baseTransformer) {
		return TRANSFORMERS.containsKey(toKey(baseTransformer));
	}

	public static UnaryOperator<ObjectNode> resolve(String baseTransformer) {
		UnaryOperator<ObjectNode> transformer = TRANSFORMERS.get(toKey(baseTransformer));
		if (transformer == null) {
			throw new IllegalArgumentException("Base transformer not allowed: " + sanitize(baseTransformer));
		}
		return transformer;
	}

	/** Mapping values look like "module.ClassName.method". */
	public static String toKey(String baseTransformer) {
		if (baseTransformer == null) {
			return null;
		}
		String[] parts = baseTransformer.split("\\.", -1);
		if (parts.length != 3) {
			return null;
		}
		return parts[1] + "." + parts[2];
	}

	public static String sanitize(String value) {
		return value == null ? "null" : value.replaceAll("[\\r\\n\\t]", "_");
	}
}
