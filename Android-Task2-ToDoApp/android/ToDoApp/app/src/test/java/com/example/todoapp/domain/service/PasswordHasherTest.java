package com.example.todoapp.domain.service;

import org.junit.Test;

import static org.junit.Assert.*;

public class PasswordHasherTest {

    @Test
    public void hash_returnsNonNull_whenPasswordValid() {
        String hash = PasswordHasher.hash("password123");
        assertNotNull(hash);
        assertFalse(hash.isEmpty());
        assertNotEquals("password123", hash);
    }

    @Test
    public void hash_samePasswordDifferentSalt_differentHash() {
        String h1 = PasswordHasher.hash("password123");
        String h2 = PasswordHasher.hash("password123");
        assertNotEquals(h1, h2);
        assertTrue(PasswordHasher.verify("password123", h1));
        assertTrue(PasswordHasher.verify("password123", h2));
    }

    @Test
    public void hash_differentPasswordsDifferentHash() {
        assertNotEquals(PasswordHasher.hash("aaa"), PasswordHasher.hash("bbb"));
    }

    @Test
    public void verify_returnsTrue_whenPasswordMatches() {
        String hash = PasswordHasher.hash("secret");
        assertTrue(PasswordHasher.verify("secret", hash));
    }

    @Test
    public void verify_returnsFalse_whenPasswordDoesNotMatch() {
        String hash = PasswordHasher.hash("secret");
        assertFalse(PasswordHasher.verify("wrong", hash));
    }

    @Test(expected = IllegalArgumentException.class)
    public void hash_throws_whenPasswordNull() {
        PasswordHasher.hash(null);
    }
}
