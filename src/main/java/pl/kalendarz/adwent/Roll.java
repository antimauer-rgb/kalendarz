package pl.kalendarz.adwent;

/** Wynik losowania: rzadkość + konkretna nagroda. */
public record Roll(Rarity rarity, RewardEntry entry) {

    /** Odnośnik zapisywany w danych gracza, np. "EPIC:totem". */
    public String ref() {
        return rarity.id + ":" + entry.id;
    }
}
