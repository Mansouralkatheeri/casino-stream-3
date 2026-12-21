package com.streamcasino.games;

import com.streamcasino.config.ConfigManager;
import java.util.*;

public class BlackjackGame {
    public record Card(String rank, String suit, int value) {}
    public enum State { IDLE, PLAYING, PLAYER_WIN, DEALER_WIN, PUSH, BLACKJACK, BUST }

    private final List<Card> deck = new ArrayList<>();
    private final List<Card> playerHand = new ArrayList<>();
    private final List<Card> dealerHand = new ArrayList<>();
    private double stake = 0;
    private State state = State.IDLE;

    public List<Card> getPlayerHand() { return playerHand; }
    public List<Card> getDealerHand() { return dealerHand; }
    public State getState() { return state; }
    public double getStake() { return stake; }

    public void start(double stake) {
        this.stake = stake; this.state = State.PLAYING;
        playerHand.clear(); dealerHand.clear(); buildDeck();
        playerHand.add(draw()); dealerHand.add(draw());
        playerHand.add(draw()); dealerHand.add(draw());
        if (handValue(playerHand) == 21) state = (handValue(dealerHand) == 21) ? State.PUSH : State.BLACKJACK;
    }

    public void hit() {
        if (state != State.PLAYING) return;
        playerHand.add(draw());
        if (handValue(playerHand) > 21) state = State.BUST;
    }

    public void doubleDown() {
        if (state != State.PLAYING || playerHand.size() != 2) return;
        stake *= 2.0; hit();
        if (state == State.PLAYING) stand();
    }

    public void stand() {
        if (state != State.PLAYING) return;
        while (handValue(dealerHand) < 17 || (ConfigManager.get().blackjackDealerHitsSoft17 && handValue(dealerHand) == 17 && isSoft(dealerHand))) {
            dealerHand.add(draw());
        }
        int pv = handValue(playerHand), dv = handValue(dealerHand);
        if (dv > 21 || pv > dv) state = State.PLAYER_WIN;
        else if (pv < dv) state = State.DEALER_WIN;
        else state = State.PUSH;
    }

    public double payout() {
        return switch (state) {
            case BLACKJACK -> stake * ConfigManager.get().blackjackPayoutMultiplier;
            case PLAYER_WIN -> stake * 2.0;
            case PUSH -> stake;
            default -> 0.0;
        };
    }

    public static int handValue(List<Card> h) {
        int s = 0, a = 0;
        for (Card c : h) { s += c.value; if (c.rank.equals("A")) a++; }
        while (s > 21 && a > 0) { s -= 10; a--; }
        return s;
    }

    private static boolean isSoft(List<Card> h) {
        int s = 0, a = 0;
        for (Card c : h) { s += c.value; if (c.rank.equals("A")) a++; }
        return a > 0 && s <= 21;
    }

    private Card draw() { if (deck.isEmpty()) buildDeck(); return deck.remove(deck.size() - 1); }

    private void buildDeck() {
        deck.clear();
        String[] suits = {"♠", "♥", "♦", "♣"};
        String[] ranks = {"2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A"};
        for (String s : suits) for (String r : ranks) {
            int v = r.equals("A") ? 11 : (r.equals("J") || r.equals("Q") || r.equals("K")) ? 10 : Integer.parseInt(r);
            deck.add(new Card(r, s, v));
        }
        Collections.shuffle(deck);
    }
}
