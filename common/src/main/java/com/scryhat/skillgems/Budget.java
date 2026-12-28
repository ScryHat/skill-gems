package com.scryhat.skillgems;

final class Budget {
    double balance = 100;
    int slowTicks;

    void resize(double max) { balance = Math.min(balance, max); }

    boolean spend(double cost) {
        if (!Double.isFinite(cost) || cost < 0 || cost > balance) return false;
        if (cost > 0) {
            balance -= cost;
            slowTicks = 40;
        }
        return true;
    }

    double drain(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) return 0;
        double removed = Math.min(amount, balance);
        balance -= removed;
        return removed;
    }

    void tick(double maximum, double rate) {
        balance = Math.min(maximum, balance + rate / (slowTicks > 0 ? 80 : 20));
        if (slowTicks > 0) slowTicks--;
    }
}
