package com.netguard.ingestion;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class IpAddressValidatorAndHashingTest {

    @ParameterizedTest
    @ValueSource(strings = {"192.0.2.10", "0.0.0.0", "255.255.255.255", "::1", "2001:db8::1"})
    void acceptsValidIpv4AndIpv6Addresses(String ip) {
        assertThat(IpAddressValidator.isValid(ip)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "300.1.1.1", "192.168.1", "10.0.0.1/24", "not-an-ip", "gggg::1"})
    void rejectsNullBlankAndMalformedAddresses(String ip) {
        assertThat(IpAddressValidator.isValid(ip)).isFalse();
    }

    @Test
    void sha256ProducesDeterministic64CharHexDigest() {
        String first = Hashing.sha256("netguard");
        String second = Hashing.sha256("netguard");
        String different = Hashing.sha256("netguard-2");

        assertThat(first)
                .hasSize(64)
                .matches("^[0-9a-f]{64}$")
                .isEqualTo(second)
                .isNotEqualTo(different);
        assertThat(Hashing.sha256("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
