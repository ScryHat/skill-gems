package com.scryhat.skillgems;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BudgetTest {
    @Test void onlySuccessfulSpendingResetsTheFortyTickPenalty() {
        var b = new Budget();
        assertTrue(b.spend(15));
        b.tick(100, 5);
        assertTrue(b.spend(20));
        for (int i = 0; i < 39; i++) b.tick(100, 5);
        assertFalse(b.spend(90));
        assertTrue(b.spend(0));
        assertEquals(5, b.drain(5));
        b.tick(100, 5);
        assertEquals(62.5625, b.balance);
        b.tick(100, 5);
        assertEquals(62.8125, b.balance);
    }

    @Test void capacityCannotRefillAndDrainIsBounded() {
        var b = new Budget();
        b.resize(120);
        assertEquals(100, b.balance);
        b.resize(70);
        assertFalse(b.spend(Double.NaN));
        assertFalse(b.spend(-1));
        assertEquals(0, b.drain(Double.POSITIVE_INFINITY));
        assertEquals(70, b.drain(200));
        assertEquals(0, b.drain(1));
        b.tick(100, 5);
        assertEquals(.25, b.balance);
    }
}
