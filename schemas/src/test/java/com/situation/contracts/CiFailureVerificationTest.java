package com.situation.contracts;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.fail;

class CiFailureVerificationTest {

    @Test
    void shouldFailForCiVerification() {
        fail("Intentional failure for S4-01 CI verification");
    }
}
