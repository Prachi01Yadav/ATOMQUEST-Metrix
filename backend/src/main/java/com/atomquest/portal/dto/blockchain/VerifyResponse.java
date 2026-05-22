package com.atomquest.portal.dto.blockchain;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VerifyResponse(
        boolean verified,
        @JsonProperty("tx_hash") String txHash,
        @JsonProperty("polygon_scan_url") String polygonScanUrl,
        String error
) {
    public static VerifyResponse fromMap(java.util.Map<String, Object> map) {
        return new VerifyResponse(
                Boolean.TRUE.equals(map.get("verified")),
                (String) map.get("tx_hash"),
                (String) map.get("polygon_scan_url"),
                (String) map.get("error"));
    }
}
