package com.vzw.yang.transformer.ucs;

import com.fasterxml.jackson.databind.node.ObjectNode;

/** Stand-in for any non-transform class an attacker could name in a tampered mapping. */
public class CanaryTransformer {

	public static volatile boolean invoked = false;

	public static ObjectNode pwn(ObjectNode jsonObj) {
		invoked = true;
		return jsonObj;
	}
}
