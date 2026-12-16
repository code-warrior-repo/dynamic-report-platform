package com.reportportal.unit.auth;
import com.reportportal.auth.PasswordHasher;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PasswordHasherTest {
    @Test void hashRoundTripAndRandomSalt(){
        char[] secret="sample-test-password".toCharArray();String a=PasswordHasher.hash(secret),b=PasswordHasher.hash(secret);
        assertNotEquals(a,b);assertTrue(PasswordHasher.verify(secret,a));assertTrue(PasswordHasher.verify(secret,b));
        assertFalse(PasswordHasher.verify("incorrect".toCharArray(),a));assertFalse(PasswordHasher.verify(secret,"invalid"));
    }
    @Test void bundledDemoPasswordsMatchConfiguredHashes(){
        assertTrue(PasswordHasher.verify("admin-demo".toCharArray(),"600000:4d6cc9b7d3a2633aeef83752b5c94cb9:4a60dd00f6e992f4d1bd4ccb489c7e5e68a40f3f6d10d46875e6877d18fd97e6"));
        assertTrue(PasswordHasher.verify("user-demo".toCharArray(),"600000:80469806de3d48e971c834581031adf3:fefb59c547c0f710d2ff36304579c92708239d0f4931534efa804cad225ab5c2"));
    }
}
